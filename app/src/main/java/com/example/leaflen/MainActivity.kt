package com.example.leaflen

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.leaflen.ui.theme.LeafLenTheme
import dagger.hilt.android.AndroidEntryPoint
import com.example.leaflen.core.navigation.LeafLensApp


@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // App chỉ có theme sáng: ép icon thanh hệ thống màu tối, kể cả khi máy bật dark mode
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        setContent {
            LeafLenTheme {
                LeafLensApp()
            }
        }
    }
}


