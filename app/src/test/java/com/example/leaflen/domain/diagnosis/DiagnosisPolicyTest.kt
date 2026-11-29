package com.example.leaflen.domain.diagnosis

import com.example.leaflen.data.local.seed.DiseaseSeed
import com.example.leaflen.data.local.seed.PlantSeed
import com.example.leaflen.data.mapper.toDomain
import com.example.leaflen.data.mapper.toEntity
import com.example.leaflen.domain.diagnosis.DiagnosisPolicy.Gate
import com.example.leaflen.domain.model.Confidence
import com.example.leaflen.domain.model.Diagnosis
import com.example.leaflen.domain.model.LabelScore
import com.example.leaflen.domain.model.MatchTier
import com.example.leaflen.domain.model.Plant
import com.example.leaflen.domain.model.SpeciesLookup
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Chạy trên dữ liệu seed thật: 19 loài mô hình và 54 dòng diseases. */
class DiagnosisPolicyTest {

    private val json = Json { ignoreUnknownKeys = true }
    private val seedPlants = json.decodeFromString<List<PlantSeed>>(File("src/main/assets/plants_seed.json").readText())
        .map { it.toEntity().toDomain() }
    private val modelPlants = seedPlants.filter { it.modelPrefix != null }
    private val diseases = json.decodeFromString<List<DiseaseSeed>>(File("src/main/assets/diseases.json").readText())
        .associate { it.label to it.toEntity().toDomain() }

    private fun plant(prefix: String) = modelPlants.single { it.modelPrefix == prefix }
    private fun seed(name: String) = seedPlants.single { it.scientificName == name }
    private fun pred(vararg pairs: Pair<String, Float>) = pairs.map { LabelScore(it.first, it.second) }
    private fun diagnose(gate: Gate, vararg p: Pair<String, Float>) =
        DiagnosisPolicy.diagnose(pred(*p), gate, modelPlants, diseases)

    @Test
    fun `seed has the 19 model species`() = assertEquals(19, modelPlants.size)

    // --- coverage = full ---

    @Test
    fun `confident disease is high`() {
        val d = diagnose(Gate.Open(plant("aloe")), "aloe_rust" to 0.91f, "aloe_leafspot" to 0.03f)
        assertEquals(Diagnosis.Disease(diseases.getValue("aloe_rust"), Confidence.HIGH), d)
    }

    @Test
    fun `high confidence boundary is inclusive`() {
        val d = diagnose(Gate.Open(plant("aloe")), "aloe_rust" to 0.8f, "aloe_leafspot" to 0.4f)
        assertEquals(Confidence.HIGH, (d as Diagnosis.Disease).confidence)
        val m = diagnose(Gate.Open(plant("aloe")), "aloe_rust" to 0.79f, "aloe_leafspot" to 0.1f)
        assertEquals(Confidence.MEDIUM, (m as Diagnosis.Disease).confidence)
    }

    @Test
    fun `both conclusion criteria are required`() {
        val open = Gate.Open(plant("aloe"))
        // Vừa đủ: top1 = 0.50, margin = 0.25
        assertTrue(diagnose(open, "aloe_rust" to 0.5f, "aloe_leafspot" to 0.25f) is Diagnosis.Disease)
        // Hụt top1
        assertEquals(Diagnosis.Uncertain, diagnose(open, "aloe_rust" to 0.49f, "aloe_leafspot" to 0.1f))
        // Lưỡng lự giữa hai bệnh: 0.62 / 0.58 (ví dụ ở planv4 2.5)
        assertEquals(Diagnosis.Uncertain, diagnose(open, "aloe_rust" to 0.62f, "aloe_leafspot" to 0.58f))
        // Dứt khoát dù top1 không cao: 0.55 / 0.08
        assertTrue(diagnose(open, "aloe_rust" to 0.55f, "aloe_leafspot" to 0.08f) is Diagnosis.Disease)
    }

    @Test
    fun `healthy needs the same thresholds`() {
        val open = Gate.Open(plant("snake_plant"))
        assertEquals(Diagnosis.Healthy(Confidence.HIGH), diagnose(open, "snake_plant_healthy" to 0.9f, "snake_plant_anthracnose" to 0.04f))
        assertEquals(Diagnosis.Uncertain, diagnose(open, "snake_plant_healthy" to 0.55f, "snake_plant_anthracnose" to 0.45f))
    }

    // --- F1.9: nhãn thuộc loài khác loài Pl@ntNet ---

    @Test
    fun `confident disease label of another species is a lookalike`() {
        // Pl@ntNet nói cà chua, mô hình nói bệnh khoai tây
        val d = diagnose(Gate.Open(plant("tomato")), "potato_early_blight" to 0.9f, "tomato_early_blight" to 0.05f)
        assertEquals(Diagnosis.Lookalike(diseases.getValue("potato_early_blight"), plant("tomato"), plant("potato")), d)
    }

    @Test
    fun `lookalike needs the same thresholds`() {
        val open = Gate.Open(plant("tomato"))
        assertEquals(Diagnosis.Uncertain, diagnose(open, "potato_early_blight" to 0.49f, "tomato_early_blight" to 0.1f))
        assertEquals(Diagnosis.Uncertain, diagnose(open, "potato_early_blight" to 0.55f, "tomato_early_blight" to 0.4f))
    }

    @Test
    fun `healthy label of another species stays uncertain`() {
        assertEquals(Diagnosis.Uncertain, diagnose(Gate.Open(plant("tomato")), "potato_healthy" to 0.9f, "tomato_healthy" to 0.05f))
    }

    @Test
    fun `lookalike uses the longest label prefix`() {
        val d = diagnose(Gate.Open(plant("tomato")), "pepper_bell_bacterial_spot" to 0.9f, "tomato_bacterial_spot" to 0.05f)
        assertEquals("pepper_bell", (d as Diagnosis.Lookalike).labelPlant.modelPrefix)
    }

    @Test
    fun `unconfirmed candidate never becomes a lookalike`() {
        // 05c lấy loài ứng viên từ chính nhãn top-1, nên không thể lệch
        val d = diagnose(Gate.NeedsConfirmation, "potato_early_blight" to 0.9f, "tomato_early_blight" to 0.05f)
        assertTrue((d as Diagnosis.Unverified).ifConfirmed is Diagnosis.Disease)
    }

    @Test
    fun `lookalike is not a garden health status`() {
        val d = diagnose(Gate.Open(plant("tomato")), "potato_early_blight" to 0.9f, "tomato_early_blight" to 0.05f)
        assertEquals(null, d.toHealth())
    }

    // --- coverage một chiều (planv4 2.4) ---

    @Test
    fun `healthy_only never concludes healthy`() {
        val d = diagnose(Gate.Open(plant("blueberry")), "blueberry_healthy" to 0.97f, "tomato_healthy" to 0.01f)
        assertEquals(Diagnosis.ScopeHealthyOnly(plant("blueberry")), d)
    }

    @Test
    fun `disease_only never concludes the disease`() {
        val d = diagnose(Gate.Open(plant("orange")), "orange_haunglongbing_citrus_greening" to 0.97f, "tomato_healthy" to 0.01f)
        assertEquals(Diagnosis.ScopeDiseaseOnly(plant("orange"), diseases.getValue("orange_haunglongbing_citrus_greening")), d)
    }

    // --- loài ngoài phạm vi / chưa xác minh ---

    @Test
    fun `closed gate is unsupported`() {
        assertEquals(Diagnosis.Unsupported, diagnose(Gate.Closed, "tomato_late_blight" to 0.62f, "potato_late_blight" to 0.1f))
    }

    @Test
    fun `unverified keeps coverage rules of the candidate`() {
        // Lá việt quất chụp lúc mất mạng: không được ra "khoẻ mạnh"
        val d = diagnose(Gate.NeedsConfirmation, "blueberry_healthy" to 0.95f, "raspberry_healthy" to 0.02f)
        assertEquals(Diagnosis.Unverified(plant("blueberry"), Diagnosis.ScopeHealthyOnly(plant("blueberry"))), d)
    }

    @Test
    fun `unverified uses the longest label prefix`() {
        val d = diagnose(Gate.NeedsConfirmation, "cherry_including_sour_powdery_mildew" to 0.9f, "cherry_including_sour_healthy" to 0.05f)
        d as Diagnosis.Unverified
        assertEquals("cherry_including_sour", d.candidate.modelPrefix)
        assertTrue(d.ifConfirmed is Diagnosis.Disease)
    }

    @Test
    fun `longest prefix wins over a shorter one`() {
        val withShort = modelPlants + Plant(scientificName = "Fake", modelPrefix = "cherry")
        assertEquals("cherry_including_sour",
            DiagnosisPolicy.plantForLabel("cherry_including_sour_healthy", withShort)?.modelPrefix)
        assertEquals("money_plant", DiagnosisPolicy.plantForLabel("money_plant_healthy", modelPlants)?.modelPrefix)
        assertEquals("pepper_bell", DiagnosisPolicy.plantForLabel("pepper_bell_bacterial_spot", modelPlants)?.modelPrefix)
    }

    // --- gate ---

    private fun speciesLookup(p: Plant, tier: MatchTier = MatchTier.GBIF_ID) =
        SpeciesLookup(tier, query = p, seedPlant = p, careBasis = p)

    @Test
    fun `low species score asks for confirmation`() {
        val lookup = speciesLookup(plant("aloe"))
        assertEquals(Gate.NeedsConfirmation, DiagnosisPolicy.gate(lookup, 0.19f))
        assertEquals(Gate.Open(plant("aloe")), DiagnosisPolicy.gate(lookup, 0.20f))
    }

    @Test
    fun `species level match opens gate only for model species`() {
        assertEquals(Gate.Open(plant("snake_plant")), DiagnosisPolicy.gate(speciesLookup(plant("snake_plant"), MatchTier.ALIAS), 0.6f))
        assertEquals(Gate.Closed, DiagnosisPolicy.gate(speciesLookup(seed("Dracaena fragrans")), 0.6f))
    }

    @Test
    fun `genus level opens gate for Opuntia only`() {
        val query = Plant(scientificName = "Opuntia microdasys", genus = "Opuntia")
        val opuntia = SpeciesLookup(MatchTier.GENUS, query, relatives = listOf(plant("cactus")), taxon = "Opuntia")
        assertEquals(Gate.Open(plant("cactus")), DiagnosisPolicy.gate(opuntia, 0.6f))

        // Lưỡi hổ gate ở cấp loài: Dracaena khác không được mở gate
        val dracaena = SpeciesLookup(
            MatchTier.GENUS, query.copy(scientificName = "Dracaena reflexa", genus = "Dracaena"),
            relatives = seedPlants.filter { it.genus == "Dracaena" }, taxon = "Dracaena"
        )
        assertEquals(Gate.Closed, DiagnosisPolicy.gate(dracaena, 0.6f))
    }
}
