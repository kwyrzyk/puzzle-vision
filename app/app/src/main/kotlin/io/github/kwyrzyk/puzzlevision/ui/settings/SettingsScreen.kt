package io.github.kwyrzyk.puzzlevision.ui.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.kwyrzyk.puzzlevision.R
import io.github.kwyrzyk.puzzlevision.ui.components.bars.ChoiceChip
import io.github.kwyrzyk.puzzlevision.ui.components.bars.HeaderTopBar
import io.github.kwyrzyk.puzzlevision.ui.components.bars.MenuChip
import io.github.kwyrzyk.puzzlevision.ui.components.bars.MenuItem
import io.github.kwyrzyk.puzzlevision.ui.components.rememberScreenInfo
import io.github.kwyrzyk.puzzlevision.ui.theme.DisMissTheme
import io.github.kwyrzyk.puzzlevision.ui.theme.MonoStyles
import io.github.kwyrzyk.puzzlevision.ui.theme.Palette

/** Scramble lengths of one puzzle. */
data class PuzzleLengths(
    @param:StringRes val name: Int,
    val lengths: IntRange,
    val default: IntRange
)

data class SettingsState(
    /** Null: no per-app language before Android 13. */
    val language: LanguageState?,
    val lengths: List<PuzzleLengths>,
    val version: String,
    /** Debug builds only; null: not shown. */
    val parameterGrids: Boolean? = null
)

/** [tag] in [LANGUAGES]; [system]: the name of the system language. */
data class LanguageState(val tag: String?, val system: String)

class SettingsEvents(
    val onBack: () -> Unit,
    val onLanguage: (String?) -> Unit,
    /** By the index of a puzzle; null: back to the default. */
    val onLengths: (Int, IntRange?) -> Unit,
    val onLicenses: () -> Unit,
    val onParameterGrids: (Boolean) -> Unit = {}
)

/** E8. */
@Composable
fun SettingsScreen(state: SettingsState, events: SettingsEvents, modifier: Modifier = Modifier) {
    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(16.dp)
    ) {
        val info = rememberScreenInfo(
            stringResource(R.string.settings),
            stringResource(R.string.info_settings)
        )
        HeaderTopBar(stringResource(R.string.settings), events.onBack, info)
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.verticalScroll(rememberScrollState())
        ) {
            state.language?.let { LanguageRow(it, events.onLanguage) }
            Section(stringResource(R.string.scramble_lengths)) {
                state.lengths.forEachIndexed { index, puzzle ->
                    LengthsRow(puzzle) { events.onLengths(index, it) }
                }
            }
            state.parameterGrids?.let { on ->
                Section {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .toggleable(
                                on,
                                role = Role.Switch,
                                onValueChange = events.onParameterGrids
                            )
                            .padding(vertical = 4.dp)
                    ) {
                        Label(stringResource(R.string.parameter_grids), Modifier.weight(1f))
                        Switch(on, onCheckedChange = null)
                    }
                }
            }
            Section {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(role = Role.Button, onClick = events.onLicenses)
                        .padding(vertical = 12.dp)
                ) {
                    Label(stringResource(R.string.licenses), Modifier.weight(1f))
                    Text("→", color = Palette.TextSecondary)
                }
                Row(Modifier.padding(vertical = 12.dp)) {
                    Label(stringResource(R.string.version), Modifier.weight(1f))
                    Text(state.version, color = Palette.TextSecondary, style = MonoStyles.Value)
                }
            }
        }
    }
}

@Composable
private fun Section(title: String? = null, content: @Composable () -> Unit) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Palette.Line, MaterialTheme.shapes.small)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        if (title != null) Label(title)
        content()
    }
}

@Composable
private fun Label(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        color = Palette.Text,
        style = MaterialTheme.typography.bodyLarge,
        modifier = modifier
    )
}

@Composable
private fun LanguageRow(language: LanguageState, onPick: (String?) -> Unit) {
    Section {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Label(stringResource(R.string.language), Modifier.weight(1f))
            MenuChip(
                chip = { open ->
                    ChoiceChip(
                        text = languageName(language.tag, language.system),
                        onClick = open,
                        background = Palette.SurfaceRaised,
                        contentColor = Palette.Text,
                        style = MaterialTheme.typography.bodyLarge,
                        icon = R.drawable.ic_dropdown,
                        padding = PaddingValues(horizontal = 12.dp)
                    )
                }
            ) { pick ->
                for (tag in LANGUAGES) {
                    MenuItem(languageName(tag, language.system)) { pick { onPick(tag) } }
                }
            }
        }
    }
}

@Composable
private fun languageName(tag: String?, system: String) = when (tag) {
    null -> stringResource(R.string.language_system, system)
    "pl" -> stringResource(R.string.language_pl)
    else -> stringResource(R.string.language_en)
}

@Composable
private fun LengthsRow(puzzle: PuzzleLengths, onChange: (IntRange?) -> Unit) {
    val lengths = puzzle.lengths
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            stringResource(puzzle.name),
            color = Palette.Text,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
        Stepper(lengths.first, 1..lengths.last) { onChange(it..lengths.last) }
        Text("–", color = Palette.TextSecondary)
        Stepper(lengths.last, lengths.first..MAX_LENGTH) { onChange(lengths.first..it) }
    }
    if (lengths != puzzle.default) {
        TextButton(onClick = { onChange(null) }) {
            Text(
                "${stringResource(
                    R.string.default_lengths
                )}: ${puzzle.default.first}–${puzzle.default.last}",
                color = Palette.TextSecondary
            )
        }
    }
}

@Composable
private fun Stepper(value: Int, range: IntRange, onChange: (Int) -> Unit) {
    val fewer = stringResource(R.string.cd_fewer)
    val more = stringResource(R.string.cd_more)
    IconButton(
        onClick = { onChange(value - 1) },
        enabled = value > range.first,
        modifier = Modifier.semantics { contentDescription = fewer }
    ) { Text("−", style = MonoStyles.Value) }
    Text(
        "$value",
        color = Palette.Text,
        style = MonoStyles.Value,
        textAlign = TextAlign.Center,
        modifier = Modifier.width(28.dp)
    )
    IconButton(
        onClick = { onChange(value + 1) },
        enabled = value < range.last,
        modifier = Modifier.semantics { contentDescription = more }
    ) { Text("+", style = MonoStyles.Value) }
}

private const val MAX_LENGTH = 99

@Preview(widthDp = 360, heightDp = 760)
@Composable
private fun SettingsScreenPreview() {
    DisMissTheme {
        SettingsScreen(
            SettingsState(
                LanguageState(null, "polski"),
                listOf(
                    PuzzleLengths(R.string.puzzle_name_3x3, 18..25, 17..25),
                    PuzzleLengths(R.string.puzzle_name_clock, 15..15, 15..15)
                ),
                "0.1.0"
            ),
            SettingsEvents({}, {}, { _, _ -> }, {})
        )
    }
}
