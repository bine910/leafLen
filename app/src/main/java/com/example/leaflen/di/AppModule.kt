package com.example.leaflen.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.time.Clock

@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    /** Đồng hồ tiêm vào được để test lịch tưới không phụ thuộc ngày chạy. */
    @Provides
    fun provideClock(): Clock = Clock.systemDefaultZone()
}
