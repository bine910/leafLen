package com.example.leaflen.core.common

import java.text.Normalizer

private val marks = Regex("\\p{Mn}+")

/** Khoá tìm kiếm: gõ "luoi ho" vẫn ra "Lưỡi hổ" — bỏ dấu, đ → d, chữ thường, bỏ khoảng trắng hai đầu. */
fun String.searchKey(): String =
    Normalizer.normalize(trim().lowercase(), Normalizer.Form.NFD)
        .replace(marks, "")
        .replace('đ', 'd')
