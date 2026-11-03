package com.example.leaflen.domain.repository

import kotlinx.coroutines.flow.Flow

/** "Vườn của tôi". Thêm từ một lần quét đi qua [ScanRepository.addToGarden] (giữ ảnh quét). */
interface GardenRepository {
    /** Thêm một chậu từ màn Chi tiết: chưa có ảnh riêng, Vườn dùng ảnh của loài. Trả về id my_plants. */
    suspend fun addPlant(scientificName: String, nickname: String): Long

    /** Số chậu của loài này đang có trong vườn. */
    fun observeCount(scientificName: String): Flow<Int>
}
