package com.example.leaflen.core.navigation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.compose.runtime.getValue
import com.example.leaflen.feature.badges.BadgeCelebration
import com.example.leaflen.feature.catalog.CatalogScreen
import com.example.leaflen.feature.garden.GardenPlantScreen
import com.example.leaflen.feature.garden.GardenScreen
import com.example.leaflen.feature.history.HistoryScreen
import com.example.leaflen.feature.home.HomeScreen
import com.example.leaflen.feature.notifications.NotificationsScreen
import com.example.leaflen.feature.onboarding.OnboardingScreen
import kotlin.reflect.KClass
import androidx.navigation.NavDestination.Companion.hierarchy
import com.example.leaflen.feature.plantdetail.PlantDetailScreen
import com.example.leaflen.feature.progress.ProgressScreen
import com.example.leaflen.feature.result.ResultScreen
import com.example.leaflen.feature.scan.ScanScreen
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
fun LeafLensApp(
    openPlant: Long? = null,
    onPlantOpened: () -> Unit = {},
    startOnboarding: Boolean = false,
    navController: NavHostController = rememberNavController()
) {
    // Bấm thông báo nhắc tưới: mở thẳng cây đó, nút Back về màn đang đứng (hoặc Trang chủ)
    LaunchedEffect(openPlant) {
        if (openPlant != null) {
            navController.navigate(GardenPlantRoute(openPlant)) { launchSingleTop = true }
            onPlantOpened()
        }
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    // Bottom nav chỉ ở 4 tab; Scan, Kết quả, Chi tiết là màn con toàn trang như thiết kế (planv4 9.33)
    // Chưa dựng xong đồ thị (currentDestination null): khởi đầu ở Onboarding thì đừng nháy bottom nav
    val onTab = if (currentDestination == null) !startOnboarding
    else tabs.any { tab -> currentDestination.hierarchy.any { it.hasRoute(tab.routeClass) } }

    Scaffold(
        // Chỉ chừa chỗ cho bottom nav; inset thanh hệ thống để từng màn tự lo, để màn camera
        // vẽ nền tối tràn dưới thanh trạng thái được
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            if (onTab) Column {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                NavigationBar {
                    tabs.forEach { tab ->
                        val selected = currentDestination
                            ?.hierarchy?.any { it.hasRoute(tab.routeClass) } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = { navController.navigateToTab(tab.route) },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->

        NavHost(
            navController = navController,
            startDestination = if (startOnboarding) OnboardingRoute else HomeRoute,
            // consumeWindowInsets: Scaffold riêng của từng màn không cộng thêm inset thanh hệ thống lần nữa
            modifier = Modifier
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
        ) {
            composable<HomeRoute> {
                HomeScreen(
                    onScan = { navController.navigate(ScanRoute) },
                    onGarden = { navController.navigateToTab(GardenRoute) },
                    onPlant = { id -> navController.navigate(GardenPlantRoute(id)) },
                    onNotifications = { navController.navigate(NotificationsRoute) },
                    onProgress = { navController.navigate(ProgressRoute()) }
                )
            }
            composable<ProgressRoute> {
                ProgressScreen(
                    onBack = { navController.popBackStack() },
                    onPlant = { id -> navController.navigate(GardenPlantRoute(id)) }
                )
            }
            composable<NotificationsRoute> {
                NotificationsScreen(
                    onBack = { navController.popBackStack() },
                    onPlant = { id -> navController.navigate(GardenPlantRoute(id)) }
                )
            }
            composable<GardenRoute> {
                GardenScreen(
                    onPlantClick = { id -> navController.navigate(GardenPlantRoute(id)) },
                    onScan = { navController.navigate(ScanRoute) },
                    onCatalog = { navController.navigateToTab(CatalogRoute) }
                )
            }
            composable<HistoryRoute> {
                HistoryScreen(
                    onOpen = { scanId -> navController.navigate(ResultRoute(scanId)) },
                    onRetry = { scanId -> navController.navigate(ResultRoute(scanId, retry = true)) },
                    onScan = { navController.navigate(ScanRoute) }
                )
            }
            composable<CatalogRoute> {
                CatalogScreen(
                    onPlant = { name -> navController.navigate(PlantDetailRoute(name)) },
                    onScan = { navController.navigate(ScanRoute) }
                )
            }
            composable<OnboardingRoute> {
                OnboardingScreen(
                    onDone = {
                        navController.navigate(HomeRoute) { popUpTo<OnboardingRoute> { inclusive = true } }
                    }
                )
            }

            composable<ScanRoute> {
                ScanScreen(
                    onBack = { navController.popBackStack() },
                    onScanCreated = { scanId -> navController.navigate(ResultRoute(scanId)) }
                )
            }
            composable<ResultRoute> {
                ResultScreen(
                    onBack = { navController.popBackStack() },
                    onRetake = {
                        navController.navigate(ScanRoute) {
                            popUpTo<ResultRoute> { inclusive = true }
                            launchSingleTop = true
                        }
                    },
                    onPlantDetail = { name -> navController.navigate(PlantDetailRoute(name)) }
                )
            }
            composable<GardenPlantRoute> {
                GardenPlantScreen(
                    onBack = { navController.popBackStack() },
                    onSpeciesClick = { name -> navController.navigate(PlantDetailRoute(name)) }
                )
            }
            composable<PlantDetailRoute> {
                PlantDetailScreen(
                    onBack = { navController.popBackStack() },
                    onPlantClick = { name -> navController.navigate(PlantDetailRoute(name)) }
                )
            }
        }

        // Hộp chúc mừng huy hiệu nằm trên mọi màn; đang Onboarding thì chờ xong mới báo
        val inOnboarding = currentDestination?.hasRoute(OnboardingRoute::class) ?: startOnboarding
        if (!inOnboarding) {
            BadgeCelebration(onOpenBadges = { navController.navigate(ProgressRoute(scrollToBadges = true)) })
        }
    }
}

/** Chuyển tab như bottom nav: giữ trạng thái từng tab, không chồng nhiều bản của cùng một tab. */
private fun NavHostController.navigateToTab(route: Any) {
    navigate(route) {
        popUpTo(HomeRoute) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
