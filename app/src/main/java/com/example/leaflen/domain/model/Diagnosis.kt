package com.example.leaflen.domain.model

enum class Confidence { HIGH, MEDIUM }

/** Card bệnh của màn Kết quả; mỗi biến thể ứng với một artboard 05b–05h. */
sealed interface Diagnosis {
    /** 05b */
    data class Disease(val info: DiseaseInfo, val confidence: Confidence) : Diagnosis

    /** 05d */
    data class Healthy(val confidence: Confidence) : Diagnosis

    /** 05e — không đạt ngưỡng, hoặc nhãn khoẻ mạnh của loài khác loài Pl@ntNet */
    data object Uncertain : Diagnosis

    /**
     * F1.9 — nhãn bệnh đạt ngưỡng nhưng thuộc [labelPlant], khác [plant] Pl@ntNet đã nhận dạng.
     * Chỉ là tham khảo: "triệu chứng giống bệnh X trên B", không phải kết luận cho cây này.
     */
    data class Lookalike(val info: DiseaseInfo, val plant: Plant, val labelPlant: Plant) : Diagnosis

    /** 05f — không được nói "khoẻ mạnh" (planv4 2.4) */
    data class ScopeHealthyOnly(val plant: Plant) : Diagnosis

    /** 05g — không được nêu tên bệnh như một kết luận */
    data class ScopeDiseaseOnly(val plant: Plant, val disease: DiseaseInfo?) : Diagnosis

    /** 05h — trạng thái đúng, không phải lỗi */
    data object Unsupported : Diagnosis

    /**
     * 05c — chưa xác minh được loài (mất mạng hoặc điểm Pl@ntNet thấp).
     * Hỏi "Lá này có phải của [candidate]?": Đúng → [ifConfirmed], Không phải → [Unsupported].
     */
    data class Unverified(val candidate: Plant, val ifConfirmed: Diagnosis) : Diagnosis
}
