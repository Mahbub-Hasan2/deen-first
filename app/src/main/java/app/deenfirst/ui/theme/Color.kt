// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import app.deenfirst.domain.DayPart

/**
 * Deep water, teal and mist, with a little date-brown for what waits.
 * There is no red anywhere, also not for errors: a missed day is not a failure (PRD 7, C11).
 * Every text pair is checked for WCAG AA in ColorContrastTest.
 */
internal object Palette {
    val Deep = Color(0xFF0F3A47)
    val Teal = Color(0xFF0B6B64)
    val Aqua = Color(0xFF8ED3C7)
    val Mist = Color(0xFFF3F7F7)
    val Ink = Color(0xFF12242B)
    val Date = Color(0xFF7A5420)
    /** The light in the door. */
    val Glow = Color(0xFFFFE7B3)
    val Gold = Color(0xFFFFB843)
}

/** One colour for each kind of setting, so that it is found without reading. White icons are readable on all of them. */
internal object Badge {
    val Quran = Color(0xFF0B6B64)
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
    DayPart.NIGHT -> Color(0xFF0A1B2E) to Color(0xFF1C4A60)
    DayPart.DAWN -> Color(0xFF22406B) to Color(0xFF7A6587)
    DayPart.DAY -> Color(0xFF0F5C7C) to Color(0xFF24786F)
    DayPart.AFTERNOON -> Color(0xFF1F5A6E) to Color(0xFF82652F)
    DayPart.DUSK -> Color(0xFF28305E) to Color(0xFF86586A)
}

internal val LightColors: ColorScheme = lightColorScheme(
    primary = Palette.Teal,
    onPrimary = Color.White,
    primaryContainer = Palette.Deep,
    onPrimaryContainer = Color(0xFFEDF6F7),
    inversePrimary = Palette.Aqua,
    secondary = Color(0xFF45636A),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDCEDEC),
    onSecondaryContainer = Color(0xFF0D3A40),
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
    surfaceVariant = Color(0xFFE3EBEB),
    onSurfaceVariant = Color(0xFF50626A),
    surfaceTint = Palette.Teal,
    surfaceBright = Color.White,
    surfaceDim = Color(0xFFD8E1E2),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color(0xFFFAFCFC),
    surfaceContainerHigh = Color(0xFFFFFFFF),
    surfaceContainerHighest = Color(0xFFE3EBEB),
    inverseSurface = Color(0xFF21343B),
    inverseOnSurface = Color(0xFFECF2F3),
    outline = Color(0xFF70838A),
    outlineVariant = Color(0xFFDAE3E4),
    scrim = Color(0xFF081217),
)

internal val DarkColors: ColorScheme = darkColorScheme(
    primary = Palette.Aqua,
    onPrimary = Color(0xFF06302F),
    primaryContainer = Color(0xFF164450),
    onPrimaryContainer = Color(0xFFE2F1F3),
    inversePrimary = Palette.Teal,
    secondary = Color(0xFFB0CAD0),
    onSecondary = Color(0xFF1A333A),
    secondaryContainer = Color(0xFF1F3E46),
    onSecondaryContainer = Color(0xFFD5E9EC),
    tertiary = Color(0xFFE2C391),
    onTertiary = Color(0xFF3D290C),
    tertiaryContainer = Color(0xFF45351B),
    onTertiaryContainer = Color(0xFFF1DFC0),
    error = Color(0xFFE2C391),
    onError = Color(0xFF3D290C),
    errorContainer = Color(0xFF45351B),
    onErrorContainer = Color(0xFFF1DFC0),
    background = Color(0xFF0C171C),
    onBackground = Color(0xFFE1E9EB),
    surface = Color(0xFF0C171C),
    onSurface = Color(0xFFE1E9EB),
    surfaceVariant = Color(0xFF263A42),
    onSurfaceVariant = Color(0xFFA5B8BE),
    surfaceTint = Palette.Aqua,
    surfaceBright = Color(0xFF283F48),
    surfaceDim = Color(0xFF081115),
    surfaceContainerLowest = Color(0xFF081115),
    surfaceContainerLow = Color(0xFF142329),
    surfaceContainer = Color(0xFF112026),
    surfaceContainerHigh = Color(0xFF1A2D34),
    surfaceContainerHighest = Color(0xFF263A42),
    inverseSurface = Color(0xFFE1E9EB),
    inverseOnSurface = Color(0xFF18262C),
    outline = Color(0xFF7D9299),
    outlineVariant = Color(0xFF263B43),
    scrim = Color.Black,
)

/** The lock screen: the same deep green by day and by night, so that it is known at a glance. */
internal val GateColors: ColorScheme = DarkColors.copy(
    background = Palette.Deep, surface = Palette.Deep, onSurface = Color(0xFFEDF6F7), onBackground = Color(0xFFEDF6F7),
    onSurfaceVariant = Color(0xFFB9D0D6), surfaceContainerLow = Color(0xFF194A58), surfaceContainerHighest = Color(0xFF2A5D6B),
    outlineVariant = Color(0xFF56808B), outline = Color(0xFF8AB0B8),
    secondaryContainer = Color(0xFF255663), onSecondaryContainer = Color(0xFFDFF0F3),
)

internal val SepiaColors: ColorScheme = LightColors.copy(
    primary = Color(0xFF6B4A1B),
    background = Color(0xFFF5ECD7), surface = Color(0xFFF5ECD7), onBackground = Color(0xFF33291A), onSurface = Color(0xFF33291A),
    onSurfaceVariant = Color(0xFF5F5036), surfaceContainerLow = Color(0xFFFBF5E6), surfaceContainer = Color(0xFFFBF5E6),
    surfaceContainerHigh = Color(0xFFFBF5E6), surfaceContainerHighest = Color(0xFFE8DBBD),
    secondaryContainer = Color(0xFFE8DBBD), onSecondaryContainer = Color(0xFF3E3018), outlineVariant = Color(0xFFE0D2B3),
)

internal val NightColors: ColorScheme = DarkColors.copy(
    background = Color.Black, surface = Color.Black, onBackground = Color(0xFFCFD6D8), onSurface = Color(0xFFCFD6D8),
    surfaceContainerLow = Color(0xFF0F1719), surfaceContainer = Color(0xFF0F1719), outlineVariant = Color(0xFF1F2D32),
)
