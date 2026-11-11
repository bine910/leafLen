package com.example.leaflen.feature.catalog

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.leaflen.core.common.searchKey
import com.example.leaflen.domain.model.CatalogEntry
import com.example.leaflen.domain.model.Plant
import com.example.leaflen.domain.repository.CatalogRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import java.text.Collator
import java.util.Locale
import javax.inject.Inject

@HiltViewModel
class CatalogViewModel @Inject constructor(
    private val catalog: CatalogRepository
) : ViewModel() {

    private val query = MutableStateFlow("")
    private val filter = MutableStateFlow(CatalogFilter.ALL)

    /** Khoá tìm tính sẵn một lần: 65 cây × vài chục synonym, gõ phím nào cũng lọc lại. */
    private class Indexed(val entry: CatalogEntry, val title: String, val keys: List<String>)

    private val seed = flow {
        emit(
            catalog.seedCatalog()
                .map { Indexed(it, it.plant.title(), it.searchNames.map { name -> name.searchKey() }) }
                .sortedWith(compareBy(viCollator) { it.title })
        )
    }

    val uiState: StateFlow<CatalogUiState> =
        combine(seed, catalog.observeScannedSpecies(), query, filter) { seed, scanned, query, filter ->
            val key = query.searchKey()
            val plants = seed
                .filter { filter.accepts(it.entry) }
                .filter { key.isEmpty() || it.keys.any { k -> k.contains(key) } }
                .map { it.toCard() }
            val scannedCards = if (filter != CatalogFilter.ALL) emptyList() else scanned
                .filter { key.isEmpty() || listOf(it.displayName, it.scientificName).any { n -> n.searchKey().contains(key) } }
                .sortedWith(compareBy(viCollator) { it.displayName })
                .map { CatalogCard(it.scientificName, it.displayName, it.imageUrl) }
            CatalogUiState.Ready(
                seedCount = seed.size,
                scannedCount = scanned.size,
                query = query,
                filter = filter,
                plants = plants,
                scanned = scannedCards,
                suggestions = if (plants.isEmpty() && scannedCards.isEmpty() && key.isNotEmpty()) suggest(seed, key) else emptyList()
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CatalogUiState.Loading)

    fun setQuery(value: String) { query.value = value }

    fun setFilter(value: CatalogFilter) { filter.value = value }

    /** Cây có chung một từ ≥ 3 ký tự với câu tìm; không có thì vài cây phổ biến như thiết kế. */
    private fun suggest(seed: List<Indexed>, key: String): List<String> {
        val words = key.split(' ').filter { it.length >= 3 }
        val related = seed.filter { item -> item.keys.any { k -> words.any { w -> k.contains(w) } } }.map { it.title }
        val fallback = POPULAR.mapNotNull { name -> seed.firstOrNull { it.title.startsWith(name) }?.title }
        return (related + fallback).distinct().take(MAX_SUGGESTIONS)
    }

    private fun Indexed.toCard() = CatalogCard(
        scientificName = entry.plant.scientificName,
        title = title,
        imageUrl = entry.plant.imageUrl,
        toxic = entry.care?.toxicToPets == true
    )

    companion object {
        const val MAX_SUGGESTIONS = 3
        /** Gợi ý mặc định khi câu tìm không gần cây nào. */
        val POPULAR = listOf("Lưỡi hổ", "Kim tiền", "Trầu bà")
        /**
         * Sáng gián tiếp hoặc chịu bóng (plant_care.light_level): đặt trong nhà được. Không dùng plantGroup
         * vì nhóm "model" gộp cả lưỡi hổ, trầu bà lẫn cà chua, đào.
         */
        val INDOOR_LIGHT = setOf("indirect_bright", "low_tolerant")

        private val viCollator: Collator = Collator.getInstance(Locale.forLanguageTag("vi-VN"))

        private fun Plant.title(): String = vietnameseName ?: displayName

        internal fun CatalogFilter.accepts(entry: CatalogEntry): Boolean {
            val care = entry.care
            return when (this) {
                CatalogFilter.ALL -> true
                CatalogFilter.INDOOR -> care?.lightLevel in INDOOR_LIGHT
                CatalogFilter.EASY -> care?.careLevel == "easy"
                CatalogFilter.SAFE -> care != null && !care.toxicToPets
            }
        }
    }
}
