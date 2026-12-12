package io.github.kwyrzyk.puzzlevision.ui.components.verdict

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.kwyrzyk.puzzlevision.R
import io.github.kwyrzyk.puzzlevision.ui.components.cornerMarks
import io.github.kwyrzyk.puzzlevision.ui.theme.DisMissTheme
import io.github.kwyrzyk.puzzlevision.ui.theme.Palette

/** Never only a color: each verdict has its own icon and title. */
enum class VerdictKind(
    @get:DrawableRes val icon: Int,
    @get:StringRes val title: Int,
    val color: Color
) {
    Match(R.drawable.ic_verdict_match, R.string.verdict_match, Palette.Match),
    Warning(R.drawable.ic_verdict_warning, R.string.verdict_warning, Palette.Warning),
    Mismatch(R.drawable.ic_verdict_mismatch, R.string.verdict_mismatch, Palette.Mismatch),
    Impossible(R.drawable.ic_verdict_impossible, R.string.verdict_impossible, Palette.Mismatch),
    Unreadable(R.drawable.ic_verdict_unreadable, R.string.verdict_unreadable, Palette.Text)
}

@Composable
fun VerdictBanner(kind: VerdictKind, details: String?, modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .cornerMarks(kind.color)
            .padding(horizontal = 20.dp, vertical = 18.dp)
    ) {
        // The title next to it says the same, so the icon is not read out.
        Icon(
            painterResource(kind.icon),
            contentDescription = null,
            tint = kind.color,
            modifier = Modifier.size(40.dp)
        )
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                stringResource(kind.title),
                color = kind.color,
                style = MaterialTheme.typography.headlineSmall
            )
            if (details != null) {
                Text(
                    details,
                    color = Palette.TextSecondary,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0E0F11, widthDp = 390)
@Composable
private fun VerdictBannerPreview() {
    DisMissTheme {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            VerdictKind.entries.forEach { VerdictBanner(it, details = "3 cells differ") }
        }
    }
}
