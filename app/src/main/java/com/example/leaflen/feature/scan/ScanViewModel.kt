package com.example.leaflen.feature.scan

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.leaflen.domain.repository.ScanRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Chỉ tạo lần quét; nhận dạng và chẩn đoán chạy ở màn Kết quả. */
@HiltViewModel
class ScanViewModel @Inject constructor(
    private val scans: ScanRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<ScanUiState>(ScanUiState.Idle)
    val uiState: StateFlow<ScanUiState> = _uiState.asStateFlow()

    private val _created = Channel<Long>(Channel.BUFFERED)
    /** scanId vừa tạo, mỗi giá trị điều hướng sang màn Kết quả đúng một lần. */
    val created: Flow<Long> = _created.receiveAsFlow()

    fun onImagePicked(uri: Uri) {
        viewModelScope.launch {
            _uiState.value = ScanUiState.Saving
            runCatching { scans.createScan(uri) }
                .onSuccess {
                    _uiState.value = ScanUiState.Idle
                    _created.send(it)
                }
                .onFailure { _uiState.value = ScanUiState.Error }
        }
    }
}
