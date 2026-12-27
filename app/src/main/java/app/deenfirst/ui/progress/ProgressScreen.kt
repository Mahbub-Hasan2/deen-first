// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.progress

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.deenfirst.DeenFirstApp
import app.deenfirst.R
import app.deenfirst.content.QuranIndex
import app.deenfirst.data.Change
import app.deenfirst.data.KhatmStart
import app.deenfirst.data.db.AmalEntity
import app.deenfirst.data.db.AmalLogEntity
import app.deenfirst.domain.DailyGoalMath
import app.deenfirst.domain.Day
import app.deenfirst.domain.Khatm
import app.deenfirst.domain.SalahPeriod
import app.deenfirst.domain.SalahSummary
import app.deenfirst.ui.components.ColumnView
import app.deenfirst.ui.components.Columns
import app.deenfirst.ui.components.GreenTabs
import app.deenfirst.ui.components.Group
import app.deenfirst.ui.components.LineItem
import app.deenfirst.ui.components.RowLine
import app.deenfirst.ui.hijriText
import app.deenfirst.ui.localDate
import app.deenfirst.ui.quran.GreenFrame
import app.deenfirst.ui.quran.GreenHead
import app.deenfirst.ui.quran.GreenPage
import app.deenfirst.ui.quran.GreenTop
import app.deenfirst.ui.quran.LoadState
import app.deenfirst.ui.quran.OnSheet
import app.deenfirst.ui.quran.WithQuran
import app.deenfirst.ui.quran.localNumber
import app.deenfirst.ui.quran.rememberQuran
import app.deenfirst.ui.rememberRuleChange
import app.deenfirst.ui.theme.Space
import app.deenfirst.ui.theme.snug
import app.deenfirst.ui.today.rememberToday
import java.time.LocalDate
import java.time.format.TextStyle
import kotlin.math.abs
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

private const val DAYS = 7

/** What was read on one day. */
private data class DayReading(val date: LocalDate, val ayahs: Int, val pages: Int, val minutes: Int)

/** Where the page leads. */
class ProgressLinks(
    val settings: () -> Unit, val plan: () -> Unit, val salah: () -> Unit, val fasting: () -> Unit, val calendar: () -> Unit, val lock: () -> Unit, val read: (Int) -> Unit,
)

private const val GLANCE = 0
private const val KHATM = 1
private const val DAILY = 2

/** Three tabs under the green top: all of it at a glance, the Khatm, and the days. */
@Composable
fun ProgressScreen(app: DeenFirstApp, links: ProgressLinks) {
    val state = rememberQuran(app.quran)
    val data = (state as? LoadState.Ready)?.data
    val today = LocalDate.parse(rememberToday())
    val facts = remember(data, today) { if (data == null) flowOf(null) else progressFacts(app, data.index, today) }.collectAsStateWithLifecycle(null).value

    val reader by app.readerPrefs.settings.collectAsStateWithLifecycle(null)
    // After a finished Khatm the next one begins without its plan; starting over keeps the current plan.
    val change = rememberRuleChange(app)

    val pager = rememberPagerState { 3 }
    val lists = List(3) { rememberLazyListState() }
    val top = remember { GreenTop() }
    val moved = {
        val at = pager.currentPage + pager.currentPageOffsetFraction
        val from = at.toInt().coerceIn(0, 2)
        lerp(top.moved(lists[from]), top.moved(lists[(from + 1).coerceAtMost(2)]), (at - from).coerceIn(0f, 1f))
    }
    val scope = rememberCoroutineScope()
    fun go(to: Int) { scope.launch { if (abs(to - pager.currentPage) > 1) pager.scrollToPage(to) else pager.animateScrollToPage(to) } }
    val glance = remember(links) { GlanceLinks({ go(KHATM) }, { go(DAILY) }, { go(DAILY) }, { go(DAILY) }, links.plan, links.salah, links.fasting, links.calendar, links.lock) }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        GreenFrame(
            top, lists[pager.currentPage], moved, { GreenHead(R.string.tab_progress, null, links.settings) },
            { GreenTabs(listOf(R.string.progress_glance, R.string.khatm_title, R.string.progress_daily), pager.targetPage, ::go) },
        ) {
            HorizontalPager(pager, Modifier.fillMaxSize(), verticalAlignment = Alignment.Top) { page ->
                val list = lists[page]
                when {
                    state == LoadState.Failed -> GreenPage(top, list, moved) { item { Box(OnSheet.heightIn(min = 80.dp), Alignment.Center) { WithQuran(state) {} } } }
                    page == GLANCE -> GlanceTab(facts, top, list, moved, glance, { 1f }, { 1f })
                    page == KHATM -> KhatmTab(facts, reader?.lastIndex, top, list, moved, links) { change(Change.khatm(facts?.plan?.plan, KhatmStart.BEGINNING)) }
                    data == null -> GreenPage(top, list, moved) {}
                    else -> GreenPage(top, list, moved) { item { OldParts(app, data.index, page, links) } }
                }
            }
        }
    }
}

@Composable
private fun OldParts(app: DeenFirstApp, index: QuranIndex, page: Int, links: ProgressLinks) {
    val goals = app.goals
    val today = rememberToday()
    val days = remember(today) { Day.last(DAYS, LocalDate.parse(today)) }
    val from = Day.key(days.first())
    val completed by goals.completedKhatms.collectAsStateWithLifecycle(0)
    val ayahs by remember(from) { goals.ayahsReadSince(from) }.collectAsStateWithLifecycle(emptyMap())
    val seconds by remember(from) { goals.secondsSince(from) }.collectAsStateWithLifecycle(emptyMap())
    val amal by goals.activeAmal.collectAsStateWithLifecycle(emptyList())
    val logs by remember(from) { goals.amalLogsSince(from) }.collectAsStateWithLifecycle(emptyList())
    val week = remember(days, ayahs, seconds) {
        days.map { d ->
            val read = ayahs[Day.key(d)].orEmpty()
            DayReading(d, read.size, DailyGoalMath.pagesRead(index, read), (seconds[Day.key(d)] ?: 0) / 60)
        }
    }
    val hijri by app.settings.hijri.collectAsStateWithLifecycle(null)
    val hijriToday = hijri?.of(LocalDate.parse(today))?.let { hijriText(it) }
    Column(Modifier.padding(horizontal = Space.edge), Arrangement.spacedBy(Space.between)) {
        run {
            CalendarCard(app, index, LocalDate.parse(today))
            WeekCard(week)
            TotalsCard(app, completed)
            Group(modifier = Modifier.widthIn(max = Space.maxWidth)) {
                SalahEntry(app, LocalDate.parse(today), links.salah)
                RowLine()
                LineItem(stringResource(R.string.fasting_title), text = stringResource(R.string.fasting_entry), icon = R.drawable.ic_adhkar, onClick = links.fasting)
                RowLine()
                LineItem(stringResource(R.string.calendar_title), text = hijriToday ?: stringResource(R.string.settings_hijri_text), icon = R.drawable.ic_calendar, onClick = links.calendar)
            }
            if (amal.isNotEmpty()) AmalWeekCard(amal, logs, days)
            ReasonsCard(app, LocalDate.parse(today))
        }
    }
}

/** The prayer record has its own page; it is not mixed with the goals. */
@Composable
private fun SalahEntry(app: DeenFirstApp, today: LocalDate, onOpen: () -> Unit) {
    val week = remember(today) { SalahPeriod.weeks(1, today).single() }
    val marks by remember(week) { app.salah.since(week.from) }.collectAsStateWithLifecycle(emptyMap())
    val n = SalahSummary.of(marks, week).recorded
    LineItem(
        stringResource(R.string.salah_title), text = if (n > 0) stringResource(R.string.salah_week_count, localNumber(n)) else stringResource(R.string.salah_entry),
        icon = R.drawable.ic_salah, onClick = onOpen,
    )
}

/** Ayahs read per day. Tapping a day shows its numbers; today is shown first. */
@Composable
private fun WeekCard(week: List<DayReading>) {
    var selectedDate by remember(week.last().date) { mutableStateOf(week.last().date) }
    val selected = week.first { it.date == selectedDate }
    val locale = LocalConfiguration.current.locales[0]
    Group(stringResource(R.string.progress_ayahs_week), Modifier.widthIn(max = Space.maxWidth)) {
        Columns(
            week.map { d ->
                ColumnView(d.ayahs, localNumber(d.ayahs), d.date.dayOfWeek.getDisplayName(TextStyle.NARROW_STANDALONE, locale), localDate(Day.key(d.date)) + ": " + readingText(d.ayahs, d.pages, d.minutes))
            }, week.indexOf(selected),
        ) { selectedDate = week[it].date }
        Text(
            localDate(Day.key(selected.date)) + ": " + readingText(selected.ayahs, selected.pages, selected.minutes), Modifier.padding(horizontal = Space.inside).padding(top = 10.dp),
            style = MaterialTheme.typography.bodySmall.snug(), color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun AmalWeekCard(amal: List<AmalEntity>, logs: List<AmalLogEntity>, days: List<LocalDate>) {
    val counts = remember(logs) { logs.associate { (it.amalId to it.day) to it.count } }
    val colors = MaterialTheme.colorScheme
    Group(stringResource(R.string.progress_amal_week), Modifier.widthIn(max = Space.maxWidth)) {
        amal.forEachIndexed { n, a ->
            if (n > 0) RowLine()
            val done = days.map { (counts[a.id to Day.key(it)] ?: 0) >= a.dailyTarget }
            LineItem(a.name, text = stringResource(R.string.progress_amal_days, localNumber(done.count { it }))) {
                // Oldest day first, today last. The text beside it says the same in words.
                Row(Modifier.padding(start = 12.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    done.forEach {
                        Box(if (it) Modifier.size(13.dp).background(colors.primary, CircleShape) else Modifier.size(13.dp).border(1.5.dp, colors.outline, CircleShape))
                    }
                }
            }
        }
    }
}

@Composable
internal fun readingText(ayahs: Int, pages: Int, minutes: Int): String =
    stringResource(R.string.progress_reading, localNumber(ayahs), localNumber(pages), localNumber(minutes))

/** A stored day ("yyyy-MM-dd") written in the UI language. */
@Composable
private fun localDate(day: String): String = localDate(LocalDate.parse(day))
