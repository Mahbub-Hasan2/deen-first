// SPDX-License-Identifier: GPL-3.0-or-later
// The pages of the settings: cards on a quiet ground (design/settings-v3/SPEC.md).
package com.duljah.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.duljah.app.ui.theme.pageTones

/** On a page with cards the colours that hold elsewhere, for what lies over the page; null on every other page. */
internal val LocalCards = staticCompositionLocalOf<ColorScheme?> { null }

/** The page itself. What has a tonal ground elsewhere stands here on the quiet ground, and gets that of a card. */
@Composable
internal fun CardPage(content: @Composable () -> Unit) {
    val c = MaterialTheme.colorScheme
    val tones = pageTones()
    CompositionLocalProvider(LocalCards provides c) {
        MaterialTheme(remember(c, tones) { c.copy(background = tones.ground, surface = tones.ground, surfaceContainerLow = tones.card) }, content = content)
    }
}

/** A card, with the colours that hold on it. */
@Composable
internal fun PageCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val own = LocalCards.current ?: MaterialTheme.colorScheme
    val card = pageTones().card
    MaterialTheme(remember(own, card) { own.copy(surface = card) }) {
        // The rows bring 20 dp of their own; the card has them 4 dp nearer to its edge.
        Column(modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(card).padding(vertical = 8.dp).outset(4.dp), content = content)
    }
}

/** A sheet over the page looks as it does everywhere. */
@Composable
internal fun OffCards(content: @Composable () -> Unit) {
    val own = LocalCards.current ?: return content()
    CompositionLocalProvider(LocalCards provides null) { MaterialTheme(own, content = content) }
}
