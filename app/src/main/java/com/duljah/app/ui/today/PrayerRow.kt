// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app.ui.today

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.duljah.app.R
import com.duljah.app.domain.Prayer
import com.duljah.app.domain.PrayerState
import com.duljah.app.domain.SalahMark
import com.duljah.app.domain.SalahState
import com.duljah.app.ui.salah.markText
import com.duljah.app.ui.theme.Palette
import com.duljah.app.ui.theme.snug

/** The five marks: what the user recorded, and what touching one does. Null where Today shows the times only. */
internal class DayMarks(val of: Map<Prayer, SalahMark>, val touch: (Prayer) -> Unit, val more: (Prayer) -> Unit)

/** One prayer as it stands on the hills; [said] is what TalkBack says about it. */
internal class Station(val prayer: Prayer, val name: String, val clock: String?, val said: String, val state: PrayerState?) {
    val now get() = state == PrayerState.NOW
}

/** The time of a prayer beside its name. */
internal const val CLOCK_ALPHA = .8f

/**
 * The five prayers beside each other, with the line of the day through their marks. [way] is how far the day has come from Fajr (0) to Isha (1):
 * it is time, not merit. Where five columns do not fit, because the letters are large or the names are long, the prayers stand as rows.
 */
@Composable
internal fun PrayerRow(stations: List<Station>, marks: DayMarks?, way: Float?, ground: Color, lit: State<Float>, onPrayer: () -> Unit) = BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 10.dp)) {
    val style = MaterialTheme.typography.bodySmall.snug(17.sp)
    val measurer = rememberTextMeasurer()
    val field = constraints.maxWidth / 5
    val words = stations.flatMap { listOfNotNull(it.name, it.clock) }
    val sizes = remember(words, style) { words.map { measurer.measure(it, style.copy(fontWeight = FontWeight.Bold), softWrap = false, maxLines = 1).size } }
    if (sizes.maxOf { it.width } > field - 2) {
        PrayerList(stations, marks, ground, onPrayer)
        return@BoxWithConstraints
    }
    val nameHigh = sizes.first().height
    Row(
        Modifier.fillMaxWidth().drawBehind {
            if (way == null) return@drawBehind
            val y = nameHigh + (4 + 5 + 13).dp.toPx()
            val from = size.width / 10
            val long = size.width * .8f
            fun at(share: Float) = Offset(if (layoutDirection == LayoutDirection.Rtl) size.width - from - long * share else from + long * share, y)
            drawLine(Color.White, at(0f), at(1f), 1.5.dp.toPx(), alpha = .22f)
            if (way > 0f) drawLine(DAY_LINE, at(0f), at(way * lit.value), 1.5.dp.toPx(), StrokeCap.Round)
        },
    ) {
        stations.forEach { s ->
            Column(
                // A name may be nearly as wide as its field, so the corners stay small.
                Modifier.weight(1f).clip(RoundedCornerShape(6.dp)).station(s, marks, onPrayer).padding(top = 4.dp, bottom = 2.dp), Arrangement.spacedBy(5.dp), Alignment.CenterHorizontally,
            ) {
                Text(s.name, style = style, fontWeight = if (s.now) FontWeight.Bold else FontWeight.Medium, color = if (s.now) Palette.Glow else Color.White, maxLines = 1, softWrap = false)
                PrayerMark(marks?.of?.get(s.prayer)?.state, marks == null, s.state, ground)
                if (s.clock != null) Text(s.clock, style = style, color = (if (s.now) Palette.Glow else Color.White).copy(alpha = CLOCK_ALPHA), maxLines = 1, softWrap = false)
            }
        }
    }
}

@Composable
private fun PrayerList(stations: List<Station>, marks: DayMarks?, ground: Color, onPrayer: () -> Unit) = Column(Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 8.dp)) {
    stations.forEach { s ->
        Row(
            Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).station(s, marks, onPrayer).heightIn(min = 56.dp).padding(horizontal = 10.dp, vertical = 4.dp),
            Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
        ) {
            val ink = if (s.now) Palette.Glow else Color.White
            val weight = if (s.now) FontWeight.Bold else FontWeight.Medium
            PrayerMark(marks?.of?.get(s.prayer)?.state, marks == null, s.state, ground)
            Text(s.name, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge.snug(), fontWeight = weight, color = ink)
            if (s.clock != null) Text(s.clock, style = MaterialTheme.typography.bodyLarge.snug(), fontWeight = weight, color = ink)
        }
    }
}

/** What TalkBack says about one prayer, and what touching it does: mark it, or open the prayer times where nothing is marked here. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Modifier.station(s: Station, marks: DayMarks?, onPrayer: () -> Unit): Modifier {
    if (marks == null) return clickable(onClick = onPrayer).clearAndSetSemantics { contentDescription = s.said; role = Role.Button; onClick { onPrayer(); true } }
    val mark = marks.of[s.prayer]
    val state = markText(mark)
    val action = stringResource(if (mark == null) R.string.salah_mark else R.string.salah_change)
    val change = stringResource(R.string.salah_change)
    return combinedClickable(onLongClick = { marks.more(s.prayer) }) { marks.touch(s.prayer) }.clearAndSetSemantics {
        contentDescription = s.said
        stateDescription = state
        role = Role.Button
        onClick(action) { marks.touch(s.prayer); true }
        onLongClick(change) { marks.more(s.prayer); true }
    }
}

/**
 * One mark. Filled with a tick: the user marked it as prayed; the same tick in a ring: prayed late. A thick ring with a dot is the prayer
 * whose time it is. The two thin rings only show what can be touched: gold where the time has come, grey where it has not.
 * Where nothing is marked here ([dots]) it only says where the prayer stands.
 */
@Composable
private fun PrayerMark(state: SalahState?, dots: Boolean, time: PrayerState?, hill: Color) {
    val tick = remember { Path().apply { moveTo(8.3f, 13.3f); lineTo(11.5f, 16.5f); lineTo(17.7f, 9.7f) } }
    Canvas(Modifier.size(26.dp)) {
        fun DrawScope.ring(radius: Float, line: Color, width: Float) {
            drawCircle(hill, radius, MIDDLE)
            drawCircle(line, radius, MIDDLE, style = Stroke(width))
        }
        val come = time == PrayerState.PASSED || time == PrayerState.NOW
        scale(density, density, Offset.Zero) {
            when {
                state != null && state != SalahState.LATE -> {
                    drawCircle(Palette.Glow, 11.5f, MIDDLE)
                    drawPath(tick, TICK, style = Stroke(2.1f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
                state != null -> {
                    ring(10.8f, Palette.Glow, 1.5f)
                    drawPath(tick, Palette.Glow, style = Stroke(2.1f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
                time == PrayerState.NOW -> {
                    ring(10.5f, Palette.Glow, 2.4f)
                    drawCircle(Palette.Glow, 3.2f, MIDDLE)
                }
                dots -> {
                    drawCircle(hill, 7f, MIDDLE)
                    drawCircle(if (come) Palette.Glow else Color.White, 4f, MIDDLE, if (come) 1f else .6f)
                }
                come -> ring(10.8f, Palette.Glow.copy(alpha = .85f), 1.5f)
                else -> ring(10.8f, Color.White.copy(alpha = .5f), 1.4f)
            }
        }
    }
}

private val MIDDLE = Offset(13f, 13f)
private val DAY_LINE = Color(0xFFFFD27A)
private val TICK = Color(0xFF083228)
