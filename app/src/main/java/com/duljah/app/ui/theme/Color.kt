// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import com.duljah.app.domain.DayPart

/**
 * Emerald Serenity: emerald and mist, a warm light for what is done, and a little date-brown for what waits.
 * There is no red anywhere, also not for errors: a missed day is not a failure (PRD 7, C11).
 * Every text pair is checked for WCAG AA in ColorContrastTest.
 */
internal object Palette {
    val Deep = Color(0xFF0B3B2E)
    val Emerald = Color(0xFF0A6B4F)
    val Mint = Color(0xFF8FD9BC)
    val Ink = Color(0xFF13251E)
    val Date = Color(0xFF7A5420)
    /** The light in the door. */
    val Glow = Color(0xFFFFE7B3)
    val Gold = Color(0xFFFFB843)
    /** The quieter words on a deep panel. */
    val OnDeep = Color(0xFFDDEBE4)
    /** Words on the mint button of a deep panel. */
    val OnMint = Color(0xFF082E20)
    /** The dark room behind the door of Deen Focus, where its light begins, and the way to it that is still open. */
    val Room = Color(0xFF06291F)
    val LightTop = Color(0xFFFFF4D9)
    val Way = Color(0xFF7FB3A0)
    /** The ring of a step that is still missing. */
    val Missing = Color(0xFFD9921F)
    val Track = Color(0xFF2D6852)
    /** A name on the ground of the lock screen. */
    val Pill = Color(0xFF124938)
}

/** What one hour of the day looks like in the door of light (design/SPEC.md, section 4). */
internal class DoorSky(
    /** The sky from the point of the arch to the horizon, at [STOPS]. No text stands below the third: the horizon is bright. */
    val sky: List<Color>,
    val glow: Color,
    val glowRadius: Float,
    val glowStrength: Float,
    /** The middle of the glow, or null when it goes with the sun. */
    val glowAt: Offset?,
    val hillBack: Color,
    val hillFront: Color,
    val stars: Float,
) {
    companion object {
        val STOPS = listOf(0f, .52f, .86f, 1f)
    }
}

private fun sky(vararg colors: Long) = colors.map { Color(it) }

/** The sky of [part], or the one without an hour while no place is set. Checked in ColorContrastTest for white and for [Palette.Glow]. */
internal fun doorSkyOf(part: DayPart?): DoorSky = when (part) {
    DayPart.DAWN -> DoorSky(sky(0xFF0D2140, 0xFF1F4563, 0xFF4B4A69, 0xFFFFB98A), Color(0xFFFF9F73), 72f, .55f, Offset(195f, 306f), Color(0xFF3A4A63), Color(0xFF1C3247), .45f)
    DayPart.DAY -> DoorSky(sky(0xFF0A4C66, 0xFF0F6078, 0xFF18657A, 0xFFC9EBDD), Color(0xFFFFF3C4), 125f, .45f, null, Color(0xFF5FA08E), Color(0xFF1F6B57), 0f)
    DayPart.AFTERNOON -> DoorSky(sky(0xFF0A4A3D, 0xFF17614B, 0xFF5A6437, 0xFFFFCB6B), Color(0xFFFFCB6B), 130f, .5f, null, Color(0xFF8A7A3C), Color(0xFF1D5440), 0f)
    // The drawing has .55, with which the time left in the door is a little too pale (4.43 to 1).
    DayPart.DUSK -> DoorSky(sky(0xFF2B1C4C, 0xFF672B58, 0xFF8F3C46, 0xFFFFB45F), Color(0xFFFF9A4D), 76f, .5f, Offset(250f, 306f), Color(0xFF6B2F4A), Color(0xFF331F3E), .25f)
    DayPart.NIGHT -> DoorSky(sky(0xFF061A2C, 0xFF0A2D3B, 0xFF12443F, 0xFF3C8A70), Color(0xFFFFF1CC), 90f, .22f, Offset(195f, 92f), Color(0xFF1B5548), Color(0xFF0B3029), .95f)
    null -> DoorSky(sky(0xFF0A4F3C, 0xFF0F664C, 0xFF1C634C, 0xFFBFE5CF), Color(0xFFFFF3C4), 66f, .35f, Offset(195f, 306f), Color(0xFF5BA083), Color(0xFF1A6149), 0f)
}

/** The sky of the page Today, design/today-v3: [sky] from the top to the horizon, the arch from its point to its feet, and the hills on which the five prayers stand. */
internal class TodaySky(val sky: List<Color>, val archTop: Color, val archFoot: Color, val hillTop: Color, val hillFoot: Color, val glow: Color, val stars: Boolean, val moon: Boolean = stars)

/** The sky of [part], or the one without an hour while no place is set. Checked in ColorContrastTest wherever a text stands. */
internal fun skyOf(part: DayPart?): TodaySky = when (part) {
    DayPart.DAWN -> TodaySky(sky(0xFF0B1B38, 0xFF1A3A58, 0xFF3F4F72, 0xFFD98F78), Color(0xFF38597B), Color(0xFFE9A78A), Color(0xFF22364A), Color(0xFF122433), Color(0xFFFFB08F).copy(alpha = .22f), true)
    DayPart.DAY -> TodaySky(sky(0xFF063A52, 0xFF0A4C63, 0xFF125A6B, 0xFF6FB0A8), Color(0xFF125F74), Color(0xFF8CC8BE), Color(0xFF1B5A50), Color(0xFF0C3A35), Color(0xFFD8F2E4).copy(alpha = .08f), false)
    DayPart.AFTERNOON -> TodaySky(sky(0xFF06382F, 0xFF0B4E3F, 0xFF245B43, 0xFF8E7A3F), Color(0xFF1F6A50), Color(0xFFD9A74E), Color(0xFF14493A), Color(0xFF083228), Color(0xFFFFD98A).copy(alpha = .20f), false)
    DayPart.DUSK -> TodaySky(sky(0xFF1D1538, 0xFF46244F, 0xFF6E3450, 0xFFD98552), Color(0xFF6A3558), Color(0xFFF0A062), Color(0xFF3A2340), Color(0xFF221629), Color(0xFFFFA665).copy(alpha = .24f), true)
    DayPart.NIGHT -> TodaySky(sky(0xFF030F1B, 0xFF07222F, 0xFF0D3C3E, 0xFF1F6A5A), Color(0xFF1C5A5E), Color(0xFF3E9A83), Color(0xFF0D3B35), Color(0xFF072A26), Color(0xFF9FE3C8).copy(alpha = .28f), true)
    null -> TodaySky(sky(0xFF063A2D, 0xFF0A5240, 0xFF14644D, 0xFF5FA98B), Color(0xFF1A6B53), Color(0xFF8CCBB0), Color(0xFF114A3B), Color(0xFF083228), Color(0xFFBFE5CF).copy(alpha = .16f), false)
}

/** The green top of the Quran tab, design/quran-v3. It is the same at every hour and in both themes. */
internal object Green {
    val TOP = Color(0xFF05291F)
    val MIDDLE = Color(0xFF0A4635)
    val FOOT = Color(0xFF0D5C45)
    /** Where the middle stands. */
    const val MIDDLE_AT = .46f
    /** The light in the arch, from its point down, and the golden light behind the book. */
    val ARCH_TOP = Color(0xFF1F6A50).copy(alpha = .5f)
    val ARCH_FOOT = Color(0xFF2C8262).copy(alpha = .25f)
    // Drawn with .55; a little less keeps 4.5 to 1 for the last line above the book.
    val LAMP = Color(0xFFFFD98A).copy(alpha = .5f)
    /** The lower edge of the green that stays while a page is scrolled. */
    val STAYS = Color(0xFF0A3A2D)
    /** The tabs: their ground, the word of an open one, and the others. */
    val TABS = Color.White.copy(alpha = .12f)
    val ON_CHOSEN = Color(0xFF0A4A38)
    val ON_TABS = Color(0xFFE4EFE9)
    /** The lower edge of the head of Amal, which stays while the page is scrolled. */
    val HEAD = Color(0xFF07301F)
    /** The ground of the two round buttons beside the white one. */
    val ROUND = Color.White.copy(alpha = .14f)
    /** The light in the arch of beads, from its point down, and the golden light behind the button. */
    val BEADS_TOP = Color(0xFF2A7D5F).copy(alpha = .42f)
    val BEADS_FOOT = Color(0xFF2A7D5F).copy(alpha = .08f)
    val BEADS_LAMP = Color(0xFFFFD98A).copy(alpha = .3f)
    /** A bead that is not lit yet, and a lit one from its light spot to its edge, with the light around it. */
    val BEAD = Color(0xFFCFE6DB).copy(alpha = .26f)
    val LIT = listOf(Color(0xFFFFF3D2), Color(0xFFFFD278), Color(0xFFE9A93F))
    val LIT_AROUND = Color(0xFFFFD98A).copy(alpha = .16f)
    /** The next goal on Today, design/today-goals: its ground, the line below its name, and its three dots. */
    val GOAL = listOf(Color(0xFF0A3B2C), Color(0xFF0C5A43))
    val GOAL_LAMP = Color(0xFFFFD98A).copy(alpha = .26f)
    val GOAL_TEXT = Color(0xFFD5E8DE)
    val GOAL_DOTS = Color(0xFFCFE6DB)
    /** The three arches of Progress, and the light behind them. */
    val PRAYER = Color(0xFFFFCB62)
    val QURAN = Color(0xFF74E0B6)
    val AMAL = Color(0xFFA9D8F7)
    val ARCHES_LAMP = Color(0xFFFFD98A).copy(alpha = .24f)
    /** The golden light below the arch of the Khatm. */
    val KHATM_LAMP = Color(0xFFFFD98A).copy(alpha = .26f)
    /** Behind the seven days, and the days: the others, the chosen one from its point down, and one on which nothing was read. */
    val DAYS_LAMP = Color(0xFFFFD98A).copy(alpha = .16f)
    val DAY = Color(0xFF8FC9B1).copy(alpha = .55f)
    val DAY_CHOSEN = listOf(Color(0xFFFFEBBF), Color(0xFFF2B955))
    val DAY_NONE = Color.White.copy(alpha = .22f)
    val DAY_LETTER = Color(0xFFD3E4DB)
}

/**
 * The three colours of the page Progress, design/progress-v3: prayer, Quran and Amal, each always with its icon and its name.
 * [strong] is what was written down, [empty] what holds nothing yet, [word] a text in the colour.
 */
internal class ProgressInk(val strong: Color, val ground: Color, val empty: Color, val word: Color = strong)

/** The colours of the charts. [bars] are the days before today; [some], [none] and [later] the days of the month with their numbers. */
internal class ProgressTones(
    val prayer: ProgressInk, val quran: ProgressInk, val amal: ProgressInk, val plain: Color, val bars: Color,
    val some: Color, val none: Color, val later: Color, val onLater: Color, val begun: Color,
    /** On the tab Daily: a day on which something was done, and the bars of the reasons. */
    val pale: Color, val reasons: Color,
)

internal val LightProgress = ProgressTones(
    // The gold of the dots is too pale for letters.
    ProgressInk(Color(0xFFB4770F), Color(0xFFFCF4E3), Color(0xFFEEDDB8), Color(0xFF8C5A06)), ProgressInk(Palette.Emerald, Color(0xFFEAF4EE), Color(0xFFCDE3D7)),
    ProgressInk(Color(0xFF2F78A8), Color(0xFFEAF3F9), Color(0xFFCBDFEC), Color(0xFF25678F)), Color(0xFFF4F7F2), Color(0xFF7DBBA1),
    Color(0xFFA9D3BF), Color(0xFFE4EAE1), Color.White, Color(0xFF8A9A91), Color(0xFFBFE0D0),
    Color(0xFFC9E3D5), Color(0xFF7FB9A3),
)
internal val DarkProgress = ProgressTones(
    ProgressInk(Color(0xFFF0B95A), Color(0xFF2A2413), Color(0xFF4D4223)), ProgressInk(Palette.Mint, Color(0xFF14291F), Color(0xFF2B4A3B)),
    ProgressInk(Color(0xFF86C3EA), Color(0xFF132632), Color(0xFF2A4555)), Color(0xFF15231D), Color(0xFF4F9A7D),
    Color(0xFF2F6B53), Color(0xFF22332B), Color(0xFF0D1B16), Color(0xFF7E9287), Color(0xFF2F6B53),
    Color(0xFF2F6B53), Color(0xFF5C9B84),
)

@Composable
internal fun progressTones() = if (isLight(MaterialTheme.colorScheme)) LightProgress else DarkProgress

/** A page of settings: its quiet [ground], the cards on it, the [line] between two rows, what a row is set to, the arrow after it, and the [field] behind the three themes. */
internal class PageTones(val ground: Color, val card: Color, val line: Color, val value: Color, val arrow: Color, val field: Color)

internal val LightPage = PageTones(Color(0xFFF2F5F0), Color.White, Color(0xFFE9EFE6), Color(0xFF5B6F65), Color(0xFF9DB0A5), Color(0xFFEEF2EC))
internal val DarkPage = PageTones(Color(0xFF0B1611), Color(0xFF15241D), Color(0xFF22362C), Color(0xFFA6BDB2), Color(0xFF9DB0A5), Color(0xFF22362C))

@Composable
internal fun pageTones() = if (isLight(MaterialTheme.colorScheme)) LightPage else DarkPage

/** The ground of a quieter button on a sheet of the settings. */
@Composable
internal fun sheetButton() = if (isLight(MaterialTheme.colorScheme)) Color(0xFFEAF4EE) else MaterialTheme.colorScheme.surfaceContainerHighest

/** The ground of the field for telling friends. */
@Composable
internal fun shareGround() = if (isLight(MaterialTheme.colorScheme)) Color(0xFFDDEEE4) else Color(0xFF1D3A2C)

/** The green card of the app lock, the same in both themes. */
internal object LockGreen {
    /** Behind the app's sign where it stands on a tinted field. */
    val SIGN = Color(0xFF0A3B2C)
    val GROUND = listOf(Color(0xFF05291F), Color(0xFF0A4635), Color(0xFF0F6A50))
    val TITLE = Color(0xFFFFFFFE)
    val TEXT = Color(0xFFCFE6DB)
    val GOLD = Color(0xFFFFE7B3)
}

/** The ground of the few deep panels, from top to bottom. */
internal val DeepLight = Color(0xFF0A4635) to Color(0xFF0A6B4F)
internal val DeepDark = Color(0xFF0F4A39) to Color(0xFF0B3B2E)

internal val LightColors: ColorScheme = lightColorScheme(
    primary = Palette.Emerald,
    onPrimary = Color.White,
    primaryContainer = Palette.Deep,
    onPrimaryContainer = Color(0xFFEDF7F3),
    inversePrimary = Palette.Mint,
    secondary = Color(0xFF466959),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE1EADC),
    onSecondaryContainer = Color(0xFF0F3E2D),
    tertiary = Palette.Date,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFF3E8D3),
    onTertiaryContainer = Color(0xFF4A3110),
    error = Palette.Date,
    onError = Color.White,
    errorContainer = Color(0xFFF3E8D3),
    onErrorContainer = Color(0xFF4A3110),
    background = Color.White,
    onBackground = Palette.Ink,
    surface = Color.White,
    onSurface = Palette.Ink,
    surfaceVariant = Color(0xFFE1EADC),
    onSurfaceVariant = Color(0xFF51695E),
    surfaceTint = Palette.Emerald,
    surfaceBright = Color.White,
    surfaceDim = Color(0xFFE1EADC),
    surfaceContainerLowest = Color.White,
    // The tonal ground: only for what the user acts on or has chosen.
    surfaceContainerLow = Color(0xFFEFF4EC),
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color.White,
    // The track of a ring or a bar.
    surfaceContainerHighest = Color(0xFFE1EADC),
    inverseSurface = Color(0xFF223A2F),
    inverseOnSurface = Color(0xFFECF3F0),
    outline = Color(0xFF71897E),
    outlineVariant = Color(0xFFE6ECE3),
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
    tertiary = Palette.Glow,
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
    surfaceContainerLow = Color(0xFF1B3328),
    surfaceContainer = Color(0xFF12251E),
    surfaceContainerHigh = Color(0xFF1B3328),
    surfaceContainerHighest = Color(0xFF274235),
    inverseSurface = Color(0xFFE1EBE6),
    inverseOnSurface = Color(0xFF192B23),
    outline = Color(0xFF7E988C),
    outlineVariant = Color(0xFF22392E),
    scrim = Color.Black,
)

/** The reader in the app's dark theme. Its colours, and those made from them, stay as they are when the app's own change. */
internal val DarkReaderColors: ColorScheme = DarkColors.copy(
    tertiary = Color(0xFFE2C391), surfaceContainerLow = Color(0xFF15281F), surfaceContainerHighest = Color(0xFF274135), outlineVariant = Color(0xFF274235),
)

/** The lock screen: the same deep green by day and by night, so that it is known at a glance. */
internal val GateColors: ColorScheme = DarkReaderColors.copy(
    background = Palette.Deep, surface = Palette.Deep, onSurface = Color(0xFFEDF7F3), onBackground = Color(0xFFEDF7F3),
    onSurfaceVariant = Color(0xFFBAD5C8), surfaceContainerLow = Color(0xFF1C5540), surfaceContainerHighest = Color(0xFF2D6852),
    outlineVariant = Color(0xFF588972), outline = Color(0xFF8CB6A2),
    secondaryContainer = Color(0xFF27614C), onSecondaryContainer = Color(0xFFE0F2EB),
)

/** The reader by day: warm paper, soft black ink, the app's emerald for the signs around the text. */
internal val PaperColors: ColorScheme = LightColors.copy(
    primary = Color(0xFF12664A),
    background = Color(0xFFFBF8F0), surface = Color(0xFFFBF8F0), onBackground = Color(0xFF1F1D18), onSurface = Color(0xFF1F1D18),
    onSurfaceVariant = Color(0xFF5E5B4F), surfaceVariant = Color(0xFFE8EADF), surfaceContainerLowest = Color(0xFFFFFDF8), surfaceContainerLow = Color(0xFFFFFDF8), surfaceContainer = Color(0xFFFBF8F0),
    surfaceContainerHigh = Color(0xFFFFFDF8), surfaceContainerHighest = Color(0xFFEFEADC), surfaceDim = Color(0xFFE9E3D3),
    secondaryContainer = Color(0xFFE6EDE2), onSecondaryContainer = Color(0xFF143F2F), outlineVariant = Color(0xFFE5DFCF),
)

internal val SepiaColors: ColorScheme = LightColors.copy(
    primary = Color(0xFF285A41),
    background = Color(0xFFF5ECD7), surface = Color(0xFFF5ECD7), onBackground = Color(0xFF33291A), onSurface = Color(0xFF33291A),
    onSurfaceVariant = Color(0xFF5F5036), surfaceVariant = Color(0xFFE8EADF), surfaceContainerLow = Color(0xFFFBF5E6), surfaceContainer = Color(0xFFFBF5E6),
    surfaceContainerHigh = Color(0xFFFBF5E6), surfaceContainerHighest = Color(0xFFE8DBBD),
    secondaryContainer = Color(0xFFE8DBBD), onSecondaryContainer = Color(0xFF3E3018), outlineVariant = Color(0xFFE0D2B3),
    surfaceContainerLowest = Color(0xFFFBF5E6), surfaceDim = Color(0xFFDFD0AF),
)

internal val NightColors: ColorScheme = DarkReaderColors.copy(
    background = Color.Black, surface = Color.Black, onBackground = Color(0xFFCFD8D4), onSurface = Color(0xFFCFD8D4),
    surfaceContainerLow = Color(0xFF0F1914), surfaceContainer = Color(0xFF0F1914), surfaceDim = Color(0xFF0B120E), outlineVariant = Color(0xFF203129),
)
