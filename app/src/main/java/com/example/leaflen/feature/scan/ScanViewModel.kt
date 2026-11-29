package com.example.leaflen.feature.scan

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.leaflen.domain.repository.QuotaRepository
import com.example.leaflen.domain.repository.ScanRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

/** Chỉ tạo lần quét; nhận dạng và chẩn đoán chạy ở màn Kết quả. */
@HiltViewModel
class ScanViewModel @Inject constructor(
    private val scans: ScanRepository,
    quota: QuotaRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<ScanUiState>(ScanUiState.Idle)
    val uiState: StateFlow<ScanUiState> = _uiState.asStateFlow()

    val remainingQuota: StateFlow<Int?> =
        quota.remainingToday.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _created = Channel<Long>(Channel.BUFFERED)
    /** scanId vừa tạo, mỗi giá trị điều hướng sang màn Kết quả đúng một lần. */
    val created: Flow<Long> = _created.receiveAsFlow()

    /** File camera sẽ ghi ảnh vào; gọi ngay trước khi chụp. */
    fun captureTarget(): File {
        _uiState.value = ScanUiState.Busy
        return scans.newImageFile()
    }

    fun onPhotoCaptured(file: File) = create(SAVE_ERROR) { scans.createScan(file) }

    fun onCaptureFailed() {
        _uiState.value = ScanUiState.Error(CAPTURE_ERROR)
    }

    fun onImagePicked(uri: Uri) {
        _uiState.value = ScanUiState.Busy
        create(GALLERY_ERROR) { scans.createScan(uri) }
    }

    private fun create(errorMessage: String, block: suspend () -> Long) {
        viewModelScope.launch {
            runCatching { block() }
                .onSuccess {
                    _uiState.value = ScanUiState.Idle
                    _created.send(it)
                }
                .onFailure { _uiState.value = ScanUiState.Error(errorMessage) }
        }
    }

    private companion object {
        const val CAPTURE_ERROR = "Không chụp được ảnh. Thử lại."
        const val SAVE_ERROR = "Không lưu được ảnh. Thử lại."
        const val GALLERY_ERROR = "Không đọc được ảnh. Thử ảnh khác."
    }
}
