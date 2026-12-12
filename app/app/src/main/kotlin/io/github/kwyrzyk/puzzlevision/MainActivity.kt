package io.github.kwyrzyk.puzzlevision

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import io.github.kwyrzyk.puzzlevision.ui.navigation.AppNavigation
import io.github.kwyrzyk.puzzlevision.ui.theme.DisMissTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DisMissTheme { AppNavigation() }
        }
    }
}
