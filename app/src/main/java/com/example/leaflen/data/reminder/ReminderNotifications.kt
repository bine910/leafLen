package com.example.leaflen.data.reminder

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.leaflen.MainActivity
import com.example.leaflen.R
import com.example.leaflen.domain.model.GardenPlant
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReminderNotifications @Inject constructor(
    @ApplicationContext private val context: Context
) {
    /** Gọi ở Application.onCreate; tạo lại kênh đã có thì không sao. */
    fun createChannel() {
        val channel = NotificationChannel(CHANNEL_ID, "Nhắc tưới cây", NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = "Báo khi tới ngày tưới cây trong vườn của bạn"
        }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    /** Nội dung một thông báo đã đăng, để ghi vào nhật ký thông báo. */
    data class Posted(val title: String, val text: String)

    /**
     * @param dueInDays 0 = hôm nay, âm = đã trễ
     * @return null khi không đăng được (chưa có quyền, hoặc bị thu hồi giữa chừng)
     */
    fun show(plant: GardenPlant, dueInDays: Int, intervalDays: Int): Posted? {
        val manager = NotificationManagerCompat.from(context)
        // Android 13+ chưa cấp quyền thì im lặng; màn Vườn có banner xin quyền
        if (!manager.areNotificationsEnabled()) return null

        val title = "Đến lúc tưới ${plant.nickname}"
        val text = if (dueInDays < 0) "Đã trễ ${-dueInDays} ngày · lịch mỗi $intervalDays ngày"
        else "Hôm nay tới lịch tưới · mỗi $intervalDays ngày"
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_leaf)
            .setColor(LEAF_GREEN)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(openPlant(plant.id))
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .addAction(0, "Đã tưới", action(plant.id, ReminderReceiver.ACTION_WATER, 1))
            .addAction(0, "Hoãn 1 ngày", action(plant.id, ReminderReceiver.ACTION_SNOOZE, 2))
            .build()
        return try {
            manager.notify(notificationId(plant.id), notification)
            Posted(title, text)
        } catch (_: SecurityException) {
            // Người dùng thu hồi quyền giữa chừng
            null
        }
    }

    fun dismiss(plantId: Long) = NotificationManagerCompat.from(context).cancel(notificationId(plantId))

    private fun openPlant(plantId: Long): PendingIntent = PendingIntent.getActivity(
        context,
        notificationId(plantId),
        Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            .putExtra(MainActivity.EXTRA_OPEN_PLANT, plantId),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    // requestCode khác nhau cho mỗi cặp (cây, nút), không thì hai nút dùng chung một PendingIntent
    private fun action(plantId: Long, action: String, slot: Int): PendingIntent = PendingIntent.getBroadcast(
        context,
        notificationId(plantId) * 4 + slot,
        Intent(context, ReminderReceiver::class.java)
            .setAction(action)
            .putExtra(ReminderReceiver.EXTRA_PLANT_ID, plantId),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    companion object {
        const val CHANNEL_ID = "watering"
        private const val LEAF_GREEN = 0xFF1F4D2E.toInt()
        fun notificationId(plantId: Long): Int = plantId.toInt()
    }
}
