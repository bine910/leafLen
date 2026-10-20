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
    UNKNOWN
}