package io.github.kwyrzyk.puzzlevision.ui.components.bars

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.kwyrzyk.puzzlevision.R
import io.github.kwyrzyk.puzzlevision.ui.theme.DisMissTheme
import io.github.kwyrzyk.puzzlevision.ui.theme.Palette

/** Bar of screens with a choice (scan, result): settings | puzzle | info. */
@Composable
fun ChoiceTopBar(
    puzzle: String,
    onSettingsClick: () -> Unit,
    onPuzzleClick: () -> Unit,
    onInfoClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth()
    ) {
        SettingsButton(onSettingsClick)
        ChoiceChip(
            text = puzzle,
            onClick = onPuzzleClick,
            background = Palette.Text,
            contentColor = Palette.Background,
            icon = R.drawable.ic_grid,
            iconTint = Palette.Background,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
            modifier = Modifier.weight(1f),
            padding = PaddingValues(horizontal = 12.dp),
            spread = true
        )
        InfoButton(onInfoClick)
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

private val ChipIconSize = 18.dp

/** A choice, its [text] on one line; [spread]: the icons at the edges, the text in the middle. */
@Composable
fun ChoiceChip(
    text: String,
    onClick: () -> Unit,
    background: Color,
    contentColor: Color,
    style: TextStyle,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
    iconTint: Color = contentColor,
    border: Color? = null,
    padding: PaddingValues = PaddingValues(start = 12.dp, end = 14.dp),
    spread: Boolean = false
) {
    val shape = RoundedCornerShape(2.dp)
    val outlined = if (border != null) Modifier.border(1.dp, border, shape) else Modifier
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        modifier = modifier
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
                modifier = Modifier.size(ChipIconSize)
            )
        }
        Text(
            text,
            color = contentColor,
            style = style,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f, fill = spread)
        )
        // As wide as the icon when spread, so the text is exactly in the middle.
        Box(
            contentAlignment = Alignment.CenterEnd,
            modifier = if (spread) Modifier.width(ChipIconSize) else Modifier
        ) {
            Icon(
                painterResource(R.drawable.ic_dropdown),
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(10.dp)
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0E0F11, widthDp = 390)
@Composable
private fun ChoiceTopBarPreview() {
    DisMissTheme {
        ChoiceTopBar("3x3", {}, {}, {}, Modifier.padding(16.dp))
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0E0F11, widthDp = 390)
@Composable
private fun HeaderTopBarPreview() {
    DisMissTheme {
        HeaderTopBar("Settings", {}, {}, Modifier.padding(16.dp))
    }
}
