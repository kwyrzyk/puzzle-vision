package io.github.kwyrzyk.puzzlevision.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.kwyrzyk.puzzlevision.R
import io.github.kwyrzyk.puzzlevision.ui.theme.Palette

/** The state preview on or off: filled when on, a light frame when off; [icon] is the net. */
@Composable
fun NetToggle(
    on: Boolean,
    onChange: (Boolean) -> Unit,
    @DrawableRes icon: Int,
    modifier: Modifier = Modifier
) {
    val description = stringResource(R.string.cd_state_preview)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(48.dp)
            .border(1.dp, Palette.Text)
            .background(if (on) Palette.Text else Palette.Background)
            .toggleable(on, role = Role.Switch, onValueChange = onChange)
            .semantics { contentDescription = description }
    ) {
        Icon(
            painterResource(icon),
            contentDescription = null,
            tint = if (on) Palette.Background else Palette.Text
        )
    }
}
