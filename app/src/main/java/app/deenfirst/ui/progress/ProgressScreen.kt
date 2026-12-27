// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.progress

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.deenfirst.DeenFirstApp
import app.deenfirst.R
import app.deenfirst.content.QuranIndex
import app.deenfirst.data.ActivePlan
import app.deenfirst.data.Change
import app.deenfirst.data.KhatmStart
import app.deenfirst.data.ReaderSettings
import app.deenfirst.data.db.AmalEntity
import app.deenfirst.data.db.AmalLogEntity
import app.deenfirst.domain.DailyGoalMath
import app.deenfirst.domain.Day
import app.deenfirst.domain.Khatm
import app.deenfirst.domain.KhatmMath
import app.deenfirst.domain.SalahPeriod
import app.deenfirst.domain.SalahSummary
import app.deenfirst.ui.components.Bar
import app.deenfirst.ui.components.ColumnView
import app.deenfirst.ui.components.Columns
import app.deenfirst.ui.components.GreenTabs
import app.deenfirst.ui.components.Group
import app.deenfirst.ui.components.LineItem
import app.deenfirst.ui.components.MainButton
import app.deenfirst.ui.components.RowLine
import app.deenfirst.ui.hijriText
import app.deenfirst.ui.localDate
import app.deenfirst.ui.quran.GreenFrame
import app.deenfirst.ui.quran.GreenHead
import app.deenfirst.ui.quran.GreenPage
import app.deenfirst.ui.quran.GreenTop
import app.deenfirst.ui.quran.LoadState
import app.deenfirst.ui.quran.OnSheet
import app.deenfirst.ui.quran.SmallJuzDoors
import app.deenfirst.ui.quran.WithQuran
import app.deenfirst.ui.quran.localNumber
import app.deenfirst.ui.quran.rememberQuran
import app.deenfirst.ui.rememberRuleChange
import app.deenfirst.ui.theme.Space
import app.deenfirst.ui.theme.rowName
import app.deenfirst.ui.theme.snug
import app.deenfirst.ui.today.PlanNotes
import app.deenfirst.ui.today.planUnitText
import app.deenfirst.ui.today.rememberToday
import java.text.NumberFormat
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
    val change = rememberRuleChange(app)
    val today = rememberToday()
    val days = remember(today) { Day.last(DAYS, LocalDate.parse(today)) }
    val from = Day.key(days.first())
    val plan by remember(today) { app.lockStatus.activePlan(today) }.collectAsStateWithLifecycle(null)
    val khatm by goals.khatm.collectAsStateWithLifecycle(null)
    val completed by goals.completedKhatms.collectAsStateWithLifecycle(0)
    val reader by app.readerPrefs.settings.collectAsStateWithLifecycle(ReaderSettings())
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
        // After a finished Khatm the next one begins without its plan; starting over keeps the current plan.
        if (page == KHATM) KhatmCard(khatm, completed, index, reader.lastIndex, plan, links.plan, links.read) { change(Change.khatm(plan?.plan, KhatmStart.BEGINNING)) }
        else {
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

@Composable
private fun KhatmCard(
    khatm: Khatm?, completed: Int, index: QuranIndex, lastIndex: Int, plan: ActivePlan?,
    onPlan: () -> Unit, onRead: (Int) -> Unit, onStart: () -> Unit,
) {
    val read = khatm?.ayahs.orEmpty()
    var confirmRestart by remember { mutableStateOf(false) }
    val c = MaterialTheme.colorScheme
    val juz = remember(khatm) { KhatmMath.juzProgress(index, read) }
    Column(Modifier.widthIn(max = Space.maxWidth), verticalArrangement = Arrangement.spacedBy(Space.between)) {
        FlowRow(Modifier.fillMaxWidth().padding(top = 4.dp), Arrangement.spacedBy(16.dp), Arrangement.spacedBy(16.dp), Alignment.Bottom) {
            Column(Modifier.weight(1f).widthIn(min = 170.dp).semantics(mergeDescendants = true) {}) {
                Text(
                    stringResource(R.string.khatm_percent, khatmPercent(read.size)), Modifier.semantics { progressBarRangeInfo = ProgressBarRangeInfo(read.size.toFloat() / KhatmMath.TOTAL_AYAHS, 0f..1f) },
                    style = MaterialTheme.typography.displayMedium.copy(fontSize = 56.sp, fontWeight = FontWeight.SemiBold).snug(60.sp), color = c.primary,
                )
                Text(stringResource(R.string.khatm_ayahs, localNumber(read.size), localNumber(KhatmMath.TOTAL_AYAHS)), Modifier.padding(top = 8.dp), style = MaterialTheme.typography.rowName.snug())
                Text(
                    when {
                        khatm == null -> stringResource(R.string.khatm_not_started)
                        khatm.completedDay != null -> stringResource(R.string.khatm_completed, localDate(khatm.completedDay))
                        else -> stringResource(R.string.khatm_started, localDate(khatm.startedDay))
                    },
                    style = MaterialTheme.typography.bodySmall.snug(), color = c.onSurfaceVariant,
                )
                if (completed > 0) Text(stringResource(R.string.khatm_completed_count, localNumber(completed)), style = MaterialTheme.typography.bodySmall.snug(), color = c.onSurfaceVariant)
            }
            if (khatm?.completedDay != null) MainButton(stringResource(R.string.khatm_new), onStart)
            else MainButton(stringResource(if (read.isEmpty()) R.string.quran_start else R.string.go_on), { onRead(KhatmMath.nextUnread(read, from = lastIndex) ?: 0) })
        }
        Group(stringResource(R.string.khatm_juz_done, localNumber(juz.count { it.complete }))) {
            Column(Modifier.padding(horizontal = Space.inside).padding(top = 4.dp), Arrangement.spacedBy(12.dp)) {
                SmallJuzDoors(juz) { n -> onRead(KhatmMath.nextUnread(read, from = 0, within = index.juzRange(n)) ?: index.juzStart(n)) }
                Text(stringResource(R.string.khatm_touch), style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant)
            }
            if (khatm?.completedDay == null && read.isNotEmpty()) {
                TextButton(onClick = { confirmRestart = true }, Modifier.padding(horizontal = 8.dp).heightIn(min = 48.dp)) { Text(stringResource(R.string.khatm_restart), style = MaterialTheme.typography.titleSmall) }
            }
        }
        if (plan == null) Group(stringResource(R.string.plan_title)) {
            LineItem(stringResource(R.string.plan_make), text = stringResource(R.string.plan_make_text), icon = R.drawable.ic_flag, onClick = onPlan)
        } else Group(stringResource(R.string.plan_title), action = stringResource(R.string.edit) to onPlan) { PlanBox(plan) }
    }
    if (confirmRestart) {
        AlertDialog(
            onDismissRequest = { confirmRestart = false },
            title = { Text(stringResource(R.string.khatm_restart_title)) },
            text = { Text(stringResource(R.string.khatm_restart_text)) },
            confirmButton = {
                TextButton(onClick = { onStart(); confirmRestart = false }) { Text(stringResource(R.string.khatm_restart)) }
            },
            dismissButton = { TextButton(onClick = { confirmRestart = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

/** How the plan stands today, and when it ends. */
@Composable
private fun PlanBox(plan: ActivePlan) {
    val c = MaterialTheme.colorScheme
    val t = plan.today
    Column(Modifier.padding(horizontal = Space.inside).fillMaxWidth().background(c.surfaceContainerLow, RoundedCornerShape(22.dp)).padding(horizontal = 18.dp, vertical = 16.dp), Arrangement.spacedBy(10.dp)) {
        if (t.restDay) Text(stringResource(R.string.plan_rest_today), style = MaterialTheme.typography.labelLarge.snug())
        else {
            FlowRow(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}, Arrangement.SpaceBetween) {
                Text(stringResource(R.string.plan_now), Modifier.padding(end = 12.dp), style = MaterialTheme.typography.labelLarge.snug())
                Text(stringResource(R.string.plan_now_amount, localNumber(t.done.coerceAtMost(t.target)), localNumber(t.target), planUnitText(plan.plan.unit)), style = MaterialTheme.typography.labelLarge.snug())
            }
            Bar(t.progress.fraction, height = 6.dp)
        }
        FlowRow(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Arrangement.spacedBy(8.dp)) {
            Until(R.string.plan_date, localDate(plan.plan.deadline), Alignment.Start)
            // With large letters it stands below the other date, and begins where that begins.
            t.forecast?.let { Until(R.string.plan_pace, localDate(it), if (LocalDensity.current.fontScale > 1.3f) Alignment.Start else Alignment.End) }
        }
        PlanNotes(plan)
    }
}

@Composable
private fun Until(name: Int, date: String, side: Alignment.Horizontal) = Column(Modifier.semantics(mergeDescendants = true) {}, horizontalAlignment = side) {
    Text(stringResource(name), style = MaterialTheme.typography.bodySmall.snug(), color = MaterialTheme.colorScheme.onSurfaceVariant)
    Text(date, style = MaterialTheme.typography.labelLarge.snug())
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

/** The first pages count too: below ten percent it is said to a tenth, so that nobody who has begun sees a zero. */
@Composable
internal fun khatmPercent(read: Int): String {
    val percent = KhatmMath.percent(read)
    if (read == 0 || percent >= 10) return localNumber(percent)
    val tenths = (read * 1_000 / KhatmMath.TOTAL_AYAHS).coerceAtLeast(1)
    return NumberFormat.getInstance(LocalConfiguration.current.locales[0]).apply { maximumFractionDigits = 1 }.format(tenths / 10.0)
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
