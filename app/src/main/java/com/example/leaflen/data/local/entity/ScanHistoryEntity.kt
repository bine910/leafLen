package com.example.leaflen.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Một lần quét. Lưu kết quả THÔ của hai nhánh; Diagnosis tính lại mỗi lần mở
 * để lịch sử cũ theo ngưỡng mới khi hiệu chỉnh (planv4 9.28).
 */
@Entity(tableName = "scan_history")
data class ScanHistoryEntity(
    @PrimaryKey(autoGenerate  = true)
    val id: Long =0,
    val imagePath: String,
    val scannedAt: Long = System.currentTimeMillis(),

    // Tóm tắt cho danh sách Lịch sử
    val speciesName: String? = null,
    val speciesScore: Float? = null,
    val diseaseLabel: String? = null,
    val diseaseScore: Float? = null,

    /** JSON top loài Pl@ntNet (StoredSpecies); null = chưa tra hoặc lỗi. */
    val speciesJson: String? = null,
    /** Tên ErrorType khi Pl@ntNet thất bại. */
    val speciesError: String? = null,
    /** Index loài người dùng chọn trong speciesJson (0 = top-1 Pl@ntNet). */
    val selectedSpecies: Int = 0,
    /** Trả lời hộp "Lá này có phải của X?": CONFIRMED / REJECTED / null. */
    val confirmation: String? = null,
    /** JSON top-3 nhãn mô hình bệnh (StoredLabel). */
    val diseaseJson: String? = null
)
