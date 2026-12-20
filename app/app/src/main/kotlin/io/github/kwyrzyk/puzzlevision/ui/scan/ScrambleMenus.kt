package io.github.kwyrzyk.puzzlevision.ui.scan

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.kwyrzyk.puzzlevision.R
import io.github.kwyrzyk.puzzlevision.core.puzzle.PuzzleId
import io.github.kwyrzyk.puzzlevision.core.store.SavedScramble
import io.github.kwyrzyk.puzzlevision.core.store.ScrambleChoice
import io.github.kwyrzyk.puzzlevision.core.store.Session
import io.github.kwyrzyk.puzzlevision.ui.components.bars.ChoiceChip
import io.github.kwyrzyk.puzzlevision.ui.components.bars.ChoiceTopBar
import io.github.kwyrzyk.puzzlevision.ui.theme.MonoStyles
import io.github.kwyrzyk.puzzlevision.ui.theme.Palette
import java.time.Instant

class ScrambleMenuEvents(
    /** Null: no session. */
    val onPickSession: (Long?) -> Unit,
    val onPickScramble: (Long) -> Unit,
    /** The scramble list, with a session expanded if given. */
    val onOpenList: (Long?) -> Unit
)

/** Top bar of the scan and the result, then the picked scramble on a place of a fixed height. */
@Composable
fun PickedHeader(choice: ScrambleChoice) {
    ChoiceTopBar(puzzle = "3x3", onSettingsClick = {}, onPuzzleClick = {}, onInfoClick = {})
    val lineHeight = with(LocalDensity.current) { MonoStyles.Scramble.lineHeight.toDp() }
    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = Modifier.fillMaxWidth().height(lineHeight * SCRAMBLE_LINES)
    ) {
        Text(
            choice.picked?.text.orEmpty(),
            color = Palette.TextSecondary,
            style = MonoStyles.Scramble,
            maxLines = SCRAMBLE_LINES,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private const val SCRAMBLE_LINES = 3

/** The latest sessions, "no session" if it has scrambles, and the scramble list. */
@Composable
fun SessionMenu(choice: ScrambleChoice, events: ScrambleMenuEvents, modifier: Modifier = Modifier) {
    val noSession = stringResource(R.string.no_session)
    MenuChip(
        chip = { open ->
            ChoiceChip(
                text = choice.session?.name ?: noSession,
                onClick = open,
                background = Palette.SurfaceRaised,
                contentColor = Palette.Text,
                icon = R.drawable.ic_list,
                iconTint = Palette.TextSecondary,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.fillMaxWidth()
            )
        },
        modifier
    ) { pick ->
        for (session in choice.sessions) {
            MenuItem(session.name) { pick { events.onPickSession(session.id) } }
        }
        if (choice.sessions.isNotEmpty()) HorizontalDivider(color = Palette.Line)
        if (choice.anyOutside) MenuItem(noSession) { pick { events.onPickSession(null) } }
        MenuItem(stringResource(R.string.more)) { pick { events.onOpenList(null) } }
    }
}

/** Scrambles next to the picked one and the scramble list. */
@Composable
fun ScrambleMenu(
    choice: ScrambleChoice,
    events: ScrambleMenuEvents,
    modifier: Modifier = Modifier
) {
    MenuChip(
        chip = { open ->
            ChoiceChip(
                text = choice.picked?.number() ?: stringResource(R.string.no_scramble_number),
                onClick = open,
                background = Color.Transparent,
                contentColor = Palette.Text,
                border = Palette.LineStrong,
                style = MonoStyles.Value,
                padding = PaddingValues(horizontal = 12.dp)
            )
        },
        modifier
    ) { pick ->
        for (scramble in choice.scrambles) {
            val label = listOfNotNull(scramble.number(), scramble.text).joinToString(" ")
            MenuItem(label, MonoStyles.Scramble) { pick { events.onPickScramble(scramble.id) } }
        }
        if (choice.scrambles.isNotEmpty()) HorizontalDivider(color = Palette.Line)
        MenuItem(stringResource(R.string.more)) { pick { events.onOpenList(choice.session?.id) } }
    }
}

@Composable
private fun SavedScramble.number(): String? =
    numberInSession?.let { stringResource(R.string.scramble_number, it) }

/** [chip] opening a menu of [items], which close it as they act. */
@Composable
private fun MenuChip(
    chip: @Composable (open: () -> Unit) -> Unit,
    modifier: Modifier,
    items: @Composable (pick: (() -> Unit) -> Unit) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier) {
        chip { expanded = true }
        DropdownMenu(expanded, onDismissRequest = { expanded = false }) {
            items { action ->
                expanded = false
                action()
            }
        }
    }
}

@Composable
private fun MenuItem(
    text: String,
    style: TextStyle = MaterialTheme.typography.bodyLarge,
    onClick: () -> Unit
) {
    DropdownMenuItem(
        text = { Text(text, style = style, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        onClick = onClick
    )
}

internal val NO_MENU_EVENTS = ScrambleMenuEvents({}, {}, {})

internal val PREVIEW_CHOICE = PuzzleId("3x3").let { cube ->
    val text = "R2 U' F B2 L D2 R' U2 F' D L2 B U2 R2 F2 D' B2 L' U F2"
    val scramble = SavedScramble(4, cube, text, Instant.EPOCH, 1, 4)
    ScrambleChoice(scramble, Session(1, cube, "14:32 18-12-2026"))
}
