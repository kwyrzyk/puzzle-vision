package io.github.kwyrzyk.puzzlevision.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.kwyrzyk.puzzlevision.R
import io.github.kwyrzyk.puzzlevision.ui.theme.DisMissTheme
import io.github.kwyrzyk.puzzlevision.ui.theme.Palette

/** Color of a dialog button; neutral is outlined, the others are filled. */
enum class ActionTone { Neutral, Positive, Warning, Destructive }

/** Kind of [AppDialog], shown by the color of its corners and icon. */
enum class DialogTone(val accent: Color) {
    Info(Palette.Text),
    Warning(Palette.Warning),

    /** Not allowed or cannot be undone. */
    Error(Palette.Mismatch)
}

/** A button of [AppDialog]. */
class DialogAction(
    val text: String,
    val onClick: () -> Unit,
    val tone: ActionTone = ActionTone.Neutral,
    val enabled: Boolean = true
)

/** Dialog of the app: corner marks, title, content, buttons in equal columns. */
@Composable
fun AppDialog(
    title: String,
    actions: List<DialogAction>,
    onDismiss: () -> Unit,
    tone: DialogTone = DialogTone.Info,
    @DrawableRes icon: Int? = null,
    content: @Composable ColumnScope.() -> Unit = {}
) {
    val accent = tone.accent
    Dialog(onDismiss, DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .fillMaxWidth()
                .background(Palette.Surface)
                .border(1.dp, Palette.Line)
                .cornerMarks(accent)
                .padding(start = 20.dp, top = 22.dp, end = 20.dp, bottom = 18.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (icon != null) {
                    Icon(
                        painterResource(icon),
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(30.dp)
                    )
                }
                Text(title, style = MaterialTheme.typography.titleLarge)
            }
            content()
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 4.dp)
            ) {
                for (action in actions) {
                    DialogButton(action, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun DialogButton(action: DialogAction, modifier: Modifier) {
    val fill = when (action.tone) {
        ActionTone.Neutral -> null
        ActionTone.Positive -> Palette.Match
        ActionTone.Warning -> Palette.Warning
        ActionTone.Destructive -> Palette.Mismatch
    }
    val look = when {
        fill == null -> Modifier.border(1.dp, if (action.enabled) Palette.Text else Palette.Line)
        action.enabled -> Modifier.background(fill)
        else -> Modifier.background(Palette.Line)
    }
    val color = when {
        !action.enabled -> Palette.TextSecondary
        fill == null -> Palette.Text
        else -> Palette.Background
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(48.dp)
            .then(look)
            .clickable(enabled = action.enabled, role = Role.Button, onClick = action.onClick)
    ) {
        val weight = if (fill == null) FontWeight.SemiBold else FontWeight.Bold
        Text(
            action.text,
            color = color,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = weight)
        )
    }
}

/** Body text of [AppDialog]. */
@Composable
fun DialogText(text: String) {
    Text(text, color = Palette.Text, style = MaterialTheme.typography.bodyLarge)
}

@Preview(showBackground = true, backgroundColor = 0xFF0E0F11, widthDp = 360, heightDp = 400)
@Composable
private fun AppDialogPreview() {
    DisMissTheme {
        AppDialog(
            title = "Discard the scramble?",
            actions = listOf(
                DialogAction("Cancel", {
                }),
                DialogAction("Discard", {}, ActionTone.Destructive)
            ),
            onDismiss = {},
            tone = DialogTone.Error,
            icon = R.drawable.ic_delete
        )
    }
}
