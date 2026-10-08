package com.example.leaflen.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.leaflen.data.local.converter.Converters
import com.example.leaflen.data.local.dao.PlantDao
import com.example.leaflen.data.local.dao.ScanHistoryDao
import com.example.leaflen.data.local.entity.PlantEntity
import com.example.leaflen.data.local.entity.ScanHistoryEntity

class LeafLensDatabase {
    @Database(
        entities = [PlantEntity::class, ScanHistoryEntity::class],
        version = 1,
        exportSchema = true
    )
    @TypeConverters(Converters::class)
    abstract class LeafLensDatabase : RoomDatabase(){
        abstract fun plantDao(): PlantDao
        abstract fun  scanHistoryDao(): ScanHistoryDao
    }
}