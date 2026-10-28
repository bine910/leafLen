#!/usr/bin/env python3
"""
build_seed.py - Dung du lieu seed cho LeafLens.  (v1.1)

Doc : leaflens_seed_plants.csv
Goi : GBIF (match + synonyms) -> Wikidata (P846, du phong P225) -> Wikipedia REST summary
Xuat: <out>/plants_seed.json, <out>/plant_aliases.json
      seed_report.md (canh file CSV, KHONG vao thu muc out)

Chay MOT LAN tren may phat trien. Khong chay luc runtime, khong ton quota Pl@ntNet.
Response thanh cong duoc cache vao .cache/ ; loi KHONG duoc cache.

Dung:
  python3 build_seed.py leaflens_seed_plants.csv -o ../../app/src/main/assets/ --contact email@cua.ban

Thay doi so voi v1.0:
  - Ten la synonym -> tu dong dung ten chuan + gbif_id chuan; giu ten cu lam alias
  - Wikidata: tra theo P846 (GBIF id), cay nao hut thi tra lai theo P225 (ten khoa hoc)
  - Wikipedia: thu lai 4 lan khi bi 429/5xx, ghi ro ly do loi vao bao cao
  - Alias: chi giu synonym cap loai; loai alias trung giua nhieu cay
  - Kiem tra hai cay trong seed bi gop ve cung mot gbif_id
"""

import argparse
import csv
import hashlib
import json
import os
import re
import sys
import time
import unicodedata
import urllib.error
import urllib.parse
import urllib.request

# Wikimedia yeu cau User-Agent co thong tin lien he that.
# Dien vao day, HOAC truyen --contact khi chay (khuyen dung, khong phai sua file).
USER_AGENT = "LeafLens-SeedBuilder/1.1 (PTIT student project; hdbinh2005@gmail.com)"

GBIF = "https://api.gbif.org/v1"
WDQS = "https://query.wikidata.org/sparql"
CACHE_DIR = ".cache"
SLEEP = 0.3                       # giay giua cac request thanh cong
RETRY_STATUS = {429, 500, 502, 503, 504}
MAX_TRIES = 4


# --------------------------------------------------------------------------- http

def _cache_path(url, body=None):
    key = hashlib.sha256((url + (body or "")).encode()).hexdigest()[:32]
    return os.path.join(CACHE_DIR, key + ".json")


def fetch_json(url, body=None, accept="application/json"):
    """GET (hoac POST neu co body). Chi cache response thanh cong.

    Tra ve dict. Neu that bai: {"__error__": "<ly do>"}.
    """
    os.makedirs(CACHE_DIR, exist_ok=True)
    cp = _cache_path(url, body)
    if os.path.exists(cp):
        with open(cp, encoding="utf-8") as f:
            return json.load(f)

    data = body.encode() if body is not None else None
    last_err = "?"

    for attempt in range(MAX_TRIES):
        req = urllib.request.Request(url, data=data)
        req.add_header("User-Agent", USER_AGENT)
        req.add_header("Accept", accept)
        if data is not None:
            req.add_header("Content-Type", "application/x-www-form-urlencoded")
        try:
            with urllib.request.urlopen(req, timeout=60) as r:
                payload = json.loads(r.read().decode("utf-8"))
        except urllib.error.HTTPError as e:
            last_err = f"HTTP {e.code}"
            if e.code in RETRY_STATUS and attempt < MAX_TRIES - 1:
                wait = 2 ** attempt
                ra = e.headers.get("Retry-After") if e.headers else None
                if ra and ra.isdigit():
                    wait = max(wait, int(ra))
                time.sleep(wait)
                continue
            return {"__error__": last_err}
        except Exception as e:                  # noqa: BLE001 - mang chap chon, timeout, JSON hong
            last_err = f"{type(e).__name__}: {e}"
            if attempt < MAX_TRIES - 1:
                time.sleep(2 ** attempt)
                continue
            return {"__error__": last_err}

        with open(cp, "w", encoding="utf-8") as f:
            json.dump(payload, f, ensure_ascii=False)
        time.sleep(SLEEP)
        return payload

    return {"__error__": f"{last_err} (sau {MAX_TRIES} lan thu)"}


# --------------------------------------------------------------------------- ten

def normalize_hybrid(name):
    """'Fragaria × ananassa' -> 'Fragaria x ananassa'. Lam truoc khi goi GBIF."""
    name = name.replace("×", "x").replace("✕", "x")
    name = unicodedata.normalize("NFC", name)
    return re.sub(r"\s+", " ", name).strip()


def normalize_key(name):
    """Khoa doi chieu luc runtime: chu thuong, bo ky tu lai."""
    name = normalize_hybrid(name).lower()
    name = re.sub(r"\bx\b", "", name)
    return re.sub(r"\s+", " ", name).strip()


def name_variants(plant):
    """Cac cach viet de tra Wikidata theo ten (P225)."""
    out = {plant["input_name"], plant["scientific_name"]}
    for n in list(out):
        if " x " in n:
            out.add(n.replace(" x ", " × "))
    # GBIF bo dau x o ten lai: 'Fragaria ananassa' -> thu them 'Fragaria × ananassa'
    if " x " in plant["input_name"]:
        parts = plant["scientific_name"].split(" ", 1)
        if len(parts) == 2:
            out.add(f"{parts[0]} × {parts[1]}")
    return sorted(n for n in out if n)


# --------------------------------------------------------------------------- gbif

def gbif_match(name):
    q = urllib.parse.urlencode(
        {"name": normalize_hybrid(name), "kingdom": "Plantae", "strict": "false"}
    )
    return fetch_json(f"{GBIF}/species/match?{q}")


def gbif_species_synonyms(key):
    """Chi lay synonym CAP LOAI. Pl@ntNet tra ten cap loai, nen ten thu/dang/phan loai vo dung."""
    out, offset = [], 0
    while True:
        r = fetch_json(f"{GBIF}/species/{key}/synonyms?limit=100&offset={offset}")
        if "__error__" in r:
            return out
        for s in r.get("results", []):
            if s.get("rank") != "SPECIES":
                continue
            n = s.get("canonicalName") or s.get("scientificName")
            if n:
                out.append(n)
        if r.get("endOfRecords", True):
            return out
        offset += 100


# --------------------------------------------------------------------------- wikidata

_SITELINKS = """
  OPTIONAL { ?viArt schema:about ?item ;
                    schema:isPartOf <https://vi.wikipedia.org/> ;
                    schema:name ?viTitle . }
  OPTIONAL { ?enArt schema:about ?item ;
                    schema:isPartOf <https://en.wikipedia.org/> ;
                    schema:name ?enTitle . }
"""


def _sparql(query):
    body = urllib.parse.urlencode({"query": query, "format": "json"})
    r = fetch_json(WDQS, body=body, accept="application/sparql-results+json")
    if "__error__" in r:
        print("  ! Wikidata loi:", r["__error__"], file=sys.stderr)
        return []
    return r.get("results", {}).get("bindings", [])


def _row_to_hit(row):
    return {
        "qid": row["item"]["value"].rsplit("/", 1)[-1],
        "vi": row.get("viTitle", {}).get("value"),
        "en": row.get("enTitle", {}).get("value"),
    }


def wikidata_by_gbif(gbif_ids):
    if not gbif_ids:
        return {}
    values = " ".join('"%s"' % g for g in gbif_ids)
    q = "SELECT ?key ?item ?viTitle ?enTitle WHERE {\n  VALUES ?key { %s }\n  ?item wdt:P846 ?key .%s}" % (values, _SITELINKS)
    out = {}
    for row in _sparql(q):
        out.setdefault(row["key"]["value"], _row_to_hit(row))
    return out


def wikidata_by_name(names):
    if not names:
        return {}
    values = " ".join(json.dumps(n, ensure_ascii=False) for n in names)
    q = "SELECT ?key ?item ?viTitle ?enTitle WHERE {\n  VALUES ?key { %s }\n  ?item wdt:P225 ?key .%s}" % (values, _SITELINKS)
    out = {}
    for row in _sparql(q):
        hit = _row_to_hit(row)
        prev = out.get(row["key"]["value"])
        # neu mot ten co nhieu item, uu tien item co bai Wikipedia
        if prev is None or (not (prev["vi"] or prev["en"]) and (hit["vi"] or hit["en"])):
            out[row["key"]["value"]] = hit
    return out


# --------------------------------------------------------------------------- wikipedia

def wiki_summary(lang, title):
    """Tra (summary | None, ly_do_neu_that_bai)."""
    t = urllib.parse.quote(title.replace(" ", "_"), safe="")
    r = fetch_json(f"https://{lang}.wikipedia.org/api/rest_v1/page/summary/{t}")
    if "__error__" in r:
        return None, f"{lang}: {r['__error__']}"
    if r.get("type") == "disambiguation":
        return None, f"{lang}: trang dinh huong"
    extract = (r.get("extract") or "").strip()
    if not extract:
        return None, f"{lang}: bai rong"
    return {
        "description": extract,
        "source": f"{lang}.wikipedia",
        "license": "CC BY-SA 4.0",
        "image_url": (r.get("thumbnail") or {}).get("source"),
    }, None


# --------------------------------------------------------------------------- main

def main():
    global USER_AGENT

    ap = argparse.ArgumentParser()
    ap.add_argument("csv_path")
    ap.add_argument("-o", "--out", default="out")
    ap.add_argument("--contact", help="email lien he cho User-Agent (thay cho viec sua file)")
    args = ap.parse_args()

    if args.contact:
        USER_AGENT = f"LeafLens-SeedBuilder/1.1 (PTIT student project; {args.contact})"
    if "<" in USER_AGENT:
        sys.exit("Loi: chua co email lien he. Them --contact email@cua.ban khi chay, "
                 "hoac sua USER_AGENT o dau file.")

    os.makedirs(args.out, exist_ok=True)
    with open(args.csv_path, encoding="utf-8") as f:
        rows = list(csv.DictReader(f))
    print(f"Doc {len(rows)} cay tu {args.csv_path}")

    plants, aliases = [], []
    problems = []          # (cay, ten, van de, chi tiet)
    renamed = []           # (cay, ten nhap, ten chuan)

    # --- 1. GBIF ------------------------------------------------------------
    print("\n[1/3] GBIF match + synonyms")
    for i, row in enumerate(rows, 1):
        vi = row["ten_viet"].strip()
        sci_in = row["ten_khoa_hoc"].strip()
        print(f"  {i:2}/{len(rows)}  {vi} ({sci_in})")

        m = gbif_match(sci_in)
        if "__error__" in m or not m.get("usageKey"):
            problems.append((vi, sci_in, "KHONG MATCH GBIF", m.get("__error__") or m.get("matchType", "?")))
            continue

        matched_key = m["usageKey"]
        status = m.get("status", "")
        is_syn = "SYNONYM" in status
        accepted_key = (m.get("acceptedUsageKey") if is_syn else None) or matched_key

        if is_syn and m.get("species"):
            canonical = m["species"]
            renamed.append((vi, sci_in, canonical))
        else:
            canonical = m.get("canonicalName") or sci_in

        if m.get("matchType") != "EXACT":
            problems.append((vi, sci_in, f"match {m.get('matchType')}",
                             f"GBIF hieu la {m.get('scientificName')} (conf {m.get('confidence')})"))
        if m.get("rank") not in ("SPECIES", "SUBSPECIES", "VARIETY", "FORM"):
            problems.append((vi, sci_in, f"rank {m.get('rank')}", "khong phai cap loai"))

        plants.append({
            "ten_viet": vi,
            "input_name": sci_in,
            "scientific_name": canonical,
            "scientific_name_normalized": normalize_key(canonical),
            "gbif_id": accepted_key,
            # Pl@ntNet co the tra id cua ten cu -> cascade bac 1 phai so ca hai
            "gbif_matched_id": matched_key if matched_key != accepted_key else None,
            "rank": m.get("rank"),
            "status": status,
            "family": m.get("family"),
            "genus": m.get("genus"),
            "group": row["nhom"].strip(),
            "model_prefix": (row.get("model_prefix") or "").strip() or None,
            "coverage": (row.get("coverage") or "").strip() or None,
            "note": (row.get("ghi_chu") or "").strip() or None,
            "wikidata_id": None,
            "description": None,
            "description_source": None,
            "description_license": None,
            "image_url": None,
        })

        if normalize_key(sci_in) != normalize_key(canonical):
            aliases.append({"alias": sci_in, "alias_normalized": normalize_key(sci_in),
                            "canonical_gbif_id": accepted_key, "source": "input_name"})
        for syn in gbif_species_synonyms(accepted_key):
            if normalize_key(syn) == normalize_key(canonical):
                continue
            aliases.append({"alias": syn, "alias_normalized": normalize_key(syn),
                            "canonical_gbif_id": accepted_key, "source": "gbif_synonym"})

    vi_of = {p["gbif_id"]: p["ten_viet"] for p in plants}

    # --- kiem tra hai cay bi gop ve cung mot gbif_id ------------------------
    collapsed = {}
    for p in plants:
        collapsed.setdefault(p["gbif_id"], []).append(p["ten_viet"])
    collapsed = {k: v for k, v in collapsed.items() if len(v) > 1}

    # --- loc alias: bo trung lap va alias mo ho -----------------------------
    canon_owner = {p["scientific_name_normalized"]: p["gbif_id"] for p in plants}
    owners = {}
    for a in aliases:
        owners.setdefault(a["alias_normalized"], set()).add(a["canonical_gbif_id"])

    kept, dropped, seen = [], [], set()
    for a in aliases:
        k = (a["alias_normalized"], a["canonical_gbif_id"])
        if k in seen:
            continue
        seen.add(k)
        an = a["alias_normalized"]
        if an in canon_owner and canon_owner[an] != a["canonical_gbif_id"]:
            dropped.append((a, f"trung ten chuan cua {vi_of.get(canon_owner[an], '?')}"))
        elif len(owners[an]) > 1:
            others = ", ".join(sorted(vi_of.get(g, "?") for g in owners[an]))
            dropped.append((a, f"dung chung cho: {others}"))
        else:
            kept.append(a)

    # --- 2. Wikidata ---------------------------------------------------------
    print("\n[2/3] Wikidata")
    ids = {str(p["gbif_id"]) for p in plants} | {str(p["gbif_matched_id"]) for p in plants if p["gbif_matched_id"]}
    wd_g = wikidata_by_gbif(sorted(ids))

    def hit_by_gbif(p):
        return wd_g.get(str(p["gbif_id"])) or (wd_g.get(str(p["gbif_matched_id"])) if p["gbif_matched_id"] else None)

    missing = [p for p in plants if not hit_by_gbif(p)]
    print(f"  theo GBIF id (P846): {len(plants) - len(missing)}/{len(plants)}")

    wd_n = {}
    if missing:
        names = sorted({n for p in missing for n in name_variants(p)})
        wd_n = wikidata_by_name(names)

    def resolve(p):
        h = hit_by_gbif(p)
        if h:
            return h, "P846"
        for n in name_variants(p):
            if n in wd_n:
                return wd_n[n], "P225"
        return None, None

    found_by_name = sum(1 for p in missing if resolve(p)[0])
    print(f"  them theo ten (P225): {found_by_name}")

    # --- 3. Wikipedia --------------------------------------------------------
    print("\n[3/3] Wikipedia summary")
    for p in plants:
        hit, _via = resolve(p)
        if not hit:
            problems.append((p["ten_viet"], p["scientific_name"], "khong co Wikidata",
                             "da thu ca GBIF id va ten khoa hoc"))
            continue
        p["wikidata_id"] = hit["qid"]

        if not (hit.get("vi") or hit.get("en")):
            problems.append((p["ten_viet"], p["scientific_name"], "khong co bai Wikipedia",
                             f"{hit['qid']} khong co sitelink vi/en"))
            continue

        s, reasons = None, []
        for lang in ("vi", "en"):
            if s or not hit.get(lang):
                continue
            s, why = wiki_summary(lang, hit[lang])
            if why:
                reasons.append(why)

        if not s:
            problems.append((p["ten_viet"], p["scientific_name"], "khong lay duoc mo ta", "; ".join(reasons)))
            continue

        p["description"] = s["description"]
        p["description_source"] = s["source"]
        p["description_license"] = s["license"]
        p["image_url"] = s["image_url"]

    # --- xuat ----------------------------------------------------------------
    with open(os.path.join(args.out, "plants_seed.json"), "w", encoding="utf-8") as f:
        json.dump(plants, f, ensure_ascii=False, indent=2)
    with open(os.path.join(args.out, "plant_aliases.json"), "w", encoding="utf-8") as f:
        json.dump(kept, f, ensure_ascii=False, indent=2)

    vi_n = sum(1 for p in plants if p["description_source"] == "vi.wikipedia")
    en_n = sum(1 for p in plants if p["description_source"] == "en.wikipedia")

    L = [
        "# Bao cao dung seed (v1.1)",
        "",
        f"- Dau vao: {len(rows)} cay",
        f"- Match duoc GBIF: {len(plants)}",
        f"- Co Wikidata: {sum(1 for p in plants if p['wikidata_id'])} "
        f"(theo GBIF id: {len(plants) - len(missing)}, theo ten: {found_by_name})",
        f"- Co mo ta: {vi_n + en_n} (vi: {vi_n}, en: {en_n})",
        f"- Co anh: {sum(1 for p in plants if p['image_url'])}",
        f"- Alias giu lai: {len(kept)} (bo {len(dropped)} alias mo ho)",
        "",
    ]

    L += ["## Da tu dong doi sang ten chuan", ""]
    if renamed:
        L += ["Ten nhap la synonym. Script da dung ten chuan + gbif_id chuan, ten cu giu lam alias.",
              "**KHONG sua CSV.** plant_care.json noi voi plants qua `input_name` (ten trong CSV);",
              "sua CSV ma khong sua plant_care.json se lam dut lien ket.", "",
              "| Cay | Ten da nhap | Ten chuan GBIF |", "| --- | --- | --- |"]
        L += [f"| {a} | {b} | {c} |" for a, b, c in renamed]
    else:
        L.append("Khong co.")
    L.append("")

    L += ["## Hai cay bi gop ve cung mot gbif_id", ""]
    if collapsed:
        L += ["**Nghiem trong**: cascade bac 1 se khong phan biet duoc hai cay nay.", "",
              "| gbif_id | Cay |", "| --- | --- |"]
        L += [f"| {k} | {', '.join(v)} |" for k, v in collapsed.items()]
    else:
        L.append("Khong co.")
    L.append("")

    L += ["## Can xem lai", ""]
    if problems:
        L += ["| Cay | Ten | Van de | Chi tiet |", "| --- | --- | --- | --- |"]
        L += [f"| {a} | {b} | {c} | {d} |" for a, b, c, d in problems]
    else:
        L.append("Khong co.")
    L.append("")

    L += ["## Alias bi loai vi mo ho", ""]
    if dropped:
        L += [f"{len(dropped)} alias. Mot alias tro toi nhieu cay thi khong dung de doi chieu duoc.", "",
              "| Alias | Thuoc ve | Ly do |", "| --- | --- | --- |"]
        L += [f"| {a['alias']} | {vi_of.get(a['canonical_gbif_id'], '?')} | {why} |" for a, why in dropped[:50]]
        if len(dropped) > 50:
            L.append(f"| ... | | con {len(dropped) - 50} dong |")
    else:
        L.append("Khong co.")
    L += ["", "## Con phai tu viet", "",
          "Mo ta cho nhung cay o muc 'Can xem lai' neu van thieu sau khi chay lai."]

    report_path = os.path.join(os.path.dirname(os.path.abspath(args.csv_path)), "seed_report.md")
    with open(report_path, "w", encoding="utf-8") as f:
        f.write("\n".join(L) + "\n")

    print(f"\nXong. Doc bao cao truoc tien: {report_path}")
    print(f"  {args.out}/plants_seed.json    {len(plants)} cay")
    print(f"  {args.out}/plant_aliases.json  {len(kept)} alias (bo {len(dropped)})")
    print(f"  ten da doi: {len(renamed)}  |  van de: {len(problems)}  |  gop id: {len(collapsed)}")


if __name__ == "__main__":
    main()