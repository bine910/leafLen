package com.example.leaflen.feature.result

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.example.leaflen.core.common.ErrorType
import com.example.leaflen.domain.model.Confidence
import com.example.leaflen.domain.model.Coverage
import com.example.leaflen.domain.model.Diagnosis
import com.example.leaflen.domain.model.DiseaseInfo
import com.example.leaflen.domain.model.MatchTier
import com.example.leaflen.domain.model.Plant
import com.example.leaflen.domain.model.PlantCare
import com.example.leaflen.domain.model.SpeciesLookup
import com.example.leaflen.domain.repository.SpeciesMatch
import com.example.leaflen.ui.theme.LeafLenTheme

// Mỗi preview ứng với một artboard 05a–05h trên canvas (link trong CLAUDE.md)

private const val PHOTO = "/preview.jpg"
private const val AT = 1_761_142_440_000L

private fun seed(sci: String, vi: String, prefix: String?, coverage: Coverage, genus: String = sci.substringBefore(' ')) =
    Plant(scientificName = sci, genus = genus, inputName = sci, vietnameseName = vi, modelPrefix = prefix, coverage = coverage)

private val care = PlantCare("x", "x", "easy", 7, "", "indirect_bright", "", 18, 32, "", "medium", true, "")

private fun found(plant: Plant, score: Float, vararg others: Pair<String, Float>, tier: MatchTier = MatchTier.GBIF_ID, taxon: String? = null) =
    SpeciesSection.Found(
        matches = listOf(SpeciesMatch(plant, score)) + others.map { SpeciesMatch(Plant(scientificName = it.first), it.second) },
        selected = 0,
        lookup = if (tier.isSpeciesLevel) SpeciesLookup(tier, plant, seedPlant = plant, care = care, careBasis = plant)
        else SpeciesLookup(tier, plant, care = care, taxon = taxon)
    )

private val manganese = DiseaseInfo("money_plant_manganese_toxicity", "Trầu bà", "Ngộ độc mangan", false, "abiotic", null, "low",
    "Lá non vàng loang, gân lá nâu.", "Ngừng bón phân, tưới xả đất.", "Bón đúng liều, đất thoát nước tốt.")
private val greening = DiseaseInfo("orange_haunglongbing_citrus_greening", "Cam", "Bệnh vàng lá gân xanh (Huanglongbing)", false, "bacterial", null, "high", "", "", "")

private val pothos = seed("Epipremnum aureum", "Trầu bà", "money_plant", Coverage.FULL)

@Composable
private fun Screen(state: ResultUiState) = LeafLenTheme { ResultContent(state) }

private fun ready(species: SpeciesSection, diagnosis: Diagnosis) = ResultUiState.Ready(PHOTO, AT, species, diagnosis)

@Preview(name = "05a Đang phân tích", widthDp = 390, heightDp = 844)
@Composable private fun Loading() = Screen(ResultUiState.Loading(PHOTO, AT))

@Preview(name = "05b Có bệnh", widthDp = 390, heightDp = 844)
@Composable private fun Disease() = Screen(ready(
    found(pothos, 0.91f, "Epipremnum pinnatum" to 0.05f, "Monstera deliciosa" to 0.02f),
    Diagnosis.Disease(manganese, Confidence.MEDIUM)
))

@Preview(name = "05c Mất mạng", widthDp = 390, heightDp = 844)
@Composable private fun Offline() = Screen(ready(
    SpeciesSection.Failed(ErrorType.NO_NETWORK),
    Diagnosis.Unverified(pothos, Diagnosis.Disease(manganese, Confidence.MEDIUM))
))

@Preview(name = "05c Hết quota", widthDp = 390, heightDp = 844)
@Composable private fun Quota() = Screen(ready(
    SpeciesSection.Failed(ErrorType.QUOTA_EXCEEDED),
    Diagnosis.Unverified(pothos, Diagnosis.Disease(manganese, Confidence.MEDIUM))
))

@Preview(name = "05d Khoẻ mạnh", widthDp = 390, heightDp = 844)
@Composable private fun Healthy() = Screen(ready(
    found(seed("Dracaena trifasciata", "Lưỡi hổ", "snake_plant", Coverage.FULL), 0.96f, "Dracaena angolensis" to 0.02f),
    Diagnosis.Healthy(Confidence.HIGH)
))

@Preview(name = "05e Chưa xác định rõ", widthDp = 390, heightDp = 844)
@Composable private fun Uncertain() = Screen(ready(
    found(seed("Aloe vera", "Nha đam (lô hội)", "aloe", Coverage.FULL), 0.88f, "Aloe maculata" to 0.06f),
    Diagnosis.Uncertain
))

@Preview(name = "F1.9 Giống bệnh trên loài khác", widthDp = 390, heightDp = 844)
@Composable private fun Lookalike() {
    val tomato = seed("Solanum lycopersicum", "Cà chua", "tomato", Coverage.FULL)
    val potato = seed("Solanum tuberosum", "Khoai tây", "potato", Coverage.FULL)
    val blight = DiseaseInfo("potato_early_blight", "Khoai tây", "Bệnh úa sớm", false, "fungal", null, "medium", "", "", "")
    Screen(ready(found(tomato, 0.89f, "Solanum tuberosum" to 0.02f), Diagnosis.Lookalike(blight, tomato, potato)))
}

@Preview(name = "05f healthy_only", widthDp = 390, heightDp = 844)
@Composable private fun HealthyOnly() {
    val blueberry = seed("Vaccinium corymbosum", "Việt quất", "blueberry", Coverage.HEALTHY_ONLY)
    Screen(ready(found(blueberry, 0.82f, "Vaccinium angustifolium" to 0.09f), Diagnosis.ScopeHealthyOnly(blueberry)))
}

@Preview(name = "05g disease_only", widthDp = 390, heightDp = 844)
@Composable private fun DiseaseOnly() {
    val orange = seed("Citrus aurantium", "Cam", "orange", Coverage.DISEASE_ONLY)
    Screen(ready(found(orange, 0.79f, "Citrus sinensis" to 0.12f), Diagnosis.ScopeDiseaseOnly(orange, greening)))
}

@Preview(name = "05h Loài chưa hỗ trợ", widthDp = 390, heightDp = 844)
@Composable private fun Unsupported() = Screen(ready(
    found(Plant(scientificName = "Monstera adansonii", genus = "Monstera"), 0.94f, "Monstera deliciosa" to 0.04f, tier = MatchTier.GENUS, taxon = "Monstera"),
    Diagnosis.Unsupported
))
