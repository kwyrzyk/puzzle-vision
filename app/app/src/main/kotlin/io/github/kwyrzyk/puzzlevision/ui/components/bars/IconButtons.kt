package io.github.kwyrzyk.puzzlevision.ui.components.bars

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.kwyrzyk.puzzlevision.R
import io.github.kwyrzyk.puzzlevision.ui.theme.DisMissTheme
import io.github.kwyrzyk.puzzlevision.ui.theme.Palette
import io.github.kwyrzyk.puzzlevision.ui.theme.PlexMono

/** Choice bars use 36 dp buttons, header bars 44 dp. */
val ChoiceBarButtonSize = 36.dp
val HeaderBarButtonSize = 44.dp

@Composable
fun SettingsButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    SquareIconButton(
        R.drawable.ic_gear,
        R.string.cd_settings,
        22.dp,
        ChoiceBarButtonSize,
        onClick,
        modifier
    )
}

@Composable
fun BackButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    SquareIconButton(
        R.drawable.ic_back,
        R.string.cd_back,
        20.dp,
        HeaderBarButtonSize,
        onClick,
        modifier
    )
}

/** Explanation of the screen; always top right. */
@Composable
fun InfoButton(onClick: () -> Unit, modifier: Modifier = Modifier, size: Dp = ChoiceBarButtonSize) {
    val description = stringResource(R.string.cd_info)
    val letterSize = with(LocalDensity.current) { (size * 0.42f).toSp() }
    val letterStyle = TextStyle(
        fontFamily = PlexMono,
        fontWeight = FontWeight.SemiBold,
        fontSize = letterSize
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .border(1.dp, Palette.TextSecondary, CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description }
    ) {
        Text(
            text = stringResource(R.string.info_symbol),
            color = Palette.Text,
            style = letterStyle
        )
    }
}

@Composable
private fun SquareIconButton(
    @DrawableRes icon: Int,
    @StringRes description: Int,
    iconSize: Dp,
    size: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(2.dp)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(shape)
            .border(1.dp, Palette.Line, shape)
            .clickable(role = Role.Button, onClick = onClick)
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = stringResource(description),
            tint = Palette.Text,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0E0F11)
@Composable
private fun IconButtonsPreview() {
    DisMissTheme {
        Row {
            SettingsButton(onClick = {})
            InfoButton(onClick = {})
            BackButton(onClick = {})
            InfoButton(onClick = {}, size = HeaderBarButtonSize)
        }
    }
}
