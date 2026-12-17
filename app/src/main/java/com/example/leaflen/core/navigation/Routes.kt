package com.example.leaflen.core.navigation

import kotlinx.serialization.Serializable

@Serializable data object SplashRoute
@Serializable data object OnboardingRoute
@Serializable data object HomeRoute
@Serializable data object ScanRoute
@Serializable data object GardenRoute
@Serializable data object HistoryRoute
@Serializable data object CatalogRoute
@Serializable data object NotificationsRoute

/** @param retry tra lại loài ngay khi mở (nút "Thử lại" ở Lịch sử, planv4 9.15) */
@Serializable data class ResultRoute(val scanId: Long, val retry: Boolean = false)
@Serializable data class PlantDetailRoute(val scientificName: String)
@Serializable data class GardenPlantRoute(val myPlantId: Long)
/** @param scrollToBadges mở từ hộp chúc mừng: cuộn tới lưới huy hiệu */
@Serializable data class ProgressRoute(val scrollToBadges: Boolean = false)
