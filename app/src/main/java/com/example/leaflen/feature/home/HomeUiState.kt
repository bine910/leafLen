package com.example.leaflen.feature.home
import com.example.leaflen.domain.model.Plant

    data class HomeUiState(
        val isLoading: Boolean = true,
        val plants: List<Plant> = emptyList()
    )
