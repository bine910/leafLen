package com.example.leaflen.domain.model

/** Loại mục nhật ký; Room lưu theo tên hằng nên đổi tên là phải migrate. */
enum class CareType { WATER, FERTILIZE, PRUNE, REPOT, TREAT, NOTE }

/** Một mục nhật ký chăm sóc của một cây trong vườn. */
data class CareEntry(
    val id: Long,
    val type: CareType,
    val note: String? = null,
    val photoPath: String? = null,
    val loggedAt: Long
)
