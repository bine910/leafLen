package com.example.leaflen.domain.repository

import com.example.leaflen.domain.model.CatalogEntry
import com.example.leaflen.domain.model.Plant
import kotlinx.coroutines.flow.Flow

interface CatalogRepository {
    /** 65 cây seed kèm hướng dẫn chăm sóc và tên để tìm; dữ liệu tĩnh nên đọc một lần. */
    suspend fun seedCatalog(): List<CatalogEntry>

    /**
     * Loài đã quét mà không thuộc 65 cây seed (cascade không khớp bậc 1–3), cho nhóm "Đã quét".
     * Chỉ lấy loài đang chọn của mỗi lần quét, không lấy cả top Pl@ntNet đã cache.
     */
    fun observeScannedSpecies(): Flow<List<Plant>>
}
