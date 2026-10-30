package com.example.leaflen.core.common

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

suspend fun Uri.copyToCache(
    context: Context,
    name: String = "scan_${System.currentTimeMillis()}.jpg"
): File = withContext(Dispatchers.IO) {
    val file = File(context.cacheDir, name)
    context.contentResolver.openInputStream(this@copyToCache)?.use { input ->
        file.outputStream().use { output -> input.copyTo(output) }
    } ?: error("Không đọc được ảnh đã chọn")
    file
}