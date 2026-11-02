package com.example.leaflen.data.ml

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Tiền xử lý đúng preprocessing.json của plantulus-doctor (planv4 2.2):
 * xoay theo EXIF → cạnh ngắn về 256 → centre-crop 224×224 → float32 RGB trong [0, 255].
 */
object LeafImagePreprocessor {

    const val SHORT_SIDE = 256
    const val INPUT_SIZE = 224

    fun toInputBuffer(image: File): ByteBuffer = toInputBuffer(decodeOriented(image))

    fun toInputBuffer(bitmap: Bitmap): ByteBuffer {
        // Bẫy 2: scale theo cạnh ngắn giữ tỷ lệ, không ép vuông
        val scale = SHORT_SIDE.toFloat() / min(bitmap.width, bitmap.height)
        val scaled = Bitmap.createScaledBitmap(
            bitmap,
            (bitmap.width * scale).roundToInt(),
            (bitmap.height * scale).roundToInt(),
            true // bilinear
        )
        // Crop 256 rồi crop 224 cùng tâm tương đương crop thẳng 224 từ tâm
        val left = (scaled.width - INPUT_SIZE) / 2
        val top = (scaled.height - INPUT_SIZE) / 2
        val pixels = IntArray(INPUT_SIZE * INPUT_SIZE)
        scaled.getPixels(pixels, 0, INPUT_SIZE, left, top, INPUT_SIZE, INPUT_SIZE)
        if (scaled !== bitmap) scaled.recycle()

        val buffer = ByteBuffer.allocateDirect(4 * 3 * INPUT_SIZE * INPUT_SIZE).order(ByteOrder.nativeOrder())
        for (p in pixels) {
            // Bẫy 1: KHÔNG chia 255, mô hình tự normalize bên trong
            buffer.putFloat(((p shr 16) and 0xFF).toFloat())
            buffer.putFloat(((p shr 8) and 0xFF).toFloat())
            buffer.putFloat((p and 0xFF).toFloat())
        }
        buffer.rewind()
        return buffer
    }

    /** Giải mã với inSampleSize vừa đủ giữ cạnh ngắn ≥ 256 (tránh ảnh 12MP chiếm bộ nhớ), rồi xoay theo EXIF. */
    fun decodeOriented(image: File): Bitmap {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(image.path, bounds)
        require(bounds.outWidth > 0 && bounds.outHeight > 0) { "Không đọc được ảnh: ${image.name}" }

        var sample = 1
        while (min(bounds.outWidth, bounds.outHeight) / (sample * 2) >= SHORT_SIDE) sample *= 2
        val bitmap = BitmapFactory.decodeFile(image.path, BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }) ?: error("Không giải mã được ảnh: ${image.name}")

        val matrix = exifMatrix(ExifInterface(image.path).getAttributeInt(
            ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL
        )) ?: return bitmap
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
            .also { if (it !== bitmap) bitmap.recycle() }
    }

    private fun exifMatrix(orientation: Int): Matrix? = when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90 -> Matrix().apply { postRotate(90f) }
        ExifInterface.ORIENTATION_ROTATE_180 -> Matrix().apply { postRotate(180f) }
        ExifInterface.ORIENTATION_ROTATE_270 -> Matrix().apply { postRotate(270f) }
        ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> Matrix().apply { postScale(-1f, 1f) }
        ExifInterface.ORIENTATION_FLIP_VERTICAL -> Matrix().apply { postScale(1f, -1f) }
        ExifInterface.ORIENTATION_TRANSPOSE -> Matrix().apply { postRotate(90f); postScale(-1f, 1f) }
        ExifInterface.ORIENTATION_TRANSVERSE -> Matrix().apply { postRotate(270f); postScale(-1f, 1f) }
        else -> null
    }
}
