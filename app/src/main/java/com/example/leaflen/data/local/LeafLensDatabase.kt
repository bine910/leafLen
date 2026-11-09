package com.example.leaflen.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.leaflen.data.local.converter.Converters
import com.example.leaflen.data.local.dao.CareLogDao
import com.example.leaflen.data.local.dao.DiseaseDao
import com.example.leaflen.data.local.dao.MyPlantDao
import com.example.leaflen.data.local.dao.PlantAliasDao
import com.example.leaflen.data.local.dao.PlantCareDao
import com.example.leaflen.data.local.dao.PlantDao
import com.example.leaflen.data.local.dao.ScanHistoryDao
import com.example.leaflen.data.local.dao.SeedMetaDao
import com.example.leaflen.data.local.entity.CareLogEntity
import com.example.leaflen.data.local.entity.DiseaseEntity
import com.example.leaflen.data.local.entity.MyPlantEntity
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
        SeedMetaEntity::class
    ],
    version = 6,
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
    }


    abstract fun plantDao(): PlantDao
    abstract fun plantAliasDao(): PlantAliasDao
    abstract fun plantCareDao(): PlantCareDao
    abstract fun diseaseDao(): DiseaseDao
    abstract fun myPlantDao(): MyPlantDao
    abstract fun careLogDao(): CareLogDao
    abstract fun scanHistoryDao(): ScanHistoryDao
    abstract fun seedMetaDao(): SeedMetaDao
}
