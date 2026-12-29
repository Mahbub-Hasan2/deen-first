// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app.ui.theme

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.duljah.app.R

@OptIn(ExperimentalTextApi::class)
private fun anek(weight: Int) = Font(R.font.anek_bangla, FontWeight(weight), variationSettings = FontVariation.Settings(FontVariation.weight(weight)))

/** Anek Bangla (SIL OFL 1.1): Bengali and Latin letters drawn as one family. */
private val Anek = FontFamily(anek(400), anek(500), anek(600), anek(700))

/** Languages Anek has letters for. Every other language uses the phone's own font. */
private val anekLanguages = setOf("bn", "as", "en", "ms", "id", "fr", "es", "de", "tr")

/**
 * For a name and the smaller words under it. Anek keeps room for Bengali signs above and below every text,
 * so two texts below each other would stand too far apart.
 */
@Composable
@ReadOnlyComposable
fun tight(): Arrangement.Vertical =
    if (LocalConfiguration.current.locales[0].language in anekLanguages) Arrangement.spacedBy((-5).dp) else Arrangement.Top

/**
 * One line exactly as high as the drawings have it, for names with something close above or below them. Anek's own room for signs is left out;
 * other languages keep the height of their font, because their letters may need it.
 */
@Composable
@ReadOnlyComposable
fun TextStyle.snug(height: TextUnit = (fontSize.value * 1.3f).sp): TextStyle =
    if (LocalConfiguration.current.locales[0].language in anekLanguages) copy(
        lineHeight = height, lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both, LineHeightStyle.Mode.Tight),
    ) else this

/** What a row is called. */
val Typography.rowName: TextStyle get() = titleMedium.copy(fontSize = 16.sp, lineHeight = 24.sp)

/** The heading above the rows of a part of a page. */
val Typography.section: TextStyle get() = titleLarge.copy(fontSize = 18.sp, lineHeight = 27.sp)

/** Lines are higher than in Material's defaults: Bengali and Arabic have signs above and below the letters. */
internal fun typographyFor(language: String): Typography {
    val family = if (language in anekLanguages) Anek else FontFamily.Default
    fun style(size: Int, line: Int, weight: Int) = TextStyle(
        fontFamily = family, fontWeight = FontWeight(weight), fontSize = size.sp, lineHeight = line.sp,
        lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
    )
    return Typography(
        displayLarge = style(64, 76, 600), displayMedium = style(48, 60, 600), displaySmall = style(42, 52, 600),
        headlineLarge = style(30, 41, 600), headlineMedium = style(27, 38, 600), headlineSmall = style(25, 35, 600),
        titleLarge = style(21, 31, 600), titleMedium = style(17, 26, 500), titleSmall = style(15, 23, 600),
        bodyLarge = style(17, 27, 400), bodyMedium = style(15, 24, 400), bodySmall = style(14, 21, 400),
        labelLarge = style(16, 23, 600), labelMedium = style(14, 20, 500), labelSmall = style(14, 18, 500),
    )
}
