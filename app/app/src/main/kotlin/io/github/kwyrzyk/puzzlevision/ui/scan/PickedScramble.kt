package io.github.kwyrzyk.puzzlevision.ui.scan

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.kwyrzyk.puzzlevision.R
import io.github.kwyrzyk.puzzlevision.ui.components.bars.ChoiceTopBar
import io.github.kwyrzyk.puzzlevision.ui.theme.MonoStyles
import io.github.kwyrzyk.puzzlevision.ui.theme.Palette

/** The scramble picked for the scan; [number] in its session from 1, both null outside one. */
data class PickedScramble(val text: String, val session: String?, val number: Int?)

/** Top bar of the scan and the result, then the text of [picked]; session and number open the list. */
@Composable
fun PickedHeader(picked: PickedScramble?, onListClick: () -> Unit) {
    ChoiceTopBar(
        puzzle = "3x3",
        session = picked?.session ?: stringResource(R.string.no_session),
        scramble = picked?.number?.let { stringResource(R.string.scramble_number, it) }
            ?: stringResource(R.string.no_scramble_number),
        onSettingsClick = {},
        onPuzzleClick = {},
        onInfoClick = {},
        onSessionClick = onListClick,
        onScrambleClick = onListClick
    )
    picked?.let { Text(it.text, color = Palette.TextSecondary, style = MonoStyles.Scramble) }
}
