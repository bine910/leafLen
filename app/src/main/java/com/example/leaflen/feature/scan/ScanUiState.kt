package com.example.leaflen.feature.scan

import com.example.leaflen.core.common.ErrorType
import com.example.leaflen.domain.repository.SpeciesMatch

sealed interface ScanUiState {
    data object Idle : ScanUiState
    data object Loading : ScanUiState
    data class Success(
        val imagePath: String,
        val matches: List<SpeciesMatch>
    ) : ScanUiState
    data class Error(val type: ErrorType) : ScanUiState
}