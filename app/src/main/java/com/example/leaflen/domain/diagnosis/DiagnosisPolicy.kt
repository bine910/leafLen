package com.example.leaflen.domain.diagnosis

import com.example.leaflen.domain.model.Confidence
import com.example.leaflen.domain.model.Coverage
import com.example.leaflen.domain.model.Diagnosis
import com.example.leaflen.domain.model.DiseaseInfo
import com.example.leaflen.domain.model.LabelScore
import com.example.leaflen.domain.model.MatchTier
import com.example.leaflen.domain.model.Plant
import com.example.leaflen.domain.model.ScanRecord
import com.example.leaflen.domain.model.SpeciesLookup

/**
 * F1.8: từ loài Pl@ntNet + softmax của mô hình bệnh → biến thể card bệnh (planv4 2.3–2.5, mục 5).
 * Các ngưỡng dưới đây hiệu chỉnh ở tuần 3 bằng ảnh lá thật.
 */
object DiagnosisPolicy {

    /** Top-1 Pl@ntNet thấp hơn mức này thì coi như chưa xác minh được loài (planv4 9.20). */
    const val MIN_SPECIES_SCORE = 0.20f

    /** Hai tiêu chí kết luận (planv4 9.4); áp cho cả nhãn khoẻ mạnh (9.21). */
    const val MIN_TOP1 = 0.50f
    const val MIN_MARGIN = 0.20f

    /** Độ chắc chắn "cao" (planv4 9.12); đạt hai tiêu chí trên mà không đạt mức này là "trung bình". */
    const val HIGH_TOP1 = 0.80f
    const val HIGH_MARGIN = 0.40f

    /**
     * Chi duy nhất được gate ở cấp chi: dataset chỉ có Opuntia (planv4 2.6).
     * Lưỡi hổ thì ngược lại, chỉ gate ở cấp loài — đừng thêm Dracaena vào đây.
     */
    val GENUS_LEVEL_GATES = mapOf("Opuntia" to "cactus")

    sealed interface Gate {
        /** Loài thuộc phạm vi mô hình: chẩn đoán theo [plant]. */
        data class Open(val plant: Plant) : Gate

        /** Loài ngoài 19 loài. */
        data object Closed : Gate

        /** Mất mạng, hết quota, hoặc điểm Pl@ntNet thấp: hỏi người dùng xác nhận loài. */
        data object NeedsConfirmation : Gate
    }

    fun gate(lookup: SpeciesLookup, speciesScore: Float): Gate {
        if (speciesScore < MIN_SPECIES_SCORE) return Gate.NeedsConfirmation
        if (lookup.tier.isSpeciesLevel && lookup.seedPlant?.modelPrefix != null) {
            return Gate.Open(lookup.seedPlant)
        }
        if (lookup.tier == MatchTier.GENUS) {
            val prefix = GENUS_LEVEL_GATES[lookup.taxon]
            lookup.relatives.firstOrNull { prefix != null && it.modelPrefix == prefix }
                ?.let { return Gate.Open(it) }
        }
        return Gate.Closed
    }

    /**
     * @param prediction top-k của mô hình, giảm dần; cần ít nhất 2 phần tử để tính khoảng cách top1−top2
     * @param modelPlants 19 loài có modelPrefix
     * @param diseases bảng diseases theo nhãn
     */
    fun diagnose(
        prediction: List<LabelScore>,
        gate: Gate,
        modelPlants: List<Plant>,
        diseases: Map<String, DiseaseInfo>
    ): Diagnosis {
        require(prediction.isNotEmpty()) { "prediction rỗng" }
        return when (gate) {
            Gate.Closed -> Diagnosis.Unsupported
            is Gate.Open -> resolve(gate.plant, prediction, modelPlants, diseases)
            Gate.NeedsConfirmation -> {
                // Loài ứng viên lấy từ tiền tố nhãn; vẫn qua coverage của loài đó (planv4 mục 5)
                val candidate = plantForLabel(prediction[0].label, modelPlants)
                    ?: return Diagnosis.Unsupported
                Diagnosis.Unverified(candidate, resolve(candidate, prediction, modelPlants, diseases))
            }
        }
    }

    /** Index loài đang chọn trong top Pl@ntNet của lần quét; null khi chưa tra hoặc lỗi. */
    fun selectedIndex(scan: ScanRecord): Int? =
        scan.species?.takeIf { it.isNotEmpty() }?.let { scan.selectedSpecies.coerceIn(it.indices) }

    /**
     * Chẩn đoán cả một lần quét: gate theo loài đang chọn, rồi áp câu trả lời xác nhận (05c).
     * Dùng chung cho màn Kết quả và Vườn để hai nơi luôn nói cùng một kết luận.
     *
     * @param lookup cascade của loài ở [selectedIndex]; null khi không có loài
     * @return null khi mô hình bệnh chưa chạy
     */
    fun diagnoseScan(
        scan: ScanRecord,
        lookup: SpeciesLookup?,
        modelPlants: List<Plant>,
        diseases: Map<String, DiseaseInfo>
    ): Diagnosis? {
        val prediction = scan.disease?.takeIf { it.isNotEmpty() } ?: return null
        val selected = selectedIndex(scan)
        val gate = if (selected != null && lookup != null) {
            // Người dùng tự chọn loài khác: đó là xác nhận, không xét điểm Pl@ntNet nữa (planv4 9.30)
            val score = if (selected == 0) scan.species!![0].score else 1f
            gate(lookup, score)
        } else {
            Gate.NeedsConfirmation
        }
        val diagnosis = diagnose(prediction, gate, modelPlants, diseases)
        return if (diagnosis !is Diagnosis.Unverified) diagnosis
        else when (scan.confirmation) {
            true -> diagnosis.ifConfirmed
            false -> Diagnosis.Unsupported
            null -> diagnosis
        }
    }

    /** Khớp tiền tố DÀI NHẤT: "cherry_including_sour_powdery_mildew" không được cắt ở dấu _ đầu tiên. */
    fun plantForLabel(label: String, modelPlants: List<Plant>): Plant? =
        modelPlants
            .filter { plant -> plant.modelPrefix?.let { label.startsWith(it + "_") } == true }
            .maxByOrNull { it.modelPrefix!!.length }

    private fun resolve(
        plant: Plant,
        prediction: List<LabelScore>,
        modelPlants: List<Plant>,
        diseases: Map<String, DiseaseInfo>
    ): Diagnosis = when (plant.coverage) {
        Coverage.HEALTHY_ONLY -> Diagnosis.ScopeHealthyOnly(plant)
        Coverage.DISEASE_ONLY -> Diagnosis.ScopeDiseaseOnly(
            plant,
            diseases.values.firstOrNull { it.label.startsWith(plant.modelPrefix + "_") && !it.isHealthy }
        )
        Coverage.NONE -> Diagnosis.Unsupported
        Coverage.FULL -> resolveFull(plant, prediction, modelPlants, diseases)
    }

    private fun resolveFull(
        plant: Plant,
        prediction: List<LabelScore>,
        modelPlants: List<Plant>,
        diseases: Map<String, DiseaseInfo>
    ): Diagnosis {
        val top = prediction[0]
        val margin = top.score - (prediction.getOrNull(1)?.score ?: 0f)
        if (top.score < MIN_TOP1 || margin < MIN_MARGIN) return Diagnosis.Uncertain
        val info = diseases[top.label] ?: return Diagnosis.Uncertain

        // F1.9: nhãn thuộc loài khác (cà chua nhưng ra potato_early_blight) chỉ được nói "giống";
        // nhãn khoẻ của loài khác không nói được gì về cây này (planv4 9.21)
        val labelPlant = plantForLabel(top.label, modelPlants) ?: return Diagnosis.Uncertain
        if (labelPlant.modelPrefix != plant.modelPrefix) {
            return if (info.isHealthy) Diagnosis.Uncertain else Diagnosis.Lookalike(info, plant, labelPlant)
        }

        val confidence = if (top.score >= HIGH_TOP1 && margin >= HIGH_MARGIN) Confidence.HIGH else Confidence.MEDIUM
        return if (info.isHealthy) Diagnosis.Healthy(confidence) else Diagnosis.Disease(info, confidence)
    }
}
