package com.example.leaflen

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.example.leaflen.ui.theme.LeafLenTheme
import dagger.hilt.android.AndroidEntryPoint
import com.example.leaflen.core.navigation.LeafLensApp
import com.example.leaflen.BuildConfig
import android.util.Log



@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState,)
        enableEdgeToEdge()
        Log.d("LeafLens", "API key length = ${BuildConfig.PLANTNET_API_KEY.length}")
        setContent {
            LeafLenTheme {
                LeafLensApp()
                }
            }
        }
    }


