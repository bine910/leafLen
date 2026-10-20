package com.example.leaflen

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.leaflen.ui.theme.LeafLenTheme
import dagger.hilt.android.AndroidEntryPoint
import com.example.leaflen.core.navigation.LeafLensApp


@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LeafLenTheme {
                LeafLensApp()
            }
        }
    }
}


