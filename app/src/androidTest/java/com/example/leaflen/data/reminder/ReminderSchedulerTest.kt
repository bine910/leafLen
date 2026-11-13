package com.example.leaflen.data.reminder

import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.leaflen.domain.model.GardenPlant
import com.example.leaflen.domain.model.Region
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Clock
import java.util.concurrent.TimeUnit

@RunWith(AndroidJUnit4::class)
class ReminderSchedulerTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val clock = Clock.systemDefaultZone()
    private val notifications = ReminderNotifications(context).apply { createChannel() }
    private val scheduler = ReminderScheduler(context, notifications, clock)
    private val manager = context.getSystemService(NotificationManager::class.java)

    /** Id lớn để không đụng cây thật trên máy. */
    private val plantId = 987_654L
    private val day = TimeUnit.DAYS.toMillis(1)

    private fun overdue() = GardenPlant(
        id = plantId, nickname = "Cây thử", scientificName = null, customWaterDays = 3,
        addedAt = clock.millis() - 5 * day
    )

    private fun showing() = manager.activeNotifications.any { it.id == ReminderNotifications.notificationId(plantId) }

    /** Cần quyền thông báo (adb shell pm grant … POST_NOTIFICATIONS); thiếu thì bỏ qua, không báo sai. */
    @Before
    fun requireNotifications() = assumeTrue("Chưa cấp quyền thông báo", manager.areNotificationsEnabled())

    @After
    fun tearDown() = scheduler.cancel(plantId)

    @Test
    fun wateringInAppDismissesShowingNotification() {
        assertNotNull(notifications.show(overdue(), dueInDays = -2, intervalDays = 3))
        assertTrue(showing())

        // Vẫn trễ: hẹn lại không được gỡ thông báo
        scheduler.schedule(overdue(), Region.SOUTH)
        assertTrue(showing())

        // Tưới trong app → ReminderSync gọi schedule với cây đã tưới
        scheduler.schedule(overdue().copy(lastWateredAt = clock.millis()), Region.SOUTH)
        assertFalse(showing())
    }

    @Test
    fun turningReminderOffDismissesShowingNotification() {
        notifications.show(overdue(), dueInDays = -2, intervalDays = 3)
        scheduler.schedule(overdue().copy(reminderEnabled = false), Region.SOUTH)
        assertFalse(showing())
    }
}
