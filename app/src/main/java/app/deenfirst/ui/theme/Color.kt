// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import app.deenfirst.domain.DayPart

/**
 * Emerald Serenity: emerald and mist, a warm light for what is done, and a little date-brown for what waits.
 * There is no red anywhere, also not for errors: a missed day is not a failure (PRD 7, C11).
 * Every text pair is checked for WCAG AA in ColorContrastTest.
 */
internal object Palette {
    val Deep = Color(0xFF0B3B2E)
    val Emerald = Color(0xFF0A6B4F)
    val Mint = Color(0xFF8FD9BC)
    val Mist = Color(0xFFF4F7F3)
    val Ink = Color(0xFF13251E)
    val Date = Color(0xFF7A5420)
    /** The light in the door. */
    val Glow = Color(0xFFFFE7B3)
    val Gold = Color(0xFFFFB843)
}

/** One colour for each kind of setting, so that it is found without reading. White icons are readable on all of them. */
internal object Badge {
    val Quran = Color(0xFF0A6B4F)
    val Lock = Color(0xFF2B5FA8)
    val Reminders = Color(0xFFA85E00)
    val Prayer = Color(0xFF5A54A6)
    val Reading = Color(0xFF3F6E2F)
    val Language = Color(0xFF1F6F8B)
    val Look = Color(0xFF8A4B7C)
    val Quiet = Color(0xFF56707A)
}

/** The sky above Today: from the top of the screen to the horizon. White letters are readable on both. */
internal fun skyOf(part: DayPart): Pair<Color, Color> = when (part) {
    DayPart.NIGHT -> Color(0xFF06221B) to Color(0xFF0F4A39)
    DayPart.DAWN -> Color(0xFF0D3B3A) to Color(0xFF4F6B57)
    DayPart.DAY -> Color(0xFF0A4F3C) to Color(0xFF117353)
    DayPart.AFTERNOON -> Color(0xFF0E4E3B) to Color(0xFF3E6E45)
    DayPart.DUSK -> Color(0xFF0B3A35) to Color(0xFF5B5D45)
}

internal val LightColors: ColorScheme = lightColorScheme(
    primary = Palette.Emerald,
    onPrimary = Color.White,
    primaryContainer = Palette.Deep,
    onPrimaryContainer = Color(0xFFEDF7F3),
    inversePrimary = Palette.Mint,
    secondary = Color(0xFF466959),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDDECE5),
    onSecondaryContainer = Color(0xFF0F3E2D),
    tertiary = Palette.Date,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFF3E8D3),
    onTertiaryContainer = Color(0xFF4A3110),
    error = Palette.Date,
    onError = Color.White,
    errorContainer = Color(0xFFF3E8D3),
    onErrorContainer = Color(0xFF4A3110),
    background = Palette.Mist,
    onBackground = Palette.Ink,
    surface = Palette.Mist,
    onSurface = Palette.Ink,
    surfaceVariant = Color(0xFFE3EBE7),
    onSurfaceVariant = Color(0xFF51695E),
    surfaceTint = Palette.Emerald,
    surfaceBright = Color.White,
    surfaceDim = Color(0xFFD8E2DD),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color(0xFFFAFCFB),
    surfaceContainerHigh = Color(0xFFFFFFFF),
    surfaceContainerHighest = Color(0xFFE3EBE7),
    inverseSurface = Color(0xFF223A2F),
    inverseOnSurface = Color(0xFFECF3F0),
    outline = Color(0xFF71897E),
    outlineVariant = Color(0xFFDAE4DF),
    scrim = Color(0xFF091611),
)

internal val DarkColors: ColorScheme = darkColorScheme(
    primary = Palette.Mint,
    onPrimary = Color(0xFF082E20),
    primaryContainer = Color(0xFF184E3A),
    onPrimaryContainer = Color(0xFFE3F2ED),
    inversePrimary = Palette.Emerald,
    secondary = Color(0xFFB1CFC1),
    onSecondary = Color(0xFF1B392E),
    secondaryContainer = Color(0xFF214437),
    onSecondaryContainer = Color(0xFFD6EBE3),
    tertiary = Color(0xFFE2C391),
    onTertiary = Color(0xFF3D290C),
    tertiaryContainer = Color(0xFF45351B),
    onTertiaryContainer = Color(0xFFF1DFC0),
    error = Color(0xFFE2C391),
    onError = Color(0xFF3D290C),
    errorContainer = Color(0xFF45351B),
    onErrorContainer = Color(0xFFF1DFC0),
    background = Color(0xFF0D1B16),
    onBackground = Color(0xFFE1EBE6),
    surface = Color(0xFF0D1B16),
    onSurface = Color(0xFFE1EBE6),
    surfaceVariant = Color(0xFF274135),
    onSurfaceVariant = Color(0xFFA6BDB2),
    surfaceTint = Palette.Mint,
    surfaceBright = Color(0xFF294739),
    surfaceDim = Color(0xFF091410),
    surfaceContainerLowest = Color(0xFF091410),
    surfaceContainerLow = Color(0xFF15281F),
    surfaceContainer = Color(0xFF12251E),
    surfaceContainerHigh = Color(0xFF1B3328),
    surfaceContainerHighest = Color(0xFF274135),
    inverseSurface = Color(0xFFE1EBE6),
    inverseOnSurface = Color(0xFF192B23),
    outline = Color(0xFF7E988C),
    outlineVariant = Color(0xFF274235),
    scrim = Color.Black,
)

/** The lock screen: the same deep green by day and by night, so that it is known at a glance. */
internal val GateColors: ColorScheme = DarkColors.copy(
    background = Palette.Deep, surface = Palette.Deep, onSurface = Color(0xFFEDF7F3), onBackground = Color(0xFFEDF7F3),
    onSurfaceVariant = Color(0xFFBAD5C8), surfaceContainerLow = Color(0xFF1C5540), surfaceContainerHighest = Color(0xFF2D6852),
    outlineVariant = Color(0xFF588972), outline = Color(0xFF8CB6A2),
    secondaryContainer = Color(0xFF27614C), onSecondaryContainer = Color(0xFFE0F2EB),
)

internal val SepiaColors: ColorScheme = LightColors.copy(
    primary = Color(0xFF6B4A1B),
    background = Color(0xFFF5ECD7), surface = Color(0xFFF5ECD7), onBackground = Color(0xFF33291A), onSurface = Color(0xFF33291A),
    onSurfaceVariant = Color(0xFF5F5036), surfaceContainerLow = Color(0xFFFBF5E6), surfaceContainer = Color(0xFFFBF5E6),
    surfaceContainerHigh = Color(0xFFFBF5E6), surfaceContainerHighest = Color(0xFFE8DBBD),
    secondaryContainer = Color(0xFFE8DBBD), onSecondaryContainer = Color(0xFF3E3018), outlineVariant = Color(0xFFE0D2B3),
)

internal val NightColors: ColorScheme = DarkColors.copy(
    background = Color.Black, surface = Color.Black, onBackground = Color(0xFFCFD8D4), onSurface = Color(0xFFCFD8D4),
    surfaceContainerLow = Color(0xFF0F1914), surfaceContainer = Color(0xFF0F1914), outlineVariant = Color(0xFF203129),
)
