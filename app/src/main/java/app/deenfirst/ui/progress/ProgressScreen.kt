// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.progress

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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
import app.deenfirst.domain.GoalProgress
import app.deenfirst.domain.Khatm
import app.deenfirst.domain.KhatmMath
import app.deenfirst.domain.SalahPeriod
import app.deenfirst.domain.SalahSummary
import app.deenfirst.ui.components.Bar
import app.deenfirst.ui.components.Group
import app.deenfirst.ui.components.LineItem
import app.deenfirst.ui.components.MainButton
import app.deenfirst.ui.components.RowLine
import app.deenfirst.ui.components.Tabs
import app.deenfirst.ui.localDate
import app.deenfirst.ui.quran.WithQuran
import app.deenfirst.ui.quran.localNumber
import app.deenfirst.ui.quran.rememberQuran
import app.deenfirst.ui.rememberRuleChange
import app.deenfirst.ui.theme.Space
import app.deenfirst.ui.today.PlanNotes
import app.deenfirst.ui.today.planUnitText
import app.deenfirst.ui.today.rememberToday
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.TextStyle

private const val DAYS = 7
private const val JUZ_PER_ROW = 6

/** What was read on one day. */
private data class DayReading(val date: LocalDate, val ayahs: Int, val pages: Int, val minutes: Int)

@Composable
fun ProgressScreen(app: DeenFirstApp, onPlan: () -> Unit, onSalah: () -> Unit, onFasting: () -> Unit, onCalendar: () -> Unit, onRead: (Int) -> Unit) {
    WithQuran(rememberQuran(app.quran)) { data -> Progress(app, data.index, onPlan, onSalah, onFasting, onCalendar, onRead) }
}

@Composable
private fun Progress(app: DeenFirstApp, index: QuranIndex, onPlan: () -> Unit, onSalah: () -> Unit, onFasting: () -> Unit, onCalendar: () -> Unit, onRead: (Int) -> Unit) {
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

    // One question at a time: how far is the Khatm, and how were the days.
    var tab by rememberSaveable { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize()) {
        Tabs(listOf(R.string.khatm_title, R.string.progress_days_tab), tab) { tab = it }
        key(tab) {
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = Space.edge, end = Space.edge, top = 20.dp, bottom = Space.between),
                verticalArrangement = Arrangement.spacedBy(Space.between),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                when (tab) {
                    0 -> item {
                        // After a finished Khatm the next one begins without its plan; starting over keeps the current plan.
                        KhatmCard(khatm, completed, index, reader.lastIndex, plan, onPlan, onRead) { change(Change.khatm(plan?.plan, KhatmStart.BEGINNING)) }
                    }
                    else -> {
                        item { SalahEntry(app, LocalDate.parse(today), onSalah) }
                        item {
                            Group {
                                LineItem(stringResource(R.string.fasting_title), text = stringResource(R.string.fasting_entry), icon = R.drawable.ic_today, onClick = onFasting)
                                RowLine()
                                LineItem(stringResource(R.string.calendar_title), text = stringResource(R.string.settings_hijri_text), icon = R.drawable.ic_calendar, onClick = onCalendar)
                            }
                        }
                        item { CalendarCard(app, index, LocalDate.parse(today)) }
                        item { WeekCard(week) }
                        if (amal.isNotEmpty()) item { AmalWeekCard(amal, logs, days) }
                        item { TotalsCard(app, completed) }
                        item { ReasonsCard(app, LocalDate.parse(today)) }
                    }
                }
            }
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
        Group {
            Column(Modifier.padding(horizontal = Space.inside, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    KhatmRing(read.size.toFloat() / KhatmMath.TOTAL_AYAHS, stringResource(R.string.khatm_percent, khatmPercent(read.size)))
                    Column(Modifier.weight(1f).padding(start = Space.inside)) {
                        Text(stringResource(R.string.khatm_ayahs, localNumber(read.size), localNumber(KhatmMath.TOTAL_AYAHS)), style = MaterialTheme.typography.titleMedium)
                        Text(
                            when {
                                khatm == null -> stringResource(R.string.khatm_not_started)
                                khatm.completedDay != null -> stringResource(R.string.khatm_completed, localDate(khatm.completedDay))
                                else -> stringResource(R.string.khatm_started, localDate(khatm.startedDay))
                            },
                            style = MaterialTheme.typography.bodyMedium, color = c.onSurfaceVariant,
                        )
                        if (completed > 0) {
                            Text(stringResource(R.string.khatm_completed_count, localNumber(completed)), style = MaterialTheme.typography.bodyMedium, color = c.onSurfaceVariant)
                        }
                    }
                }
                if (khatm?.completedDay != null) {
                    MainButton(stringResource(R.string.khatm_new), onStart, Modifier.fillMaxWidth())
                } else {
                    MainButton(
                        stringResource(if (read.isEmpty()) R.string.quran_start else R.string.khatm_continue),
                        { onRead(KhatmMath.nextUnread(read, from = lastIndex) ?: 0) }, Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        Group(stringResource(R.string.plan_title)) {
            if (plan == null) {
                LineItem(stringResource(R.string.plan_make), text = stringResource(R.string.plan_make_text), icon = R.drawable.ic_flag, onClick = onPlan)
            } else {
                val t = plan.today
                Column(Modifier.padding(horizontal = Space.inside, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        if (t.restDay) stringResource(R.string.plan_rest_today)
                        else stringResource(R.string.plan_today, localNumber(t.done.coerceAtMost(t.target)), localNumber(t.target), planUnitText(plan.plan.unit)),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    if (!t.restDay) Bar(t.progress.fraction, Modifier.padding(bottom = 4.dp))
                    Text(stringResource(R.string.plan_until, localDate(plan.plan.deadline)), style = MaterialTheme.typography.bodyMedium)
                    t.forecast?.let { Text(stringResource(R.string.plan_forecast, localDate(it)), style = MaterialTheme.typography.bodyMedium, color = c.onSurfaceVariant) }
                    PlanNotes(plan)
                }
                RowLine()
                LineItem(stringResource(R.string.plan_edit), icon = R.drawable.ic_flag, onClick = onPlan)
            }
        }
        Group(stringResource(R.string.khatm_juz_done, localNumber(juz.count { it.complete }))) {
            Column(Modifier.padding(horizontal = Space.inside, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                JuzGrid(juz) { n -> onRead(KhatmMath.nextUnread(read, from = 0, within = index.juzRange(n)) ?: index.juzStart(n)) }
                Text(stringResource(R.string.khatm_note), style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant)
            }
            if (khatm?.completedDay == null && read.isNotEmpty()) {
                TextButton(onClick = { confirmRestart = true }, Modifier.padding(horizontal = 8.dp).heightIn(min = 48.dp)) { Text(stringResource(R.string.khatm_restart)) }
            }
        }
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

/** The prayer record has its own page; it is not mixed with the goals. */
@Composable
private fun SalahEntry(app: DeenFirstApp, today: LocalDate, onOpen: () -> Unit) {
    val week = remember(today) { SalahPeriod.weeks(1, today).single() }
    val marks by remember(week) { app.salah.since(week.from) }.collectAsStateWithLifecycle(emptyMap())
    val n = SalahSummary.of(marks, week).recorded
    Group(modifier = Modifier.widthIn(max = Space.maxWidth)) {
        LineItem(
            stringResource(R.string.salah_title), text = if (n > 0) stringResource(R.string.salah_week_count, localNumber(n)) else stringResource(R.string.salah_entry),
            icon = R.drawable.ic_salah, onClick = onOpen,
        )
    }
}

/** How far the Khatm is, as one round. The words beside it say the same. */
@Composable
private fun KhatmRing(fraction: Float, text: String) {
    val c = MaterialTheme.colorScheme
    val shown by animateFloatAsState(fraction.coerceIn(0f, 1f), tween(450), label = "khatm")
    Box(
        Modifier.size(96.dp * LocalDensity.current.fontScale.coerceIn(1f, 1.4f)).drawBehind {
            val line = 10.dp.toPx()
            val area = Size(size.width - line, size.height - line)
            val start = Offset(line / 2, line / 2)
            drawArc(c.surfaceContainerHighest, 0f, 360f, false, start, area, style = Stroke(line))
            if (shown > 0f) drawArc(c.primary, -90f, 360f * shown, false, start, area, style = Stroke(line, cap = StrokeCap.Round))
        }.semantics { progressBarRangeInfo = ProgressBarRangeInfo(fraction.coerceIn(0f, 1f), 0f..1f) },
        contentAlignment = Alignment.Center,
    ) { Text(text, style = MaterialTheme.typography.headlineSmall, color = c.primary) }
}

/** The first pages count too: below ten percent it is said to a tenth, so that nobody who has begun sees a zero. */
@Composable
internal fun khatmPercent(read: Int): String {
    val percent = KhatmMath.percent(read)
    if (read == 0 || percent >= 10) return localNumber(percent)
    val tenths = (read * 1_000 / KhatmMath.TOTAL_AYAHS).coerceAtLeast(1)
    return NumberFormat.getInstance(LocalConfiguration.current.locales[0]).apply { maximumFractionDigits = 1 }.format(tenths / 10.0)
}

/** The 30 juz; each cell fills up as it is read. Tapping one opens its first unread ayah. */
@Composable
private fun JuzGrid(progress: List<GoalProgress>, onOpen: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        progress.withIndex().chunked(JUZ_PER_ROW).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { (i, p) -> JuzCell(i + 1, p, Modifier.weight(1f)) { onOpen(i + 1) } }
            }
        }
    }
}

@Composable
private fun JuzCell(juz: Int, progress: GoalProgress, modifier: Modifier, onOpen: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val description = stringResource(R.string.khatm_juz_progress, localNumber(juz), localNumber(progress.done), localNumber(progress.target))
    Box(
        modifier
            .height(48.dp)
            .clip(MaterialTheme.shapes.small)
            .background(colors.surfaceContainerHighest)
            .clickable(onClick = onOpen)
            .clearAndSetSemantics {
                contentDescription = description
                role = Role.Button
                onClick { onOpen(); true }
            },
    ) {
        Box(
            Modifier
                .fillMaxHeight()
                .fillMaxWidth(progress.fraction)
                .background(if (progress.complete) colors.primary else colors.primary.copy(alpha = 0.3f)),
        )
        Text(
            localNumber(juz),
            Modifier.align(Alignment.Center),
            color = if (progress.complete) colors.onPrimary else colors.onSurface,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

/** Ayahs read per day. Tapping a day shows its numbers; today is shown first. */
@Composable
private fun WeekCard(week: List<DayReading>) {
    var selectedDate by remember(week.last().date) { mutableStateOf(week.last().date) }
    val selected = week.first { it.date == selectedDate }
    val max = week.maxOf { it.ayahs }.coerceAtLeast(1)
    val colors = MaterialTheme.colorScheme
    val locale = LocalConfiguration.current.locales[0]
    Group(stringResource(R.string.progress_week), Modifier.widthIn(max = Space.maxWidth)) {
        Column(Modifier.padding(horizontal = Space.inside, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(style = MaterialTheme.typography.titleMedium, text = readingText(week.sumOf { it.ayahs }, week.sumOf { it.pages }, week.sumOf { it.minutes }))
            Row(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                week.forEach { d ->
                    val isSelected = d.date == selectedDate
                    val description = localDate(Day.key(d.date)) + ": " + readingText(d.ayahs, d.pages, d.minutes)
                    Column(
                        Modifier
                            .weight(1f)
                            .selectable(isSelected, role = Role.Tab) { selectedDate = d.date }
                            .clearAndSetSemantics {
                                contentDescription = description
                                onClick { selectedDate = d.date; true }
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(Modifier.height(96.dp), contentAlignment = Alignment.BottomCenter) {
                            if (d.ayahs > 0) {
                                Box(
                                    Modifier
                                        .width(24.dp)
                                        // Even a little reading stays visible next to a big day.
                                        .height((96f * d.ayahs / max).coerceAtLeast(4f).dp)
                                        .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                        .background(if (isSelected) colors.primary else colors.primary.copy(alpha = 0.4f)),
                                )
                            }
                        }
                        HorizontalDivider(color = colors.outlineVariant)
                        Text(
                            d.date.dayOfWeek.getDisplayName(TextStyle.NARROW_STANDALONE, locale),
                            Modifier.padding(vertical = 8.dp),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else null,
                        )
                    }
                }
            }
            Text(localDate(Day.key(selected.date)), style = MaterialTheme.typography.titleSmall)
            Text(readingText(selected.ayahs, selected.pages, selected.minutes), style = MaterialTheme.typography.bodyMedium)
        }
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
private fun readingText(ayahs: Int, pages: Int, minutes: Int): String =
    stringResource(R.string.progress_reading, localNumber(ayahs), localNumber(pages), localNumber(minutes))

/** A stored day ("yyyy-MM-dd") written in the UI language. */
@Composable
private fun localDate(day: String): String = localDate(LocalDate.parse(day))
