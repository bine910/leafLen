package com.example.leaflen.core.navigation

import kotlinx.serialization.Serializable

@Serializable data object SplashRoute
@Serializable data object OnboardingRoute
@Serializable data object HomeRoute
@Serializable data object ScanRoute
@Serializable data object GardenRoute
@Serializable data object HistoryRoute
@Serializable data object CatalogRoute

@Serializable data class ResultRoute(val scanId: Long)
@Serializable data class PlantDetailRoute(val scientificName: String)
@Serializable data class GardenPlantRoute(val myPlantId: Long)
