package com.example.leaflen.core.common

import java.text.Normalizer

/** Khoá đối chiếu tên khoa học — phải giống hệt normalize_key trong docs/build_seed.py. */
object ScientificName {

    // Python 3 hiểu \s và \b theo Unicode. Không dùng cờ (?U): JVM có nhưng regex ICU của Android
    // ném lỗi lúc khởi tạo. Viết rõ lớp ký tự để hai engine cho cùng kết quả.
    private val WHITESPACE =
        Regex("[\\s\\u001C-\\u001F\\u0085\\u00A0\\u1680\\u2000-\\u200A\\u2028\\u2029\\u202F\\u205F\\u3000]+")
    private val HYBRID_X = Regex("(?<![\\p{L}\\p{N}_])x(?![\\p{L}\\p{N}_])")

    fun normalize(name: String): String {
        val hybrid = Normalizer.normalize(name.replace('×', 'x').replace('✕', 'x'), Normalizer.Form.NFC)
            .replace(WHITESPACE, " ")
            .trim()
            .lowercase()
        return hybrid.replace(HYBRID_X, "").replace(WHITESPACE, " ").trim()
    }
}
