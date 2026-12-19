package io.github.kwyrzyk.puzzlevision.ui.scan

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.kwyrzyk.puzzlevision.R
import io.github.kwyrzyk.puzzlevision.ui.components.CameraPermissionGate
import io.github.kwyrzyk.puzzlevision.ui.components.bars.ChoiceTopBar
import io.github.kwyrzyk.puzzlevision.ui.theme.DisMissTheme
import io.github.kwyrzyk.puzzlevision.ui.theme.Palette

/** Scan screen: the top bar and, once the camera is allowed, an empty area for its preview. */
@Composable
fun ScanScreen(onScrambleClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(16.dp)
    ) {
        ChoiceTopBar(
            puzzle = "3x3",
            session = stringResource(R.string.no_session),
            scramble = stringResource(R.string.scramble_number, 1),
            onSettingsClick = {},
            onPuzzleClick = {},
            onInfoClick = {},
            onSessionClick = {},
            onScrambleClick = onScrambleClick
        )
        CameraPermissionGate(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(Palette.Surface)
        ) {}
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0E0F11, widthDp = 360, heightDp = 720)
@Composable
private fun ScanScreenPreview() {
    DisMissTheme { ScanScreen(onScrambleClick = {}) }
}
