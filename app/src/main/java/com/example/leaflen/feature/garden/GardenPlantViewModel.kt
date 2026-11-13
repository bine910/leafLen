package com.example.leaflen.feature.garden

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.leaflen.domain.diagnosis.ScanDiagnoser
import com.example.leaflen.domain.diagnosis.toHealth
import com.example.leaflen.domain.model.Region
import com.example.leaflen.domain.model.Reminders
import com.example.leaflen.domain.model.Watering
import com.example.leaflen.domain.repository.GardenRepository
import com.example.leaflen.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.Instant
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class GardenPlantViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val garden: GardenRepository,
    private val settings: SettingsRepository,
    private val diagnoser: ScanDiagnoser,
    private val clock: Clock
) : ViewModel() {

    private val id: Long = checkNotNull(savedStateHandle["myPlantId"]) { "Thiếu myPlantId" }

    private val _messages = Channel<String>(Channel.BUFFERED)
    /** Thông báo một lần cho snackbar. */
    val messages: Flow<String> = _messages.receiveAsFlow()

    private val _deleted = Channel<Unit>(Channel.CONFLATED)
    /** Phát một lần sau khi xoá xong, để màn quay lại Vườn. */
    val deleted: Flow<Unit> = _deleted.receiveAsFlow()

    /** Lần quét không đổi trong lúc mở màn này: tính một lần. */
    private var scanEntry: Pair<Long, JournalEntry.Scan?>? = null

    val uiState: StateFlow<GardenPlantUiState> =
        combine(garden.observePlant(id), garden.observeLog(id), settings.region) { plant, log, region -> Triple(plant, log, region) }
            .mapLatest { (plant, log, region) ->
                if (plant == null) return@mapLatest GardenPlantUiState.NotFound
                val scan = plant.sourceScanId?.let { scanEntry(it) }
                val journal = buildList {
                    log.forEach { add(JournalEntry.Log(it)) }
                    scan?.let(::add)
                    add(JournalEntry.Added(plant.addedAt))
                }.sortedByDescending { it.at }
                val now = clock.millis()
                val month = Instant.ofEpochMilli(now).atZone(clock.zone).monthValue
                GardenPlantUiState.Ready(
                    plant = plant,
                    region = region,
                    intervalDays = plant.intervalDays(region, now, clock.zone),
                    suggestedDays = plant.careWaterDays?.let { Watering.seasonal(it, region, month) },
                    seasonStretched = plant.careWaterDays != null && Watering.seasonFactor(region, month) > 1.0,
                    dueInDays = plant.daysUntilWater(region, now, clock.zone),
                    health = scan?.health,
                    journal = journal,
                    now = now
                )
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), GardenPlantUiState.Loading)

    fun water() {
        viewModelScope.launch {
            garden.water(id, clock.millis())
            _messages.send(WATERED_MESSAGE)
        }
    }

    fun addPhoto(image: Uri, note: String?) {
        viewModelScope.launch {
            try {
                garden.addPhoto(id, image, note)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _messages.send(PHOTO_FAILED_MESSAGE)
            }
        }
    }

    fun save(nickname: String, location: String?) {
        if (nickname.isBlank()) return
        viewModelScope.launch { garden.update(id, nickname, location) }
    }

    /** [waterDays] null = theo gợi ý của loài (có hệ số mùa). Báo thức tự hẹn lại qua ReminderSync. */
    fun saveReminder(enabled: Boolean, waterDays: Int?, minuteOfDay: Int) {
        if (waterDays != null && waterDays !in WATER_DAYS_RANGE) return
        viewModelScope.launch {
            garden.setReminder(id, enabled, waterDays, minuteOfDay)
            _messages.send(
                if (enabled) "Sẽ nhắc lúc ${Reminders.formatTime(minuteOfDay)} vào ngày tới lịch tưới"
                else "Đã tắt nhắc tưới cho cây này"
            )
        }
    }

    fun setRegion(region: Region) {
        viewModelScope.launch { settings.setRegion(region) }
    }

    fun delete() {
        viewModelScope.launch {
            garden.delete(id)
            _deleted.send(Unit)
        }
    }

    private suspend fun scanEntry(scanId: Long): JournalEntry.Scan? {
        scanEntry?.takeIf { it.first == scanId }?.let { return it.second }
        val entry = diagnoser.diagnose(scanId)?.let { (scan, diagnosis) ->
            JournalEntry.Scan(scanId, scan.imagePath, scan.scannedAt, diagnosis.toHealth())
        }
        scanEntry = scanId to entry
        return entry
    }

    companion object {
        const val WATERED_MESSAGE = "Đã ghi lần tưới"
        const val PHOTO_FAILED_MESSAGE = "Không lưu được ảnh, thử chọn ảnh khác"

        /** Giới hạn ô nhập số ngày tưới; cây mọng nước lâu nhất cũng khoảng một tháng rưỡi. */
        val WATER_DAYS_RANGE = 1..60
    }
}
