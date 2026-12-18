package io.github.kwyrzyk.puzzlevision.ui.scramble

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.kwyrzyk.puzzlevision.R
import io.github.kwyrzyk.puzzlevision.core.puzzle.PuzzleId
import io.github.kwyrzyk.puzzlevision.core.scramble.Key
import io.github.kwyrzyk.puzzlevision.core.scramble.KeyGrid
import io.github.kwyrzyk.puzzlevision.core.store.SaveTarget
import io.github.kwyrzyk.puzzlevision.core.store.Session
import io.github.kwyrzyk.puzzlevision.puzzles.cube3x3.model.Cube3x3Display
import io.github.kwyrzyk.puzzlevision.ui.components.bars.HeaderTopBar
import io.github.kwyrzyk.puzzlevision.ui.theme.DisMissTheme
import io.github.kwyrzyk.puzzlevision.ui.theme.Palette

/** Typing or fixing a scramble, then saving it; state and events of [ScrambleEditViewModel]. */
@Composable
fun ScrambleEditScreen(
    state: ScrambleEditState,
    title: String,
    keyGrid: KeyGrid,
    onBack: () -> Unit,
    onTapGap: (Int) -> Unit,
    onTapTile: (Int) -> Unit,
    onKey: (Key) -> Unit,
    onSave: (SaveTarget) -> Unit,
    onSaveAnyway: () -> Unit,
    onDismissProblem: () -> Unit,
    modifier: Modifier = Modifier
) {
    var target by rememberSaveable(stateSaver = SaveTargetSaver) {
        mutableStateOf<SaveTarget>(SaveTarget.NoSession)
    }
    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(16.dp)
    ) {
        HeaderTopBar(title, onBackClick = onBack, onInfoClick = {})
        ScrambleTiles(
            state.tiles,
            state.cursorGap,
            onTapGap,
            onTapTile,
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
        )
        Text(
            pluralStringResource(R.plurals.move_count, state.moveCount, state.moveCount),
            color = Palette.TextSecondary,
            style = MaterialTheme.typography.labelMedium
        )
        SaveTargetPicker(target, state.sessions, onTargetChange = { target = it })
        Button(
            onClick = { onSave(target) },
            shape = MaterialTheme.shapes.small,
            colors = ButtonDefaults.buttonColors(
                containerColor = Palette.Match,
                contentColor = Palette.Background
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Text(stringResource(R.string.save))
        }
        MoveKeyboard(keyGrid, state.enabledKeys, onKey)
    }
    state.saveProblem?.let { SaveProblemDialog(it, onSaveAnyway, onDismissProblem) }
}

@Composable
private fun SaveProblemDialog(
    problem: SaveProblem,
    onSaveAnyway: () -> Unit,
    onDismiss: () -> Unit
) {
    val ok = @Composable {
        TextButton(onClick = onDismiss) { Text(stringResource(R.string.ok)) }
    }
    when (problem) {
        SaveProblem.HalfTypedMove -> AlertDialog(
            onDismissRequest = onDismiss,
            text = { Text(stringResource(R.string.problem_half_typed_move)) },
            confirmButton = ok
        )

        SaveProblem.Empty -> AlertDialog(
            onDismissRequest = onDismiss,
            text = { Text(stringResource(R.string.problem_empty)) },
            confirmButton = ok
        )

        is SaveProblem.Warnings -> AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(stringResource(R.string.problem_warnings)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (problem.mergeable.isNotEmpty()) {
                        Text(stringResource(R.string.warning_mergeable))
                    }
                    if (problem.lengthOutOfRange) {
                        Text(stringResource(R.string.warning_length))
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = onSaveAnyway) { Text(stringResource(R.string.save_anyway)) }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.fix)) }
            }
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0E0F11, widthDp = 360, heightDp = 720)
@Composable
private fun ScrambleEditScreenPreview() {
    val texts = "R U' F2 B L2 D R2 U2 F' L B2 D' R U F2 L' D2 B".split(" ")
    val state = ScrambleEditState(
        tiles = texts.map { Tile(it, selected = false, highlighted = false) },
        cursorGap = texts.size,
        enabledKeys = Cube3x3Display.keyGrid.keys.map { it.key }.toSet(),
        moveCount = texts.size,
        sessions = listOf(Session(1, PuzzleId("3x3"), "17-12-2026")),
        saveProblem = null,
        saved = false
    )
    DisMissTheme {
        ScrambleEditScreen(
            state,
            stringResource(R.string.new_scramble_title, "3x3"),
            Cube3x3Display.keyGrid,
            onBack = {},
            onTapGap = {},
            onTapTile = {},
            onKey = {},
            onSave = {},
            onSaveAnyway = {},
            onDismissProblem = {}
        )
    }
}
