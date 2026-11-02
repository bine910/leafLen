package com.example.leaflen.domain.repository

import android.net.Uri
import com.example.leaflen.core.common.ErrorType
import com.example.leaflen.domain.model.LabelScore
import com.example.leaflen.domain.model.ScanRecord

interface ScanRepository {
    /** Chép ảnh vào bộ nhớ của app và tạo một dòng scan_history. Trả về scanId. */
    suspend fun createScan(image: Uri): Long

    suspend fun get(scanId: Long): ScanRecord?

    /** Lưu top loài; xoá lỗi cũ, đặt lại lựa chọn và câu trả lời xác nhận, điền loài cho cây lưu tạm. */
    suspend fun saveSpecies(scanId: Long, matches: List<SpeciesMatch>)

    suspend fun saveSpeciesError(scanId: Long, error: ErrorType)

    suspend fun saveDisease(scanId: Long, top: List<LabelScore>)

    /** Người dùng chọn một loài trong "Khả năng khác" (planv4 9.30). */
    suspend fun selectSpecies(scanId: Long, index: Int)

    suspend fun setConfirmation(scanId: Long, confirmed: Boolean)

    /** Thêm vào Vườn; [scientificName] null = lưu tạm khi chưa biết loài. Trả về id my_plants. */
    suspend fun addToGarden(scanId: Long, scientificName: String?, nickname: String): Long

    suspend fun isInGarden(scanId: Long): Boolean
}
