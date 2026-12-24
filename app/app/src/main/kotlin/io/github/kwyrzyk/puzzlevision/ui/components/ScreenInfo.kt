package io.github.kwyrzyk.puzzlevision.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import io.github.kwyrzyk.puzzlevision.R

/**
 * The "i" of a screen: the click that shows [text] in an info dialog titled [title]; open from
 * the start if [openFirst]. [onClose] runs on each close.
 */
@Composable
fun rememberScreenInfo(
    title: String,
    text: String,
    openFirst: Boolean = false,
    onClose: () -> Unit = {}
): () -> Unit {
    var shown by rememberSaveable { mutableStateOf(openFirst) }
    if (shown) {
        val close = {
            shown = false
            onClose()
        }
        AppDialog(
            title = title,
            actions = listOf(DialogAction(stringResource(R.string.ok), close)),
            onDismiss = close
        ) { DialogText(text) }
    }
    return { shown = true }
}
