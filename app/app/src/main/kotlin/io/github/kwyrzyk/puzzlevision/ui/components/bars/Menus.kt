package io.github.kwyrzyk.puzzlevision.ui.components.bars

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.kwyrzyk.puzzlevision.core.puzzle.PuzzleId
import io.github.kwyrzyk.puzzlevision.puzzle.PuzzleRegistry
import io.github.kwyrzyk.puzzlevision.puzzle.RegisteredPuzzle
import io.github.kwyrzyk.puzzlevision.ui.theme.Palette

/** The puzzle in use and the ones to change it to. */
class PuzzleChoice(
    val picked: RegisteredPuzzle<*>,
    val all: List<RegisteredPuzzle<*>>,
    val onPick: (PuzzleId) -> Unit
)

@Composable
fun PuzzleMenu(puzzles: PuzzleChoice, modifier: Modifier = Modifier, enabled: Boolean = true) {
    MenuChip(
        chip = { open ->
            ChoiceChip(
                text = stringResource(puzzles.picked.name),
                onClick = open,
                enabled = enabled,
                background = if (enabled) Palette.Text else Palette.LineStrong,
                contentColor = Palette.Background,
                icon = puzzles.picked.icon,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                modifier = Modifier.fillMaxWidth(),
                padding = PaddingValues(horizontal = 12.dp),
                spread = true
            )
        },
        modifier,
        chipWidth = true
    ) { pick ->
        for (puzzle in puzzles.all) {
            MenuItem(stringResource(puzzle.name), icon = puzzle.icon) {
                pick { puzzles.onPick(puzzle.id) }
            }
        }
    }
}

/** [chip] opening a menu of [items], which close it as they act; [chipWidth]: as wide as it. */
@Composable
fun MenuChip(
    chip: @Composable (open: () -> Unit) -> Unit,
    modifier: Modifier = Modifier,
    chipWidth: Boolean = false,
    items: @Composable (pick: (() -> Unit) -> Unit) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    var width by remember { mutableIntStateOf(0) }
    val menuWidth = with(LocalDensity.current) { width.toDp() }
    Box(modifier.onSizeChanged { width = it.width }) {
        chip { expanded = true }
        DropdownMenu(
            expanded,
            onDismissRequest = { expanded = false },
            modifier = if (chipWidth) Modifier.width(menuWidth) else Modifier
        ) {
            items { action ->
                expanded = false
                action()
            }
        }
    }
}

/** With an [icon] laid out as a spread [ChoiceChip]. */
@Composable
fun MenuItem(
    text: String,
    style: TextStyle = MaterialTheme.typography.bodyLarge,
    @DrawableRes icon: Int? = null,
    onClick: () -> Unit
) {
    DropdownMenuItem(
        text = {
            Text(
                text,
                style = style,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = if (icon != null) TextAlign.Center else null,
                modifier = if (icon != null) Modifier.fillMaxWidth() else Modifier
            )
        },
        onClick = onClick,
        leadingIcon = icon?.let {
            {
                Icon(
                    painterResource(it),
                    contentDescription = null,
                    tint = Palette.Text,
                    modifier = Modifier.size(ChipIconSize)
                )
            }
        },
        trailingIcon = icon?.let { { Spacer(Modifier.size(ChipIconSize)) } }
    )
}

internal val PREVIEW_PUZZLES =
    PuzzleRegistry.DEFAULT.all.let { PuzzleChoice(it.first(), it, {}) }
