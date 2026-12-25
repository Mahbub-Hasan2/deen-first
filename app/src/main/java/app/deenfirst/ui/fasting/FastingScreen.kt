// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.fasting

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.deenfirst.DeenFirstApp
import app.deenfirst.R
import app.deenfirst.data.FastingRepository
import app.deenfirst.domain.FastMark
import app.deenfirst.domain.FastSummary
import app.deenfirst.domain.Fasting
import app.deenfirst.domain.HijriMonth
import app.deenfirst.ui.NumberDialog
import app.deenfirst.ui.ValueRow
import app.deenfirst.ui.calendar.DayLook
import app.deenfirst.ui.calendar.DayView
import app.deenfirst.ui.calendar.HijriGrid
import app.deenfirst.ui.calendar.dayLook
import app.deenfirst.ui.components.ChoiceSheet
import app.deenfirst.ui.components.Chips
import app.deenfirst.ui.components.Group
import app.deenfirst.ui.components.LineItem
import app.deenfirst.ui.components.Note
import app.deenfirst.ui.components.RowLine
import app.deenfirst.ui.hijriMonthName
import app.deenfirst.ui.localDay
import app.deenfirst.ui.quran.localNumber
import app.deenfirst.ui.screens.SubScreen
import app.deenfirst.ui.today.rememberToday
import java.time.LocalDate
import kotlinx.coroutines.launch

/**
 * A private journal of fasting on the Hijri calendar. Only what the user writes is shown;
 * a day without a mark is never called missed (C11).
 */
@Composable
fun FastingScreen(app: DeenFirstApp, onBack: () -> Unit, onCalendar: () -> Unit) {
    val shift by app.settings.hijriOffset.collectAsStateWithLifecycle(null)
    val saved by app.fasting.marks.collectAsStateWithLifecycle(null)
    val older by app.fasting.older.collectAsStateWithLifecycle(0)
    val today = LocalDate.parse(rememberToday())
    SubScreen(stringResource(R.string.fasting_title), onBack) {
        val offset = shift ?: return@SubScreen
        val marks = saved ?: return@SubScreen
        val now = HijriMonth.of(today, offset) ?: return@SubScreen
        var away by rememberSaveable { mutableIntStateOf(0) }
        var editing by remember { mutableStateOf<LocalDate?>(null) }
        var editOlder by remember { mutableStateOf(false) }
        val month = now.plus(away)
        val days = remember(month, offset) { month.days(offset) } ?: return@SubScreen
        val year = remember(month.year, offset) { month.yearDays(offset) }

        Group {
            HijriGrid(month, days, today, { away += it }, { (away + it) <= 0 && month.plus(it).days(offset) != null }) { d ->
                val mark = marks[d]
                DayView(lookOf(mark), stringResource(nameOf(mark)), onOpen = if (Fasting.canMark(d, today)) ({ editing = d }) else null)
            }
            FlowRow(Modifier.padding(horizontal = 20.dp, vertical = 8.dp), Arrangement.spacedBy(16.dp), Arrangement.spacedBy(4.dp)) {
                listOf(DayLook.FULL to R.string.fast_ramadan, DayLook.PALE to R.string.fast_other_kinds, DayLook.EDGE to R.string.fast_later).forEach { (look, name) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(14.dp).dayLook(look))
                        Text(stringResource(name), Modifier.padding(start = 6.dp), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            if (away != 0) TextButton({ away = 0 }, Modifier.padding(horizontal = 12.dp)) { Text(stringResource(R.string.calendar_to_today)) }
            Note(stringResource(R.string.fasting_hint))
        }

        Group(stringResource(R.string.salah_summary)) {
            var whole by rememberSaveable { mutableStateOf(false) }
            Chips(
                listOf(false to hijriMonthName(month.month) + " " + localNumber(month.year), true to stringResource(R.string.fasting_year, localNumber(month.year))), whole,
            ) { whole = it }
            val s = remember(marks, days, year, whole) { FastSummary.of(marks, if (whole && year != null) year else days.first()..days.last()) }
            LineItem(stringResource(R.string.fasting_recorded), value = localNumber(s.fasted))
            FastMark.entries.forEach { m -> s.counts[m]?.let { LineItem(stringResource(nameOf(m)), value = localNumber(it)) } }
        }

        Group(stringResource(R.string.fasting_make_up)) {
            LineItem(stringResource(R.string.fasting_left), value = localNumber(Fasting.left(marks, older)))
            RowLine()
            ValueRow(stringResource(R.string.fasting_older), localNumber(older)) { editOlder = true }
            Note(stringResource(R.string.fasting_make_up_text))
        }

        val ramadans = remember(marks, offset) { Fasting.ramadans(marks, offset) }
        if (ramadans.isNotEmpty()) Group(stringResource(R.string.fasting_ramadans)) {
            ramadans.forEach { r ->
                LineItem(
                    hijriMonthName(9) + " " + localNumber(r.year), value = localNumber(r.fasted),
                    text = if (r.later > 0) stringResource(R.string.fasting_ramadan_later, localNumber(r.later)) else null,
                )
            }
        }

        Group {
            LineItem(stringResource(R.string.calendar_title), text = stringResource(R.string.settings_hijri_text), icon = R.drawable.ic_calendar, onClick = onCalendar)
            RowLine()
            Note(stringResource(R.string.fasting_private))
        }

        editing?.let { d ->
            ChoiceSheet(
                localDay(d), listOf<Pair<FastMark?, String>>(null to stringResource(R.string.fast_none)) + FastMark.entries.map { it to stringResource(nameOf(it)) },
                marks[d], { editing = null },
            ) { app.scope.launch { app.fasting.set(d, it) } }
        }
        if (editOlder) {
            NumberDialog(
                stringResource(R.string.fasting_older), stringResource(R.string.fasting_older_text), older, 0..FastingRepository.MAX_OLDER, onDismiss = { editOlder = false },
            ) { editOlder = false; app.scope.launch { app.fasting.setOlder(it ?: 0) } }
        }
    }
}

private fun lookOf(m: FastMark?): DayLook = when (m) {
    null -> DayLook.PLAIN
    FastMark.RAMADAN -> DayLook.FULL
    FastMark.LATER -> DayLook.EDGE
    else -> DayLook.PALE
}

private fun nameOf(m: FastMark?): Int = when (m) {
    null -> R.string.fast_none
    FastMark.RAMADAN -> R.string.fast_ramadan
    FastMark.MAKE_UP -> R.string.fast_make_up
    FastMark.VOLUNTARY -> R.string.fast_voluntary
    FastMark.OTHER -> R.string.fast_other
    FastMark.LATER -> R.string.fast_later
}
