// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.today

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.runtime.derivedStateOf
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.deenfirst.DeenFirstApp
import app.deenfirst.R
import app.deenfirst.data.ActivePlan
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
import app.deenfirst.ui.components.GoalLine
import app.deenfirst.ui.components.LineItem
import app.deenfirst.ui.components.MainButton
import app.deenfirst.ui.components.Notice
import app.deenfirst.ui.components.RowLine
import app.deenfirst.ui.components.SideButton
import app.deenfirst.ui.hijriText
import app.deenfirst.ui.localDate
import app.deenfirst.ui.quran.localNumber
import app.deenfirst.ui.rememberRuleChange
import app.deenfirst.ui.theme.Space
import app.deenfirst.ui.theme.skyOf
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
    val settings: () -> Unit,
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
    // The lock is only spoken of when it is in use.
    val lockActive = lock?.let { it.enabled && it.packages.isNotEmpty() } == true
    val lockItems = status?.items.orEmpty()
    val allDone = quranDone && amalDone && status?.complete != false && !(quranPaused && amal.all { it.id in paused })

    // A normal Khatm plan is only shown; the others are what the user asks of themselves today.
    val parts = buildList {
        if (!quranPaused) quranProgress?.let { add(it) }
        plan?.takeIf { it.plan.serious && !it.today.restDay }?.let { add(it.today.progress) }
        makeUps.forEach { add(GoalProgress(it.done, it.target)) }
        amal.filter { it.id !in paused }.forEach { add(GoalProgress(logs[it.id] ?: 0, it.dailyTarget)) }
    }

    val part = rememberDayPart(prayer)
    val list = rememberLazyListState()
    val moved by remember { derivedStateOf { list.canScrollBackward } }
    val counted = parts.count { it.complete }
    val date = LocalDate.parse(day)
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Box {
            LazyColumn(Modifier.fillMaxSize(), list, horizontalAlignment = Alignment.CenterHorizontally) {
                item { Sky(part, date, Hijri.of(date, offset)?.let { hijriText(it) }, prayer, links.prayer, links.settings) }
                item {
                    Column(Modifier.widthIn(max = Space.maxWidth).padding(top = 14.dp, bottom = 4.dp)) {
                        Row(Modifier.padding(horizontal = Space.inside), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                stringResource(if (allDone) R.string.today_done_all else R.string.today_goals),
                                Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.titleLarge,
                            )
                            if (!allDone && parts.isNotEmpty()) {
                                val said = stringResource(R.string.today_count, localNumber(counted), localNumber(parts.size))
                                Text(
                                    localNumber(counted) + "/" + localNumber(parts.size), Modifier.padding(start = 12.dp).semantics { contentDescription = said },
                                    style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                        if (!allDone && lockActive && lockItems.isNotEmpty()) {
                            Row(Modifier.padding(horizontal = Space.inside), verticalAlignment = Alignment.CenterVertically) {
                                Icon(painterResource(R.drawable.ic_lock), null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    stringResource(if (status?.complete == true) R.string.today_lock_done else R.string.today_lock_first),
                                    Modifier.padding(start = 6.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
                item {
                    Column(Modifier.widthIn(max = Space.maxWidth).padding(horizontal = Space.edge), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        WelcomeBackCard(app, day, read)
                        PendingCard(app, setOf(ChangeKind.QURAN_GOAL, ChangeKind.AMAL, ChangeKind.PAUSE, ChangeKind.KHATM))
                    }
                }
                item {
                    Column(Modifier.widthIn(max = Space.maxWidth)) {
                        QuranLine(goal, quranProgress, quranIsLock && lockActive, quranPaused, day in confirmed, read) { scope.launch { goals.setConfirmed(day, it) } }
                        plan?.let { PlanLine(it, lockActive, links.plan) }
                    }
                }
                items(makeUps, key = { "m${it.id}" }) { m ->
                    CountLine(app, m.name, stringResource(R.string.make_up_label), false, false, m.kind, m.done, m.target, { links.makeUp(m.id) }) {
                        scope.launch { app.lockLog.addToMakeUp(m.id, it) }
                    }
                }
                items(amal, key = { it.id }) { a ->
                    CountLine(app, a.name, if (a.label == AmalLabel.PERSONAL) null else labelText(a.label), a.lockTarget && lockActive, a.id in paused, a.kind, logs[a.id] ?: 0, a.dailyTarget, { links.counter(a.id) }) {
                        scope.launch { goals.addToAmal(a, it, day) }
                    }
                }
                item {
                    Column(Modifier.widthIn(max = Space.maxWidth).padding(bottom = Space.between)) {
                        RowLine()
                        if (amal.isEmpty()) LineItem(stringResource(R.string.amal_add), icon = R.drawable.ic_add, onClick = links.amal)
                        LineItem(stringResource(R.string.today_edit_goal), icon = R.drawable.ic_edit, onClick = { editGoal = true })
                        if (lock != null && !lockActive) {
                            LineItem(stringResource(R.string.today_lock_card), icon = R.drawable.ic_lock, onClick = links.lock)
                        }
                    }
                }
            }
            // The phone's clock stays readable when the list has moved up under it.
            if (moved) Spacer(Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars).background(skyOf(part).first))
        }
    }

    if (editGoal) {
        QuranGoalEditor(app) { editGoal = false }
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

@Composable
internal fun unitText(unit: GoalUnit): String = stringResource(
    when (unit) {
        GoalUnit.PAGES, GoalUnit.JUZ -> R.string.unit_pages
        GoalUnit.AYAHS -> R.string.unit_ayahs
        GoalUnit.MINUTES -> R.string.unit_minutes
    },
)

@Composable
fun planUnitText(unit: PlanUnit): String = stringResource(if (unit == PlanUnit.AYAHS) R.string.unit_ayahs else R.string.unit_pages)

@Composable
private fun progressText(p: GoalProgress, unit: String): String =
    stringResource(R.string.today_progress, localNumber(p.done.coerceAtMost(p.target)), localNumber(p.target), unit)

/** Reading comes first: it has the only filled button of the screen. */
@Composable
private fun QuranLine(goal: QuranGoal, progress: GoalProgress?, isLock: Boolean, paused: Boolean, confirmed: Boolean, onRead: () -> Unit, onConfirm: (Boolean) -> Unit) {
    val done = progress?.complete == true
    GoalLine(
        stringResource(R.string.today_quran_title),
        if (paused) stringResource(R.string.paused) else progress?.let { progressText(it, unitText(goal.unit)) },
        progress?.fraction ?: 0f, done, lock = isLock,
    ) {
        // Once the goal is reached, reading on is welcome but no longer the loudest thing here.
        if (done) SideButton(stringResource(R.string.today_read_now), onRead) else MainButton(stringResource(R.string.today_read_now), onRead)
    }
    if (done) {
        Row(
            Modifier.fillMaxWidth().toggleable(confirmed, role = Role.Checkbox, onValueChange = onConfirm).heightIn(min = 48.dp).padding(start = 76.dp, end = Space.inside),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.today_confirm), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            Checkbox(checked = confirmed, onCheckedChange = null, Modifier.padding(start = 12.dp, end = 12.dp))
        }
    }
}

/** Today's share of the Khatm plan. */
@Composable
private fun PlanLine(p: ActivePlan, lockActive: Boolean, onOpen: () -> Unit) {
    val t = p.today.progress
    val rest = p.today.restDay
    GoalLine(
        stringResource(R.string.khatm_title),
        if (rest) stringResource(R.string.plan_rest_today) else progressText(t, planUnitText(p.plan.unit)),
        if (rest) 0f else t.fraction, !rest && t.complete, Modifier.clickable(role = Role.Button, onClick = onOpen), lock = p.plan.serious && lockActive,
        note = listOfNotNull(
            if (p.today.behind > 0) stringResource(R.string.plan_behind, localNumber(p.today.behind), planUnitText(p.plan.unit)) else null,
            p.today.suggested?.let { stringResource(R.string.plan_suggested, localDate(it)) },
        ).joinToString("\n").ifEmpty { null },
    ) { Icon(painterResource(R.drawable.ic_forward), null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant) }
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

/** An Amal or a make-up commitment. A counter opens in full screen when its row is tapped; there it can also count back. */
@Composable
private fun CountLine(
    app: DeenFirstApp, name: String, note: String?, lock: Boolean, paused: Boolean, kind: AmalKind, count: Int, target: Int,
    onOpen: () -> Unit, onChange: (Int) -> Unit,
) {
    val done = count >= target
    val feel = rememberCountHaptics(app, target)
    val open = if (kind == AmalKind.COUNTER) Modifier.clickable(onClickLabel = stringResource(R.string.counter_open), onClick = onOpen)
    else Modifier.toggleable(done, role = Role.Checkbox) { onChange(if (it) 1 else -1) }
    GoalLine(
        name,
        when {
            paused -> stringResource(R.string.paused)
            kind == AmalKind.COUNTER -> stringResource(R.string.counter_of, localNumber(count), localNumber(target))
            else -> null
        },
        GoalProgress(count, target).fraction, done, open.widthIn(max = Space.maxWidth), note = note, lock = lock,
    ) {
        if (kind == AmalKind.COUNTER) FilledTonalIconButton(onClick = { onChange(1); feel(count + 1) }, Modifier.size(48.dp)) {
            val addOne = stringResource(R.string.amal_add_one)
            Text("+" + localNumber(1), Modifier.semantics { contentDescription = addOne }, style = MaterialTheme.typography.titleMedium)
        }
    }
}
