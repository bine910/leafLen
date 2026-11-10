package com.example.leaflen.feature.notifications

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.leaflen.domain.model.GardenPlant
import com.example.leaflen.domain.model.Region
import com.example.leaflen.domain.repository.GardenRepository
import com.example.leaflen.domain.repository.NotificationEntry
import com.example.leaflen.domain.repository.NotificationRepository
import com.example.leaflen.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.Instant
import javax.inject.Inject

@HiltViewModel
class NotificationsViewModel @Inject constructor(
    private val notifications: NotificationRepository,
    private val garden: GardenRepository,
    settings: SettingsRepository,
    private val clock: Clock
) : ViewModel() {

    /** Id chưa đọc lúc mở màn; null = chưa chụp xong. */
    private val newIds = MutableStateFlow<Set<Long>?>(null)

    init {
        viewModelScope.launch {
            newIds.value = notifications.observeAll().first().filterNot { it.read }.map { it.id }.toSet()
            notifications.markAllRead(clock.millis())
        }
    }

    val uiState: StateFlow<NotificationsUiState> =
        combine(notifications.observeAll(), garden.observeGarden(), settings.region, newIds) { entries, plants, region, fresh ->
            if (fresh == null) return@combine NotificationsUiState.Loading
            if (entries.isEmpty()) return@combine NotificationsUiState.Empty
            val byId = plants.associateBy { it.id }
            // entries đã sắp mới nhất trước: lần đầu gặp một cây là thông báo mới nhất của cây đó
            val latest = entries.distinctBy { it.plantId }.map { it.id }.toSet()
            val now = clock.millis()
            val zone = clock.zone
            val items = entries.map { entry ->
                NotificationItem(
                    id = entry.id,
                    plantId = entry.plantId,
                    title = entry.title,
                    text = entry.text,
                    postedAt = entry.postedAt,
                    isNew = entry.id in fresh,
                    status = byId[entry.plantId]?.let { status(entry, it, entry.id in latest, region, now) } ?: NotificationStatus.None
                )
            }
            NotificationsUiState.Ready(
                sections = items
                    .groupBy { Instant.ofEpochMilli(it.postedAt).atZone(zone).toLocalDate() }
                    .map { (day, list) -> NotificationSection(day, list) },
                today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), NotificationsUiState.Loading)

    fun water(plantId: Long) {
        viewModelScope.launch { garden.water(plantId, clock.millis()) }
    }

    private fun status(entry: NotificationEntry, plant: GardenPlant, isLatest: Boolean, region: Region, now: Long): NotificationStatus {
        val watered = plant.lastWateredAt
        return when {
            watered != null && watered >= entry.postedAt -> NotificationStatus.Watered(watered.takeIf { isLatest })
            plant.snoozedUntil?.let { it > now } == true -> NotificationStatus.Snoozed(plant.snoozedUntil)
            plant.daysUntilWater(region, now, clock.zone)?.let { it <= 0 } == true -> NotificationStatus.Pending(canWater = isLatest)
            else -> NotificationStatus.None
        }
    }
}
