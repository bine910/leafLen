package com.example.leaflen.feature.catalog

/** Một thẻ trong lưới Danh mục. [toxic] chỉ có ở cây seed (loài đã quét không có dữ liệu). */
data class CatalogCard(
    val scientificName: String,
    val title: String,
    val imageUrl: String?,
    val toxic: Boolean = false
)

enum class CatalogFilter(val label: String) {
    ALL("Tất cả"),
    /** F4.2: bộ sưu tập, gồm cả loài đã quét ngoài 65 cây. */
    FAVORITES("Yêu thích"),
    /** Chịu được ánh sáng trong nhà (sáng gián tiếp hoặc chịu bóng). */
    INDOOR("Trong nhà"),
    EASY("Dễ chăm"),
    /** Không độc với vật nuôi. */
    SAFE("An toàn")
}

sealed interface CatalogUiState {
    data object Loading : CatalogUiState

    /**
     * @param plants cây seed đã lọc và tìm, sắp theo tên Việt
     * @param scanned loài đã quét ngoài 65 cây; chỉ có ở [CatalogFilter.ALL] và [CatalogFilter.FAVORITES]
     *   vì không có dữ liệu chăm sóc để lọc
     * @param suggestions "Có thể bạn tìm" khi tìm không ra gì
     */
    data class Ready(
        val seedCount: Int,
        val scannedCount: Int,
        val query: String,
        val filter: CatalogFilter,
        val plants: List<CatalogCard>,
        val scanned: List<CatalogCard>,
        val suggestions: List<String> = emptyList()
    ) : CatalogUiState {
        val isEmpty: Boolean get() = plants.isEmpty() && scanned.isEmpty()
        /** Tìm không ra (artboard EmptySearch); lọc chip ra rỗng mà không gõ gì thì chỉ là câu ngắn. */
        val noSearchResult: Boolean get() = isEmpty && query.isNotBlank()
    }
}
