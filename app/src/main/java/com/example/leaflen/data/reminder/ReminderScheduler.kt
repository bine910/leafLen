package com.example.leaflen.data.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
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
 * Có quyền SCHEDULE_EXACT_ALARM thì báo thức chính xác, kêu đúng giờ kể cả lúc máy Doze. Chưa có
 * (Android 14+ mặc định tắt) thì setWindow: Android 12+ không cho cửa sổ ngắn hơn [WINDOW_MS], nên
 * thông báo có thể tới trễ tới 10 phút (planv4 9.39).
 */
@Singleton
class ReminderScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val notifications: ReminderNotifications,
    private val clock: Clock
) {
    private val alarms = context.getSystemService(AlarmManager::class.java)

    fun schedule(plant: GardenPlant, region: Region) {
        val now = clock.millis()
        val at = Reminders.nextTrigger(plant, region, now, clock.zone)
        when {
            at == null -> alarms.cancel(alarmIntent(plant.id))
            canScheduleExact() -> try {
                alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, alarmIntent(plant.id))
            } catch (_: SecurityException) {
                // Quyền bị thu hồi ngay giữa lúc kiểm và lúc hẹn
                alarms.setWindow(AlarmManager.RTC_WAKEUP, at, WINDOW_MS, alarmIntent(plant.id))
            }
            else -> alarms.setWindow(AlarmManager.RTC_WAKEUP, at, WINDOW_MS, alarmIntent(plant.id))
        }
        // Tưới trong app (Trang chủ, Thông báo, Chi tiết), tắt nhắc hay đổi lịch: thông báo cũ trên
        // thanh trạng thái không còn đúng nữa thì gỡ đi, không chỉ khi bấm nút trên chính thông báo
        if (!Reminders.isDueNow(plant, region, now, clock.zone)) notifications.dismiss(plant.id)
    }

    /** Dưới Android 12 báo thức chính xác không cần quyền. */
    fun canScheduleExact(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms()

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
