// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app.ui.salah

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.duljah.app.DuljahApp
import com.duljah.app.R
import com.duljah.app.domain.Prayer
import com.duljah.app.domain.PrayerTimes
import com.duljah.app.domain.Salah
import com.duljah.app.domain.SalahMark
import com.duljah.app.domain.SalahMarks
import com.duljah.app.domain.SalahPeriod
import com.duljah.app.domain.SalahState
import com.duljah.app.domain.SalahSummary
import com.duljah.app.ui.SwitchRow
import com.duljah.app.ui.components.Chips
import com.duljah.app.ui.components.ColumnView
import com.duljah.app.ui.components.Columns
import com.duljah.app.ui.components.DayLook
import com.duljah.app.ui.components.DayView
import com.duljah.app.ui.components.Group
import com.duljah.app.ui.components.LineItem
import com.duljah.app.ui.components.MonthGrid
import com.duljah.app.ui.components.MonthHead
import com.duljah.app.ui.components.MonthLegend
import com.duljah.app.ui.components.Note
import com.duljah.app.ui.components.Numbers
import com.duljah.app.ui.components.Pills
import com.duljah.app.ui.components.RowLine
import com.duljah.app.ui.localDate
import com.duljah.app.ui.localDay
import com.duljah.app.ui.localTime
import com.duljah.app.ui.prayer.nameOf
import com.duljah.app.ui.quran.localNumber
import com.duljah.app.ui.screens.SubScreen
import com.duljah.app.ui.theme.Space
import com.duljah.app.ui.theme.rowName
import com.duljah.app.ui.theme.snug
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.launch

private const val MONTHS_BACK = 24
private const val WEEKS = 8
private const val MONTHS = 6

/**
 * A private journal of the five prayers: a day to write in, a calendar to look back, and what was recorded.
 * It shows no percentages, no streaks and nothing that is missing (C11).
 */
@Composable
fun SalahScreen(app: DuljahApp, onBack: () -> Unit) {
    val choices by app.prayerPrefs.choices.collectAsStateWithLifecycle(null)
    val onToday by app.settings.salahOnToday.collectAsStateWithLifecycle(true)
    val scope = rememberCoroutineScope()
    val scroll = rememberScrollState()
    SubScreen(stringResource(R.string.salah_title), onBack, scroll) {
        val c = choices ?: return@SubScreen
        val today = rememberSalahDay(c)
        val first = YearMonth.from(today).minusMonths(MONTHS_BACK.toLong()).atDay(1)
        val marks by remember(first) { app.salah.since(first) }.collectAsStateWithLifecycle(emptyMap())
        // Kept as "days back", so that the page moves on by itself when a new day begins.
        var back by rememberSaveable { mutableIntStateOf(0) }
        val day = today.minusDays(back.toLong())
        val mark = rememberMarking(app, day, marks[day].orEmpty()).mark
        // The times belong to the place chosen now; for other days nobody knows where the user was.
        val times = remember(c, day) { if (day == today) c.toSettings()?.let { PrayerTimes.on(day, it) } else null }

        DayCard(day, today, day > first, marks[day].orEmpty(), { p -> times?.get(p)?.atZone(c.zone)?.toLocalTime() }, { back -= it }, mark)
        if (day == today && LocalDate.now(c.zone) != today) Note(stringResource(R.string.salah_before_fajr))
        SalahCalendar(marks, today, day) { d ->
            back = ChronoUnit.DAYS.between(d, today).toInt()
            scope.launch { scroll.animateScrollTo(0) }
        }
        SummaryCard(marks, today)
        Group {
            RowLine()
            SwitchRow(stringResource(R.string.salah_on_today), onToday) { scope.launch { app.settings.setSalahOnToday(it) } }
            Text(
                stringResource(R.string.salah_private) + " " + stringResource(R.string.salah_honest), Modifier.padding(horizontal = Space.inside),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun DayCard(
    day: LocalDate, today: LocalDate, more: Boolean, marks: Map<Prayer, SalahMark>, timeOf: (Prayer) -> LocalTime?,
    onMove: (Int) -> Unit, onMark: (Prayer) -> Unit,
) {
    val c = MaterialTheme.colorScheme
    val large = LocalDensity.current.fontScale > 1.3f
    Group {
        MonthHead(if (day == today) stringResource(R.string.salah_today) else localDay(day), if (day == today) localDay(day) else localNumber(day.year), more, day < today, onMove = onMove)
        Spacer(Modifier.height(4.dp))
        Salah.PRAYERS.forEachIndexed { i, p ->
            if (i > 0) RowLine()
            val time = timeOf(p)?.let { localTime(it) }
            Row(
                Modifier.fillMaxWidth().markable(p, marks[p], onMark).heightIn(min = 64.dp).padding(horizontal = Space.inside, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MarkCircle(marks[p]?.state, 34.dp)
                Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                    Text(stringResource(nameOf(p)), style = MaterialTheme.typography.rowName.snug())
                    if (time != null && large) Text(time, style = MaterialTheme.typography.bodyMedium.snug(), color = c.onSurfaceVariant)
                    Text(markText(marks[p]), style = MaterialTheme.typography.bodySmall.snug(), color = if (marks[p] == null) c.onSurfaceVariant else c.primary)
                }
                if (time != null && !large) Text(time, style = MaterialTheme.typography.bodyMedium, color = c.onSurfaceVariant)
            }
        }
        Text(
            (if (marks.size == 5) stringResource(R.string.salah_all) else stringResource(R.string.salah_count, localNumber(marks.size))) + stringResource(R.string.sentence_end) + " " + stringResource(R.string.salah_hint),
            Modifier.padding(horizontal = Space.inside).padding(top = 6.dp), style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant,
        )
    }
}

/** One month of marks. With one prayer chosen it is the history of that prayer. */
@Composable
private fun SalahCalendar(marks: SalahMarks, today: LocalDate, chosen: LocalDate, onDay: (LocalDate) -> Unit) {
    var back by rememberSaveable { mutableIntStateOf(0) }
    var only by rememberSaveable { mutableStateOf<Prayer?>(null) }
    val month = YearMonth.from(today).minusMonths(back.toLong())
    val locale = LocalConfiguration.current.locales[0]
    Group(stringResource(R.string.salah_history)) {
        Chips(listOf<Pair<Prayer?, String>>(null to stringResource(R.string.salah_all_prayers)) + Salah.PRAYERS.map { it to stringResource(nameOf(it)) }, only) { only = it }
        Spacer(Modifier.height(4.dp))
        MonthHead(month.month.getDisplayName(TextStyle.FULL_STANDALONE, locale) + " " + localNumber(month.year), before = back < MONTHS_BACK, after = back > 0) { back -= it }
        MonthGrid(month.atDay(1), month.lengthOfMonth()) { d ->
            val written = marks[d].orEmpty()
            val prayer = only
            val look = when {
                prayer != null -> when (written[prayer]?.state) { null -> DayLook.PLAIN; SalahState.LATE -> DayLook.PALE; else -> DayLook.FULL }
                written.size == 5 -> DayLook.FULL
                written.isNotEmpty() -> DayLook.PALE
                else -> DayLook.PLAIN
            }
            val can = Salah.canMark(d, today)
            val said = if (prayer != null) markText(written[prayer]) else stringResource(R.string.salah_count, localNumber(written.size))
            DayView(
                localNumber(d.dayOfMonth), listOfNotNull(if (d == today) stringResource(R.string.tab_today) else null, localDate(d), said.takeIf { can }).joinToString(", "), look,
                ring = d == chosen, strong = d == today, quiet = !can, chosen = d == chosen, onOpen = if (can) ({ onDay(d) }) else null,
            )
        }
        val names = if (only == null) arrayOf(DayLook.FULL to R.string.salah_five, DayLook.PALE to R.string.salah_any) else arrayOf(DayLook.FULL to R.string.salah_done, DayLook.PALE to R.string.salah_late)
        MonthLegend(*names, DayLook.PLAIN to R.string.salah_none)
    }
}

/** What was written this week, in three numbers. All weeks and months, with every count, open below them. */
@Composable
private fun SummaryCard(marks: SalahMarks, today: LocalDate) {
    var all by rememberSaveable { mutableStateOf(false) }
    val week = remember(marks, today) { SalahSummary.of(marks, SalahPeriod.weeks(1, today).single()) }
    Group(stringResource(R.string.salah_summary), action = stringResource(if (all) R.string.more_less else R.string.more_all) to { all = !all }) {
        Numbers(
            localNumber(week.recorded) to stringResource(R.string.salah_this_week), localNumber(week.onTime) to stringResource(R.string.salah_in_time),
            localNumber(week.jamaah) to stringResource(R.string.salah_in_jamaah),
        )
        if (all) {
            Spacer(Modifier.height(16.dp))
            Periods(marks, today)
        }
    }
}

/** Weeks or months beside each other, and in words what was recorded in the chosen one. */
@Composable
private fun Periods(marks: SalahMarks, today: LocalDate) {
    var months by rememberSaveable { mutableStateOf(false) }
    val periods = remember(months, today) { if (months) SalahPeriod.months(MONTHS, today) else SalahPeriod.weeks(WEEKS, today) }
    var chosen by rememberSaveable(months) { mutableIntStateOf(periods.lastIndex) }
    val sums = remember(marks, periods) { periods.map { SalahSummary.of(marks, it) } }
    val s = sums[chosen]
    val locale = LocalConfiguration.current.locales[0]
    Pills(listOf(false to stringResource(R.string.salah_weeks), true to stringResource(R.string.salah_months)), months) { months = it }
    val recorded = stringResource(R.string.salah_recorded)
    Columns(
        sums.mapIndexed { i, one ->
            val p = periods[i]
            ColumnView(
                one.recorded, localNumber(one.recorded), if (months) p.from.month.getDisplayName(TextStyle.SHORT_STANDALONE, locale) else localNumber(p.from.dayOfMonth),
                stringResource(R.string.salah_period, localDate(p.from), localDate(p.to)) + ": " + recorded + " " + localNumber(one.recorded),
            )
        }, chosen,
    ) { chosen = it }
    LineItem(recorded, text = stringResource(R.string.salah_period, localDate(periods[chosen].from), localDate(periods[chosen].to)), value = localNumber(s.recorded))
    listOf(
        R.string.salah_on_time to s.onTime, R.string.salah_late to s.late, R.string.salah_untimed to s.untimed,
        R.string.salah_jamaah to s.jamaah, R.string.salah_alone to s.alone,
    ).filter { it.second > 0 }.forEach { (name, n) -> Count(stringResource(name), n) }
    if (s.recorded > 0) {
        RowLine()
        Salah.PRAYERS.forEach { p -> Count(stringResource(nameOf(p)), s.perPrayer[p] ?: 0) }
    }
}

@Composable
private fun Count(name: String, n: Int) = Row(Modifier.fillMaxWidth().padding(horizontal = Space.inside, vertical = 6.dp).semantics(mergeDescendants = true) {}) {
    Text(name, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
    Text(localNumber(n), style = MaterialTheme.typography.bodyMedium)
}
