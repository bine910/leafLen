package com.example.leaflen.data.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.leaflen.domain.model.Reminders
import com.example.leaflen.domain.repository.GardenRepository
import com.example.leaflen.domain.repository.NotificationRepository
import com.example.leaflen.domain.repository.SettingsRepository
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.Clock

/**
 * Báo thức tới giờ, và hai nút trên thông báo. Lấy phụ thuộc qua EntryPoint thay vì @AndroidEntryPoint:
 * Hilt bắt receiver gọi super.onReceive, mà onReceive của BroadcastReceiver là abstract.
 */
class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val plantId = intent.getLongExtra(EXTRA_PLANT_ID, -1)
        if (plantId < 0) return
        val deps = EntryPointAccessors.fromApplication(context.applicationContext, ReminderDeps::class.java)
        val pending = goAsync()
        scope.launch {
            try {
                handle(intent.action, plantId, deps)
            } finally {
                pending.finish()
            }
        }
    }

    private suspend fun handle(action: String?, plantId: Long, deps: ReminderDeps) {
        val garden = deps.garden()
        val clock = deps.clock()
        val region = deps.settings().region.first()
        val plant = garden.getPlant(plantId) ?: return deps.scheduler().cancel(plantId)
        val now = clock.millis()

        when (action) {
            ACTION_FIRE -> {
                val due = plant.daysUntilWater(region, now, clock.zone)
                val interval = plant.intervalDays(region, now, clock.zone)
                // Kiểm lại: có thể đã tưới, tắt nhắc hay đổi lịch sau lúc hẹn
                if (Reminders.isDueNow(plant, region, now, clock.zone) && due != null && interval != null) {
                    deps.notifications().show(plant, due, interval)?.let { posted ->
                        deps.notificationLog().record(plantId, posted.title, posted.text, now)
                    }
                }
            }
            ACTION_WATER -> {
                garden.water(plantId, now)
                deps.notifications().dismiss(plantId)
            }
            ACTION_SNOOZE -> {
                garden.snooze(plantId, Reminders.snoozeUntil(plant, now, clock.zone))
                deps.notifications().dismiss(plantId)
            }
        }
        // Hẹn lần kế tiếp ngay tại đây: process có thể bị dừng trước khi ReminderSync kịp chạy
        garden.getPlant(plantId)?.let { deps.scheduler().schedule(it, region) }
    }

    companion object {
        const val ACTION_FIRE = "com.example.leaflen.reminder.FIRE"
        const val ACTION_WATER = "com.example.leaflen.reminder.WATER"
        const val ACTION_SNOOZE = "com.example.leaflen.reminder.SNOOZE"
        const val EXTRA_PLANT_ID = "plantId"

        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    }
}

/** Khởi động lại máy, đổi giờ hay múi giờ thì báo thức cũ mất hoặc lệch: hẹn lại hết. */
class ReminderBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val deps = EntryPointAccessors.fromApplication(context.applicationContext, ReminderDeps::class.java)
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                val region = deps.settings().region.first()
                deps.garden().observeGarden().first().forEach { deps.scheduler().schedule(it, region) }
            } finally {
                pending.finish()
            }
        }
    }
}

@EntryPoint
@InstallIn(SingletonComponent::class)
interface ReminderDeps {
    fun garden(): GardenRepository
    fun settings(): SettingsRepository
    fun scheduler(): ReminderScheduler
    fun notifications(): ReminderNotifications
    fun notificationLog(): NotificationRepository
    fun clock(): Clock
}
