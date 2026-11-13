package com.example.leaflen.core.ui

import java.time.LocalDate

/** Tiêu đề nhóm theo ngày (Lịch sử, Thông báo): "HÔM NAY", "HÔM QUA", "21 THÁNG 10", khác năm thì thêm năm. */
fun dayLabel(day: LocalDate, today: LocalDate): String = when (day) {
    today -> "HÔM NAY"
    today.minusDays(1) -> "HÔM QUA"
    else -> buildString {
        append("${day.dayOfMonth} THÁNG ${day.monthValue}")
        if (day.year != today.year) append(", ${day.year}")
    }
}
