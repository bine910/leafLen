package com.example.leaflen.domain.model

import com.example.leaflen.core.common.ErrorType
import com.example.leaflen.domain.repository.SpeciesMatch

/**
 * Kết quả thô của một lần quét. Màn Kết quả tính Diagnosis từ đây mỗi lần mở.
 *
 * @param species top loài Pl@ntNet; null khi chưa tra hoặc đã lỗi ([speciesError])
 * @param confirmation trả lời hộp "Lá này có phải của X?": true / false / null = chưa trả lời
 * @param disease top-3 nhãn mô hình bệnh; null khi chưa chạy
 */
data class ScanRecord(
    val id: Long,
    val imagePath: String,
    val scannedAt: Long,
    val species: List<SpeciesMatch>? = null,
    val speciesError: ErrorType? = null,
    val selectedSpecies: Int = 0,
    val confirmation: Boolean? = null,
    val disease: List<LabelScore>? = null
)
