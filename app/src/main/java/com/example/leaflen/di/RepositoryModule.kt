package com.example.leaflen.di

import com.example.leaflen.data.repository.PlantRepositoryImpl
import com.example.leaflen.data.repository.SpeciesMatcherImpl
import com.example.leaflen.domain.repository.PlantRepository
import com.example.leaflen.domain.repository.SpeciesMatcher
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
}