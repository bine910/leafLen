package com.example.leaflen.feature.scan

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.leaflen.core.common.ApiResult
import com.example.leaflen.core.common.ErrorType
import com.example.leaflen.core.common.copyToCache
import com.example.leaflen.domain.repository.PlantRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ScanViewModel @Inject constructor(
    private val plantRepository: PlantRepository,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _uiState = MutableStateFlow<ScanUiState>(ScanUiState.Idle)
    val uiState: StateFlow<ScanUiState> = _uiState.asStateFlow()

    fun identify(uri: Uri) {
        viewModelScope.launch {
            _uiState.value = ScanUiState.Loading
            try {
                val file = uri.copyToCache(context)
                when (val result = plantRepository.identifySpecies(file)) {
                    is ApiResult.Success ->
                        _uiState.value = ScanUiState.Success(file.absolutePath, result.data)
                    is ApiResult.Error ->
                        _uiState.value = ScanUiState.Error(result.type)
                }
            } catch (e: Exception) {
                _uiState.value = ScanUiState.Error(ErrorType.UNKNOWN)
            }
        }
    }

    fun reset() {
        _uiState.value = ScanUiState.Idle
    }
}