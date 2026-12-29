// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app.ui.fasting

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.duljah.app.DuljahApp
import com.duljah.app.R
import com.duljah.app.data.FastingRepository
import com.duljah.app.domain.FastMark
import com.duljah.app.domain.FastSummary
import com.duljah.app.domain.Fasting
import com.duljah.app.ui.NumberDialog
import com.duljah.app.ui.ValueRow
import com.duljah.app.ui.calendar.HijriHead
import com.duljah.app.ui.calendar.hijriLabel
import com.duljah.app.ui.components.ChoiceSheet
import com.duljah.app.ui.components.DayLook
import com.duljah.app.ui.components.DayView
import com.duljah.app.ui.components.Group
import com.duljah.app.ui.components.LineItem
import com.duljah.app.ui.components.MonthGrid
import com.duljah.app.ui.components.MonthLegend
import com.duljah.app.ui.components.Note
import com.duljah.app.ui.components.Pills
import com.duljah.app.ui.components.RowLine
import com.duljah.app.ui.hijriMonthName
import com.duljah.app.ui.localDay
import com.duljah.app.ui.quran.localNumber
import com.duljah.app.ui.screens.SubScreen
import com.duljah.app.ui.today.rememberToday
import java.time.LocalDate
import kotlinx.coroutines.launch

/**
 * A private journal of fasting on the Hijri calendar. Only what the user writes is shown;
 * a day without a mark is never called missed (C11).
 */
@Composable
fun FastingScreen(app: DuljahApp, onBack: () -> Unit, onCalendar: () -> Unit) {
    val hijri by app.settings.hijri.collectAsStateWithLifecycle(null)
    val saved by app.fasting.marks.collectAsStateWithLifecycle(null)
    val older by app.fasting.older.collectAsStateWithLifecycle(0)
    val today = LocalDate.parse(rememberToday())
    SubScreen(stringResource(R.string.fasting_title), onBack) {
        val calendar = hijri ?: return@SubScreen
        val marks = saved ?: return@SubScreen
        val now = calendar.monthOf(today) ?: return@SubScreen
        var away by rememberSaveable { mutableIntStateOf(0) }
        var editing by remember { mutableStateOf<LocalDate?>(null) }
        var editOlder by remember { mutableStateOf(false) }
        val month = now.plus(away)
        val days = remember(month, calendar) { calendar.days(month) } ?: return@SubScreen
        val year = remember(month.year, calendar) { calendar.yearDays(month.year) }

        Group {
            HijriHead(month, days, { away += it }) { (away + it) <= 0 && calendar.days(month.plus(it)) != null }
            Spacer(Modifier.height(4.dp))
            MonthGrid(days.first(), days.size) { d ->
                val number = (d.toEpochDay() - days.first().toEpochDay()).toInt() + 1
                val can = Fasting.canMark(d, today)
                DayView(
                    localNumber(number), hijriLabel(d, number, month, d == today, stringResource(nameOf(marks[d]))), lookOf(marks[d]),
                    ring = d == today, strong = d == today, quiet = !can, onOpen = if (can) ({ editing = d }) else null,
                )
            }
            MonthLegend(DayLook.FULL to R.string.fast_ramadan, DayLook.PALE to R.string.fast_other_kinds, DayLook.EDGE to R.string.fast_later)
            if (away != 0) TextButton({ away = 0 }, Modifier.padding(horizontal = 12.dp)) { Text(stringResource(R.string.calendar_to_today)) }
            Note(stringResource(R.string.fasting_hint))
        }

        Group(stringResource(R.string.salah_summary)) {
            var whole by rememberSaveable { mutableStateOf(false) }
            Pills(
                listOf(false to hijriMonthName(month.month) + " " + localNumber(month.year), true to stringResource(R.string.fasting_year, localNumber(month.year))), whole,
            ) { whole = it }
            val s = remember(marks, days, year, whole) { FastSummary.of(marks, if (whole && year != null) year else days.first()..days.last()) }
            LineItem(stringResource(R.string.fasting_recorded), value = localNumber(s.fasted))
            FastMark.entries.forEach { m -> s.counts[m]?.let { RowLine(); LineItem(stringResource(nameOf(m)), value = localNumber(it)) } }
        }

        Group(stringResource(R.string.fasting_make_up)) {
            LineItem(stringResource(R.string.fasting_left), value = localNumber(Fasting.left(marks, older)))
            RowLine()
            ValueRow(stringResource(R.string.fasting_older), localNumber(older)) { editOlder = true }
            Note(stringResource(R.string.fasting_make_up_text))
        }

        val ramadans = remember(marks, calendar) { Fasting.ramadans(marks, calendar) }
        if (ramadans.isNotEmpty()) Group(stringResource(R.string.fasting_ramadans)) {
            ramadans.forEachIndexed { i, r ->
                if (i > 0) RowLine()
                LineItem(
                    hijriMonthName(9) + " " + localNumber(r.year), value = localNumber(r.fasted),
                    text = if (r.later > 0) stringResource(R.string.fasting_ramadan_later, localNumber(r.later)) else null,
                )
            }
        }

        Group {
            RowLine()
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
