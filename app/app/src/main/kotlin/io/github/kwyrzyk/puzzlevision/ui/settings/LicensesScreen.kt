package io.github.kwyrzyk.puzzlevision.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.kwyrzyk.puzzlevision.R
import io.github.kwyrzyk.puzzlevision.ui.components.bars.HeaderTopBar
import io.github.kwyrzyk.puzzlevision.ui.theme.Palette

/** Texts of `assets/licenses` of all modules, each starting with what it covers. */
@Composable
fun LicensesScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val assets = LocalContext.current.assets
    // By paragraph: the notices of ONNX Runtime alone have thousands of lines.
    val paragraphs = remember {
        assets.list(DIR).orEmpty().sorted().flatMap { name ->
            val text = assets.open("$DIR/$name").bufferedReader().use { it.readText() }
            listOf(Paragraph(text.substringBefore('\n'), title = true)) +
                text.substringAfter('\n').split(BLANK_LINE).filter { it.isNotBlank() }
                    .map { Paragraph(it.trim('\n'), title = false) }
        }
    }
    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(16.dp)
    ) {
        HeaderTopBar(stringResource(R.string.licenses), onBack, onInfoClick = null)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(paragraphs) { paragraph ->
                if (paragraph.title) {
                    HorizontalDivider(Modifier.padding(bottom = 12.dp), color = Palette.Line)
                    Text(
                        paragraph.text,
                        color = Palette.Text,
                        style = MaterialTheme.typography.titleMedium
                    )
                } else {
                    Text(
                        paragraph.text,
                        color = Palette.TextSecondary,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    }
}

private class Paragraph(val text: String, val title: Boolean)

private const val DIR = "licenses"

private val BLANK_LINE = Regex("\n[ \t]*\n")
