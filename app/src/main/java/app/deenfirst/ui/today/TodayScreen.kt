// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.today

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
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
import app.deenfirst.data.db.AmalLabel
import app.deenfirst.domain.Day
import app.deenfirst.domain.GoalProgress
import app.deenfirst.domain.GoalUnit
import app.deenfirst.domain.Hijri
import app.deenfirst.domain.PlanUnit
import app.deenfirst.domain.QuranGoal
import app.deenfirst.ui.PendingCard
import app.deenfirst.ui.amal.labelText
import app.deenfirst.ui.components.Bar
import app.deenfirst.ui.components.Door
import app.deenfirst.ui.components.Group
import app.deenfirst.ui.components.IconAction
import app.deenfirst.ui.components.LineItem
import app.deenfirst.ui.components.LockTag
import app.deenfirst.ui.components.MainButton
import app.deenfirst.ui.components.Notice
import app.deenfirst.ui.components.PausedTag
import app.deenfirst.ui.components.RowLine
import app.deenfirst.ui.hijriText
import app.deenfirst.ui.localDate
import app.deenfirst.ui.prayer.NextPrayerRow
import app.deenfirst.ui.quran.localNumber
import app.deenfirst.ui.rememberRuleChange
import app.deenfirst.ui.theme.Palette
import app.deenfirst.ui.theme.Space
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

    // A normal Khatm plan is only shown; the others are what the user asks of themselves today.
    val parts = buildList {
        if (!quranPaused) quranProgress?.let { add(it) }
        plan?.takeIf { it.plan.serious && !it.today.restDay }?.let { add(it.today.progress) }
        makeUps.forEach { add(GoalProgress(it.done, it.target)) }
        amal.filter { it.id !in paused }.forEach { add(GoalProgress(logs[it.id] ?: 0, it.dailyTarget)) }
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = Space.edge, end = Space.edge, top = 4.dp, bottom = Space.between),
        verticalArrangement = Arrangement.spacedBy(Space.between),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item {
            Column(Modifier.widthIn(max = Space.maxWidth), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                val date = LocalDate.parse(day)
                DayPanel(
                    date = localDate(date), hijri = Hijri.of(date, offset)?.let { hijriText(it) },
                    line = when {
                        allDone -> stringResource(R.string.today_done_all)
                        parts.isEmpty() -> null
                        else -> stringResource(R.string.today_count, localNumber(parts.count { it.complete }), localNumber(parts.size))
                    },
                    lock = if (allDone || lockItems.isEmpty()) null else stringResource(
                        R.string.today_lock_status, localNumber(lockItems.count { it.progress.complete }), localNumber(lockItems.size),
                    ),
                    level = if (allDone) 1f else if (parts.isEmpty()) 0f else parts.sumOf { it.fraction.toDouble() }.toFloat() / parts.size,
                ) { NextPrayerRow(prayer, links.prayer) }
                WelcomeBackCard(app, day, read)
                PendingCard(app, setOf(ChangeKind.QURAN_GOAL, ChangeKind.AMAL, ChangeKind.PAUSE, ChangeKind.KHATM))
                if (lock?.let { it.enabled && it.packages.isNotEmpty() } == false) {
                    Group(color = MaterialTheme.colorScheme.secondaryContainer) {
                        LineItem(stringResource(R.string.today_lock_card), text = stringResource(R.string.today_lock_card_text), icon = R.drawable.ic_lock, onClick = links.lock)
                    }
                }
            }
        }
        item {
            Group(stringResource(R.string.today_quran_title), Modifier.widthIn(max = Space.maxWidth)) {
                QuranGoalPart(goal, quranProgress, quranIsLock, quranPaused, day in confirmed, onRead = read, onEdit = { editGoal = true }) {
                    scope.launch { goals.setConfirmed(day, it) }
                }
                plan?.let { p -> RowLine(); PlanPart(p, links.plan) }
            }
        }
        item {
            Group(stringResource(R.string.tab_amal), Modifier.widthIn(max = Space.maxWidth)) {
                makeUps.forEachIndexed { i, m ->
                    if (i > 0) RowLine()
                    key("m${m.id}") {
                        CountRow(app, m.name, stringResource(R.string.make_up_label), false, false, m.kind, m.done, m.target, { links.makeUp(m.id) }) {
                            scope.launch { app.lockLog.addToMakeUp(m.id, it) }
                        }
                    }
                }
                amal.forEachIndexed { i, a ->
                    if (i > 0 || makeUps.isNotEmpty()) RowLine()
                    key(a.id) {
                        CountRow(app, a.name, if (a.label == AmalLabel.PERSONAL) null else labelText(a.label), a.lockTarget, a.id in paused, a.kind, logs[a.id] ?: 0, a.dailyTarget, { links.counter(a.id) }) {
                            scope.launch { goals.addToAmal(a, it, day) }
                        }
                    }
                }
                if (amal.isEmpty()) {
                    if (makeUps.isNotEmpty()) RowLine()
                    LineItem(stringResource(R.string.today_no_amal), icon = R.drawable.ic_add, onClick = links.amal)
                }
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
    Notice(stringResource(R.string.welcome_back), stringResource(R.string.welcome_back_text)) {
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MainButton(stringResource(R.string.today_read_now), onRead)
            TextButton(onClick = { scope.launch { app.settings.setWelcomed(day) } }, Modifier.heightIn(min = 52.dp)) { Text(stringResource(R.string.close)) }
        }
    }
}

/** The day at a glance: the date, how far the user's own list is, and the next prayer. */
@Composable
private fun DayPanel(date: String, hijri: String?, line: String?, lock: String?, level: Float, below: @Composable () -> Unit) {
    val c = MaterialTheme.colorScheme
    Surface(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, color = c.primaryContainer) {
        Column {
            Row(Modifier.padding(Space.inside), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(date, style = MaterialTheme.typography.bodyMedium)
                    if (hijri != null) Text(hijri, style = MaterialTheme.typography.bodyMedium)
                    if (line != null) Text(line, Modifier.padding(top = 10.dp), style = MaterialTheme.typography.titleLarge)
                    if (lock != null) {
                        Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(painterResource(R.drawable.ic_lock), null, Modifier.size(18.dp))
                            Text(lock, Modifier.padding(start = 6.dp), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                Door(level, Modifier.padding(start = 16.dp).size(76.dp, 104.dp), frame = Palette.Mint, light = Palette.Glow)
            }
            below()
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
    Text(stringResource(R.string.today_progress, localNumber(p.done.coerceAtMost(p.target)), localNumber(p.target), unit), style = MaterialTheme.typography.titleMedium)
    Bar(p.fraction)
}

@Composable
private fun QuranGoalPart(
    goal: QuranGoal, progress: GoalProgress?, isLock: Boolean, paused: Boolean, confirmed: Boolean,
    onRead: () -> Unit, onEdit: () -> Unit, onConfirm: (Boolean) -> Unit,
) {
    Column(Modifier.padding(horizontal = Space.inside, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (paused) PausedTag() else if (isLock) LockTag()
        if (progress != null) ProgressLine(progress, unitText(goal.unit))
        if (progress?.complete == true) {
            Row(
                Modifier.fillMaxWidth().toggleable(confirmed, role = Role.Checkbox, onValueChange = onConfirm).heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(checked = confirmed, onCheckedChange = null)
                Text(stringResource(R.string.today_confirm), Modifier.padding(start = 12.dp), style = MaterialTheme.typography.bodyLarge)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            MainButton(stringResource(R.string.today_read_now), onRead, Modifier.weight(1f))
            TextButton(onClick = onEdit, Modifier.heightIn(min = 52.dp)) { Text(stringResource(R.string.today_edit_goal)) }
        }
    }
}

/** Today's share of the Khatm plan. */
@Composable
private fun PlanPart(p: ActivePlan, onOpen: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onOpen).padding(horizontal = Space.inside, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.khatm_title), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            if (p.plan.serious) LockTag()
        }
        if (p.today.restDay) Text(stringResource(R.string.plan_rest_today), style = MaterialTheme.typography.bodyMedium)
        else {
            val t = p.today.progress
            Text(stringResource(R.string.today_progress, localNumber(t.done.coerceAtMost(t.target)), localNumber(t.target), planUnitText(p.plan.unit)), style = MaterialTheme.typography.bodyMedium)
            Bar(t.fraction, height = 6.dp)
        }
        PlanNotes(p)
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

/** An Amal or a make-up commitment. A counter opens in full screen when its row is tapped. */
@Composable
private fun CountRow(
    app: DeenFirstApp, name: String, note: String?, lock: Boolean, paused: Boolean, kind: AmalKind, count: Int, target: Int,
    onOpen: () -> Unit, onChange: (Int) -> Unit,
) {
    val done = count >= target
    val feel = rememberCountHaptics(app, target)
    val open = if (kind == AmalKind.COUNTER) Modifier.clickable(onClickLabel = stringResource(R.string.counter_open), onClick = onOpen)
    else Modifier.toggleable(done, role = Role.Checkbox) { onChange(if (it) 1 else -1) }
    Column(Modifier.fillMaxWidth().then(open).padding(horizontal = Space.inside, vertical = 10.dp)) {
        Row(Modifier.heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(name, style = MaterialTheme.typography.titleMedium)
                if (kind == AmalKind.COUNTER) {
                    Text(
                        stringResource(R.string.counter_of, localNumber(count), localNumber(target)),
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (note != null) Text(note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (lock || paused) FlowRow(Modifier.padding(top = 2.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (lock) LockTag()
                    if (paused) PausedTag()
                }
            }
            when (kind) {
                AmalKind.CHECK -> Checkbox(checked = done, onCheckedChange = null, Modifier.padding(start = 12.dp, end = 14.dp))
                AmalKind.COUNTER -> {
                    IconAction(R.drawable.ic_remove, stringResource(R.string.amal_remove_one), { onChange(-1) }, enabled = count > 0)
                    FilledTonalIconButton(onClick = { onChange(1); feel(count + 1) }, Modifier.size(52.dp)) {
                        Icon(painterResource(R.drawable.ic_add), stringResource(R.string.amal_add_one))
                    }
                }
            }
        }
        if (kind == AmalKind.COUNTER) Bar(GoalProgress(count, target).fraction, Modifier.padding(top = 8.dp), height = 6.dp)
    }
}
