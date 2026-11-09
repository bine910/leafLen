package com.example.leaflen.feature.garden

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.leaflen.domain.diagnosis.ScanDiagnoser
import com.example.leaflen.domain.diagnosis.toHealth
import com.example.leaflen.domain.repository.GardenRepository
import com.example.leaflen.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import java.text.Collator
import java.time.Clock
import java.util.Locale
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class GardenViewModel @Inject constructor(
    garden: GardenRepository,
    settings: SettingsRepository,
    private val diagnoser: ScanDiagnoser,
    private val clock: Clock
) : ViewModel() {

    private val filter = MutableStateFlow(GardenFilter.ALL)
    private val sort = MutableStateFlow(GardenSort.DUE)

    private val items = combine(garden.observeGarden(), settings.region) { plants, region -> plants to region }.mapLatest { (plants, region) ->
        val now = clock.millis()
        val zone = clock.zone
        // Lần quét không đổi sau khi đã thêm vào vườn, nhưng chẩn đoán vẫn tính lại để theo ngưỡng mới (planv4 9.28)
        val health = plants.mapNotNull { it.sourceScanId }.distinct()
            .associateWith { diagnoser.diagnose(it)?.diagnosis.toHealth() }
        plants.map { GardenItem(it, it.daysUntilWater(region, now, zone), it.sourceScanId?.let(health::get)) }
    }

    val uiState: StateFlow<GardenUiState> = combine(items, filter, sort) { all, filter, sort ->
        if (all.isEmpty()) return@combine GardenUiState.Empty
        val shown = when (filter) {
            GardenFilter.ALL -> all
            GardenFilter.NEEDS_WATER -> all.filter { it.needsWater }
            GardenFilter.SICK -> all.filter { it.isSick }
        }
        GardenUiState.Ready(
            items = shown.sortedWith(sort.comparator()),
            total = all.size,
            needsWater = all.count { it.needsWater },
            sick = all.count { it.isSick },
            filter = filter,
            sort = sort,
            hasReminders = all.any { it.plant.reminderEnabled && it.dueInDays != null }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), GardenUiState.Loading)

    fun setFilter(value: GardenFilter) { filter.value = value }

    fun setSort(value: GardenSort) { sort.value = value }

    private fun GardenSort.comparator(): Comparator<GardenItem> {
        val byNewest = compareByDescending<GardenItem> { it.plant.addedAt }
        return when (this) {
            GardenSort.NEWEST -> byNewest
            // Trễ nhất lên đầu; cây chưa có lịch xuống cuối
            GardenSort.DUE -> compareBy<GardenItem, Int?>(nullsLast()) { it.dueInDays }.then(byNewest)
            GardenSort.NAME -> compareBy<GardenItem, String>(viCollator) { it.plant.nickname }.then(byNewest)
        }
    }

    private companion object {
        /** So tên tiếng Việt có dấu: "Ớt" phải đứng sau "Ổi", không nhảy xuống cuối như so mã Unicode. */
        val viCollator: Collator = Collator.getInstance(Locale.forLanguageTag("vi-VN"))
    }
}

/** Dòng phụ dưới tên cây trong lưới và ở thẻ lịch tưới. */
fun waterText(dueInDays: Int?): String? = when {
    dueInDays == null -> null
    dueInDays < 0 -> "Tưới trễ ${-dueInDays} ngày"
    dueInDays == 0 -> "Tưới hôm nay"
    dueInDays == 1 -> "Tưới ngày mai"
    else -> "Tưới sau $dueInDays ngày"
}
