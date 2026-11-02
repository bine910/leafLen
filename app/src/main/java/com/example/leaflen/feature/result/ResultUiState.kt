package com.example.leaflen.feature.result

import com.example.leaflen.core.common.ErrorType
import com.example.leaflen.domain.model.Diagnosis
import com.example.leaflen.domain.model.SpeciesLookup
import com.example.leaflen.domain.repository.SpeciesMatch

sealed interface ResultUiState {
    data object NotFound : ResultUiState

    /** 05a: cả hai card là skeleton cho tới khi nhánh loài kết thúc (planv4 2.3). */
    data class Loading(val photoPath: String, val scannedAt: Long) : ResultUiState

    data class Ready(
        val photoPath: String,
        val scannedAt: Long,
        val species: SpeciesSection,
        val diagnosis: Diagnosis,
        val inGarden: Boolean = false
    ) : ResultUiState
}

sealed interface SpeciesSection {
    /** [lookup] là kết quả cascade của loài đang chọn ([selected]). */
    data class Found(
        val matches: List<SpeciesMatch>,
        val selected: Int,
        val lookup: SpeciesLookup
    ) : SpeciesSection {
        val match: SpeciesMatch get() = matches[selected]
    }

    /** 05c */
    data class Failed(val error: ErrorType) : SpeciesSection {
        /** Thử lại cùng ảnh vô ích khi hết quota hoặc Pl@ntNet không nhận ra loài. */
        val canRetry: Boolean get() = error != ErrorType.QUOTA_EXCEEDED && error != ErrorType.NOT_FOUND
    }
}
