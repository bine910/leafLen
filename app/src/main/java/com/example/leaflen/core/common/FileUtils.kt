package com.example.leaflen.core.common

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Chép ảnh người dùng chọn vào filesDir/scans: Lịch sử và Vườn cần ảnh gốc lâu dài,
 * còn cacheDir có thể bị hệ thống xoá bất cứ lúc nào (planv4 9.29).
 */
suspend fun Uri.copyToScans(context: Context): File = withContext(Dispatchers.IO) {
    val file = newScanFile(context)
    context.contentResolver.openInputStream(this@copyToScans)?.use { input ->
        file.outputStream().use { output -> input.copyTo(output) }
    } ?: error("Không đọc được ảnh đã chọn")
    file
}

fun newScanFile(context: Context): File =
    File(File(context.filesDir, "scans").apply { mkdirs() }, "scan_${System.currentTimeMillis()}.jpg")
