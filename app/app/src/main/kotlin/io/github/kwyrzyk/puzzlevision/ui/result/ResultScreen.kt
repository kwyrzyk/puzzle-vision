package io.github.kwyrzyk.puzzlevision.ui.result

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.kwyrzyk.puzzlevision.R
import io.github.kwyrzyk.puzzlevision.core.store.ScrambleChoice
import io.github.kwyrzyk.puzzlevision.core.verify.Decoded
import io.github.kwyrzyk.puzzlevision.puzzle.Cube3x3StateView
import io.github.kwyrzyk.puzzlevision.puzzle.ValueLook
import io.github.kwyrzyk.puzzlevision.puzzles.cube3x3.model.Cube3x3
import io.github.kwyrzyk.puzzlevision.puzzles.cube3x3.model.Cube3x3Notation
import io.github.kwyrzyk.puzzlevision.ui.components.OutlineButton
import io.github.kwyrzyk.puzzlevision.ui.components.bars.PREVIEW_PUZZLES
import io.github.kwyrzyk.puzzlevision.ui.components.bars.PuzzleChoice
import io.github.kwyrzyk.puzzlevision.ui.components.net.PuzzleNet
import io.github.kwyrzyk.puzzlevision.ui.components.rememberScreenInfo
import io.github.kwyrzyk.puzzlevision.ui.components.verdict.VerdictBanner
import io.github.kwyrzyk.puzzlevision.ui.scan.NO_MENU_EVENTS
import io.github.kwyrzyk.puzzlevision.ui.scan.PREVIEW_CHOICE
import io.github.kwyrzyk.puzzlevision.ui.scan.PickedHeader
import io.github.kwyrzyk.puzzlevision.ui.scan.ScrambleMenu
import io.github.kwyrzyk.puzzlevision.ui.scan.ScrambleMenuEvents
import io.github.kwyrzyk.puzzlevision.ui.scan.SessionMenu
import io.github.kwyrzyk.puzzlevision.ui.theme.DisMissTheme
import io.github.kwyrzyk.puzzlevision.ui.theme.MonoStyles
import io.github.kwyrzyk.puzzlevision.ui.theme.Palette

class ResultEvents(val menus: ScrambleMenuEvents, val onScanAgain: () -> Unit)

/** E6. */
@Composable
fun ResultScreen(
    state: ResultUiState,
    puzzles: PuzzleChoice,
    choice: ScrambleChoice,
    events: ResultEvents,
    modifier: Modifier = Modifier
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(16.dp)
    ) {
        val info = rememberScreenInfo(
            stringResource(R.string.info_title_result),
            stringResource(R.string.info_result)
        )
        PickedHeader(puzzles, choice, events.menus, info)
        when (state) {
            ResultUiState.Checking -> Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) { Checking() }

            is ResultUiState.Done -> Column(
                verticalArrangement = Arrangement.spacedBy(20.dp),
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) { Done(state) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SessionMenu(choice, events.menus, Modifier.weight(1f))
            ScrambleMenu(choice, events.menus)
        }
        val scrambleAction =
            if (choice.picked == null) R.string.compare_scramble else R.string.other_scramble
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlineButton(
                stringResource(scrambleAction),
                { events.menus.onOpenList(choice.session?.id) },
                Modifier.weight(1f),
                emphasized = false
            )
            OutlineButton(
                stringResource(R.string.scan_again),
                events.onScanAgain,
                Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun Checking() {
    Row(
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CircularProgressIndicator(color = Palette.Text, modifier = Modifier.size(28.dp))
        Text(
            stringResource(R.string.checking),
            color = Palette.Text,
            style = MaterialTheme.typography.titleMedium
        )
    }
}

@Composable
private fun Done(state: ResultUiState.Done) {
    state.verdict?.let { (kind, observation) ->
        val details = observation.details.map { stringResource(it) }.ifEmpty {
            val count = state.differences.size
            if (count == 0) {
                emptyList()
            } else {
                listOf(pluralStringResource(R.plurals.differing_cells, count, count))
            }
        }
        val text = details.joinToString("\n").ifEmpty { null }
        VerdictBanner(kind, stringResource(observation.title), text)
    }
    if (state.faces.isNotEmpty()) PuzzleNet(state.faces)
    if (state.differences.isNotEmpty()) DifferenceTable(state.differences)
}

/** Number, cell, read value and expected value of each differing cell. */
@Composable
private fun DifferenceTable(rows: List<DifferenceRow>) {
    Column {
        Row(Modifier.padding(vertical = 6.dp)) {
            Header(stringResource(R.string.column_number), Modifier.width(NUMBER))
            Header(stringResource(R.string.column_cell), Modifier.width(CELL))
            Header(stringResource(R.string.column_read), Modifier.weight(1f))
            Header(stringResource(R.string.column_expected), Modifier.weight(1f))
        }
        HorizontalDivider(color = Palette.Line)
        for (row in rows) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(vertical = 10.dp)
            ) {
                Cell(row.number.toString(), Modifier.width(NUMBER))
                Cell(row.cell, Modifier.width(CELL))
                Value(row.read)
                Value(row.expected)
            }
            HorizontalDivider(color = Palette.Line)
        }
    }
}

private val NUMBER = 28.dp
private val CELL = 44.dp

@Composable
private fun Header(text: String, modifier: Modifier) = Text(
    text,
    color = Palette.TextSecondary,
    style = MaterialTheme.typography.bodySmall,
    modifier = modifier
)

@Composable
private fun Cell(text: String, modifier: Modifier) = Text(
    text,
    color = Palette.Text,
    style = MaterialTheme.typography.bodyMedium,
    modifier = modifier
)

@Composable
private fun RowScope.Value(look: ValueLook) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.weight(1f)
    ) {
        Box(Modifier.size(14.dp)) { look.style.Draw(RectangleShape, Modifier.fillMaxSize()) }
        Text(
            stringResource(look.name, *look.args.toTypedArray()),
            color = Palette.Text,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0E0F11, widthDp = 360, heightDp = 760)
@Composable
private fun ResultScreenMismatchPreview() {
    val moves = "R2 U' F B2 L D2".split(" ").map { checkNotNull(Cube3x3Notation.parseMove(it)) }
    val expected = Cube3x3.fromScramble(moves)
    val scanned = Cube3x3.fromScramble(moves + listOfNotNull(Cube3x3Notation.parseMove("U")))
    val state = Cube3x3StateView.result(
        Cube3x3,
        Decoded.Read(scanned),
        expected
    )
    DisMissTheme {
        ResultScreen(
            state,
            PREVIEW_PUZZLES,
            PREVIEW_CHOICE,
            ResultEvents(NO_MENU_EVENTS, {})
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0E0F11, widthDp = 360, heightDp = 760)
@Composable
private fun ResultScreenCheckingPreview() {
    DisMissTheme {
        ResultScreen(
            ResultUiState.Checking,
            PREVIEW_PUZZLES,
            ScrambleChoice(),
            ResultEvents(NO_MENU_EVENTS, {})
        )
    }
}
