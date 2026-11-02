package com.example.leaflen.data.ml

import android.graphics.Bitmap
import android.graphics.Color
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class DiseaseClassifierTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val classifier = DiseaseClassifier(instrumentation.targetContext, Json)

    /** Ảnh lá PlantVillage có nhãn biết trước, ở đầu / giữa / cuối classes.json (index 7, 30, 47). */
    private fun leaf(label: String): File {
        val file = File(instrumentation.targetContext.cacheDir, "$label.jpg")
        instrumentation.context.assets.open("leaves/$label.jpg").use { input ->
            file.outputStream().use { input.copyTo(it) }
        }
        return file
    }

    // Bước 3 (planv4 2.2): index trả về phải trỏ đúng nhãn
    @Test
    fun knownLeavesMapToTheirLabels() = runBlocking {
        for (label in listOf("apple_cedar_apple_rust", "potato_early_blight", "tomato_late_blight")) {
            val top = classifier.classify(leaf(label))
            println("LeafLensTest $label -> $top")
            assertEquals(label, top.first().label)
            assertTrue("$label: ${top.first().score}", top.first().score >= 0.5f)
        }
    }

    @Test
    fun scoresAreSortedSoftmax() = runBlocking {
        val all = classifier.classify(leaf("potato_early_blight"), topK = DiseaseClassifier.NUM_CLASSES)
        assertEquals(DiseaseClassifier.NUM_CLASSES, all.size)
        assertEquals(1f, all.sumOf { it.score.toDouble() }.toFloat(), 0.01f)
        assertTrue(all.zipWithNext().all { (a, b) -> a.score >= b.score })
    }

    /**
     * Ảnh dọc 400×800: 1/4 trên đỏ, 1/2 giữa xanh lá, 1/4 dưới xanh dương.
     * Scale đúng (cạnh ngắn → 256, giữ tỷ lệ) rồi crop tâm 224 chỉ còn dải xanh lá.
     * Nếu ép vuông 256×256 (bẫy 2) thì vùng crop dính cả đỏ và xanh dương.
     */
    @Test
    fun preprocessingKeepsAspectRatioAndRawPixelRange() {
        val bitmap = Bitmap.createBitmap(400, 800, Bitmap.Config.ARGB_8888)
        for (y in 0 until 800) {
            val color = when {
                y < 200 -> Color.RED
                y < 600 -> Color.GREEN
                else -> Color.BLUE
            }
            for (x in 0 until 400) bitmap.setPixel(x, y, color)
        }

        val buffer = LeafImagePreprocessor.toInputBuffer(bitmap).asFloatBuffer()
        assertEquals(3 * 224 * 224, buffer.remaining())
        val values = FloatArray(buffer.remaining()).also { buffer.get(it) }
        for (i in values.indices step 3) {
            // Bẫy 1: giá trị thô [0, 255], không phải [0, 1]
            assertEquals("R tại $i", 0f, values[i], 0.5f)
            assertEquals("G tại $i", 255f, values[i + 1], 0.5f)
            assertEquals("B tại $i", 0f, values[i + 2], 0.5f)
        }
    }
}
