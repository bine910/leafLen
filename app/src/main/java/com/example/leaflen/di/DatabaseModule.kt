package com.example.leaflen.di

import android.content.Context
import androidx.room.Room
import com.example.leaflen.data.local.LeafLensDatabase
import com.example.leaflen.data.local.dao.PlantDao
import com.example.leaflen.data.local.dao.ScanHistoryDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(
        @ApplicationContext context: Context
    ): LeafLensDatabase= Room.databaseBuilder(
        context,
        LeafLensDatabase::class.java,
        "leaflens.db"
    ).build()
    @Provides
    fun providePlantDao(db: LeafLensDatabase): PlantDao = db.plantDao()

    @Provides
    fun provideScanHistoryDao(db: LeafLensDatabase): ScanHistoryDao = db.scanHistoryDao()
}