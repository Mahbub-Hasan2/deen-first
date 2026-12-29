// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app.ui.today

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.duljah.app.R
import com.duljah.app.data.PrayerChoices
import com.duljah.app.domain.FocusState
import com.duljah.app.domain.RamadanState
import com.duljah.app.ui.localDayOfMonth
import com.duljah.app.ui.quran.localNumber
import com.duljah.app.ui.ramadan.firstSuhoor
import com.duljah.app.ui.theme.Palette
import com.duljah.app.ui.theme.isLight
import com.duljah.app.ui.theme.section
import com.duljah.app.ui.theme.snug
import kotlin.math.cos
import kotlin.math.sin

/** The evening of Ramadan's tile, from its upper to its lower end; checked in ColorContrastTest. */
internal val LightEvening = listOf(Color(0xFF0A2D3B), Color(0xFF0A4B3A))
internal val DarkEvening = listOf(Color(0xFF0F3A4A), Color(0xFF115A46))
internal val EveningText = Color(0xFFC9DED5)

/** How long before Ramadan Today begins to count the days. */
internal const val RAMADAN_AHEAD = 60

/** Whether the tile speaks of Ramadan: in the sixty days before it, and as long as its end is told. While it lasts, its times stand above. */
internal fun RamadanState.hasTile() = this is RamadanState.Ended || this is RamadanState.Coming && days <= RAMADAN_AHEAD

/** The lock, which says [done] when all that is due is done and parts of a shared Amal are to come, and beside it Ramadan when it is near. A tile that is alone has the whole width; with large letters they stand below each other. */
@Composable
internal fun TodayTiles(focus: FocusState?, apps: Int, done: String?, ramadan: RamadanState?, choices: PrayerChoices, onLock: () -> Unit, onRamadan: () -> Unit, modifier: Modifier) {
    val near = ramadan?.takeIf { it.hasTile() }
    if (near != null && LocalDensity.current.fontScale > 1.3f) Column(modifier, Arrangement.spacedBy(12.dp)) {
        LockTile(focus, apps, done, Modifier.fillMaxWidth(), onLock)
        RamadanTile(near, choices, Modifier.fillMaxWidth(), onRamadan)
    } else Row(modifier.height(IntrinsicSize.Min), Arrangement.spacedBy(12.dp)) {
        LockTile(focus, apps, done, Modifier.weight(1f).fillMaxHeight(), onLock)
        if (near != null) RamadanTile(near, choices, Modifier.weight(1f).fillMaxHeight(), onRamadan)
    }
}

@Composable
private fun LockTile(focus: FocusState?, apps: Int, done: String?, modifier: Modifier, onOpen: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val card = cardTones().card
    // Null only for the moment in which today's goals are read.
    val words = focus?.let { LockWords.of(it, apps) }
    Tile(
        stringResource(R.string.today_lock), words?.let { stringResource(it.state) }, done?.takeIf { focus == FocusState.DONE } ?: words?.let { stringResource(it.text, localNumber(apps)) }.orEmpty(),
        c.onSurface, c.primary, c.onSurfaceVariant, modifier.clip(TileShape).background(card), onOpen,
    ) {
        if (words?.holds == true) Box(Modifier.offset((-4).dp).requiredSize(36.dp).background(c.primary, RoundedCornerShape(12.dp)), Alignment.Center) {
            Icon(painterResource(R.drawable.ic_lock), null, Modifier.size(22.dp), tint = c.onPrimary)
        } else Icon(painterResource(R.drawable.ic_lock), null, Modifier.size(26.dp), tint = c.primary)
    }
}

@Composable
private fun RamadanTile(s: RamadanState, choices: PrayerChoices, modifier: Modifier, onOpen: () -> Unit) {
    val evening = if (isLight(MaterialTheme.colorScheme)) LightEvening else DarkEvening
    val days = (s as? RamadanState.Coming)?.days
    val title = stringResource(if (days == null) R.string.ramadan_ended else if (days == 1) R.string.ramadan_tomorrow else R.string.ramadan_title)
    // Only the moon decides the day, so its date never stands without "expected".
    val text = if (days == null) stringResource(R.string.ramadan_ended_text)
    else listOfNotNull(firstSuhoor(s, choices), stringResource(R.string.today_expected, localDayOfMonth(s.first))).joinToString("\n")
    Tile(
        title, days?.takeIf { it > 1 }?.let { stringResource(R.string.today_days, localNumber(it)) }, text, Color.White, Palette.Glow, EveningText,
        modifier.clip(TileShape).drawWithCache {
            val sky = slanted(evening, size)
            onDrawBehind { drawRect(sky) }
        },
        onOpen,
    ) { Icon(painterResource(R.drawable.ic_moon), null, Modifier.size(26.dp), tint = Palette.Glow) }
}

/** The colours along a line of 150 degrees, as in the drawing: from the upper to the lower end. */
private fun slanted(colors: List<Color>, size: Size): Brush {
    val angle = Math.toRadians(150.0)
    val way = Offset(sin(angle).toFloat(), -cos(angle).toFloat())
    val half = (size.width * way.x + size.height * way.y) / 2
    val center = Offset(size.width / 2, size.height / 2)
    return Brush.linearGradient(colors, center - way * half, center + way * half)
}

private val TileShape = RoundedCornerShape(22.dp)
private val TILE_HIGH: Dp = 118.dp

@Composable
private fun Tile(name: String, end: String?, text: String, ink: Color, accent: Color, quiet: Color, modifier: Modifier, onOpen: () -> Unit, icon: @Composable () -> Unit) {
    val type = MaterialTheme.typography
    val said = listOfNotNull(name, end, text.ifEmpty { null }).joinToString(", ")
    Column(
        modifier.clickable(role = Role.Button, onClick = onOpen).clearAndSetSemantics { contentDescription = said; role = Role.Button; onClick { onOpen(); true } }
            .heightIn(min = TILE_HIGH).padding(16.dp),
        Arrangement.SpaceBetween,
    ) {
        Row(Modifier.fillMaxWidth().heightIn(min = 26.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
            // The ground of the lock reaches over the line, so that both tiles keep the same height.
            Box(Modifier.height(26.dp), Alignment.Center) { icon() }
            Text(end.orEmpty(), Modifier.weight(1f), style = type.bodySmall.snug(), fontWeight = FontWeight.SemiBold, color = accent, textAlign = TextAlign.End)
        }
        Column(Modifier.padding(top = 12.dp)) {
            Text(name, style = type.section.copy(fontSize = 17.sp).snug(), color = ink)
            Text(text, style = type.bodySmall.snug(18.sp), color = quiet)
        }
    }
}
