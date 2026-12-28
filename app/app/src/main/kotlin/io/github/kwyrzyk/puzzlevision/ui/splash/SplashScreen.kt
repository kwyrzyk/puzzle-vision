package io.github.kwyrzyk.puzzlevision.ui.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import io.github.kwyrzyk.puzzlevision.R
import io.github.kwyrzyk.puzzlevision.ui.theme.DisMissTheme
import io.github.kwyrzyk.puzzlevision.ui.theme.Palette
import io.github.kwyrzyk.puzzlevision.ui.theme.PlexMono
import io.github.kwyrzyk.puzzlevision.ui.theme.PlexSansCondensed
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** One step of the animation: from [startMillis] to [endMillis] after the screen appears. */
private class Step(val startMillis: Int, val endMillis: Int) {
    val progress = Animatable(0f)

    suspend fun play() {
        delay(startMillis.toLong())
        progress.animateTo(1f, tween(endMillis - startMillis))
    }
}

private const val HOLD_MILLIS = 400L

/** Size of the system splash icon without an icon background (Android 12+). */
private val SYSTEM_SPLASH_ICON = 288.dp

/** Bottom of the handle in the logo drawable, as a fraction of its size below the center. */
private const val LOGO_BOTTOM = 0.2f

/**
 * A red "Miss", then a white "Dis" slides out from behind it and the tagline appears. Plays once,
 * then calls [onFinished].
 */
@Composable
fun SplashScreen(onFinished: () -> Unit, modifier: Modifier = Modifier) {
    val dis = remember { Step(500, 1300) }
    val tagline = remember { Step(1100, 1550) }
    LaunchedEffect(Unit) {
        listOf(dis, tagline).map { launch { it.play() } }.forEach { it.join() }
        delay(HOLD_MILLIS)
        onFinished()
    }
    // Full window, no insets: the system splash centers its icon in the whole window.
    BoxWithConstraints(modifier.fillMaxSize()) {
        // Same size and place as the system splash icon, so the handover is invisible.
        Image(
            painterResource(R.drawable.ic_launcher_foreground),
            contentDescription = null,
            modifier = Modifier
                .align(Alignment.Center)
                .size(SYSTEM_SPLASH_ICON)
        )
        // The wordmark scales with the screen width, as a picture, not as readable text.
        val wordmark = with(LocalDensity.current) {
            TextStyle(
                fontFamily = PlexSansCondensed,
                fontWeight = FontWeight.Bold,
                fontSize = min(maxWidth * 0.15f, 72.dp).toSp()
            )
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(22.dp),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = maxHeight / 2 + SYSTEM_SPLASH_ICON * LOGO_BOTTOM + 22.dp)
                .padding(horizontal = 16.dp)
        ) {
            Row {
                Text(
                    stringResource(R.string.wordmark_dis),
                    color = Palette.Text,
                    style = wordmark,
                    softWrap = false,
                    modifier = Modifier.slideOutFromRight(dis.progress.value)
                )
                Text(
                    stringResource(R.string.wordmark_miss),
                    color = Palette.Mismatch,
                    style = wordmark
                )
            }
            Text(
                stringResource(R.string.tagline),
                color = Palette.TextSecondary,
                textAlign = TextAlign.Center,
                style = TextStyle(fontFamily = PlexMono, fontSize = 15.sp, letterSpacing = 0.3.sp),
                modifier = Modifier.alpha(tagline.progress.value)
            )
        }
    }
}

/** Takes [fraction] of the measured width and shows the right part of the content in it. */
private fun Modifier.slideOutFromRight(fraction: Float) = clipToBounds().layout { measurable, c ->
    val placeable = measurable.measure(c)
    val width = (placeable.width * fraction).roundToInt()
    layout(width, placeable.height) {
        placeable.place(width - placeable.width, 0)
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0E0F11, widthDp = 360, heightDp = 720)
@Composable
private fun SplashScreenPreview() {
    DisMissTheme { SplashScreen(onFinished = {}) }
}
