// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.deenfirst.R
import app.deenfirst.domain.Hijri
import app.deenfirst.domain.HijriMonth
import app.deenfirst.ui.components.IconAction
import app.deenfirst.ui.hijriMonthName
import app.deenfirst.ui.hijriText
import app.deenfirst.ui.localDate
import app.deenfirst.ui.quran.isArabicUi
import app.deenfirst.ui.quran.localNumber
import app.deenfirst.ui.theme.tight
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle

/** How a day is drawn. The three differ in more than colour: full, pale, or only an edge. */
internal enum class DayLook { PLAIN, FULL, PALE, EDGE }

/** [said] is read out after the two dates. A day without [onOpen] cannot be touched. */
internal class DayView(val look: DayLook = DayLook.PLAIN, val said: String? = null, val chosen: Boolean = false, val onOpen: (() -> Unit)? = null)

@Composable
internal fun Modifier.dayLook(look: DayLook): Modifier {
    val c = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(30)
    return clip(shape).then(
        when (look) {
            DayLook.FULL -> Modifier.background(c.primary)
            DayLook.PALE -> Modifier.background(c.primary.copy(alpha = 0.3f))
            DayLook.EDGE -> Modifier.border(1.5.dp, c.primary, shape)
            DayLook.PLAIN -> Modifier
        },
    )
}

/** One month of the calculated Hijri calendar. Under each day stands its day in the common calendar. */
@Composable
internal fun HijriGrid(month: HijriMonth, days: List<LocalDate>, today: LocalDate, onMove: (Int) -> Unit, canMove: (Int) -> Boolean, view: @Composable (LocalDate) -> DayView) {
    val locale = LocalConfiguration.current.locales[0]
    Column(Modifier.padding(horizontal = 12.dp, vertical = 4.dp), Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconAction(R.drawable.ic_backward, stringResource(R.string.previous), { onMove(-1) }, enabled = canMove(-1))
            Column(Modifier.weight(1f).semantics(mergeDescendants = true) { heading() }, tight(), Alignment.CenterHorizontally) {
                Text(hijriMonthName(month.month) + " " + localNumber(month.year), textAlign = TextAlign.Center, style = MaterialTheme.typography.titleLarge)
                if (!isArabicUi()) Text(HijriMonth.ARABIC[month.month - 1], style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                Text(
                    stringResource(R.string.salah_period, localDate(days.first()), localDate(days.last())),
                    textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconAction(R.drawable.ic_forward, stringResource(R.string.next), { onMove(1) }, enabled = canMove(1))
        }
        Row(Modifier.padding(top = 4.dp)) {
            (0L..6L).forEach { i ->
                Text(
                    DayOfWeek.SATURDAY.plus(i).getDisplayName(TextStyle.NARROW_STANDALONE, locale), Modifier.weight(1f).clearAndSetSemantics {},
                    textAlign = TextAlign.Center, style = MaterialTheme.typography.labelMedium,
                )
            }
        }
        val blanks = (days.first().dayOfWeek.value - DayOfWeek.SATURDAY.value + 7) % 7
        (List(blanks) { null } + days).chunked(7).forEachIndexed { w, week ->
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                week.forEachIndexed { i, d ->
                    if (d == null) Box(Modifier.weight(1f)) else DayCell(d, w * 7 + i - blanks + 1, month, d == today, view(d), Modifier.weight(1f))
                }
                repeat(7 - week.size) { Box(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun DayCell(date: LocalDate, number: Int, month: HijriMonth, isToday: Boolean, view: DayView, modifier: Modifier) {
    val c = MaterialTheme.colorScheme
    val label = listOfNotNull(
        if (isToday) stringResource(R.string.tab_today) else null, hijriText(Hijri(number, month.month, month.year)), localDate(date), view.said,
    ).joinToString(", ")
    val open = view.onOpen
    val ground = if (view.look == DayLook.PLAIN && isToday) Modifier.clip(RoundedCornerShape(30)).background(c.secondaryContainer) else Modifier.dayLook(view.look)
    val color = when {
        view.look == DayLook.FULL -> c.onPrimary
        open == null -> c.outline
        else -> c.onSurface
    }
    Box(
        modifier.clip(RoundedCornerShape(30)).then(if (open != null) Modifier.clickable(role = Role.Button, onClick = open) else Modifier)
            .clearAndSetSemantics {
                contentDescription = label
                if (view.chosen) selected = true
                if (open != null) { role = Role.Button; onClick { open(); true } }
            }
            .then(if (view.chosen) Modifier.border(2.dp, c.primary, RoundedCornerShape(30)) else Modifier).padding(3.dp),
    ) {
        Column(ground.heightIn(min = 46.dp).padding(vertical = 3.dp).align(Alignment.Center), Arrangement.Center, Alignment.CenterHorizontally) {
            Text(
                localNumber(number), Modifier.padding(horizontal = 2.dp).fillMaxWidth(), softWrap = false, overflow = TextOverflow.Visible, textAlign = TextAlign.Center, color = color,
                style = MaterialTheme.typography.titleMedium, fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
            )
            Text(
                localNumber(date.dayOfMonth), Modifier.fillMaxWidth(), softWrap = false, overflow = TextOverflow.Visible, textAlign = TextAlign.Center,
                color = if (color == c.onSurface) c.onSurfaceVariant else color, style = MaterialTheme.typography.labelSmall,
                textDecoration = if (isToday) TextDecoration.Underline else null,
            )
        }
    }
}
