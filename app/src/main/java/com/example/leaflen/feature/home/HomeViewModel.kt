package com.example.leaflen.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.leaflen.domain.model.Plant
import com.example.leaflen.domain.repository.PlantRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.random.Random

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val plantRepository: PlantRepository
) : ViewModel()
{
    val uiState: StateFlow<HomeUiState> = plantRepository.observeCachedPlants()
        .map { plants -> HomeUiState(isLoading = false, plants = plants) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = HomeUiState(isLoading = true)
        )
    fun addSamplePlants() {
        viewModelScope.launch {
        val n= Random.nextInt(1000)
            plantRepository.cachePlant(
                Plant(
                    scientificName = "Sample Plant $n",
                    commonNames = listOf("Cây thử $n"),
                    family = "DemoCase"
                )
            )
        }
    }
}
