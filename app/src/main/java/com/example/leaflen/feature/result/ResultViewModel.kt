package com.example.leaflen.feature.result

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.leaflen.core.common.ApiResult
import com.example.leaflen.core.common.ErrorType
import com.example.leaflen.domain.diagnosis.DiagnosisPolicy
import com.example.leaflen.domain.model.Diagnosis
import com.example.leaflen.domain.model.DiseaseInfo
import com.example.leaflen.domain.model.Plant
import com.example.leaflen.domain.model.ScanRecord
import com.example.leaflen.domain.repository.DiseaseDetector
import com.example.leaflen.domain.repository.PlantRepository
import com.example.leaflen.domain.repository.ScanRepository
import com.example.leaflen.domain.repository.SpeciesMatcher
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import javax.inject.Inject

/**
 * Luồng một lần quét (planv4 2.5): Pl@ntNet và mô hình bệnh chạy song song,
 * kết quả bệnh giữ lại tới khi có loài rồi mới qua gate F1.8.
 * Mọi kết quả thô lưu vào scan_history; mở lại lần quét cũ không gọi lại API.
 */
@HiltViewModel
class ResultViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val scans: ScanRepository,
    private val plants: PlantRepository,
    private val detector: DiseaseDetector,
    private val matcher: SpeciesMatcher
) : ViewModel() {

    private val scanId: Long = checkNotNull(savedStateHandle["scanId"]) { "Thiếu scanId" }

    private val _uiState = MutableStateFlow<ResultUiState>(ResultUiState.NotFound)
    val uiState: StateFlow<ResultUiState> = _uiState.asStateFlow()

    private val _messages = Channel<String>(Channel.BUFFERED)
    /** Thông báo một lần cho snackbar. */
    val messages: Flow<String> = _messages.receiveAsFlow()

    private var modelPlants: List<Plant> = emptyList()
    private var diseases: Map<String, DiseaseInfo> = emptyMap()

    init {
        viewModelScope.launch {
            modelPlants = matcher.modelPlants()
            diseases = matcher.diseases()
            analyze(retrySpecies = false)
        }
    }

    fun retry() {
        viewModelScope.launch { analyze(retrySpecies = true) }
    }

    fun selectSpecies(index: Int) {
        viewModelScope.launch {
            scans.selectSpecies(scanId, index)
            render()
        }
    }

    /** Trả lời hộp "Lá này có phải của X?" (05c). */
    fun confirm(confirmed: Boolean) {
        viewModelScope.launch {
            scans.setConfirmation(scanId, confirmed)
            render()
        }
    }

    fun addToGarden() {
        val state = _uiState.value as? ResultUiState.Ready ?: return
        if (state.inGarden) return
        viewModelScope.launch {
            when (val species = state.species) {
                is SpeciesSection.Found -> {
                    // Khớp seed thì dùng tên seed (nối được plant_care), không thì tên Pl@ntNet đã cache
                    val plant = species.lookup.seedPlant ?: species.match.plant
                    scans.addToGarden(scanId, plant.scientificName, plant.vietnameseName ?: plant.displayName)
                }
                // Lưu tạm: điền loài sau khi thử lại thành công (planv4 9.15)
                is SpeciesSection.Failed -> scans.addToGarden(scanId, null, UNKNOWN_NICKNAME)
            }
            _uiState.value = state.copy(inGarden = true)
            _messages.send(ADDED_MESSAGE)
        }
    }

    private suspend fun analyze(retrySpecies: Boolean) {
        val scan = scans.get(scanId) ?: run { _uiState.value = ResultUiState.NotFound; return }
        _uiState.value = ResultUiState.Loading(scan.imagePath, scan.scannedAt)
        val image = File(scan.imagePath)

        coroutineScope {
            val disease = async {
                if (scan.disease == null) scans.saveDisease(scanId, detector.classify(image))
            }
            val species = async {
                if (retrySpecies || (scan.species == null && scan.speciesError == null)) identify(image)
            }
            disease.await()
            species.await()
        }
        render()
    }

    private suspend fun identify(image: File) {
        when (val result = withTimeoutOrNull(SPECIES_TIMEOUT_MS) { plants.identifySpecies(image) }) {
            null -> scans.saveSpeciesError(scanId, ErrorType.TIMEOUT)
            is ApiResult.Success -> scans.saveSpecies(scanId, result.data)
            is ApiResult.Error -> scans.saveSpeciesError(scanId, result.type)
        }
    }

    private suspend fun render() {
        val scan = scans.get(scanId) ?: return
        val prediction = scan.disease ?: return
        val matches = scan.species

        val species: SpeciesSection
        val gate: DiagnosisPolicy.Gate
        if (!matches.isNullOrEmpty()) {
            val selected = scan.selectedSpecies.coerceIn(matches.indices)
            val lookup = matcher.lookup(matches[selected].plant)
            species = SpeciesSection.Found(matches, selected, lookup)
            // Người dùng tự chọn loài khác: đó là xác nhận, không xét điểm Pl@ntNet nữa
            val score = if (selected == 0) matches[0].score else 1f
            gate = DiagnosisPolicy.gate(lookup, score)
        } else {
            species = SpeciesSection.Failed(scan.speciesError ?: ErrorType.UNKNOWN)
            gate = DiagnosisPolicy.Gate.NeedsConfirmation
        }

        val diagnosis = DiagnosisPolicy.diagnose(prediction, gate, modelPlants, diseases).applyConfirmation(scan)
        _uiState.value = ResultUiState.Ready(
            photoPath = scan.imagePath,
            scannedAt = scan.scannedAt,
            species = species,
            diagnosis = diagnosis,
            inGarden = scans.isInGarden(scanId)
        )
    }

    private fun Diagnosis.applyConfirmation(scan: ScanRecord): Diagnosis =
        if (this !is Diagnosis.Unverified) this
        else when (scan.confirmation) {
            true -> ifConfirmed
            false -> Diagnosis.Unsupported
            null -> this
        }

    companion object {
        /** Quá thời hạn thì sang 05c (planv4 9.31). */
        const val SPECIES_TIMEOUT_MS = 20_000L
        const val UNKNOWN_NICKNAME = "Cây chưa rõ tên"
        const val ADDED_MESSAGE = "Đã thêm vào vườn"
    }
}
