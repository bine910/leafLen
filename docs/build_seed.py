#!/usr/bin/env python3
"""
build_seed.py - Dung du lieu seed cho LeafLens.

Doc : leaflens_seed_plants.csv
Goi : GBIF (match + synonyms) -> Wikidata (P846) -> Wikipedia REST summary
Xuat: plants_seed.json, plant_aliases.json, seed_report.md

Chay MOT LAN tren may phat trien. Khong chay luc runtime, khong ton quota Pl@ntNet.
Moi response duoc cache vao .cache/ nen chay lai khong goi lai mang.

Dung:  python3 build_seed.py leaflens_seed_plants.csv -o out/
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
import urllib.parse
import urllib.request

# ---------------------------------------------------------------------------
# BAT BUOC SUA: Wikimedia yeu cau User-Agent co thong tin lien he thuc.
# Request khong co se bi tu choi hoac bi chan.
# ---------------------------------------------------------------------------
USER_AGENT = "LeafLens-SeedBuilder/1.0 (PTIT student project; <dien-email-cua-ban>)"

GBIF = "https://api.gbif.org/v1"
WDQS = "https://query.wikidata.org/sparql"
CACHE_DIR = ".cache"
SLEEP = 0.2  # giay giua cac request, de lich su voi API mien phi


# --------------------------------------------------------------------------- http

def _cache_path(url, body=None):
    key = hashlib.sha256((url + (body or "")).encode()).hexdigest()[:32]
    return os.path.join(CACHE_DIR, key + ".json")


def fetch_json(url, body=None, accept="application/json"):
    """GET (hoac POST neu co body). Cache theo url+body."""
    os.makedirs(CACHE_DIR, exist_ok=True)
    cp = _cache_path(url, body)
    if os.path.exists(cp):
        with open(cp, encoding="utf-8") as f:
            return json.load(f)

    req = urllib.request.Request(url)
    req.add_header("User-Agent", USER_AGENT)
    req.add_header("Accept", accept)
    data = None
    if body is not None:
        data = body.encode()
        req.add_header("Content-Type", "application/x-www-form-urlencoded")

    try:
        with urllib.request.urlopen(req, data=data, timeout=60) as r:
            payload = json.loads(r.read().decode("utf-8"))
    except Exception as e:                      # noqa: BLE001
        payload = {"__error__": f"{type(e).__name__}: {e}"}

    with open(cp, "w", encoding="utf-8") as f:
        json.dump(payload, f, ensure_ascii=False)
    time.sleep(SLEEP)
    return payload


# --------------------------------------------------------------------------- ten

def normalize_hybrid(name):
    """Chuyen ky tu lai thanh dang GBIF hieu duoc.

    'Fragaria x ananassa' / 'Fragaria <multiplication sign> ananassa' -> 'Fragaria x ananassa'
    Phai lam truoc khi goi GBIF, neu khong se miss.
    """
    name = name.replace("×", "x").replace("✕", "x")
    name = unicodedata.normalize("NFC", name)
    return re.sub(r"\s+", " ", name).strip()


def normalize_key(name):
    """Khoa doi chieu luc runtime: thuong, bo dau, bo ky tu lai."""
    name = normalize_hybrid(name).lower()
    name = re.sub(r"\bx\b", "", name)
    return re.sub(r"\s+", " ", name).strip()


# --------------------------------------------------------------------------- gbif

def gbif_match(name):
    q = urllib.parse.urlencode(
        {"name": normalize_hybrid(name), "kingdom": "Plantae", "strict": "false"}
    )
    return fetch_json(f"{GBIF}/species/match?{q}")


def gbif_synonyms(key):
    out, offset = [], 0
    while True:
        r = fetch_json(f"{GBIF}/species/{key}/synonyms?limit=100&offset={offset}")
        if "__error__" in r:
            return out
        for s in r.get("results", []):
            n = s.get("canonicalName") or s.get("scientificName")
            if n:
                out.append(n)
        if r.get("endOfRecords", True):
            return out
        offset += 100


# --------------------------------------------------------------------------- wikidata

def wikidata_batch(gbif_ids):
    """Mot query SPARQL cho tat ca gbif_id. Tra {gbif_id: {qid, vi, en}}."""
    if not gbif_ids:
        return {}
    values = " ".join('"%s"' % g for g in gbif_ids)
    query = """
SELECT ?gbif ?item ?viTitle ?enTitle WHERE {
  VALUES ?gbif { %s }
  ?item wdt:P846 ?gbif .
  OPTIONAL { ?viArt schema:about ?item ;
                    schema:isPartOf <https://vi.wikipedia.org/> ;
                    schema:name ?viTitle . }
  OPTIONAL { ?enArt schema:about ?item ;
                    schema:isPartOf <https://en.wikipedia.org/> ;
                    schema:name ?enTitle . }
}
""" % values
    body = urllib.parse.urlencode({"query": query, "format": "json"})
    r = fetch_json(WDQS, body=body, accept="application/sparql-results+json")
    out = {}
    if "__error__" in r:
        print("  ! Wikidata loi:", r["__error__"], file=sys.stderr)
        return out
    for row in r.get("results", {}).get("bindings", []):
        g = row["gbif"]["value"]
        out[g] = {
            "qid": row["item"]["value"].rsplit("/", 1)[-1],
            "vi": row.get("viTitle", {}).get("value"),
            "en": row.get("enTitle", {}).get("value"),
        }
    return out


# --------------------------------------------------------------------------- wikipedia

def wiki_summary(lang, title):
    t = urllib.parse.quote(title.replace(" ", "_"), safe="")
    r = fetch_json(f"https://{lang}.wikipedia.org/api/rest_v1/page/summary/{t}")
    if "__error__" in r or r.get("type", "").endswith("not_found"):
        return None
    extract = (r.get("extract") or "").strip()
    if not extract:
        return None
    return {
        "description": extract,
        "source": f"{lang}.wikipedia",
        "license": "CC BY-SA 4.0",
        "image_url": (r.get("thumbnail") or {}).get("source"),
    }


# --------------------------------------------------------------------------- main

def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("csv_path")
    ap.add_argument("-o", "--out", default="out")
    args = ap.parse_args()
    os.makedirs(args.out, exist_ok=True)

    with open(args.csv_path, encoding="utf-8") as f:
        rows = list(csv.DictReader(f))
    print(f"Doc {len(rows)} cay tu {args.csv_path}")

    plants, aliases, problems = [], [], []

    # --- buoc 1-2: GBIF match + synonyms -----------------------------------
    print("\n[1/3] GBIF match + synonyms")
    for i, row in enumerate(rows, 1):
        vi = row["ten_viet"].strip()
        sci_in = row["ten_khoa_hoc"].strip()
        print(f"  {i:2}/{len(rows)}  {vi} ({sci_in})")

        m = gbif_match(sci_in)
        if "__error__" in m or not m.get("usageKey"):
            problems.append((vi, sci_in, "KHONG MATCH", m.get("__error__", m.get("matchType", "?"))))
            continue

        key = m["usageKey"]
        status = m.get("status", "")
        match_type = m.get("matchType", "")
        confidence = m.get("confidence", 0)

        if match_type != "EXACT":
            problems.append((vi, sci_in, f"match {match_type}", f"-> {m.get('scientificName')} (conf {confidence})"))
        if status not in ("ACCEPTED", ""):
            problems.append((vi, sci_in, f"status {status}", f"ten chuan la {m.get('species') or m.get('scientificName')}"))
        if m.get("rank") not in ("SPECIES", "SUBSPECIES", "VARIETY"):
            problems.append((vi, sci_in, f"rank {m.get('rank')}", "khong phai cap loai"))

        canonical = m.get("canonicalName") or m.get("scientificName") or sci_in
        plants.append({
            "ten_viet": vi,
            "scientific_name": canonical,
            "scientific_name_normalized": normalize_key(canonical),
            "gbif_id": key,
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

        # ten dau vao khac ten chuan -> chinh no la mot alias
        if normalize_key(sci_in) != normalize_key(canonical):
            aliases.append({"alias": sci_in, "alias_normalized": normalize_key(sci_in),
                            "canonical_gbif_id": key, "source": "input_name"})

        for syn in gbif_synonyms(key):
            if normalize_key(syn) == normalize_key(canonical):
                continue
            aliases.append({"alias": syn, "alias_normalized": normalize_key(syn),
                            "canonical_gbif_id": key, "source": "gbif_synonym"})

    # --- buoc 3: Wikidata (mot query cho tat ca) ---------------------------
    print("\n[2/3] Wikidata (P846)")
    wd = wikidata_batch([str(p["gbif_id"]) for p in plants])
    print(f"  tim thay {len(wd)}/{len(plants)}")

    # --- buoc 4: Wikipedia summary -----------------------------------------
    print("\n[3/3] Wikipedia summary")
    for p in plants:
        hit = wd.get(str(p["gbif_id"]))
        if not hit:
            problems.append((p["ten_viet"], p["scientific_name"], "khong co Wikidata", "thieu mo ta + anh"))
            continue
        p["wikidata_id"] = hit["qid"]

        s = None
        if hit.get("vi"):
            s = wiki_summary("vi", hit["vi"])
        if not s and hit.get("en"):
            s = wiki_summary("en", hit["en"])
        if not s:
            problems.append((p["ten_viet"], p["scientific_name"], "khong co Wikipedia", "phai tu viet mo ta"))
            continue

        p["description"] = s["description"]
        p["description_source"] = s["source"]
        p["description_license"] = s["license"]
        p["image_url"] = s["image_url"]

    # --- xuat ---------------------------------------------------------------
    # de-dup alias
    seen, uniq = set(), []
    for a in aliases:
        k = (a["alias_normalized"], a["canonical_gbif_id"])
        if k not in seen:
            seen.add(k)
            uniq.append(a)

    with open(os.path.join(args.out, "plants_seed.json"), "w", encoding="utf-8") as f:
        json.dump(plants, f, ensure_ascii=False, indent=2)
    with open(os.path.join(args.out, "plant_aliases.json"), "w", encoding="utf-8") as f:
        json.dump(uniq, f, ensure_ascii=False, indent=2)

    vi_n = sum(1 for p in plants if p["description_source"] == "vi.wikipedia")
    en_n = sum(1 for p in plants if p["description_source"] == "en.wikipedia")
    img_n = sum(1 for p in plants if p["image_url"])

    lines = [
        "# Bao cao dung seed",
        "",
        f"- Dau vao: {len(rows)} cay",
        f"- Match duoc GBIF: {len(plants)}",
        f"- Co Wikidata: {sum(1 for p in plants if p['wikidata_id'])}",
        f"- Co mo ta: {vi_n + en_n} (vi: {vi_n}, en: {en_n})",
        f"- Co anh: {img_n}",
        f"- Alias sinh ra: {len(uniq)}",
        "",
        "## Can xem lai",
        "",
    ]
    if problems:
        lines += ["| Cay | Ten da nhap | Van de | Chi tiet |", "| --- | --- | --- | --- |"]
        lines += [f"| {a} | {b} | {c} | {d} |" for a, b, c, d in problems]
    else:
        lines.append("Khong co van de nao.")
    lines += ["", "## Con phai tu viet", "",
              "Du lieu cham soc (tuoi, anh sang, nhiet do, dat, doc tinh) khong co nguon mo nao cung cap.",
              f"{len(plants)} cay x 6 truong = {len(plants) * 6} o.", ""]

    with open(os.path.join(args.out, "seed_report.md"), "w", encoding="utf-8") as f:
        f.write("\n".join(lines))

    print(f"\nXong. Xem {args.out}/seed_report.md truoc tien.")
    print(f"  plants_seed.json   {len(plants)} cay")
    print(f"  plant_aliases.json {len(uniq)} alias")
    print(f"  van de can xem lai {len(problems)}")


if __name__ == "__main__":
    main()