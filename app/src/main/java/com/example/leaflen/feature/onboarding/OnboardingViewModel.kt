package com.example.leaflen.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.leaflen.domain.model.Region
import com.example.leaflen.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Onboarding chỉ giữ một cài đặt (miền); quyền thông báo và nhắc đúng giờ do màn hình xin trực tiếp. */
@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val settings: SettingsRepository
) : ViewModel() {

    /** null tới khi đọc xong cài đặt, để không nháy "Miền Bắc" rồi mới đổi. */
    val region: StateFlow<Region?> = settings.region.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Lưu ngay khi chọn: bỏ qua giữa chừng vẫn giữ lựa chọn. */
    fun setRegion(value: Region) {
        viewModelScope.launch { settings.setRegion(value) }
    }

    /** "Bắt đầu" hoặc "Bỏ qua": ghi cờ rồi mới chuyển màn, để mở lại app không thấy Onboarding nữa. */
    fun finish(onDone: () -> Unit) {
        viewModelScope.launch {
            settings.completeOnboarding()
            onDone()
        }
    }
}
