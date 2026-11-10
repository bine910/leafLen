package com.example.leaflen.feature.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.leaflen.domain.diagnosis.DiagnosisPolicy
import com.example.leaflen.domain.diagnosis.ScanDiagnoser
import com.example.leaflen.domain.model.Diagnosis
import com.example.leaflen.domain.repository.ScanRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.Normalizer
import java.time.Clock
import java.time.Instant
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val scans: ScanRepository,
    private val diagnoser: ScanDiagnoser,
    private val clock: Clock
) : ViewModel() {

    private val filter = MutableStateFlow(HistoryFilter.ALL)
    private val query = MutableStateFlow("")
    /** Dòng đã vuốt xoá nhưng còn trong thời gian hoàn tác: ẩn khỏi danh sách, chưa xoá khỏi DB. */
    private val pendingDelete = MutableStateFlow<Set<Long>>(emptySet())
    private val deleteJobs = mutableMapOf<Long, Job>()

    // Chẩn đoán tính lại từ kết quả thô mỗi lần danh sách đổi, để theo ngưỡng mới (planv4 9.28)
    private val items = combine(scans.observeAll(), scans.observeScanIdsInGarden()) { all, inGarden -> all to inGarden }
        .mapLatest { (all, inGarden) ->
            all.map { scan ->
                val result = diagnoser.diagnose(scan)
                val plant = result.lookup?.let { it.seedPlant ?: it.query }
                HistoryItem(
                    id = scan.id,
                    imagePath = scan.imagePath,
                    scannedAt = scan.scannedAt,
                    title = plant?.let { it.vietnameseName ?: it.displayName },
                    scientificName = plant?.scientificName,
                    score = DiagnosisPolicy.selectedIndex(scan)?.let { scan.species!![it].score },
                    diseaseName = (result.diagnosis as? Diagnosis.Disease)?.info?.diseaseVi,
                    inGarden = scan.id in inGarden,
                    error = scan.speciesError
                )
            }
        }

    val uiState: StateFlow<HistoryUiState> = combine(items, filter, query, pendingDelete) { all, filter, query, pending ->
        val visible = all.filterNot { it.id in pending }
        if (visible.isEmpty()) return@combine HistoryUiState.Empty
        val key = query.searchKey()
        val shown = visible
            .filter {
                when (filter) {
                    HistoryFilter.ALL -> true
                    HistoryFilter.IN_GARDEN -> it.inGarden
                    HistoryFilter.SICK -> it.isSick
                }
            }
            .filter { key.isEmpty() || it.matches(key) }
        val zone = clock.zone
        HistoryUiState.Ready(
            sections = shown
                .sortedByDescending { it.scannedAt }
                .groupBy { Instant.ofEpochMilli(it.scannedAt).atZone(zone).toLocalDate() }
                .map { (day, items) -> HistorySection(day, items) },
            total = visible.size,
            filter = filter,
            query = query,
            today = Instant.ofEpochMilli(clock.millis()).atZone(zone).toLocalDate()
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HistoryUiState.Loading)

    fun setFilter(value: HistoryFilter) { filter.value = value }

    fun setQuery(value: String) { query.value = value }

    /**
     * Ẩn dòng ngay. Màn hình gọi [commitDelete] khi snackbar tắt mà không bấm Hoàn tác; hẹn giờ
     * [UNDO_WINDOW_MS] chỉ là dự phòng khi màn bị rời đi giữa chừng. Không xoá theo hẹn giờ ngắn:
     * trợ năng có thể giữ snackbar lâu hơn, bấm Hoàn tác lúc đó mà dòng đã mất thì hỏng lời hứa.
     */
    fun delete(id: Long) {
        pendingDelete.update { it + id }
        deleteJobs[id]?.cancel()
        deleteJobs[id] = viewModelScope.launch {
            delay(UNDO_WINDOW_MS)
            commit(id)
        }
    }

    fun commitDelete(id: Long) {
        if (id !in pendingDelete.value) return
        deleteJobs.remove(id)?.cancel()
        viewModelScope.launch { commit(id) }
    }

    fun undoDelete(id: Long) {
        deleteJobs.remove(id)?.cancel()
        pendingDelete.update { it - id }
    }

    private suspend fun commit(id: Long) {
        deleteJobs.remove(id)
        scans.delete(id)
        pendingDelete.update { it - id }
    }

    private fun HistoryItem.matches(key: String): Boolean =
        listOfNotNull(title, scientificName).any { it.searchKey().contains(key) }

    companion object {
        /** Hạn dự phòng, dài hơn hẳn snackbar ngắn (4 giây). */
        const val UNDO_WINDOW_MS = 30_000L

        private val marks = Regex("\\p{Mn}+")

        /** Gõ "luoi ho" vẫn ra "Lưỡi hổ": bỏ dấu, đ → d, chữ thường. */
        internal fun String.searchKey(): String =
            Normalizer.normalize(trim().lowercase(), Normalizer.Form.NFD)
                .replace(marks, "")
                .replace('đ', 'd')
    }
}
