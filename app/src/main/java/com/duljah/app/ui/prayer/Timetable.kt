// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app.ui.prayer

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.duljah.app.R
import com.duljah.app.domain.DayPart
import com.duljah.app.domain.Prayer
import com.duljah.app.domain.PrayerState
import com.duljah.app.ui.components.DoorShape
import com.duljah.app.ui.components.tallDoor
import com.duljah.app.ui.localTime
import com.duljah.app.ui.quran.localNumber
import com.duljah.app.ui.theme.Palette
import com.duljah.app.ui.theme.section
import com.duljah.app.ui.theme.snug
import java.time.Instant
import java.time.ZoneId

/** A row that has not begun yet, inside its ring. */
private val OpenDot = Color(0xFF17513F)

/**
 * The times of a day in the large door (design/screens/08). A line leads from Fajr to Isha: gold as far as the day has come, with a dot for now.
 * The next prayer stands in the light with the time left. Sunrise is no prayer: a short stroke says that the time of Fajr ends there.
 */
@Composable
internal fun TimesPanel(now: Instant, times: Map<Prayer, Instant>, next: Pair<Prayer, Instant>?, zone: ZoneId, place: String?, date: String, adjusted: Map<Prayer, Int> = emptyMap()) {
    val states = remember(now, times) { PrayerState.of(now, times) }
    val part = remember(now, times) { DayPart.at(now, times) }
    // The middle of each row, so that the line fits them in every size of the letters.
    val middles = remember { mutableStateMapOf<Int, Float>() }
    val at = remember(times) { times.values.toList() }
    CompositionLocalProvider(LocalContentColor provides Color.White) {
        Box(Modifier.fillMaxWidth(), Alignment.Center) {
            Column(
                Modifier.widthIn(max = 420.dp).fillMaxWidth().tallDoor(part, DoorShape.TIMETABLE).heightIn(min = 580.dp).padding(top = 66.dp, bottom = 85.dp).drawBehind { way(now, at, middles) },
            ) {
                Column(Modifier.fillMaxWidth().heightIn(min = 81.dp).padding(horizontal = 64.dp).padding(bottom = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    if (place != null) Text(place, style = MaterialTheme.typography.headlineSmall.copy(fontSize = 26.sp).snug(), textAlign = TextAlign.Center)
                    Text(date, style = MaterialTheme.typography.bodyMedium.snug(), textAlign = TextAlign.Center)
                    // After the last prayer the next one is tomorrow's, which is not in the list below.
                    if (next != null && next.second !in times.values) {
                        Text(
                            stringResource(R.string.prayer_next, stringResource(nameOf(next.first))) + ", " + localTime(next.second.atZone(zone).toLocalTime()),
                            Modifier.padding(top = 8.dp), style = MaterialTheme.typography.section.snug(), color = Palette.Glow, textAlign = TextAlign.Center,
                        )
                        Text(leftText(now, next.second), style = MaterialTheme.typography.titleSmall.snug(), color = Palette.Glow, textAlign = TextAlign.Center)
                    }
                }
                times.entries.forEachIndexed { i, (p, moment) ->
                    val time = localTime(moment.atZone(zone).toLocalTime())
                    Box(
                        Modifier.fillMaxWidth().onPlaced { middles[i] = it.positionInParent().y + it.size.height / 2f }.heightIn(min = heightOf(p)),
                        Alignment.Center,
                    ) {
                        val minutes = adjusted[p] ?: 0
                        if (p == Prayer.SUNRISE) SunriseRow(time, minutes)
                        else if (next?.second == moment) NextRow(p, time, leftText(now, moment), minutes)
                        else TimeRow(p, time, states[p] ?: PrayerState.LATER, minutes)
                    }
                }
            }
        }
    }
}

/** The rows of the drawing stand at 176, 222, 268, 330, 396 and 462. */
private fun heightOf(p: Prayer): Dp = when (p) {
    Prayer.SUNRISE -> 34.dp
    Prayer.FAJR, Prayer.DHUHR -> 58.dp
    else -> 66.dp
}

/** The line of the day through the [middles] of the rows, with what has begun, what has not, and now. */
private fun DrawScope.way(now: Instant, at: List<Instant>, middles: Map<Int, Float>) {
    if (middles.size < at.size) return
    val x = 40.dp.toPx().let { if (layoutDirection == LayoutDirection.Rtl) size.width - it else it }
    fun spot(i: Int) = Offset(x, middles.getValue(i))
    val last = at.lastIndex
    val begun = at.indexOfLast { it <= now }
    drawLine(Color.White.copy(alpha = .3f), spot(0), spot(last), 2.dp.toPx())
    val here = if (begun < 0 || begun == last) null else {
        val share = (now.epochSecond - at[begun].epochSecond).toFloat() / (at[begun + 1].epochSecond - at[begun].epochSecond)
        spot(begun) + (spot(begun + 1) - spot(begun)) * share
    }
    if (begun >= 0) drawLine(Palette.Gold, spot(0), here ?: spot(last), 3.dp.toPx())
    at.indices.forEach { i ->
        // Sunrise is the second of the times.
        if (i == 1) drawLine(Palette.Glow, spot(i) - Offset(7.dp.toPx(), 0f), spot(i) + Offset(7.dp.toPx(), 0f), 2.5.dp.toPx(), StrokeCap.Round)
        else {
            drawCircle(if (i <= begun) Palette.Gold else OpenDot, 7.dp.toPx(), spot(i))
            drawCircle(if (i <= begun) Palette.Gold else Color.White, 7.dp.toPx(), spot(i), style = Stroke(2.dp.toPx()))
        }
    }
    if (here != null) {
        drawCircle(Palette.Gold, 7.dp.toPx(), here)
        drawCircle(Color.White, 7.dp.toPx(), here, style = Stroke(2.5.dp.toPx()))
    }
}

/** Name and time beside each other; with very large letters below each other. */
@Composable
private fun NameAndTime(modifier: Modifier, name: @Composable () -> Unit, time: @Composable () -> Unit) =
    if (LocalDensity.current.fontScale > 1.3f) Column(modifier) { name(); time() }
    else Row(modifier, Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { Box(Modifier.weight(1f)) { name() }; time() }

@Composable
private fun TimeRow(prayer: Prayer, time: String, state: PrayerState, adjusted: Int) {
    val now = state == PrayerState.NOW
    val style = MaterialTheme.typography.section.snug().copy(fontWeight = FontWeight(if (now) 700 else 500))
    val passed = stringResource(R.string.prayer_passed)
    NameAndTime(
        Modifier.fillMaxWidth().semantics(mergeDescendants = true) { if (state == PrayerState.PASSED) stateDescription = passed }.padding(start = 76.dp, end = 32.dp),
        {
            Column {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(nameOf(prayer)), Modifier.alignByBaseline(), style = style)
                    if (now) Text(
                        stringResource(if (prayer == Prayer.FAJR) R.string.prayer_now_until else R.string.prayer_now), Modifier.alignByBaseline(),
                        style = MaterialTheme.typography.bodySmall.snug().copy(fontWeight = FontWeight.Medium),
                    )
                }
                AdjustedText(adjusted)
            }
        },
    ) { Text(time, style = style) }
}

@Composable
private fun NextRow(prayer: Prayer, time: String, left: String, adjusted: Int) {
    val state = stringResource(R.string.prayer_next_state)
    CompositionLocalProvider(LocalContentColor provides Palette.Deep) {
        NameAndTime(
            Modifier.padding(start = 60.dp, end = 16.dp).fillMaxWidth().background(Palette.Glow, RoundedCornerShape(18.dp)).heightIn(min = 64.dp)
                .semantics(mergeDescendants = true) { stateDescription = state }.padding(horizontal = 16.dp, vertical = 6.dp),
            {
                Column {
                    Text(stringResource(nameOf(prayer)), style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp, fontWeight = FontWeight.Bold).snug())
                    Text(left, style = MaterialTheme.typography.bodySmall.snug())
                    AdjustedText(adjusted)
                }
            },
        ) { Text(time, style = MaterialTheme.typography.section.snug().copy(fontWeight = FontWeight.Bold)) }
    }
}

/** A time that is not the calculated one always says so. */
@Composable
private fun AdjustedText(minutes: Int) {
    if (minutes != 0) Text(stringResource(R.string.prayer_adjusted, (if (minutes > 0) "+" else "") + localNumber(minutes)), style = MaterialTheme.typography.bodySmall.snug())
}

@Composable
private fun SunriseRow(time: String, adjusted: Int) {
    val ends = stringResource(R.string.prayer_fajr_ends)
    val style: TextStyle = MaterialTheme.typography.bodyMedium.snug()
    CompositionLocalProvider(LocalContentColor provides Palette.Glow) {
        NameAndTime(
            Modifier.fillMaxWidth().semantics(mergeDescendants = true) { stateDescription = ends }.padding(start = 76.dp, end = 32.dp),
            {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(painterResource(R.drawable.ic_adhkar), null, Modifier.size(18.dp))
                    Column(Modifier.padding(start = 6.dp)) { Text(stringResource(R.string.prayer_sunrise), style = style); AdjustedText(adjusted) }
                }
            },
        ) { Text(time, style = style) }
    }
}
