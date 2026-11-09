package com.example.leaflen.domain.repository

import com.example.leaflen.domain.model.Region
import kotlinx.coroutines.flow.Flow

/** Cài đặt người dùng. Miền khí hậu sau này chọn ở Onboarding; chưa chọn thì mặc định miền Bắc (chốt 09/11). */
interface SettingsRepository {
    val region: Flow<Region>
    suspend fun setRegion(region: Region)
}
