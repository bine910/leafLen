package com.example.leaflen.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.leaflen.data.local.converter.Converters
import com.example.leaflen.data.local.dao.BadgeDao
import com.example.leaflen.data.local.dao.CareLogDao
import com.example.leaflen.data.local.dao.DiseaseDao
import com.example.leaflen.data.local.dao.FavoriteDao
import com.example.leaflen.data.local.entity.FavoriteEntity
import com.example.leaflen.data.local.dao.MyPlantDao
import com.example.leaflen.data.local.dao.NotificationLogDao
import com.example.leaflen.data.local.dao.PlantAliasDao
import com.example.leaflen.data.local.dao.PlantCareDao
import com.example.leaflen.data.local.dao.PlantDao
import com.example.leaflen.data.local.dao.ScanHistoryDao
import com.example.leaflen.data.local.dao.SeedMetaDao
import com.example.leaflen.data.local.entity.BadgeEntity
import com.example.leaflen.data.local.entity.CareLogEntity
import com.example.leaflen.data.local.entity.DiseaseEntity
import com.example.leaflen.data.local.entity.MyPlantEntity
import com.example.leaflen.data.local.entity.NotificationLogEntity
import com.example.leaflen.data.local.entity.PlantAliasEntity
import com.example.leaflen.data.local.entity.PlantCareEntity
import com.example.leaflen.data.local.entity.PlantEntity
import com.example.leaflen.data.local.entity.ScanHistoryEntity
import com.example.leaflen.data.local.entity.SeedMetaEntity

@Database(
    entities = [
        PlantEntity::class,
        PlantAliasEntity::class,
        PlantCareEntity::class,
        DiseaseEntity::class,
        MyPlantEntity::class,
        CareLogEntity::class,
        ScanHistoryEntity::class,
        SeedMetaEntity::class,
        NotificationLogEntity::class,
        FavoriteEntity::class,
        BadgeEntity::class
    ],
    version = 9,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class LeafLensDatabase : RoomDatabase() {

    companion object {
        /** Giờ nhắc + hoãn nhắc. Vườn đã có dữ liệu thật nên từ đây đổi schema phải có Migration. */
        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE my_plants ADD COLUMN reminderMinuteOfDay INTEGER NOT NULL DEFAULT 480")
                db.execSQL("ALTER TABLE my_plants ADD COLUMN snoozedUntil INTEGER")
            }
        }

        /** Nhật ký thông báo cho màn Thông báo. SQL chép đúng từ schemas/…/7.json. */
        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(CREATE_NOTIFICATION_LOG)
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_notification_log_myPlantId` ON `notification_log` (`myPlantId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_notification_log_postedAt` ON `notification_log` (`postedAt`)")
            }
        }

        /** Cây yêu thích (F4.2). SQL chép đúng từ schemas/…/8.json. */
        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `favorites` (`scientificName` TEXT NOT NULL, " +
                        "`createdAt` INTEGER NOT NULL, PRIMARY KEY(`scientificName`))"
                )
            }
        }

        /** Huy hiệu đã mở (F6.2). SQL chép đúng từ schemas/…/9.json. */
        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `badges` (`id` TEXT NOT NULL, `unlockedAt` INTEGER NOT NULL, " +
                        "`seenAt` INTEGER, PRIMARY KEY(`id`))"
                )
            }
        }

        private const val CREATE_NOTIFICATION_LOG = "CREATE TABLE IF NOT EXISTS `notification_log` (" +
            "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `myPlantId` INTEGER NOT NULL, " +
            "`title` TEXT NOT NULL, `text` TEXT NOT NULL, `postedAt` INTEGER NOT NULL, `readAt` INTEGER, " +
            "FOREIGN KEY(`myPlantId`) REFERENCES `my_plants`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
    }


    abstract fun plantDao(): PlantDao
    abstract fun plantAliasDao(): PlantAliasDao
    abstract fun plantCareDao(): PlantCareDao
    abstract fun diseaseDao(): DiseaseDao
    abstract fun myPlantDao(): MyPlantDao
    abstract fun careLogDao(): CareLogDao
    abstract fun scanHistoryDao(): ScanHistoryDao
    abstract fun seedMetaDao(): SeedMetaDao
    abstract fun notificationLogDao(): NotificationLogDao
    abstract fun favoriteDao(): FavoriteDao
    abstract fun badgeDao(): BadgeDao
}
