// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.today

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.deenfirst.DeenFirstApp
import app.deenfirst.R
import app.deenfirst.data.ActivePlan
import app.deenfirst.data.Change
import app.deenfirst.data.ChangeKind
import app.deenfirst.data.GoalRepository
import app.deenfirst.data.ReaderSettings
import app.deenfirst.data.db.AmalKind
import app.deenfirst.domain.Day
import app.deenfirst.domain.GoalProgress
import app.deenfirst.domain.GoalUnit
import app.deenfirst.domain.Hijri
import app.deenfirst.domain.PlanUnit
import app.deenfirst.domain.QuranGoal
import app.deenfirst.ui.PendingCard
import app.deenfirst.ui.amal.labelText
import app.deenfirst.ui.hijriText
import app.deenfirst.ui.localDate
import app.deenfirst.ui.prayer.NextPrayerCard
import app.deenfirst.ui.quran.localNumber
import app.deenfirst.ui.rememberRuleChange
import java.time.LocalDate
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Today's date key; updates by itself at midnight (C31). */
@Composable
fun rememberToday(): String {
    var day by remember { mutableStateOf(Day.key()) }
    LaunchedEffect(Unit) {
        while (true) { delay(30_000); Day.key().let { if (it != day) day = it } }
    }
    return day
}

/** Where the Today screen can lead. */
class TodayLinks(
    val read: (Int) -> Unit,
    val amal: () -> Unit,
    val prayer: () -> Unit,
    val lock: () -> Unit,
    val plan: () -> Unit,
    val counter: (Long) -> Unit,
    val makeUp: (Long) -> Unit,
)

@Composable
fun TodayScreen(app: DeenFirstApp, links: TodayLinks) {
    val goals = app.goals
    val day = rememberToday()
    val scope = rememberCoroutineScope()
    val change = rememberRuleChange(app)
    val goal by goals.quranGoal.collectAsStateWithLifecycle(QuranGoal.DEFAULT)
    val quranIsLock by goals.quranGoalIsLockTarget.collectAsStateWithLifecycle(true)
    val quranProgress by remember(day) { app.lockStatus.quranProgress(day) }.collectAsStateWithLifecycle(null)
    val plan by remember(day) { app.lockStatus.activePlan(day) }.collectAsStateWithLifecycle(null)
    val status by remember(day) { app.lockStatus.on(day) }.collectAsStateWithLifecycle(null)
    val amalDone by remember(day) { app.lockStatus.allAmalDone(day) }.collectAsStateWithLifecycle(false)
    val amal by goals.activeAmal.collectAsStateWithLifecycle(emptyList())
    val logs by remember(day) { goals.amalLogs(day) }.collectAsStateWithLifecycle(emptyMap())
    val paused by remember(day) { goals.pausedOn(day) }.collectAsStateWithLifecycle(emptySet())
    val makeUps by remember(day) { app.lockLog.makeUps(day) }.collectAsStateWithLifecycle(emptyList())
    val confirmed by goals.confirmedDays.collectAsStateWithLifecycle(emptySet())
    val reader by app.readerPrefs.settings.collectAsStateWithLifecycle(ReaderSettings())
    val prayer by app.prayerPrefs.choices.collectAsStateWithLifecycle(null)
    val lock by app.lockPrefs.settings.collectAsStateWithLifecycle(null)
    val offset by app.settings.hijriOffset.collectAsStateWithLifecycle(0)
    var editGoal by remember { mutableStateOf(false) }
    val read = { links.read(reader.lastIndex.coerceAtLeast(0)) }

    val quranPaused = GoalRepository.QURAN in paused
    val quranDone = quranPaused || quranProgress?.complete == true
    val lockItems = status?.items.orEmpty()
    val allDone = quranDone && amalDone && status?.complete != false && !(quranPaused && amal.all { it.id in paused })

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column {
                val date = LocalDate.parse(day)
                Text(listOfNotNull(localDate(date), Hijri.of(date, offset)?.let { hijriText(it) }).joinToString(" · "), style = MaterialTheme.typography.bodyMedium)
                val line = when {
                    allDone -> stringResource(R.string.today_done_all)
                    lockItems.isNotEmpty() -> stringResource(
                        R.string.today_lock_status, localNumber(lockItems.count { it.progress.complete }), localNumber(lockItems.size),
                    )
                    else -> null
                }
                if (line != null) Text(line, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            }
        }
        item { WelcomeBackCard(app, day, read) }
        if (lock?.let { it.enabled && it.packages.isNotEmpty() } == false) item { LockCard(links.lock) }
        item { NextPrayerCard(prayer, links.prayer) }
        item { PendingCard(app, setOf(ChangeKind.QURAN_GOAL, ChangeKind.AMAL, ChangeKind.PAUSE, ChangeKind.KHATM)) }
        item {
            QuranGoalCard(goal, quranProgress, quranIsLock, quranPaused, day in confirmed, onRead = read, onEdit = { editGoal = true }) {
                scope.launch { goals.setConfirmed(day, it) }
            }
        }
        plan?.let { p -> item { PlanCard(p, links.plan) } }
        items(makeUps, key = { "m${it.id}" }) { m ->
            CountCard(app, m.name, stringResource(R.string.make_up_label), m.kind, m.done, m.target, { links.makeUp(m.id) }) {
                scope.launch { app.lockLog.addToMakeUp(m.id, it) }
            }
        }
        if (amal.isEmpty()) {
            item {
                OutlinedButton(onClick = links.amal, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.today_no_amal)) }
            }
        }
        items(amal, key = { it.id }) { a ->
            val note = labelText(a.label) +
                (if (a.lockTarget) " · " + stringResource(R.string.amal_lock_badge) else "") +
                (if (a.id in paused) " · " + stringResource(R.string.paused) else "")
            CountCard(app, a.name, note, a.kind, logs[a.id] ?: 0, a.dailyTarget, { links.counter(a.id) }) {
                scope.launch { goals.addToAmal(a, it, day) }
            }
        }
    }

    if (editGoal) {
        GoalDialog(
            goal, quranIsLock, quranPaused,
            onDismiss = { editGoal = false },
            onPause = { change(Change.pause(GoalRepository.QURAN, it)); editGoal = false },
        ) { g, isLock -> change(Change.quranGoal(g, isLock)); editGoal = false }
    }
}

/** After some days away: a warm start, without counting what was missed (C11). */
@Composable
private fun WelcomeBackCard(app: DeenFirstApp, day: String, onRead: () -> Unit) {
    val scope = rememberCoroutineScope()
    val active by app.goals.activeDays.collectAsStateWithLifecycle(emptyList())
    val closed by app.settings.welcomedDay.collectAsStateWithLifecycle(day)
    val last = active.maxOrNull() ?: return
    if (last >= Day.key(LocalDate.parse(day).minusDays(2)) || closed == day) return
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.welcome_back), style = MaterialTheme.typography.titleLarge)
            Text(stringResource(R.string.welcome_back_text))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onRead) { Text(stringResource(R.string.today_read_now)) }
                TextButton(onClick = { scope.launch { app.settings.setWelcomed(day) } }) { Text(stringResource(R.string.close)) }
            }
        }
    }
}

@Composable
private fun LockCard(onOpen: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onOpen)) {
        Column(Modifier.padding(16.dp)) {
            Text(stringResource(R.string.today_lock_card), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.today_lock_card_text), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun unitText(unit: GoalUnit): String = stringResource(
    when (unit) {
        GoalUnit.PAGES, GoalUnit.JUZ -> R.string.unit_pages
        GoalUnit.AYAHS -> R.string.unit_ayahs
        GoalUnit.MINUTES -> R.string.unit_minutes
    },
)

@Composable
fun planUnitText(unit: PlanUnit): String = stringResource(if (unit == PlanUnit.AYAHS) R.string.unit_ayahs else R.string.unit_pages)

@Composable
private fun ProgressLine(p: GoalProgress, unit: String) {
    Text(stringResource(R.string.today_progress, localNumber(p.done.coerceAtMost(p.target)), localNumber(p.target), unit))
    LinearProgressIndicator(progress = { p.fraction }, modifier = Modifier.fillMaxWidth())
}

@Composable
private fun QuranGoalCard(
    goal: QuranGoal, progress: GoalProgress?, isLock: Boolean, paused: Boolean, confirmed: Boolean,
    onRead: () -> Unit, onEdit: () -> Unit, onConfirm: (Boolean) -> Unit,
) {
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.today_quran_title), Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                if (isLock || paused) Text(
                    stringResource(if (paused) R.string.paused else R.string.amal_lock_badge),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            if (progress != null) ProgressLine(progress, unitText(goal.unit))
            if (progress?.complete == true) {
                Row(
                    Modifier.fillMaxWidth().toggleable(confirmed, role = Role.Checkbox, onValueChange = onConfirm).padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(checked = confirmed, onCheckedChange = null)
                    Text(stringResource(R.string.today_confirm), Modifier.padding(start = 12.dp))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onRead) { Text(stringResource(R.string.today_read_now)) }
                TextButton(onClick = onEdit) { Text(stringResource(R.string.today_edit_goal)) }
            }
        }
    }
}

/** Today's share of the Khatm plan. */
@Composable
private fun PlanCard(p: ActivePlan, onOpen: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onOpen)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row {
                Text(stringResource(R.string.khatm_title), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                if (p.plan.serious) Text(stringResource(R.string.amal_lock_badge), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
            if (p.today.restDay) Text(stringResource(R.string.plan_rest_today))
            else ProgressLine(p.today.progress, planUnitText(p.plan.unit))
            PlanNotes(p)
        }
    }
}

/** Behind schedule: said plainly, with what the plan already does about it. Never changes the date (C23). */
@Composable
fun PlanNotes(p: ActivePlan) {
    val unit = planUnitText(p.plan.unit)
    if (p.today.behind > 0) {
        Text(stringResource(R.string.plan_behind, localNumber(p.today.behind), unit), style = MaterialTheme.typography.bodyMedium)
    }
    p.today.suggested?.let { Text(stringResource(R.string.plan_suggested, localDate(it)), style = MaterialTheme.typography.bodyMedium) }
}

/** An Amal or a make-up commitment. A counter opens in full screen when its card is tapped. */
@Composable
private fun CountCard(app: DeenFirstApp, name: String, note: String, kind: AmalKind, count: Int, target: Int, onOpen: () -> Unit, onChange: (Int) -> Unit) {
    val done = count >= target
    val feel = rememberCountHaptics(app, target)
    val add = stringResource(R.string.amal_add_one)
    val remove = stringResource(R.string.amal_remove_one)
    val open = if (kind == AmalKind.COUNTER) Modifier.clickable(onClickLabel = stringResource(R.string.counter_open), onClick = onOpen)
    else Modifier.toggleable(done, role = Role.Checkbox) { onChange(if (it) 1 else -1) }
    Card(Modifier.fillMaxWidth().then(open)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(name, style = MaterialTheme.typography.titleMedium)
                Text(note, style = MaterialTheme.typography.bodySmall)
                if (kind == AmalKind.COUNTER) {
                    Text("${localNumber(count)} / ${localNumber(target)}", style = MaterialTheme.typography.bodyLarge)
                    LinearProgressIndicator(progress = { GoalProgress(count, target).fraction }, modifier = Modifier.fillMaxWidth())
                }
            }
            when (kind) {
                AmalKind.CHECK -> Checkbox(checked = done, onCheckedChange = null)
                AmalKind.COUNTER -> Row(Modifier.padding(start = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { onChange(-1) }, Modifier.semantics { contentDescription = remove }) { Text("−") }
                    FilledTonalButton(onClick = { onChange(1); feel(count + 1) }, Modifier.semantics { contentDescription = add }) { Text("+" + localNumber(1)) }
                }
            }
        }
    }
}
