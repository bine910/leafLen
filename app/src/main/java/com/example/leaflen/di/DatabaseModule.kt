package com.example.leaflen.di

import android.content.Context
import androidx.room.Room
import com.example.leaflen.data.local.LeafLensDatabase
import com.example.leaflen.data.local.dao.CareLogDao
import com.example.leaflen.data.local.dao.DiseaseDao
import com.example.leaflen.data.local.dao.MyPlantDao
import com.example.leaflen.data.local.dao.PlantAliasDao
import com.example.leaflen.data.local.dao.PlantCareDao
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
    )
        // Chưa phát hành: đổi schema thì xoá DB cũ. Từ khi my_plants/care_logs có dữ liệu thật
        // (tuần 3) phải thay bằng Migration, nếu không người dùng mất vườn và nhật ký.
        .fallbackToDestructiveMigration(dropAllTables = true)
        .build()

    @Provides
    fun providePlantDao(db: LeafLensDatabase): PlantDao = db.plantDao()

    @Provides
    fun providePlantAliasDao(db: LeafLensDatabase): PlantAliasDao = db.plantAliasDao()

    @Provides
    fun providePlantCareDao(db: LeafLensDatabase): PlantCareDao = db.plantCareDao()

    @Provides
    fun provideDiseaseDao(db: LeafLensDatabase): DiseaseDao = db.diseaseDao()

    @Provides
    fun provideMyPlantDao(db: LeafLensDatabase): MyPlantDao = db.myPlantDao()

    @Provides
    fun provideCareLogDao(db: LeafLensDatabase): CareLogDao = db.careLogDao()

    @Provides
    fun provideScanHistoryDao(db: LeafLensDatabase): ScanHistoryDao = db.scanHistoryDao()
}
