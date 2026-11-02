package com.example.leaflen.domain.model

/** Một nhãn của mô hình bệnh kèm xác suất softmax, vd ("aloe_rust", 0.91). */
data class LabelScore(
    val label: String,
    val score: Float
)
