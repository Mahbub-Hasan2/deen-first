// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/**
 * Forest, leaf and ivory, with a little date-brown for what waits or is locked.
 * There is no red anywhere, also not for errors: a missed day is not a failure (PRD 7, C11).
 * Every text pair is checked for WCAG AA in ColorContrastTest.
 */
internal object Palette {
    val Forest = Color(0xFF123D32)
    val Leaf = Color(0xFF1E6B50)
    val Mint = Color(0xFFA8D5B5)
    val Ivory = Color(0xFFF6F7F1)
    val Ink = Color(0xFF17251F)
    val Date = Color(0xFF7A5420)
    /** The light in the door. */
    val Glow = Color(0xFFF4E7C3)
}

internal val LightColors: ColorScheme = lightColorScheme(
    primary = Palette.Leaf,
    onPrimary = Color.White,
    primaryContainer = Palette.Forest,
    onPrimaryContainer = Color(0xFFEFF6EE),
    inversePrimary = Palette.Mint,
    secondary = Color(0xFF46645A),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDDEBDF),
    onSecondaryContainer = Color(0xFF14382D),
    tertiary = Palette.Date,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFF3E8D3),
    onTertiaryContainer = Color(0xFF4A3110),
    error = Palette.Date,
    onError = Color.White,
    errorContainer = Color(0xFFF3E8D3),
    onErrorContainer = Color(0xFF4A3110),
    background = Palette.Ivory,
    onBackground = Palette.Ink,
    surface = Palette.Ivory,
    onSurface = Palette.Ink,
    surfaceVariant = Color(0xFFE6EAE1),
    onSurfaceVariant = Color(0xFF55625B),
    surfaceTint = Palette.Leaf,
    surfaceBright = Color.White,
    surfaceDim = Color(0xFFDDE1D8),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color(0xFFFCFCF9),
    surfaceContainerHigh = Color(0xFFFFFFFF),
    surfaceContainerHighest = Color(0xFFE6EAE1),
    inverseSurface = Color(0xFF26352F),
    inverseOnSurface = Color(0xFFEFF2EA),
    outline = Color(0xFF76837C),
    outlineVariant = Color(0xFFDCE1D7),
    scrim = Color(0xFF0A1512),
)

internal val DarkColors: ColorScheme = darkColorScheme(
    primary = Palette.Mint,
    onPrimary = Color(0xFF0C2F25),
    primaryContainer = Color(0xFF1B4336),
    onPrimaryContainer = Color(0xFFE6F1E7),
    inversePrimary = Palette.Leaf,
    secondary = Color(0xFFB4CCBF),
    onSecondary = Color(0xFF1D352C),
    secondaryContainer = Color(0xFF26443A),
    onSecondaryContainer = Color(0xFFD9E9DD),
    tertiary = Color(0xFFE2C391),
    onTertiary = Color(0xFF3D290C),
    tertiaryContainer = Color(0xFF45351B),
    onTertiaryContainer = Color(0xFFF1DFC0),
    error = Color(0xFFE2C391),
    onError = Color(0xFF3D290C),
    errorContainer = Color(0xFF45351B),
    onErrorContainer = Color(0xFFF1DFC0),
    background = Color(0xFF101D19),
    onBackground = Color(0xFFE4EAE3),
    surface = Color(0xFF101D19),
    onSurface = Color(0xFFE4EAE3),
    surfaceVariant = Color(0xFF2A3F36),
    onSurfaceVariant = Color(0xFFABBAB1),
    surfaceTint = Palette.Mint,
    surfaceBright = Color(0xFF2B4238),
    surfaceDim = Color(0xFF0C1613),
    surfaceContainerLowest = Color(0xFF0C1613),
    surfaceContainerLow = Color(0xFF182A23),
    surfaceContainer = Color(0xFF152520),
    surfaceContainerHigh = Color(0xFF1E332B),
    surfaceContainerHighest = Color(0xFF2A3F36),
    inverseSurface = Color(0xFFE4EAE3),
    inverseOnSurface = Color(0xFF1B2823),
    outline = Color(0xFF82938A),
    outlineVariant = Color(0xFF2C4138),
    scrim = Color.Black,
)

/** The lock screen: the same deep green by day and by night, so that it is known at a glance. */
internal val GateColors: ColorScheme = DarkColors.copy(
    background = Palette.Forest, surface = Palette.Forest, onSurface = Color(0xFFF0F5EE), onBackground = Color(0xFFF0F5EE),
    onSurfaceVariant = Color(0xFFBCD0C4), surfaceContainerLow = Color(0xFF1B4A3D), surfaceContainerHighest = Color(0xFF2C5F50),
    outlineVariant = Color(0xFF5E8A79), outline = Color(0xFF8FB0A1),
    secondaryContainer = Color(0xFF285B4C), onSecondaryContainer = Color(0xFFE3F0E6),
)

internal val SepiaColors: ColorScheme = LightColors.copy(
    primary = Color(0xFF6B4A1B),
    background = Color(0xFFF5ECD7), surface = Color(0xFFF5ECD7), onBackground = Color(0xFF33291A), onSurface = Color(0xFF33291A),
    onSurfaceVariant = Color(0xFF5F5036), surfaceContainerLow = Color(0xFFFBF5E6), surfaceContainer = Color(0xFFFBF5E6),
    surfaceContainerHigh = Color(0xFFFBF5E6), surfaceContainerHighest = Color(0xFFE8DBBD),
    secondaryContainer = Color(0xFFE8DBBD), onSecondaryContainer = Color(0xFF3E3018), outlineVariant = Color(0xFFE0D2B3),
)

internal val NightColors: ColorScheme = DarkColors.copy(
    background = Color.Black, surface = Color.Black, onBackground = Color(0xFFD3D6CF), onSurface = Color(0xFFD3D6CF),
    surfaceContainerLow = Color(0xFF111916), surfaceContainer = Color(0xFF111916), outlineVariant = Color(0xFF223029),
)
