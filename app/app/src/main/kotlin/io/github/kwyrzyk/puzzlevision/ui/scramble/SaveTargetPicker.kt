package io.github.kwyrzyk.puzzlevision.ui.scramble

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.kwyrzyk.puzzlevision.R
import io.github.kwyrzyk.puzzlevision.core.puzzle.PuzzleId
import io.github.kwyrzyk.puzzlevision.core.store.SaveTarget
import io.github.kwyrzyk.puzzlevision.core.store.Session
import io.github.kwyrzyk.puzzlevision.ui.components.ActionTone
import io.github.kwyrzyk.puzzlevision.ui.components.AppDialog
import io.github.kwyrzyk.puzzlevision.ui.components.DialogAction
import io.github.kwyrzyk.puzzlevision.ui.theme.DisMissTheme
import io.github.kwyrzyk.puzzlevision.ui.theme.Palette
import java.time.LocalDate

/** Survives rotation and process death: no session, a new one by name, an existing one by id. */
internal val SaveTargetSaver = listSaver<SaveTarget, Any>(
    save = { target ->
        when (target) {
            SaveTarget.NoSession -> emptyList()
            is SaveTarget.NewSession -> listOf(target.name.orEmpty())
            is SaveTarget.ExistingSession -> listOf(target.id)
        }
    },
    restore = { saved ->
        when (val value = saved.firstOrNull()) {
            null -> SaveTarget.NoSession
            is String -> SaveTarget.NewSession(value)
            else -> SaveTarget.ExistingSession(value as Long)
        }
    }
)

/** "Save to": no session, a new session named in a dialog, or one of [sessions]. */
@Composable
fun SaveTargetPicker(
    target: SaveTarget,
    sessions: List<Session>,
    onTargetChange: (SaveTarget) -> Unit,
    modifier: Modifier = Modifier
) {
    var namingSession by rememberSaveable { mutableStateOf(false) }
    var choosingSession by rememberSaveable { mutableStateOf(false) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            stringResource(R.string.save_to),
            color = Palette.TextSecondary,
            style = MaterialTheme.typography.labelMedium
        )
        // Equal widths keep the three chips on one line; long names are cut.
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(
                selected = target == SaveTarget.NoSession,
                onClick = { onTargetChange(SaveTarget.NoSession) },
                label = { ChipLabel(stringResource(R.string.no_session)) },
                modifier = Modifier.weight(1f)
            )
            FilterChip(
                selected = target is SaveTarget.NewSession,
                onClick = { namingSession = true },
                label = {
                    ChipLabel(
                        (target as? SaveTarget.NewSession)?.name
                            ?: stringResource(R.string.new_session)
                    )
                },
                modifier = Modifier.weight(1f)
            )
            Box(Modifier.weight(1f)) {
                val existing = (target as? SaveTarget.ExistingSession)
                    ?.let { chosen -> sessions.find { it.id == chosen.id } }
                FilterChip(
                    selected = existing != null,
                    enabled = sessions.isNotEmpty(),
                    onClick = { choosingSession = true },
                    label = {
                        ChipLabel(existing?.name ?: stringResource(R.string.existing_session))
                    },
                    trailingIcon = {
                        Icon(
                            painterResource(R.drawable.ic_dropdown),
                            contentDescription = null,
                            modifier = Modifier.size(10.dp)
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                DropdownMenu(
                    expanded = choosingSession,
                    onDismissRequest = { choosingSession = false }
                ) {
                    for (session in sessions) {
                        DropdownMenuItem(
                            text = { Text(session.name) },
                            onClick = {
                                choosingSession = false
                                onTargetChange(SaveTarget.ExistingSession(session.id))
                            }
                        )
                    }
                }
            }
        }
    }
    if (namingSession) {
        SessionNameDialog(
            onConfirm = { name ->
                namingSession = false
                onTargetChange(SaveTarget.NewSession(name))
            },
            onDismiss = { namingSession = false }
        )
    }
}

@Composable
private fun ChipLabel(text: String) {
    Text(
        text,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth()
    )
}

/** Name of a new session, today's date by default. */
@Composable
private fun SessionNameDialog(onConfirm: (String) -> Unit, onDismiss: () -> Unit) {
    var name by rememberSaveable { mutableStateOf(Session.defaultName(LocalDate.now())) }
    AppDialog(
        title = stringResource(R.string.new_session),
        actions = listOf(
            DialogAction(stringResource(R.string.cancel), onDismiss),
            DialogAction(
                stringResource(R.string.ok),
                onClick = { onConfirm(name.trim()) },
                tone = ActionTone.Positive,
                enabled = name.isNotBlank()
            )
        ),
        onDismiss = onDismiss
    ) {
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text(stringResource(R.string.session_name)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0E0F11, widthDp = 360)
@Composable
private fun SaveTargetPickerPreview() {
    val sessions = listOf(Session(1, PuzzleId("3x3"), "17-12-2026"))
    DisMissTheme {
        SaveTargetPicker(SaveTarget.ExistingSession(1), sessions, onTargetChange = {})
    }
}
