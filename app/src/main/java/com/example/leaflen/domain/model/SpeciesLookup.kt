package com.example.leaflen.domain.model

/** Bậc của cascade đối chiếu loài (planv4 2.6); giao diện phải nói rõ đang ở bậc nào (F5.3). */
enum class MatchTier(val level: Int) {
    GBIF_ID(1), NAME(2), ALIAS(3), GENUS(4), FAMILY(5), NONE(6);

    val isSpeciesLevel: Boolean get() = level <= 3
}

/**
 * Kết quả đối chiếu một loài Pl@ntNet với 65 cây seed.
 *
 * @param seedPlant cây seed khớp ở bậc 1–3; null ở bậc 4–6
 * @param care hướng dẫn chăm sóc: bậc 1–3, hoặc bậc 4 khi chi chỉ có đúng 1 cây seed
 * @param careBasis cây seed mà [care] lấy theo ("lấy theo X cùng chi"); bằng [seedPlant] ở bậc 1–3
 * @param relatives cây seed cùng chi/họ ở bậc 4–5, để người dùng tự mở
 * @param taxon tên chi (bậc 4) hoặc họ (bậc 5)
 */
data class SpeciesLookup(
    val tier: MatchTier,
    val query: Plant,
    val seedPlant: Plant? = null,
    val care: PlantCare? = null,
    val careBasis: Plant? = null,
    val relatives: List<Plant> = emptyList(),
    val taxon: String? = null
)
