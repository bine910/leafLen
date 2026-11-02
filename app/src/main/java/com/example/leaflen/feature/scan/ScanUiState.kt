package com.example.leaflen.feature.scan

sealed interface ScanUiState {
    data object Idle : ScanUiState
    /** Đang chép ảnh vào bộ nhớ app. */
    data object Saving : ScanUiState
    data object Error : ScanUiState
}
