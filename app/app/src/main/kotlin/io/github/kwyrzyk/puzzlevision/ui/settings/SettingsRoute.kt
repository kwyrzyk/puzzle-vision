package io.github.kwyrzyk.puzzlevision.ui.settings

import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import io.github.kwyrzyk.puzzlevision.BuildConfig
import io.github.kwyrzyk.puzzlevision.DebugOptions
import io.github.kwyrzyk.puzzlevision.core.store.ScrambleLengths
import io.github.kwyrzyk.puzzlevision.puzzle.PuzzleRegistry

@Composable
fun SettingsRoute(
    registry: PuzzleRegistry,
    store: ScrambleLengths,
    onBack: () -> Unit,
    onLicenses: () -> Unit
) {
    val context = LocalContext.current
    val puzzles = registry.all
    var lengths by remember {
        mutableStateOf(puzzles.map { store[it.id] ?: it.editRules.defaultLengths })
    }
    val language = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            AppLanguage(context).let { LanguageState(it.tag, it.systemName(context)) }
        } else {
            null
        }
    }
    val version = remember {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
    }
    val state = SettingsState(
        language,
        puzzles.mapIndexed { i, puzzle ->
            PuzzleLengths(puzzle.name, lengths[i], puzzle.editRules.defaultLengths)
        },
        version,
        DebugOptions.parameterGrids.takeIf { BuildConfig.DEBUG }
    )
    SettingsScreen(
        state,
        SettingsEvents(
            onBack = onBack,
            onLanguage = { tag ->
                if (Build.VERSION.SDK_INT >=
                    Build.VERSION_CODES.TIRAMISU
                ) {
                    AppLanguage(context).tag = tag
                }
            },
            onLengths = { index, picked ->
                val puzzle = puzzles[index]
                val default = puzzle.editRules.defaultLengths
                store[puzzle.id] = picked?.takeIf { it != default }
                lengths = lengths.toMutableList().also { it[index] = picked ?: default }
            },
            onLicenses = onLicenses,
            onParameterGrids = { DebugOptions.parameterGrids = it }
        )
    )
}
