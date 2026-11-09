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
suspend fun Uri.copyToScans(context: Context): File = copyInto(newScanFile(context), context)

fun newScanFile(context: Context): File =
    File(File(context.filesDir, "scans").apply { mkdirs() }, "scan_${System.currentTimeMillis()}.jpg")

/** Ảnh nhật ký của cây trong vườn, ở filesDir/garden — cùng lý do với ảnh quét. */
suspend fun Uri.copyToGarden(context: Context): File = copyInto(gardenDir(context).let {
    File(it, "garden_${System.currentTimeMillis()}.jpg")
}, context)

fun gardenDir(context: Context): File = File(context.filesDir, "garden").apply { mkdirs() }

private suspend fun Uri.copyInto(file: File, context: Context): File = withContext(Dispatchers.IO) {
    context.contentResolver.openInputStream(this@copyInto)?.use { input ->
        file.outputStream().use { output -> input.copyTo(output) }
    } ?: error("Không đọc được ảnh đã chọn")
    file
}
