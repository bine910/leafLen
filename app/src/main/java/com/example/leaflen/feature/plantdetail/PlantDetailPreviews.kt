package com.example.leaflen.feature.plantdetail

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.example.leaflen.domain.model.Coverage
import com.example.leaflen.domain.model.DiseaseInfo
import com.example.leaflen.domain.model.MatchTier
import com.example.leaflen.domain.model.Plant
import com.example.leaflen.domain.model.PlantCare
import com.example.leaflen.domain.model.SpeciesLookup
import com.example.leaflen.ui.theme.LeafLenTheme

// Artboard PlantDetail trên canvas (link trong CLAUDE.md) vẽ ca bậc chi

private val aloe = Plant(
    scientificName = "Aloe vera", family = "Asphodelaceae", genus = "Aloe", inputName = "Aloe vera",
    vietnameseName = "Nha đam (lô hội)", modelPrefix = "aloe", coverage = Coverage.FULL, plantGroup = "model",
    description = "Lô hội, hay nha đam, long tu là tên gọi các loài cây mọng nước thuộc chi Lô hội.",
    descriptionSource = "vi.wikipedia"
)
private val aloeCare = PlantCare(
    "Aloe vera", "Nha đam", "easy", 14,
    "Tưới đẫm rồi để đất khô hoàn toàn. Lá mọng nước nên chịu khô rất tốt, úng là chết.",
    "direct_partial", "Nắng sáng hoặc nắng gián tiếp mạnh. Nắng gắt trưa hè làm lá đỏ và cháy.",
    15, 35, "Đất cát pha, trộn thêm perlite hoặc sỏi nhẹ. Chậu bắt buộc có lỗ thoát.", "low",
    true, "Nhựa lá chứa saponin và anthraquinone, gây nôn và tiêu chảy ở chó mèo."
)
private val anthracnose = DiseaseInfo("aloe_anthracnose", "Nha đam", "Thán thư", false, "fungal", "Colletotrichum", "medium", "", "", "")
private val rust = DiseaseInfo("aloe_rust", "Nha đam", "Gỉ sắt", false, "fungal", null, "low", "", "", "")

private val deliciosa = Plant(
    scientificName = "Monstera deliciosa", family = "Araceae", genus = "Monstera", inputName = "Monstera deliciosa",
    vietnameseName = "Trầu bà Nam Mỹ", plantGroup = "indoor"
)
private val monsteraCare = PlantCare(
    "Monstera deliciosa", "Trầu bà Nam Mỹ", "easy", 8, "Tưới khi mặt đất khô 3–5 cm.",
    "indirect_bright", "Tránh nắng gắt trực tiếp.", 18, 32, "Tơi thoáng, cần giá leo.", "high",
    true, "Chứa tinh thể canxi oxalat."
)
private val adansonii = Plant(scientificName = "Monstera adansonii", family = "Araceae", genus = "Monstera")

@Preview(name = "Cây seed đủ dữ liệu", showBackground = true, heightDp = 1100)
@Composable
private fun SeedPreview() = LeafLenTheme {
    PlantDetailContent(
        PlantDetailUiState.Ready(
            plant = aloe,
            lookup = SpeciesLookup(MatchTier.NAME, aloe, seedPlant = aloe, care = aloeCare, careBasis = aloe),
            diseases = listOf(anthracnose, rust),
            gardenCount = 1
        )
    )
}

@Preview(name = "Bậc chi, mượn số liệu", showBackground = true, heightDp = 1000)
@Composable
private fun GenusPreview() = LeafLenTheme {
    PlantDetailContent(
        PlantDetailUiState.Ready(
            plant = adansonii,
            lookup = SpeciesLookup(
                MatchTier.GENUS, adansonii, care = monsteraCare, careBasis = deliciosa,
                relatives = listOf(deliciosa), taxon = "Monstera"
            )
        )
    )
}

@Preview(name = "Bậc họ, không có số liệu", showBackground = true)
@Composable
private fun FamilyPreview() = LeafLenTheme {
    val anthurium = Plant(scientificName = "Anthurium andraeanum", family = "Araceae", genus = "Anthurium")
    PlantDetailContent(
        PlantDetailUiState.Ready(
            plant = anthurium,
            lookup = SpeciesLookup(MatchTier.FAMILY, anthurium, relatives = listOf(deliciosa), taxon = "Araceae")
        )
    )
}
