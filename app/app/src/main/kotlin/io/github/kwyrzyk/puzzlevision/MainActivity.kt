package io.github.kwyrzyk.puzzlevision

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import io.github.kwyrzyk.puzzlevision.ui.navigation.AppNavigation
import io.github.kwyrzyk.puzzlevision.ui.theme.DisMissTheme

private const val SYSTEM_SPLASH_FADE_MILLIS = 300L

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // Fades the system splash into the app's own animated splash instead of cutting to it.
        installSplashScreen().setOnExitAnimationListener { splash ->
            splash.view.animate()
                .alpha(0f)
                .setDuration(SYSTEM_SPLASH_FADE_MILLIS)
                .withEndAction(splash::remove)
                .start()
        }
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DisMissTheme { AppNavigation() }
        }
    }
}
