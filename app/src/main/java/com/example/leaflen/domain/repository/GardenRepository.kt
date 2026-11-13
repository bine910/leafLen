package com.example.leaflen.domain.repository

import android.net.Uri
import com.example.leaflen.domain.model.CareEntry
import com.example.leaflen.domain.model.GardenPlant
import kotlinx.coroutines.flow.Flow

/** "Vườn của tôi". Thêm từ một lần quét đi qua [ScanRepository.addToGarden] (giữ ảnh quét). */
interface GardenRepository {
    /** Thêm một chậu từ màn Chi tiết: chưa có ảnh riêng, Vườn dùng ảnh của loài. Trả về id my_plants. */
    suspend fun addPlant(scientificName: String, nickname: String): Long

    /** Số chậu của loài này đang có trong vườn. */
    fun observeCount(scientificName: String): Flow<Int>

    /** Mọi chậu, mới thêm trước; kèm số ngày tưới theo hướng dẫn chăm sóc của loài. */
    fun observeGarden(): Flow<List<GardenPlant>>

    /** null khi cây đã bị xoá. */
    fun observePlant(id: Long): Flow<GardenPlant?>

    /** Nhật ký của một cây, mới nhất trước. */
    fun observeLog(id: Long): Flow<List<CareEntry>>

    /** Đọc một lần, cho bộ hẹn giờ nhắc chạy ngoài màn hình. */
    suspend fun getPlant(id: Long): GardenPlant?

    /** Ghi "Đã tưới" vào nhật ký, dời mốc tưới về [at] và bỏ hoãn nhắc, cùng một transaction. */
    suspend fun water(id: Long, at: Long = System.currentTimeMillis())

    /** Chép ảnh vào bộ nhớ của app rồi ghi một mục nhật ký; cây chưa có ảnh riêng thì lấy ảnh này làm ảnh bìa. */
    suspend fun addPhoto(id: Long, image: Uri, note: String?)

    suspend fun update(id: Long, nickname: String, location: String?)

    /** [waterDays] null = theo hướng dẫn chăm sóc của loài (có hệ số mùa). Lưu lịch mới thì bỏ hoãn nhắc. */
    suspend fun setReminder(id: Long, enabled: Boolean, waterDays: Int?, minuteOfDay: Int)

    /** "Hoãn 1 ngày" từ thông báo. */
    suspend fun snooze(id: Long, until: Long)

    /** Xoá cây cùng nhật ký và ảnh nhật ký; ảnh quét gốc vẫn thuộc về Lịch sử nên giữ lại. */
    suspend fun delete(id: Long)
}
