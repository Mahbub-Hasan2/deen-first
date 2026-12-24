// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.progress

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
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
import app.deenfirst.ui.quran.WithQuran
import app.deenfirst.ui.quran.localNumber
import app.deenfirst.ui.quran.rememberQuran
import app.deenfirst.ui.localDate
import app.deenfirst.ui.rememberRuleChange
import app.deenfirst.ui.today.PlanNotes
import app.deenfirst.ui.today.planUnitText
import app.deenfirst.ui.today.rememberToday
import java.time.LocalDate
import java.time.format.TextStyle

private const val DAYS = 7
private const val JUZ_PER_ROW = 6

/** What was read on one day. */
private data class DayReading(val date: LocalDate, val ayahs: Int, val pages: Int, val minutes: Int)

@Composable
fun ProgressScreen(app: DeenFirstApp, onPlan: () -> Unit, onRead: (Int) -> Unit) {
    WithQuran(rememberQuran(app.quran)) { data -> Progress(app, data.index, onPlan, onRead) }
}

@Composable
private fun Progress(app: DeenFirstApp, index: QuranIndex, onPlan: () -> Unit, onRead: (Int) -> Unit) {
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

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            // After a finished Khatm the next one begins without its plan; starting over keeps the current plan.
            KhatmCard(khatm, completed, index, reader.lastIndex, plan, onPlan, onRead) { change(Change.khatm(plan?.plan, KhatmStart.BEGINNING)) }
        }
        item { CalendarCard(app, index, LocalDate.parse(today)) }
        item { WeekCard(week) }
        if (amal.isNotEmpty()) item { AmalWeekCard(amal, logs, days) }
        item { TotalsCard(app, completed) }
        item { ReasonsCard(app, LocalDate.parse(today)) }
    }
}

@Composable
private fun KhatmCard(
    khatm: Khatm?, completed: Int, index: QuranIndex, lastIndex: Int, plan: ActivePlan?,
    onPlan: () -> Unit, onRead: (Int) -> Unit, onStart: () -> Unit,
) {
    val read = khatm?.ayahs.orEmpty()
    var confirmRestart by remember { mutableStateOf(false) }
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.khatm_title), Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                Text(
                    stringResource(R.string.khatm_percent, localNumber(KhatmMath.percent(read.size))),
                    style = MaterialTheme.typography.headlineMedium,
                )
            }
            LinearProgressIndicator(
                progress = { read.size.toFloat() / KhatmMath.TOTAL_AYAHS },
                modifier = Modifier.fillMaxWidth(),
                trackColor = MaterialTheme.colorScheme.surface,
            )
            Text(stringResource(R.string.khatm_ayahs, localNumber(read.size), localNumber(KhatmMath.TOTAL_AYAHS)))
            Text(
                when {
                    khatm == null -> stringResource(R.string.khatm_not_started)
                    khatm.completedDay != null -> stringResource(R.string.khatm_completed, localDate(khatm.completedDay))
                    else -> stringResource(R.string.khatm_started, localDate(khatm.startedDay))
                },
                style = MaterialTheme.typography.bodyMedium,
            )
            if (completed > 0) {
                Text(stringResource(R.string.khatm_completed_count, localNumber(completed)), style = MaterialTheme.typography.bodyMedium)
            }
            plan?.let { p ->
                Text(stringResource(R.string.plan_until, localDate(p.plan.deadline)), style = MaterialTheme.typography.bodyMedium)
                Text(
                    if (p.today.restDay) stringResource(R.string.plan_rest_today)
                    else stringResource(R.string.plan_today, localNumber(p.today.done.coerceAtMost(p.today.target)), localNumber(p.today.target), planUnitText(p.plan.unit)),
                    style = MaterialTheme.typography.bodyMedium,
                )
                p.today.forecast?.let { Text(stringResource(R.string.plan_forecast, localDate(it)), style = MaterialTheme.typography.bodyMedium) }
                PlanNotes(p)
            }
            if (khatm?.completedDay == null) {
                OutlinedButton(onClick = onPlan) { Text(stringResource(if (plan == null) R.string.plan_make else R.string.plan_edit)) }
            }
            JuzGrid(remember(khatm) { KhatmMath.juzProgress(index, read) }) { juz ->
                onRead(KhatmMath.nextUnread(read, from = 0, within = index.juzRange(juz)) ?: index.juzStart(juz))
            }
            Text(stringResource(R.string.khatm_note), style = MaterialTheme.typography.bodySmall)
            if (khatm?.completedDay != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onStart) { Text(stringResource(R.string.khatm_new)) }
                    TextButton(onClick = onPlan) { Text(stringResource(R.string.plan_make)) }
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { onRead(KhatmMath.nextUnread(read, from = lastIndex) ?: 0) }) {
                        Text(stringResource(if (read.isEmpty()) R.string.quran_start else R.string.khatm_continue))
                    }
                    if (read.isNotEmpty()) {
                        TextButton(onClick = { confirmRestart = true }) { Text(stringResource(R.string.khatm_restart)) }
                    }
                }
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

/** The 30 juz; each cell fills up as it is read. Tapping one opens its first unread ayah. */
@Composable
private fun JuzGrid(progress: List<GoalProgress>, onOpen: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        progress.withIndex().chunked(JUZ_PER_ROW).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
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
            .clip(RoundedCornerShape(8.dp))
            .background(colors.surface)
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
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.progress_week), style = MaterialTheme.typography.titleLarge)
            Text(readingText(week.sumOf { it.ayahs }, week.sumOf { it.pages }, week.sumOf { it.minutes }))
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
                                        .width(20.dp)
                                        // Even a little reading stays visible next to a big day.
                                        .height((96f * d.ayahs / max).coerceAtLeast(4f).dp)
                                        .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                        .background(if (isSelected) colors.primary else colors.primary.copy(alpha = 0.5f)),
                                )
                            }
                        }
                        HorizontalDivider()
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
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.progress_amal_week), style = MaterialTheme.typography.titleLarge)
            amal.forEach { a ->
                val done = days.map { (counts[a.id to Day.key(it)] ?: 0) >= a.dailyTarget }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(a.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            stringResource(R.string.progress_amal_days, localNumber(done.count { it })),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    // Oldest day first, today last. The text beside it says the same in words.
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        done.forEach {
                            Box(Modifier.size(12.dp).background(if (it) colors.primary else colors.outlineVariant, CircleShape))
                        }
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
