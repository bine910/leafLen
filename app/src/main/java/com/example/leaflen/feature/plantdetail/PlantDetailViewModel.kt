package com.example.leaflen.feature.plantdetail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.leaflen.domain.repository.FavoriteRepository
import com.example.leaflen.domain.repository.GardenRepository
import com.example.leaflen.domain.repository.PlantRepository
import com.example.leaflen.domain.repository.SpeciesMatcher
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PlantDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val plants: PlantRepository,
    private val matcher: SpeciesMatcher,
    private val garden: GardenRepository,
    private val favorites: FavoriteRepository
) : ViewModel() {

    private val scientificName: String =
        checkNotNull(savedStateHandle["scientificName"]) { "Thiếu scientificName" }

    private val _uiState = MutableStateFlow<PlantDetailUiState>(PlantDetailUiState.Loading)
    val uiState: StateFlow<PlantDetailUiState> = _uiState.asStateFlow()

    private val _messages = Channel<String>(Channel.BUFFERED)
    /** Thông báo một lần cho snackbar. */
    val messages: Flow<String> = _messages.receiveAsFlow()

    init {
        viewModelScope.launch { load() }
    }

    private suspend fun load() {
        val plant = plants.getPlant(scientificName)
            ?: run { _uiState.value = PlantDetailUiState.NotFound; return }
        val lookup = matcher.lookup(plant)
        val diseases = lookup.seedPlant?.modelPrefix?.let { matcher.diseasesOf(it) }.orEmpty()
        val ready = PlantDetailUiState.Ready(plant, lookup, diseases)
        _uiState.value = ready

        val target = ready.gardenTarget.scientificName
        combine(garden.observeCount(target), favorites.observeIsFavorite(target), ::Pair).collect { (count, favorite) ->
            _uiState.update { (it as? PlantDetailUiState.Ready)?.copy(gardenCount = count, isFavorite = favorite) ?: it }
        }
    }

    /** Lưu theo cây seed khi khớp, cùng khoá với Danh mục; nút cập nhật theo Flow của bảng favorites. */
    fun toggleFavorite() {
        val state = _uiState.value as? PlantDetailUiState.Ready ?: return
        viewModelScope.launch {
            favorites.setFavorite(state.gardenTarget.scientificName, !state.isFavorite)
            _messages.send(if (state.isFavorite) UNFAVORITED_MESSAGE else FAVORITED_MESSAGE)
        }
    }

    /** Luôn thêm một chậu mới, kể cả khi loài đã có trong vườn. */
    fun addToGarden() {
        val state = _uiState.value as? PlantDetailUiState.Ready ?: return
        val target = state.gardenTarget
        viewModelScope.launch {
            garden.addPlant(target.scientificName, target.vietnameseName ?: target.displayName)
            _messages.send(ADDED_MESSAGE)
        }
    }

    companion object {
        const val ADDED_MESSAGE = "Đã thêm vào vườn"
        const val FAVORITED_MESSAGE = "Đã lưu vào Yêu thích"
        const val UNFAVORITED_MESSAGE = "Đã bỏ khỏi Yêu thích"
    }
}
