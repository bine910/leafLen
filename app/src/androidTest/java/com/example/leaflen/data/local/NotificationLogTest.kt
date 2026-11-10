package com.example.leaflen.data.local

import android.content.Context
import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.leaflen.data.local.entity.MyPlantEntity
import com.example.leaflen.data.local.entity.NotificationLogEntity
import com.example.leaflen.data.repository.NotificationRepositoryImpl
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.TimeUnit

@RunWith(AndroidJUnit4::class)
class NotificationLogTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()

    @get:Rule
    val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), LeafLensDatabase::class.java)

    @Test
    fun migrate6To7KeepsGardenAndAddsLog() {
        val name = "migration-6-7.db"
        context.deleteDatabase(name)
        helper.createDatabase(name, 6).apply {
            execSQL("INSERT INTO my_plants (id, scientificName, nickname, addedAt, reminderEnabled, reminderMinuteOfDay) VALUES (1, 'Aloe vera', 'Nha đam', 0, 1, 480)")
            close()
        }

        // validateDroppedTables + so khớp schema 7.json: sai một cột hay index là ném lỗi
        val db = helper.runMigrationsAndValidate(name, 7, true, LeafLensDatabase.MIGRATION_6_7)
        db.query("SELECT nickname FROM my_plants WHERE id = 1").use {
            assertTrue(it.moveToFirst())
            assertEquals("Nha đam", it.getString(0))
        }
        db.execSQL("INSERT INTO notification_log (myPlantId, title, text, postedAt) VALUES (1, 't', 'x', 5)")
        db.query("SELECT COUNT(*) FROM notification_log").use {
            it.moveToFirst()
            assertEquals(1, it.getInt(0))
        }
        db.close()
    }

    @Test
    fun unreadCountRetentionAndCascade() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, LeafLensDatabase::class.java).build()
        try {
            val plantId = db.myPlantDao().insert(MyPlantEntity(scientificName = "Aloe vera", nickname = "Nha đam"))
            val repo = NotificationRepositoryImpl(db.notificationLogDao())
            val day = TimeUnit.DAYS.toMillis(1)
            val now = 100 * day

            db.notificationLogDao().insert(NotificationLogEntity(myPlantId = plantId, title = "cũ", text = "", postedAt = now - 31 * day))
            repo.record(plantId, "Đến lúc tưới Nha đam", "Hôm nay", now)

            // Ghi mới thì dọn dòng quá 30 ngày
            val all = repo.observeAll().first()
            assertEquals(listOf("Đến lúc tưới Nha đam"), all.map { it.title })
            assertEquals(1, repo.observeUnreadCount().first())

            repo.markAllRead(now + 1)
            assertEquals(0, repo.observeUnreadCount().first())
            assertTrue(repo.observeAll().first().all { it.read })

            // Xoá cây thì thông báo của cây mất theo
            db.myPlantDao().delete(db.myPlantDao().getById(plantId)!!)
            assertTrue(repo.observeAll().first().isEmpty())
        } finally {
            db.close()
        }
    }
}
