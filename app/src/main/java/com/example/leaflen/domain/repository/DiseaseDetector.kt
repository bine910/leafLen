package com.example.leaflen.domain.repository

import com.example.leaflen.domain.model.LabelScore
import java.io.File

/** Mô hình bệnh on-device. Kết quả chưa được gate theo loài (planv4 2.3). */
interface DiseaseDetector {
    /** [topK] nhãn xác suất cao nhất, giảm dần. */
    suspend fun classify(image: File, topK: Int = 3): List<LabelScore>
}
