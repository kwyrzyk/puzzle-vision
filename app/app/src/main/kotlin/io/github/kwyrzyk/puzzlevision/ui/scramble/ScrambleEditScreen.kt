package io.github.kwyrzyk.puzzlevision.ui.scramble

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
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
import io.github.kwyrzyk.puzzlevision.puzzle.ScramblePreview
import io.github.kwyrzyk.puzzlevision.puzzles.cube3x3.model.Cube3x3Display
import io.github.kwyrzyk.puzzlevision.ui.components.ActionTone
import io.github.kwyrzyk.puzzlevision.ui.components.AppDialog
import io.github.kwyrzyk.puzzlevision.ui.components.DialogAction
import io.github.kwyrzyk.puzzlevision.ui.components.DialogText
import io.github.kwyrzyk.puzzlevision.ui.components.DialogTone
import io.github.kwyrzyk.puzzlevision.ui.components.NetToggle
import io.github.kwyrzyk.puzzlevision.ui.components.bars.HeaderTopBar
import io.github.kwyrzyk.puzzlevision.ui.components.bars.PuzzleChoice
import io.github.kwyrzyk.puzzlevision.ui.components.bars.PuzzleMenu
import io.github.kwyrzyk.puzzlevision.ui.components.net.PuzzleNet
import io.github.kwyrzyk.puzzlevision.ui.components.rememberScreenInfo
import io.github.kwyrzyk.puzzlevision.ui.theme.DisMissTheme
import io.github.kwyrzyk.puzzlevision.ui.theme.Palette
import java.time.LocalDateTime

/** Typing or fixing a scramble, then saving it; state and events of [ScrambleEditViewModel]. */
@Composable
fun ScrambleEditScreen(
    state: ScrambleEditState,
    title: String,
    keyGrid: KeyGrid,
    /** Of the toggle between the keyboard and the state preview. */
    @DrawableRes netIcon: Int,
    preview: ScramblePreview,
    /** "Save to"; an edited scramble keeps its session. */
    choosesTarget: Boolean,
    onBack: () -> Unit,
    onTapGap: (Int) -> Unit,
    onTapTile: (Int) -> Unit,
    onKey: (Key) -> Unit,
    onSave: (SaveTarget) -> Unit,
    onSaveAnyway: () -> Unit,
    onDismissProblem: () -> Unit,
    onNameSession: (String) -> Unit,
    modifier: Modifier = Modifier,
    /** Beside "Save", usable while nothing is typed; null: the puzzle stays. */
    puzzles: PuzzleChoice? = null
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
        val info = rememberScreenInfo(title, stringResource(R.string.info_edit))
        HeaderTopBar(title, onBackClick = onBack, onInfoClick = info)
        ScrambleTiles(
            state.tiles,
            state.cursorGap,
            onTapGap,
            onTapTile,
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
        )
        val moveCount = pluralStringResource(R.plurals.move_count, state.moveCount, state.moveCount)
        Text(
            stringResource(
                R.string.move_count_expected,
                moveCount,
                rangeText(state.expectedLength)
            ),
            color = if (state.lengthOutOfRange) Palette.Warning else Palette.TextSecondary,
            style = MaterialTheme.typography.labelMedium
        )
        if (choosesTarget) {
            SaveTargetPicker(target, state.sessions, onTargetChange = { target = it })
        }
        var showsNet by rememberSaveable { mutableStateOf(false) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            // Its place stays empty when editing, so the other buttons do not move.
            if (puzzles != null) {
                PuzzleMenu(puzzles, Modifier.weight(1f), enabled = state.tiles.isEmpty())
            } else {
                Spacer(Modifier.weight(1f))
            }
            NetToggle(showsNet, { showsNet = it }, netIcon)
            Button(
                onClick = { onSave(target) },
                shape = MaterialTheme.shapes.small,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Palette.Match,
                    contentColor = Palette.Background
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            ) {
                Text(stringResource(R.string.save))
            }
        }
        // The keyboard keeps its place under the net, so the layout does not jump.
        Box {
            MoveKeyboard(
                keyGrid,
                if (showsNet) emptySet() else state.enabledKeys,
                onKey,
                Modifier.alpha(if (showsNet) 0f else 1f)
            )
            if (showsNet) {
                val scramble = state.tiles.joinToString(" ") { it.text }
                val faces = remember(scramble, preview) { preview.net(scramble) }
                PuzzleNet(faces, Modifier.matchParentSize())
            }
        }
    }
    state.saveProblem?.let { SaveProblemDialog(it, onSaveAnyway, onDismissProblem) }
    if (state.namingSession) {
        SessionNameDialog(
            stringResource(R.string.new_session),
            Session.defaultName(LocalDateTime.now()),
            onNameSession,
            onDismiss = onDismissProblem
        )
    }
}

/** "17–25", or "20" for a single length. */
private fun rangeText(range: IntRange) =
    if (range.first == range.last) "${range.first}" else "${range.first}–${range.last}"

@Composable
private fun SaveProblemDialog(
    problem: SaveProblem,
    onSaveAnyway: () -> Unit,
    onDismiss: () -> Unit
) {
    val ok = listOf(DialogAction(stringResource(R.string.ok), onDismiss))
    when (problem) {
        SaveProblem.HalfTypedMove ->
            AppDialog(
                stringResource(R.string.problem_half_typed_move),
                ok,
                onDismiss,
                DialogTone.Error
            )

        SaveProblem.Empty -> AppDialog(
            stringResource(R.string.problem_empty),
            ok,
            onDismiss,
            DialogTone.Error
        ) {
            DialogText(stringResource(R.string.problem_empty_detail))
        }

        is SaveProblem.Warnings -> AppDialog(
            title = stringResource(R.string.problem_warnings),
            actions = listOf(
                DialogAction(
                    stringResource(R.string.save_anyway),
                    onSaveAnyway,
                    ActionTone.Warning
                ),
                DialogAction(stringResource(R.string.fix), onDismiss, ActionTone.Positive)
            ),
            onDismiss = onDismiss,
            tone = DialogTone.Warning
        ) {
            if (problem.mergeable.isNotEmpty()) {
                DialogText(stringResource(R.string.warning_mergeable))
            }
            if (problem.lengthOutOfRange) {
                DialogText(stringResource(R.string.warning_length))
            }
        }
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
        lengthOutOfRange = false,
        expectedLength = 17..25,
        sessions = listOf(Session(1, PuzzleId("3x3"), "14:32 17-12-2026")),
        saveProblem = null,
        namingSession = false,
        savedText = null,
        leavingDiscards = true
    )
    DisMissTheme {
        ScrambleEditScreen(
            state,
            stringResource(R.string.new_scramble_title, "3x3"),
            Cube3x3Display.keyGrid,
            R.drawable.ic_net_3x3,
            { emptyList() },
            choosesTarget = true,
            onBack = {},
            onTapGap = {},
            onTapTile = {},
            onKey = {},
            onSave = {},
            onSaveAnyway = {},
            onDismissProblem = {},
            onNameSession = {}
        )
    }
}
