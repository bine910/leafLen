package com.example.leaflen.core.common

sealed interface ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>
    data class Error(val type: ErrorType, val detail: String? = null) : ApiResult<Nothing>
}
enum class ErrorType {
    NO_NETWORK,
    QUOTA_EXCEEDED,
    UNAUTHORIZED,
    SERVER,
    /** Pl@ntNet không trả lời trong thời hạn (planv4 9.31). */
    TIMEOUT,
    /** Pl@ntNet không nhận ra loài nào trong ảnh (HTTP 404 hoặc danh sách rỗng). */
    NOT_FOUND,
    UNKNOWN
}
