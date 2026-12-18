package io.github.kwyrzyk.puzzlevision.ui.components.bars

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.kwyrzyk.puzzlevision.R
import io.github.kwyrzyk.puzzlevision.ui.theme.DisMissTheme
import io.github.kwyrzyk.puzzlevision.ui.theme.MonoStyles
import io.github.kwyrzyk.puzzlevision.ui.theme.Palette

/** Bar of screens with a choice (scan, result): settings | puzzle | info, then session and scramble. */
@Composable
fun ChoiceTopBar(
    puzzle: String,
    session: String,
    scramble: String,
    onSettingsClick: () -> Unit,
    onPuzzleClick: () -> Unit,
    onInfoClick: () -> Unit,
    onSessionClick: () -> Unit,
    onScrambleClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SettingsButton(onSettingsClick)
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                ChoiceChip(
                    text = puzzle,
                    onClick = onPuzzleClick,
                    background = Palette.Text,
                    contentColor = Palette.Background,
                    icon = R.drawable.ic_grid,
                    iconTint = Palette.Background,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold)
                )
            }
            InfoButton(onInfoClick)
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            modifier = Modifier.fillMaxWidth()
        ) {
            ChoiceChip(
                text = session,
                onClick = onSessionClick,
                background = Palette.SurfaceRaised,
                contentColor = Palette.Text,
                icon = R.drawable.ic_list,
                iconTint = Palette.TextSecondary,
                style = MaterialTheme.typography.bodyLarge
            )
            ChoiceChip(
                text = scramble,
                onClick = onScrambleClick,
                background = Color.Transparent,
                contentColor = Palette.Text,
                border = Palette.LineStrong,
                style = MonoStyles.Value,
                padding = PaddingValues(horizontal = 12.dp)
            )
        }
    }
}

/** Bar of screens with a title: back | title | extra, info. */
@Composable
fun HeaderTopBar(
    title: String,
    onBackClick: () -> Unit,
    onInfoClick: () -> Unit,
    modifier: Modifier = Modifier,
    extra: @Composable RowScope.() -> Unit = {}
) {
    // The title is centered on the bar, not between the sides of different widths.
    Layout(
        content = {
            BackButton(onBackClick)
            Row(verticalAlignment = Alignment.CenterVertically) {
                extra()
                InfoButton(onInfoClick)
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        modifier = modifier.fillMaxWidth()
    ) { measurables, constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val start = measurables[0].measure(loose)
        val end = measurables[1].measure(loose)
        val width = constraints.maxWidth
        val side = maxOf(start.width, end.width) + TitleGap.roundToPx()
        val title = measurables[2].measure(
            loose.copy(maxWidth = (width - 2 * side).coerceAtLeast(0))
        )
        val height = maxOf(start.height, end.height, title.height)
        layout(width, height) {
            start.place(0, (height - start.height) / 2)
            end.place(width - end.width, (height - end.height) / 2)
            title.place((width - title.width) / 2, (height - title.height) / 2)
        }
    }
}

private val TitleGap = 10.dp

@Composable
private fun ChoiceChip(
    text: String,
    onClick: () -> Unit,
    background: Color,
    contentColor: Color,
    style: TextStyle,
    @DrawableRes icon: Int? = null,
    iconTint: Color = contentColor,
    border: Color? = null,
    padding: PaddingValues = PaddingValues(start = 12.dp, end = 14.dp)
) {
    val shape = RoundedCornerShape(2.dp)
    val outlined = if (border != null) Modifier.border(1.dp, border, shape) else Modifier
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .heightIn(min = BarButtonSize)
            .clip(shape)
            .background(background)
            .then(outlined)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(padding)
    ) {
        if (icon != null) {
            Icon(
                painterResource(icon),
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(18.dp)
            )
        }
        Text(text, color = contentColor, style = style)
        Icon(
            painterResource(R.drawable.ic_dropdown),
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(10.dp)
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0E0F11, widthDp = 390)
@Composable
private fun ChoiceTopBarPreview() {
    DisMissTheme {
        ChoiceTopBar("3x3", "Session 12.12", "#4", {}, {}, {}, {}, {}, Modifier.padding(16.dp))
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0E0F11, widthDp = 390)
@Composable
private fun HeaderTopBarPreview() {
    DisMissTheme {
        HeaderTopBar("Settings", {}, {}, Modifier.padding(16.dp))
    }
}
