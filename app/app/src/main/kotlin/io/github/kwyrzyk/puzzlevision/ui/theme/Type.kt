package io.github.kwyrzyk.puzzlevision.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import io.github.kwyrzyk.puzzlevision.R

val PlexSansCondensed = FontFamily(
    Font(R.font.plex_sans_condensed_regular, FontWeight.Normal),
    Font(R.font.plex_sans_condensed_medium, FontWeight.Medium),
    Font(R.font.plex_sans_condensed_semibold, FontWeight.SemiBold),
    Font(R.font.plex_sans_condensed_bold, FontWeight.Bold)
)

/** For scrambles, numbers and times. */
val PlexMono = FontFamily(
    Font(R.font.plex_mono_regular, FontWeight.Normal),
    Font(R.font.plex_mono_medium, FontWeight.Medium),
    Font(R.font.plex_mono_semibold, FontWeight.SemiBold)
)

private fun sans(size: Int, weight: FontWeight = FontWeight.Normal) =
    TextStyle(fontFamily = PlexSansCondensed, fontWeight = weight, fontSize = size.sp)

private fun mono(size: Int, weight: FontWeight = FontWeight.Normal) =
    TextStyle(fontFamily = PlexMono, fontWeight = weight, fontSize = size.sp)

val AppTypography = Typography(
    headlineSmall = sans(26, FontWeight.SemiBold).copy(lineHeight = 27.sp),
    titleLarge = sans(24, FontWeight.SemiBold),
    titleMedium = sans(16, FontWeight.Bold),
    bodyLarge = sans(17),
    bodyMedium = sans(15),
    bodySmall = sans(14),
    labelLarge = sans(16, FontWeight.SemiBold),
    labelMedium = sans(13)
)

object MonoStyles {
    val Scramble = mono(13).copy(lineHeight = 19.sp)
    val Value = mono(16, FontWeight.Medium)
}
