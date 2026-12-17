package com.example.leaflen.di

import android.content.Context
import androidx.room.Room
import com.example.leaflen.data.local.LeafLensDatabase
import com.example.leaflen.data.local.dao.BadgeDao
import com.example.leaflen.data.local.dao.CareLogDao
import com.example.leaflen.data.local.dao.DiseaseDao
import com.example.leaflen.data.local.dao.FavoriteDao
import com.example.leaflen.data.local.dao.MyPlantDao
import com.example.leaflen.data.local.dao.NotificationLogDao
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
        // Từ v6 vườn và nhật ký là dữ liệu thật: đổi schema phải thêm Migration ở đây.
        // Chỉ DB trước v5 (bản dựng thử, chưa có vườn) mới được xoá đi làm lại.
        .addMigrations(
            LeafLensDatabase.MIGRATION_5_6, LeafLensDatabase.MIGRATION_6_7, LeafLensDatabase.MIGRATION_7_8,
            LeafLensDatabase.MIGRATION_8_9
        )
        .fallbackToDestructiveMigrationFrom(dropAllTables = true, 1, 2, 3, 4)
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

    @Provides
    fun provideFavoriteDao(db: LeafLensDatabase): FavoriteDao = db.favoriteDao()

    @Provides
    fun provideNotificationLogDao(db: LeafLensDatabase): NotificationLogDao = db.notificationLogDao()

    @Provides
    fun provideBadgeDao(db: LeafLensDatabase): BadgeDao = db.badgeDao()
}
