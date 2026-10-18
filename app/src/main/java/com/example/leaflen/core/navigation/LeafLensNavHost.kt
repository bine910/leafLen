package com.example.leaflen.core.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.compose.runtime.getValue
import com.example.leaflen.feature.home.HomeScreen
import kotlin.reflect.KClass
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.toRoute

private data class TabItem(
    val route: Any,
    val routeClass: KClass<*>,
    val label: String,
    val icon: ImageVector
)

private val tabs = listOf(
    TabItem(HomeRoute, HomeRoute::class, "Trang chủ", Icons.Default.Home),
    TabItem(GardenRoute, GardenRoute::class, "Vườn", Icons.Default.Spa),
    TabItem(HistoryRoute, HistoryRoute::class, "Lịch sử", Icons.Default.History),
    TabItem(CatalogRoute, CatalogRoute::class, "Danh mục", Icons.Default.List)
)

@Composable
fun LeafLensApp(navController: NavHostController = rememberNavController()) {

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    Scaffold(
        bottomBar = {
            NavigationBar {
                tabs.forEach { tab ->
                    val selected = currentDestination
                        ?.hierarchy?.any { it.hasRoute(tab.routeClass) } == true
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            navController.navigate(tab.route) {
                                popUpTo(HomeRoute) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label) }
                    )
                }
            }
        }
    ) { innerPadding ->

        NavHost(
            navController = navController,
            startDestination = HomeRoute,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable<HomeRoute> {
                HomeScreen(
                    onPlantClick = { name ->
                        navController.navigate(PlantDetailRoute(name))
                    },
                    onScanClick = { navController.navigate(ScanRoute) }
                )
            }
            composable<ScanRoute> { PlaceholderScreen("Chụp ảnh") }
            composable<GardenRoute> { PlaceholderScreen("Vườn của tôi") }
            composable<HistoryRoute> { PlaceholderScreen("Lịch sử scan") }
            composable<CatalogRoute> { PlaceholderScreen("Danh mục cây") }
            composable<OnboardingRoute> { PlaceholderScreen("Onboarding") }

            composable<ResultRoute> { entry ->
                val route = entry.toRoute<ResultRoute>()
                PlaceholderScreen("Kết quả — scanId=${route.scanId}")
            }
            composable<PlantDetailRoute> { entry ->
                val route = entry.toRoute<PlantDetailRoute>()
                PlaceholderScreen("Chi tiết — ${route.scientificName}")
            }
        }
    }
}