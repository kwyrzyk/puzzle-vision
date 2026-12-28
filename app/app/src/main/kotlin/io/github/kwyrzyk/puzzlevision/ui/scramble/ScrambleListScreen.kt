package io.github.kwyrzyk.puzzlevision.ui.scramble

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.kwyrzyk.puzzlevision.R
import io.github.kwyrzyk.puzzlevision.core.puzzle.PuzzleId
import io.github.kwyrzyk.puzzlevision.core.store.DATE_FORMAT
import io.github.kwyrzyk.puzzlevision.core.store.HistoryDay
import io.github.kwyrzyk.puzzlevision.core.store.HistoryEntry
import io.github.kwyrzyk.puzzlevision.core.store.SavedScramble
import io.github.kwyrzyk.puzzlevision.core.store.Session
import io.github.kwyrzyk.puzzlevision.core.store.TIME_FORMAT
import io.github.kwyrzyk.puzzlevision.ui.components.ActionTone
import io.github.kwyrzyk.puzzlevision.ui.components.AppDialog
import io.github.kwyrzyk.puzzlevision.ui.components.DialogAction
import io.github.kwyrzyk.puzzlevision.ui.components.DialogText
import io.github.kwyrzyk.puzzlevision.ui.components.DialogTone
import io.github.kwyrzyk.puzzlevision.ui.components.bars.BarButtonSize
import io.github.kwyrzyk.puzzlevision.ui.components.bars.HeaderTopBar
import io.github.kwyrzyk.puzzlevision.ui.components.bars.PREVIEW_PUZZLES
import io.github.kwyrzyk.puzzlevision.ui.components.bars.PuzzleChoice
import io.github.kwyrzyk.puzzlevision.ui.components.bars.PuzzleMenu
import io.github.kwyrzyk.puzzlevision.ui.components.rememberScreenInfo
import io.github.kwyrzyk.puzzlevision.ui.theme.DisMissTheme
import io.github.kwyrzyk.puzzlevision.ui.theme.MonoStyles
import io.github.kwyrzyk.puzzlevision.ui.theme.Palette
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Saved scrambles by day; state and events of [ScrambleListViewModel]. */
@Composable
fun ScrambleListScreen(
    state: ScrambleListState,
    puzzles: PuzzleChoice,
    zone: ZoneId,
    events: ScrambleListEvents,
    modifier: Modifier = Modifier
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(16.dp)
    ) {
        val info =
            rememberScreenInfo(
                stringResource(R.string.scrambles_title),
                stringResource(R.string.info_scrambles)
            )
        HeaderTopBar(stringResource(R.string.scrambles_title), events.onBack, onInfoClick = info) {
            if (state.days.isNotEmpty()) {
                ListIconButton(
                    R.drawable.ic_delete,
                    R.string.cd_delete_all,
                    Palette.Mismatch,
                    events.onAskDeleteAll
                )
            }
        }
        if (state.days.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.no_scrambles), color = Palette.TextSecondary)
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                for (day in state.days) {
                    val dayExpanded = day.date in state.expandedDays
                    item(key = day.date.toString()) {
                        DayHeader(day, dayExpanded, events)
                    }
                    if (!dayExpanded) continue
                    items(day.entries, key = { it.key }) { entry ->
                        when (entry) {
                            is HistoryEntry.Single -> SingleEntry(entry.scramble, zone, events)

                            is HistoryEntry.InSession -> SessionEntry(
                                entry,
                                expanded = entry.session.id in state.expandedSessions,
                                zone,
                                events
                            )
                        }
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PuzzleMenu(puzzles, Modifier.weight(1f))
            Button(
                onClick = events.onAdd,
                shape = MaterialTheme.shapes.small,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Palette.Match,
                    contentColor = Palette.Background
                ),
                contentPadding = PaddingValues(horizontal = 8.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(BarButtonSize)
            ) {
                Text(
                    stringResource(R.string.add_scramble),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
    state.deleting?.let { DeleteDialog(it, events) }
    state.renaming?.let { session ->
        SessionNameDialog(
            stringResource(R.string.rename_session),
            session.name,
            events.onRename,
            events.onDismissRename
        )
    }
}

/** Events of [ScrambleListScreen]. */
class ScrambleListEvents(
    val onBack: () -> Unit,
    val onAdd: () -> Unit,
    val onEdit: (SavedScramble) -> Unit,
    /** The scramble for the scan. */
    val onPick: (SavedScramble) -> Unit,
    val onToggleDay: (LocalDate) -> Unit,
    val onToggleSession: (Long) -> Unit,
    val onAskRename: (Session) -> Unit,
    val onRename: (String) -> Unit,
    val onDismissRename: () -> Unit,
    val onAskDeleteScramble: (SavedScramble) -> Unit,
    val onAskDeleteSession: (HistoryEntry.InSession) -> Unit,
    val onAskDeleteDay: (HistoryDay) -> Unit,
    val onAskDeleteAll: () -> Unit,
    val onConfirmDelete: () -> Unit,
    val onDismissDelete: () -> Unit
)

private val HistoryEntry.key
    get() = when (this) {
        is HistoryEntry.Single -> "scramble ${scramble.id}"
        is HistoryEntry.InSession -> "session ${session.id}"
    }

@Composable
private fun DayHeader(day: HistoryDay, expanded: Boolean, events: ScrambleListEvents) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .padding(top = 8.dp)
            .fillMaxWidth()
            .clickable { events.onToggleDay(day.date) }
            .padding(start = 12.dp)
    ) {
        ExpandableTitle(
            day.date.format(DATE_FORMAT),
            expanded,
            Modifier.weight(1f),
            Palette.TextSecondary,
            MaterialTheme.typography.labelLarge
        )
        EntryActions(onEdit = null, onDelete = { events.onAskDeleteDay(day) })
    }
}

/** The text takes all the free space, the arrow right after it. */
@Composable
private fun ExpandableTitle(
    text: String,
    expanded: Boolean,
    modifier: Modifier,
    color: Color = Palette.Text,
    style: TextStyle = LocalTextStyle.current
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
    ) {
        Text(
            text,
            color = color,
            style = style,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
        ExpandArrow(expanded)
    }
}

@Composable
private fun ExpandArrow(expanded: Boolean) {
    Icon(
        painterResource(R.drawable.ic_dropdown),
        contentDescription = null,
        tint = Palette.TextSecondary,
        modifier = Modifier
            .size(10.dp)
            .rotate(if (expanded) 0f else -90f)
    )
}

/** A scramble without a session: a frame, the time above the text. */
@Composable
private fun SingleEntry(scramble: SavedScramble, zone: ZoneId, events: ScrambleListEvents) {
    ScrambleRow(
        scramble,
        zone,
        events,
        Modifier.border(1.dp, Palette.Line, MaterialTheme.shapes.small)
    )
}

@Composable
private fun SessionEntry(
    entry: HistoryEntry.InSession,
    expanded: Boolean,
    zone: ZoneId,
    events: ScrambleListEvents
) {
    val shape = MaterialTheme.shapes.small
    Column(
        Modifier
            .background(Palette.Surface, shape)
            .border(1.dp, Palette.Line, shape)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clickable { events.onToggleSession(entry.session.id) }
                .padding(start = 12.dp)
        ) {
            Icon(
                painterResource(R.drawable.ic_list),
                contentDescription = null,
                tint = Palette.TextSecondary,
                modifier = Modifier.size(18.dp)
            )
            ExpandableTitle(
                "${entry.session.name} (${entry.scrambles.size})",
                expanded,
                Modifier.weight(1f)
            )
            EntryActions(
                onEdit = { events.onAskRename(entry.session) },
                onDelete = { events.onAskDeleteSession(entry) }
            )
        }
        if (expanded) {
            for (scramble in entry.scrambles) {
                HorizontalDivider(color = Palette.Line)
                ScrambleRow(scramble, zone, events)
            }
        }
    }
}

@Composable
private fun ScrambleRow(
    scramble: SavedScramble,
    zone: ZoneId,
    events: ScrambleListEvents,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .clickable { events.onPick(scramble) }
            .padding(start = 12.dp, top = 8.dp, bottom = 8.dp)
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                scramble.addedAt.atZone(zone).format(TIME_FORMAT),
                color = Palette.TextSecondary,
                style = MaterialTheme.typography.labelMedium
            )
            Text(scramble.text, style = MonoStyles.Scramble)
        }
        EntryActions(
            onEdit = { events.onEdit(scramble) },
            onDelete = { events.onAskDeleteScramble(scramble) }
        )
    }
}

/** Edit and delete; in one column on every row, a missing edit keeps its place. */
@Composable
private fun EntryActions(onEdit: (() -> Unit)?, onDelete: () -> Unit) {
    Row {
        if (onEdit == null) {
            Box(Modifier.width(ActionWidth))
        } else {
            ListIconButton(R.drawable.ic_edit, R.string.cd_edit, Palette.TextSecondary, onEdit)
        }
        ListIconButton(R.drawable.ic_delete, R.string.cd_delete, Palette.Mismatch, onDelete)
    }
}

/** Narrower than a touch target, so edit and delete sit close; full height. */
private val ActionWidth = 40.dp

@Composable
private fun ListIconButton(
    @DrawableRes icon: Int,
    @StringRes description: Int,
    tint: Color,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(ActionWidth, BarButtonSize)
            .clickable(onClick = onClick)
    ) {
        Icon(
            painterResource(icon),
            contentDescription = stringResource(description),
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
    }
}

/** What will be deleted, with its size; cannot be undone. */
@Composable
private fun DeleteDialog(deletion: Deletion, events: ScrambleListEvents) {
    @Composable
    fun count(n: Int) = pluralStringResource(R.plurals.scramble_count, n, n)

    val (title, detail) = when (deletion) {
        is Deletion.Scramble -> stringResource(R.string.delete_scramble) to deletion.scramble.text

        is Deletion.SessionWith -> stringResource(R.string.delete_session) to
            "${deletion.session.name} · ${count(deletion.scrambleCount)}"

        is Deletion.Day -> stringResource(R.string.delete_day, deletion.date.format(DATE_FORMAT)) to
            count(deletion.scrambleIds.size)

        is Deletion.All -> stringResource(R.string.delete_all) to count(deletion.scrambleCount)
    }
    AppDialog(
        title = title,
        actions = listOf(
            DialogAction(stringResource(R.string.cancel), events.onDismissDelete),
            DialogAction(
                stringResource(R.string.delete),
                events.onConfirmDelete,
                ActionTone.Destructive
            )
        ),
        onDismiss = events.onDismissDelete,
        tone = DialogTone.Error,
        icon = R.drawable.ic_delete
    ) {
        DialogText(detail)
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0E0F11, widthDp = 360, heightDp = 720)
@Composable
private fun ScrambleListScreenPreview() {
    val cube = PuzzleId("3x3")
    fun scramble(id: Long, at: String, text: String, sessionId: Long? = null) =
        SavedScramble(id, cube, text, Instant.parse(at), sessionId, null)
    val final = Session(1, cube, "Finał")
    val days = listOf(
        HistoryDay(
            LocalDate.of(2026, 12, 18),
            listOf(
                HistoryEntry.InSession(
                    final,
                    listOf(
                        scramble(3, "2026-12-18T14:32:00Z", "R U' F2 B L2 D R2 U2 F' L B2 D'"),
                        scramble(4, "2026-12-18T14:40:00Z", "F2 D' L2 U B2 R' D2 F U2 L'")
                    )
                ),
                HistoryEntry.Single(scramble(2, "2026-12-18T09:05:00Z", "D2 B' R2 F U' L2 B D"))
            )
        ),
        HistoryDay(
            LocalDate.of(2026, 12, 17),
            listOf(HistoryEntry.Single(scramble(1, "2026-12-17T18:20:00Z", "U2 R F' D2 L B2")))
        )
    )
    val noop = {}
    DisMissTheme {
        ScrambleListScreen(
            ScrambleListState(days, setOf(days[0].date), setOf(final.id), null, null),
            PREVIEW_PUZZLES,
            ZoneId.of("UTC"),
            ScrambleListEvents(
                noop, noop, {}, {}, {}, {}, {}, {}, noop, {}, {}, {}, noop, noop, noop
            )
        )
    }
}
