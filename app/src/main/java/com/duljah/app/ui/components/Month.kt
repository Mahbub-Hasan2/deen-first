// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.duljah.app.R
import com.duljah.app.ui.theme.Space
import com.duljah.app.ui.theme.rowName
import com.duljah.app.ui.theme.section
import com.duljah.app.ui.theme.snug
import java.time.DayOfWeek
import java.time.LocalDate

/** How a day is drawn. The three differ in more than colour: full, pale, or only a broken edge. */
enum class DayLook { PLAIN, FULL, PALE, EDGE }

/**
 * One day of a month. [label] is what a screen reader says; [second] is the same day in the other calendar.
 * A [ring] stands around it, [strong] makes its number bold, and a [quiet] day is still to come.
 */
class DayView(
    val number: String, val label: String, val look: DayLook = DayLook.PLAIN, val second: String? = null,
    val ring: Boolean = false, val strong: Boolean = false, val quiet: Boolean = false, val chosen: Boolean? = null, val onOpen: (() -> Unit)? = null,
)

/** The name of a month between its two arrows. */
@Composable
fun MonthHead(title: String, text: String? = null, before: Boolean, after: Boolean, modifier: Modifier = Modifier, onMove: (Int) -> Unit) = Row(modifier.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
    val c = MaterialTheme.colorScheme
    IconAction(R.drawable.ic_backward, stringResource(R.string.previous), { onMove(-1) }, enabled = before, tint = c.primary)
    Column(Modifier.weight(1f).semantics(mergeDescendants = true) { heading() }, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, textAlign = TextAlign.Center, style = MaterialTheme.typography.section.snug())
        if (text != null) Text(text, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall.snug(), color = c.onSurfaceVariant)
    }
    IconAction(R.drawable.ic_forward, stringResource(R.string.next), { onMove(1) }, enabled = after, tint = c.primary)
}

/** The [count] days of a month under the letters of the week, which begins on Saturday. Each is [high], with a field of [field] in it, which has the ground [some] on a pale day. */
@Composable
fun MonthGrid(first: LocalDate, count: Int, high: Dp = 48.dp, field: Dp = 38.dp, side: Dp = Space.inside, some: Color = MaterialTheme.colorScheme.secondaryContainer, day: @Composable (LocalDate) -> DayView) = Column(Modifier.padding(horizontal = side)) {
    val locale = LocalConfiguration.current.locales[0]
    Row(Modifier.heightIn(min = 28.dp)) {
        (0L..6L).forEach { i ->
            Text(
                DayOfWeek.SATURDAY.plus(i).getDisplayName(java.time.format.TextStyle.NARROW_STANDALONE, locale), Modifier.weight(1f).clearAndSetSemantics {},
                textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall.snug(), color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    val blanks = (first.dayOfWeek.value - DayOfWeek.SATURDAY.value + 7) % 7
    (List(blanks) { null } + List(count) { first.plusDays(it.toLong()) }).chunked(7).forEach { week ->
        Row {
            week.forEach { d -> if (d == null) Box(Modifier.weight(1f)) else DayCell(day(d), high, field, some, Modifier.weight(1f)) }
            repeat(7 - week.size) { Box(Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun DayCell(v: DayView, high: Dp, field: Dp, some: Color, modifier: Modifier) {
    val c = MaterialTheme.colorScheme
    val more = LocalDensity.current.fontScale.coerceIn(1f, 1.2f)
    val open = v.onOpen
    val two = v.second != null
    val shape = if (two) RoundedCornerShape(16.dp) else CircleShape
    Box(
        modifier.heightIn(min = if (two) 52.dp else maxOf(high, field * more + 6.dp)).then(if (open != null) Modifier.clip(shape).clickable(role = Role.Button, onClick = open) else Modifier)
            .clearAndSetSemantics {
                contentDescription = v.label
                if (v.chosen != null) selected = v.chosen
                if (open != null) { role = Role.Button; onClick { open(); true } }
            }.alpha(if (v.quiet) 0.45f else 1f),
        Alignment.Center,
    ) {
        Column(
            (if (two) Modifier.widthIn(max = 46.dp * more).fillMaxWidth().heightIn(min = 50.dp) else Modifier.size(field * more))
                .then(if (v.ring) Modifier.border(2.dp, c.primary, shape).padding(if (v.look == DayLook.FULL || v.look == DayLook.EDGE) 4.dp else 0.dp) else Modifier).dayLook(v.look, shape, some),
            Arrangement.Center, Alignment.CenterHorizontally,
        ) {
            val ink = if (v.look == DayLook.FULL) c.onPrimary else c.onSurface
            Text(
                v.number, softWrap = false, overflow = TextOverflow.Visible, color = ink,
                style = MaterialTheme.typography.rowName.snug().copy(fontWeight = if (v.strong) FontWeight.Bold else FontWeight.Medium),
            )
            if (v.second != null) Text(v.second, softWrap = false, overflow = TextOverflow.Visible, color = ink.copy(alpha = 0.85f), style = MaterialTheme.typography.bodySmall.snug())
        }
    }
}

@Composable
private fun Modifier.dayLook(look: DayLook, shape: Shape, some: Color): Modifier {
    val c = MaterialTheme.colorScheme
    return when (look) {
        DayLook.FULL -> background(c.primary, shape)
        DayLook.PALE -> background(some, shape)
        // A broken line, so that it is never taken for the ring around today.
        DayLook.EDGE -> drawBehind {
            val line = 1.5.dp.toPx()
            drawCircle(c.primary, size.minDimension / 2 - line / 2, style = Stroke(line, pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 2.dp.toPx()))))
        }
        DayLook.PLAIN -> this
    }
}

/** What the looks of a month mean. A plain day shows as an open ring here. */
@Composable
fun MonthLegend(vararg looks: Pair<DayLook, Int>, some: Color = MaterialTheme.colorScheme.secondaryContainer) = FlowRow(Modifier.padding(horizontal = Space.inside).padding(top = 10.dp), Arrangement.spacedBy(18.dp), Arrangement.spacedBy(6.dp)) {
    val line = MaterialTheme.colorScheme.outline
    looks.forEach { (look, name) ->
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(14.dp).then(if (look == DayLook.PLAIN) Modifier.border(1.5.dp, line, CircleShape) else Modifier).dayLook(look, CircleShape, some))
            Text(stringResource(name), style = MaterialTheme.typography.bodySmall.snug())
        }
    }
}

/** A few numbers beside each other, each with its name below. With large letters they stand below each other. */
@Composable
fun Numbers(vararg all: Pair<String, String>) = FlowRow(Modifier.fillMaxWidth().padding(horizontal = Space.inside), verticalArrangement = Arrangement.spacedBy(8.dp), maxItemsInEachRow = if (LocalDensity.current.fontScale > 1.3f) 1 else all.size) {
    all.forEach { (number, name) ->
        Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}) {
            Text(number, style = MaterialTheme.typography.headlineSmall.copy(fontSize = 26.sp, fontWeight = FontWeight.SemiBold).snug(), color = MaterialTheme.colorScheme.primary)
            Text(name, style = MaterialTheme.typography.bodySmall.snug(), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** One column of [Columns]: its number, what stands below it, and all of it in words. */
class ColumnView(val count: Int, val number: String, val name: String, val label: String)

/** Amounts beside each other. Touching one chooses it. */
@Composable
fun Columns(all: List<ColumnView>, chosen: Int, onChoose: (Int) -> Unit) = Row(
    Modifier.fillMaxWidth().padding(horizontal = Space.inside).heightIn(min = 142.dp).selectableGroup(), verticalAlignment = Alignment.Bottom,
) {
    val c = MaterialTheme.colorScheme
    val max = all.maxOf { it.count }.coerceAtLeast(1)
    all.forEachIndexed { i, v ->
        val open = i == chosen
        Column(
            Modifier.weight(1f).heightIn(min = 142.dp).clip(RoundedCornerShape(4.dp)).selectable(open, role = Role.Tab) { onChoose(i) }
                .clearAndSetSemantics { contentDescription = v.label; selected = open; role = Role.Tab; onClick { onChoose(i); true } },
            Arrangement.spacedBy(6.dp, Alignment.Bottom), Alignment.CenterHorizontally,
        ) {
            Text(v.number, softWrap = false, overflow = TextOverflow.Visible, style = MaterialTheme.typography.bodySmall.snug().copy(fontWeight = FontWeight.SemiBold))
            // Even a little stays visible beside a big day.
            Box(Modifier.size(26.dp, (83f * v.count / max).coerceAtLeast(4f).dp).background(if (open) c.primary else c.secondaryContainer, RoundedCornerShape(8.dp, 8.dp, 4.dp, 4.dp)))
            Text(
                v.name, softWrap = false, overflow = TextOverflow.Visible, style = MaterialTheme.typography.bodySmall.snug().copy(fontWeight = if (open) FontWeight.Bold else FontWeight.Normal),
                color = if (open) c.onSurface else c.onSurfaceVariant,
            )
        }
    }
}
