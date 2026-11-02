package com.example.leaflen.data.ml

import android.content.Context
import android.util.Log
import com.example.leaflen.domain.model.LabelScore
import com.example.leaflen.domain.repository.DiseaseDetector
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import org.tensorflow.lite.DataType
import org.tensorflow.lite.Interpreter
import java.io.File
import java.io.FileInputStream
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Chẩn đoán bệnh on-device bằng plantulus-doctor (54 lớp, 19 loài).
 * Kết quả CHƯA được gate theo loài: chỉ hiển thị sau khi qua F1.8 (planv4 2.3–2.5).
 */
@Singleton
class DiseaseClassifier @Inject constructor(
    @ApplicationContext private val context: Context,
    private val json: Json
) : DiseaseDetector {
    // Interpreter không thread-safe
    private val mutex = Mutex()
    private var model: LoadedModel? = null

    private class LoadedModel(val interpreter: Interpreter, val labels: List<String>)

    /** Trả về [topK] nhãn xác suất cao nhất, giảm dần. */
    override suspend fun classify(image: File, topK: Int): List<LabelScore> = withContext(Dispatchers.Default) {
        val startedAt = System.nanoTime()
        val input = LeafImagePreprocessor.toInputBuffer(image)
        mutex.withLock {
            val loaded = model ?: load().also { model = it }
            val output = Array(1) { FloatArray(loaded.labels.size) }
            loaded.interpreter.run(input, output)
            output[0].withIndex()
                .sortedByDescending { it.value }
                .take(topK)
                .map { LabelScore(loaded.labels[it.index], it.value) }
                .also { Log.d(TAG, "TFLite ${(System.nanoTime() - startedAt) / 1_000_000} ms (gồm tiền xử lý)") }
        }
    }

    private fun load(): LoadedModel {
        val labels = context.assets.open(LABELS).bufferedReader()
            .use { json.decodeFromString<List<String>>(it.readText()) }
        val interpreter = Interpreter(mapModel(), Interpreter.Options().setNumThreads(4))

        // Kiểm chứng bước 1–2 (planv4 2.2): lệch là nhãn sai âm thầm, nên dừng hẳn thay vì chạy tiếp
        val inShape = interpreter.getInputTensor(0).shape()
        val outShape = interpreter.getOutputTensor(0).shape()
        check(interpreter.getInputTensor(0).dataType() == DataType.FLOAT32 &&
                inShape.contentEquals(intArrayOf(1, INPUT, INPUT, 3))) {
            "Input mô hình ${inShape.contentToString()} khác [1, 224, 224, 3] float32"
        }
        check(outShape.contentEquals(intArrayOf(1, NUM_CLASSES)) && labels.size == NUM_CLASSES) {
            "Output ${outShape.contentToString()} / ${labels.size} nhãn khác [1, $NUM_CLASSES]"
        }
        return LoadedModel(interpreter, labels)
    }

    // Cần noCompress "tflite" trong build.gradle.kts, nếu không openFd sẽ lỗi
    private fun mapModel(): MappedByteBuffer = context.assets.openFd(MODEL).use { fd ->
        FileInputStream(fd.fileDescriptor).channel.use { channel ->
            channel.map(FileChannel.MapMode.READ_ONLY, fd.startOffset, fd.declaredLength)
        }
    }

    companion object {
        const val MODEL = "plantulus_doctor_fp16.tflite"
        const val LABELS = "classes.json"
        const val NUM_CLASSES = 54
        private const val INPUT = LeafImagePreprocessor.INPUT_SIZE
        private const val TAG = "LeafLensScan"
    }
}
