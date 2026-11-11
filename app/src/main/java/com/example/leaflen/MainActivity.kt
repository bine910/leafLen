package com.example.leaflen

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.leaflen.ui.theme.LeafLenTheme
import dagger.hilt.android.AndroidEntryPoint
import com.example.leaflen.core.navigation.LeafLensApp
import com.example.leaflen.domain.repository.SettingsRepository
import javax.inject.Inject


@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var settings: SettingsRepository

    /** Cây cần mở khi bấm thông báo nhắc tưới; màn đã mở xong thì đặt về null. */
    private var openPlant by mutableStateOf<Long?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Chỉ đọc lần đầu: xoay màn hình tạo lại Activity với cùng intent, không mở lại lần nữa
        if (savedInstanceState == null) openPlant = intent.plantToOpen()
        // App chỉ có theme sáng: ép icon thanh hệ thống màu tối, kể cả khi máy bật dark mode
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        // Mở từ thông báo nhắc tưới thì vào thẳng cây, không chặn bằng Onboarding
        val startOnboarding = !settings.isOnboardingDone() && openPlant == null
        setContent {
            LeafLenTheme {
                LeafLensApp(openPlant = openPlant, onPlantOpened = { openPlant = null }, startOnboarding = startOnboarding)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intent.plantToOpen()?.let { openPlant = it }
    }

    private fun Intent.plantToOpen(): Long? =
        getLongExtra(EXTRA_OPEN_PLANT, -1).takeIf { it >= 0 }

    companion object {
        const val EXTRA_OPEN_PLANT = "openPlant"
    }
}


