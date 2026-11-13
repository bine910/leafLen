package com.example.leaflen.domain.repository

import com.example.leaflen.domain.model.Region
import kotlinx.coroutines.flow.Flow

/** Cài đặt người dùng. Miền khí hậu chọn ở Onboarding hoặc bảng Nhắc tưới; chưa chọn thì mặc định miền Bắc (chốt 09/11). */
interface SettingsRepository {
    val region: Flow<Region>
    suspend fun setRegion(region: Region)

    /** Đọc đồng bộ để chọn màn khởi đầu trước khi dựng giao diện. */
    fun isOnboardingDone(): Boolean

    /** Xong hoặc bỏ qua Onboarding: không hiện lại nữa. */
    suspend fun completeOnboarding()
}
