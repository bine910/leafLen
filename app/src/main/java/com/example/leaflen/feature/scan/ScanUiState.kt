package com.example.leaflen.feature.scan

sealed interface ScanUiState {
    data object Idle : ScanUiState
    /** Đang chụp hoặc đang chép ảnh vào bộ nhớ app: khoá nút chụp. */
    data object Busy : ScanUiState
    data class Error(val message: String) : ScanUiState
}
