package com.example.leaflen.di

import com.example.leaflen.data.repository.CatalogRepositoryImpl
import com.example.leaflen.data.repository.GardenRepositoryImpl
import com.example.leaflen.domain.repository.CatalogRepository
import com.example.leaflen.data.repository.NotificationRepositoryImpl
import com.example.leaflen.domain.repository.NotificationRepository
import com.example.leaflen.data.repository.PlantRepositoryImpl
import com.example.leaflen.data.ml.DiseaseClassifier
import com.example.leaflen.data.repository.FavoriteRepositoryImpl
import com.example.leaflen.domain.repository.FavoriteRepository
import com.example.leaflen.data.repository.QuotaRepositoryImpl
import com.example.leaflen.domain.repository.QuotaRepository
import com.example.leaflen.data.repository.ScanRepositoryImpl
import com.example.leaflen.data.repository.SettingsRepositoryImpl
import com.example.leaflen.domain.repository.SettingsRepository
import com.example.leaflen.data.repository.SpeciesMatcherImpl
import com.example.leaflen.domain.repository.GardenRepository
import com.example.leaflen.domain.repository.PlantRepository
import com.example.leaflen.domain.repository.DiseaseDetector
import com.example.leaflen.domain.repository.ScanRepository
import com.example.leaflen.domain.repository.SpeciesMatcher
import com.example.leaflen.data.repository.AchievementRepositoryImpl
import com.example.leaflen.domain.repository.AchievementRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindPlantRepository(impl: PlantRepositoryImpl): PlantRepository

    @Binds
    abstract fun bindSpeciesMatcher(impl: SpeciesMatcherImpl): SpeciesMatcher

    @Binds
    abstract fun bindScanRepository(impl: ScanRepositoryImpl): ScanRepository

    @Binds
    abstract fun bindGardenRepository(impl: GardenRepositoryImpl): GardenRepository

    @Binds
    @Singleton
    abstract fun bindSettingsRepository(impl: SettingsRepositoryImpl): SettingsRepository

    @Binds
    @Singleton
    abstract fun bindQuotaRepository(impl: QuotaRepositoryImpl): QuotaRepository

    @Binds
    abstract fun bindFavoriteRepository(impl: FavoriteRepositoryImpl): FavoriteRepository

    @Binds
    abstract fun bindCatalogRepository(impl: CatalogRepositoryImpl): CatalogRepository

    @Binds
    abstract fun bindNotificationRepository(impl: NotificationRepositoryImpl): NotificationRepository

    @Binds
    abstract fun bindDiseaseDetector(impl: DiseaseClassifier): DiseaseDetector

    @Binds
    abstract fun bindAchievementRepository(impl: AchievementRepositoryImpl): AchievementRepository
}
