package com.example.leaflen.data.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.example.leaflen.domain.model.GardenPlant
import com.example.leaflen.domain.model.Region
import com.example.leaflen.domain.model.Reminders
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Clock
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Mỗi cây một báo thức, requestCode = id cây nên hẹn lại là ghi đè báo thức cũ.
 *
 * Dùng setWindow (lệch tối đa [WINDOW_MS]) thay vì báo thức chính xác: nhắc tưới không cần đúng tới phút,
 * còn SCHEDULE_EXACT_ALARM trên Android 14+ phải bắt người dùng tự bật trong Cài đặt (chốt 09/11).
 * Đổi lại, lúc máy đang Doze sâu thì thông báo có thể tới trễ tới khi máy thức.
 */
@Singleton
class ReminderScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val notifications: ReminderNotifications,
    private val clock: Clock
) {
    private val alarms = context.getSystemService(AlarmManager::class.java)

    fun schedule(plant: GardenPlant, region: Region) {
        val at = Reminders.nextTrigger(plant, region, clock.millis(), clock.zone)
        if (at == null) {
            alarms.cancel(alarmIntent(plant.id))
        } else {
            alarms.setWindow(AlarmManager.RTC_WAKEUP, at, WINDOW_MS, alarmIntent(plant.id))
        }
    }

    /** Cây bị xoá: bỏ cả báo thức lẫn thông báo đang hiện. */
    fun cancel(plantId: Long) {
        alarms.cancel(alarmIntent(plantId))
        notifications.dismiss(plantId)
    }

    private fun alarmIntent(plantId: Long): PendingIntent = PendingIntent.getBroadcast(
        context,
        plantId.toInt(),
        Intent(context, ReminderReceiver::class.java)
            .setAction(ReminderReceiver.ACTION_FIRE)
            .putExtra(ReminderReceiver.EXTRA_PLANT_ID, plantId),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    private companion object {
        const val WINDOW_MS = 10 * 60 * 1000L
    }
}
