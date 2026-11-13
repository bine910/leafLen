package com.example.leaflen.data.reminder

import com.example.leaflen.domain.repository.GardenRepository
import com.example.leaflen.domain.repository.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Một chỗ duy nhất giữ báo thức khớp với DB: mọi thay đổi my_plants (thêm từ Kết quả hay Chi tiết, tưới,
 * đổi lịch, xoá) và đổi miền đều hẹn lại, nên các màn không phải tự nhớ gọi bộ hẹn giờ.
 */
@Singleton
class ReminderSync @Inject constructor(
    private val garden: GardenRepository,
    private val settings: SettingsRepository,
    private val scheduler: ReminderScheduler
) {
    private var scheduled: Set<Long> = emptySet()

    fun start(scope: CoroutineScope) {
        scope.launch {
            combine(garden.observeGarden(), settings.region) { plants, region -> plants to region }
                .collectLatest { (plants, region) ->
                    val ids = plants.map { it.id }.toSet()
                    (scheduled - ids).forEach(scheduler::cancel)
                    plants.forEach { scheduler.schedule(it, region) }
                    scheduled = ids
                }
        }
    }
}
