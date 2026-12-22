package io.github.kwyrzyk.puzzlevision.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import io.github.kwyrzyk.puzzlevision.R

/** The "i" of a screen: the click that shows [text] in an info dialog titled [title]. */
@Composable
fun rememberScreenInfo(title: String, text: String): () -> Unit {
    var shown by rememberSaveable { mutableStateOf(false) }
    if (shown) {
        AppDialog(
            title = title,
            actions = listOf(DialogAction(stringResource(R.string.ok), { shown = false })),
            onDismiss = { shown = false }
        ) { DialogText(text) }
    }
    return { shown = true }
}
