package com.example.leaflen.domain.diagnosis

import com.example.leaflen.domain.model.Diagnosis
import com.example.leaflen.domain.model.DiseaseInfo
import com.example.leaflen.domain.model.Plant
import com.example.leaflen.domain.model.PlantHealth
import com.example.leaflen.domain.model.ScanRecord
import com.example.leaflen.domain.model.SpeciesLookup
import com.example.leaflen.domain.repository.ScanRepository
import com.example.leaflen.domain.repository.SpeciesMatcher
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject

/**
 * Tính lại chẩn đoán của một lần quét đã lưu, cho những màn ngoài màn Kết quả (Vườn, Lịch sử).
 * Không gọi API, không chạy mô hình: chỉ đọc kết quả thô trong scan_history (planv4 9.28).
 */
class ScanDiagnoser @Inject constructor(
    private val scans: ScanRepository,
    private val matcher: SpeciesMatcher
) {
    private val mutex = Mutex()
    private var modelPlants: List<Plant>? = null
    private var diseases: Map<String, DiseaseInfo>? = null

    /** @param lookup cascade của loài đang chọn; null khi lần quét không có loài */
    data class Result(val scan: ScanRecord, val diagnosis: Diagnosis?, val lookup: SpeciesLookup? = null)

    /** null khi lần quét đã bị xoá. */
    suspend fun diagnose(scanId: Long): Result? = scans.get(scanId)?.let { diagnose(it) }

    /** Cho danh sách đã có sẵn bản ghi (Lịch sử): không đọc lại từng dòng. */
    suspend fun diagnose(scan: ScanRecord): Result {
        val (plants, table) = reference()
        val lookup = DiagnosisPolicy.selectedIndex(scan)?.let { matcher.lookup(scan.species!![it].plant) }
        return Result(scan, DiagnosisPolicy.diagnoseScan(scan, lookup, plants, table), lookup)
    }

    private suspend fun reference(): Pair<List<Plant>, Map<String, DiseaseInfo>> = mutex.withLock {
        val plants = modelPlants ?: matcher.modelPlants().also { modelPlants = it }
        val table = diseases ?: matcher.diseases().also { diseases = it }
        plants to table
    }
}

/**
 * Chỉ hai kết luận chắc chắn mới thành trạng thái của cây trong vườn. Các biến thể phạm vi (05f/05g),
 * chưa xác định rõ hay chưa xác minh loài thì không gắn nhãn gì — không được nói "khoẻ" hay "có bệnh"
 * khi màn Kết quả cũng không dám nói (planv4 2.4).
 */
fun Diagnosis?.toHealth(): PlantHealth? = when (this) {
    is Diagnosis.Disease -> PlantHealth.Sick(info)
    is Diagnosis.Healthy -> PlantHealth.Healthy
    else -> null
}
