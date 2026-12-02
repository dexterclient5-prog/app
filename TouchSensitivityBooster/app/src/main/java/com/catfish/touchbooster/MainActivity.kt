package com.catfish.touchbooster

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import com.catfish.touchbooster.system.TouchTuningManager
import com.catfish.touchbooster.ui.MainScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val tuningManager = TouchTuningManager(applicationContext)

        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                MainScreen(tuningManager = tuningManager)
            }
        }
    }
}
