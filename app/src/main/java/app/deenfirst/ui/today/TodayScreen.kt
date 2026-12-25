// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.today

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material3.Button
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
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
import app.deenfirst.domain.PlanUnit
import app.deenfirst.domain.QuranGoal
import app.deenfirst.ui.PendingCard
import app.deenfirst.ui.amal.labelText
import app.deenfirst.ui.components.Bar
import app.deenfirst.ui.components.DoneLine
import app.deenfirst.ui.components.Door
import app.deenfirst.ui.components.GoalLine
import app.deenfirst.ui.components.Group
import app.deenfirst.ui.components.IconMark
import app.deenfirst.ui.components.LineItem
import app.deenfirst.ui.components.MainButton
import app.deenfirst.ui.components.NameWithLock
import app.deenfirst.ui.components.Notice
import app.deenfirst.ui.components.RowLine
import app.deenfirst.ui.hijriText
import app.deenfirst.ui.localDate
import app.deenfirst.ui.prayer.UnusualChoice
import app.deenfirst.ui.prayer.rememberNow
import app.deenfirst.ui.quran.LoadState
import app.deenfirst.ui.quran.localNumber
import app.deenfirst.ui.quran.rememberQuran
import app.deenfirst.ui.quran.suraName
import app.deenfirst.ui.ramadan.RamadanToday
import app.deenfirst.ui.rememberRuleChange
import app.deenfirst.ui.salah.SalahToday
import app.deenfirst.ui.salah.rememberMarking
import app.deenfirst.ui.salah.rememberSalahDay
import app.deenfirst.ui.theme.Palette
import app.deenfirst.ui.theme.Space
import app.deenfirst.ui.theme.skyOf
import app.deenfirst.ui.theme.tight
import java.time.LocalDate
import java.time.ZoneId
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
    val salah: () -> Unit,
    val qibla: () -> Unit,
    val lock: () -> Unit,
    val plan: () -> Unit,
    val counter: (Long) -> Unit,
    val makeUp: (Long) -> Unit,
    val settings: () -> Unit,
    val calendar: () -> Unit,
    val ramadan: () -> Unit,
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
    val logs by remember(day) { goals.amalLogs(day) }.collectAsStateWithLifecycle(null)
    val paused by remember(day) { goals.pausedOn(day) }.collectAsStateWithLifecycle(emptySet())
    val makeUps by remember(day) { app.lockLog.makeUps(day) }.collectAsStateWithLifecycle(emptyList())
    val confirmed by goals.confirmedDays.collectAsStateWithLifecycle(emptySet())
    val reader by app.readerPrefs.settings.collectAsStateWithLifecycle(ReaderSettings())
    val prayer by app.prayerPrefs.choices.collectAsStateWithLifecycle(null)
    val lock by app.lockPrefs.settings.collectAsStateWithLifecycle(null)
    val hijri by app.settings.hijri.collectAsStateWithLifecycle(null)
    val salahOn by app.settings.salahOnToday.collectAsStateWithLifecycle(null)
    val salahDay = rememberSalahDay(prayer)
    val salah by remember(salahDay) { app.salah.since(salahDay) }.collectAsStateWithLifecycle(null)
    val markSalah = rememberMarking(app, salahDay, salah?.get(salahDay).orEmpty())
    var editGoal by remember { mutableStateOf(false) }
    val quran = (rememberQuran(app.quran) as? LoadState.Ready)?.data?.index
    val read = { links.read(reader.lastIndex.coerceAtLeast(0)) }

    val quranPaused = GoalRepository.QURAN in paused
    val quranDone = quranPaused || quranProgress?.complete == true
    // The lock is only spoken of when it is in use.
    val lockActive = lock?.let { it.enabled && it.packages.isNotEmpty() } == true
    val lockItems = status?.items.orEmpty()
    val allDone = quranDone && amalDone && status?.complete != false && !(quranPaused && amal.all { it.id in paused })

    val parts by remember(day) { app.lockStatus.asked(day) }.collectAsStateWithLifecycle(emptyList())

    val part = rememberDayPart(prayer)
    val list = rememberLazyListState()
    val moved by remember { derivedStateOf { list.canScrollBackward } }
    val counted = parts.count { it.complete }
    val date = LocalDate.parse(day)
    val quranTitle = stringResource(R.string.today_quran_title)
    val khatmTitle = stringResource(R.string.khatm_title)

    // One list, in the user's own order. What is done moves to its own part below.
    val lines = buildList {
        add(
            Line("quran", quranTitle, quranProgress?.complete == true && !quranPaused, quranPaused) { m ->
                val place = reader.lastIndex.takeIf { it >= 0 }?.let { at ->
                    quran?.let { q ->
                        val sura = q.suraOf(at)
                        stringResource(R.string.today_quran_place, suraName(sura), localNumber(q.ayaOf(at)))
                    }
                }
                QuranGoalView(goal, quranProgress, quranIsLock && lockActive, quranPaused, day in confirmed, place, m, read) { scope.launch { goals.setConfirmed(day, it) } }
            },
        )
        plan?.let { p -> add(Line("khatm", khatmTitle, p.today.progress.complete && !p.today.restDay, p.today.restDay) { m -> PlanLine(p, lockActive, m, links.plan) }) }
        makeUps.forEach { u ->
            add(Line("m${u.id}", u.name, u.done >= u.target, false) { mod ->
                CountLine(app, u.name, stringResource(R.string.make_up_label), false, false, u.kind, u.done, u.target, mod, { links.makeUp(u.id) }) {
                    scope.launch { app.lockLog.addToMakeUp(u.id, it) }
                }
            })
        }
        amal.forEach { a ->
            val count = logs?.get(a.id) ?: 0
            add(Line("a${a.id}", a.name, count >= a.dailyTarget && a.id !in paused, a.id in paused) { mod ->
                CountLine(app, a.name, if (a.label == AmalLabel.PERSONAL) null else labelText(a.label), a.lockTarget && lockActive, a.id in paused, a.kind, count, a.dailyTarget, mod, { links.counter(a.id) }) {
                    scope.launch { goals.addToAmal(a, it, day) }
                }
            })
        }
    }
    val finished = lines.filter { it.done }
    val ready = quranProgress != null && status != null && logs != null
    // Everything is read from the phone first; what was already done is not news, and nothing slides into place.
    var settled by remember(day) { mutableStateOf(false) }
    LaunchedEffect(day, ready) { if (ready) { delay(600); settled = true } }
    val news = rememberNews(day, finished, settled)
    val shown = if (ready) lines else emptyList()
    // Only a goal that is reached moves, down to the others that are done.
    val move = if (settled) spring(stiffness = Spring.StiffnessMediumLow, visibilityThreshold = IntOffset.VisibilityThreshold) else null

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box {
            LazyColumn(Modifier.fillMaxSize(), list, horizontalAlignment = Alignment.CenterHorizontally) {
                item(key = "sky") { Sky(part, date, hijri?.of(date)?.let { hijriText(it) }, prayer, links.prayer, links.qibla, links.calendar, links.settings) }
                if (salahOn == true && prayer != null) item(key = "salah") {
                    SalahToday(
                        salahDay, rememberNow().atZone(prayer?.zone ?: ZoneId.systemDefault()).toLocalDate(), salah?.get(salahDay).orEmpty(),
                        Modifier.widthIn(max = Space.maxWidth).padding(horizontal = Space.edge).padding(top = 12.dp), links.salah,
                    ) { if (salah != null) markSalah(it) }
                }
                prayer?.let { c ->
                    item(key = "unusual") {
                        UnusualChoice(app, c, rememberNow().atZone(c.zone).toLocalDate(), Modifier.widthIn(max = Space.maxWidth).padding(horizontal = Space.edge).padding(top = 12.dp))
                    }
                }
                hijri?.let { h ->
                    item(key = "ramadan") {
                        RamadanToday(h, prayer, Modifier.widthIn(max = Space.maxWidth).padding(horizontal = Space.edge).padding(top = 12.dp), links.ramadan)
                    }
                }
                item(key = "day") {
                    DayProgress(allDone, counted, parts.size, news, if (!lockActive || lockItems.isEmpty()) null else status?.complete == true)
                }
                item(key = "notices") {
                    Column(Modifier.widthIn(max = Space.maxWidth).padding(horizontal = Space.edge), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        WelcomeBackCard(app, day, read)
                        PendingCard(app, setOf(ChangeKind.QURAN_GOAL, ChangeKind.AMAL, ChangeKind.PAUSE, ChangeKind.KHATM))
                    }
                }
                segment(shown.filter { !it.done && !it.resting } + shown.filter { it.resting }, move)
                if (ready && finished.isNotEmpty()) {
                    item(key = "finished") {
                        Text(
                            stringResource(R.string.today_finished),
                            Modifier.animateItem(null, move, null).widthIn(max = Space.maxWidth).fillMaxWidth().padding(horizontal = Space.inside).padding(top = Space.between, bottom = 8.dp).semantics { heading() },
                            style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    segment(finished, move)
                }
                item(key = "more") {
                    Group(modifier = Modifier.widthIn(max = Space.maxWidth).padding(horizontal = Space.edge).padding(top = Space.between, bottom = Space.between)) {
                        LineItem(stringResource(R.string.today_edit_goal), icon = R.drawable.ic_edit, onClick = { editGoal = true })
                        if (amal.isEmpty()) LineItem(stringResource(R.string.amal_add), icon = R.drawable.ic_add, onClick = links.amal)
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
    // Whoever marked a prayer has not been away.
    val marked by remember(day) { app.salah.since(LocalDate.parse(day).minusDays(2)) }.collectAsStateWithLifecycle(null)
    if (marked?.isEmpty() != true) return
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

/** One goal of today. [resting] goals are paused or have their day off. */
private class Line(val key: String, val name: String, val done: Boolean, val resting: Boolean, val view: @Composable (Modifier) -> Unit)

/** Goals on one surface, like the groups of every other screen, while each row can still move on its own. */
private fun LazyListScope.segment(lines: List<Line>, move: FiniteAnimationSpec<IntOffset>?) =
    itemsIndexed(lines, key = { _, it -> it.key }) { i, line ->
        val large = MaterialTheme.shapes.large
        val flat = CornerSize(0.dp)
        val first = i == 0
        val last = i == lines.lastIndex
        val shape = large.copy(
            topStart = if (first) large.topStart else flat, topEnd = if (first) large.topEnd else flat,
            bottomStart = if (last) large.bottomStart else flat, bottomEnd = if (last) large.bottomEnd else flat,
        )
        Column(
            Modifier.animateItem(null, move, null).widthIn(max = Space.maxWidth).padding(horizontal = Space.edge)
                .clip(shape).background(MaterialTheme.colorScheme.surfaceContainerLow).padding(top = if (first) 8.dp else 0.dp, bottom = if (last) 8.dp else 0.dp),
        ) {
            line.view(Modifier)
            if (!last) RowLine()
        }
    }

/** The name of a goal for a few seconds after it was reached, also when it was reached on another page. */
@Composable
private fun rememberNews(day: String, finished: List<Line>, settled: Boolean): String? {
    var known by rememberSaveable(day) { mutableStateOf<List<String>?>(null) }
    var news by remember(day) { mutableStateOf<String?>(null) }
    val keys = finished.map { it.key }
    LaunchedEffect(settled, keys) {
        if (!settled) return@LaunchedEffect
        val new = known?.let { old -> finished.lastOrNull { it.key !in old } }
        known = ArrayList(keys)
        if (new != null) news = new.name
    }
    LaunchedEffect(news) { if (news != null) { delay(6_000); news = null } }
    return news
}

/** The door fills with light as the day's goals are done; the words beside it say the same. */
@Composable
private fun DayProgress(allDone: Boolean, done: Int, all: Int, news: String?, lockDone: Boolean?) {
    val c = MaterialTheme.colorScheme
    Row(
        Modifier.widthIn(max = Space.maxWidth).fillMaxWidth().padding(horizontal = Space.inside).padding(top = 20.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 16.dp), tight()) {
            Text(
                stringResource(if (allDone) R.string.today_done_all else R.string.today_goals),
                Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge,
            )
            if (!allDone && all > 0) {
                Text(
                    news?.let { stringResource(R.string.today_goal_done, it) } ?: stringResource(R.string.today_done_of, localNumber(done), localNumber(all)),
                    Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = MaterialTheme.typography.titleMedium, color = c.primary,
                )
            }
            if (lockDone != null && !allDone) {
                Text(
                    stringResource(if (lockDone) R.string.today_lock_done else R.string.today_lock_first),
                    style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant,
                )
            }
        }
        Door(if (allDone) 1f else if (all == 0) 0f else done.toFloat() / all, Modifier.size(50.dp, 68.dp), light = Palette.Gold, line = 2.dp)
    }
}

/** Reading comes first: until it is done it has the only filled button of the page. */
@Composable
private fun QuranGoalView(
    goal: QuranGoal, progress: GoalProgress?, isLock: Boolean, paused: Boolean, confirmed: Boolean, place: String?,
    modifier: Modifier, onRead: () -> Unit, onConfirm: (Boolean) -> Unit,
) {
    val title = stringResource(R.string.today_quran_title)
    val amount = progress?.let { progressText(it, unitText(goal.unit)) }
    if (progress?.complete == true && !paused) {
        Column(modifier) {
            DoneLine(title, amount) { TextButton(onRead, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.today_read_more)) } }
            Row(
                Modifier.fillMaxWidth().toggleable(confirmed, role = Role.Checkbox, onValueChange = onConfirm).heightIn(min = 48.dp).padding(start = 76.dp, end = Space.inside),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.today_confirm), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Checkbox(checked = confirmed, onCheckedChange = null, Modifier.padding(horizontal = 12.dp))
            }
        }
        return
    }
    if (paused) {
        GoalLine(title, stringResource(R.string.paused), 0f, false, modifier, lock = isLock) { TextButton(onRead, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.today_read_more)) } }
        return
    }
    Column(modifier.padding(horizontal = Space.inside).padding(top = 8.dp, bottom = 16.dp), Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconMark(R.drawable.ic_quran_fill)
            Column(Modifier.weight(1f).padding(start = 16.dp), tight()) {
                NameWithLock(title, isLock)
                if (amount != null) Text(amount, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if ((progress?.done ?: 0) > 0) Bar(progress?.fraction ?: 0f, height = 6.dp)
        Button(onRead, Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = tight()) {
                Text(stringResource(R.string.today_read_now), textAlign = TextAlign.Center)
                if (place != null) Text(place, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
            }
        }
    }
}

/** Today's share of the Khatm plan. */
@Composable
private fun PlanLine(p: ActivePlan, lockActive: Boolean, modifier: Modifier, onOpen: () -> Unit) {
    val t = p.today.progress
    val rest = p.today.restDay
    val title = stringResource(R.string.khatm_title)
    val open = modifier.clickable(role = Role.Button, onClick = onOpen)
    val text = if (rest) stringResource(R.string.plan_rest_today) else progressText(t, planUnitText(p.plan.unit))
    val forward = @Composable { Icon(painterResource(R.drawable.ic_forward), null, Modifier.padding(end = 4.dp).size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant) }
    if (!rest && t.complete) DoneLine(title, text, open, forward)
    else GoalLine(
        title, text, if (rest) 0f else t.fraction, false, open, lock = p.plan.serious && lockActive,
        note = listOfNotNull(
            if (p.today.behind > 0) stringResource(R.string.plan_behind, localNumber(p.today.behind), planUnitText(p.plan.unit)) else null,
            p.today.suggested?.let { stringResource(R.string.plan_suggested, localDate(it)) },
        ).joinToString("\n").ifEmpty { null },
        action = forward,
    )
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

/** An Amal or a make-up commitment. A counter opens in full screen when its row is tapped; there it can also count on and back. */
@Composable
private fun CountLine(
    app: DeenFirstApp, name: String, note: String?, lock: Boolean, paused: Boolean, kind: AmalKind, count: Int, target: Int,
    modifier: Modifier, onOpen: () -> Unit, onChange: (Int) -> Unit,
) {
    val done = count >= target
    val feel = rememberCountHaptics(app, target)
    val counter = kind == AmalKind.COUNTER
    val open = if (counter) modifier.clickable(onClickLabel = stringResource(R.string.counter_open), onClick = onOpen)
    else modifier.toggleable(done, role = Role.Checkbox) { onChange(if (it) 1 else -1); if (it) feel(target) }
    val amount = if (counter) stringResource(R.string.counter_of, localNumber(count), localNumber(target)) else null
    if (done && !paused) DoneLine(name, amount ?: note, open)
    else GoalLine(name, if (paused) stringResource(R.string.paused) else amount, GoalProgress(count, target).fraction, false, open, note = note, lock = lock) {
        if (counter) FilledTonalIconButton(onClick = { onChange(1); feel(count + 1) }, Modifier.size(48.dp)) {
            val addOne = stringResource(R.string.amal_add_one)
            Text("+" + localNumber(1), Modifier.semantics { contentDescription = addOne }, style = MaterialTheme.typography.titleMedium)
        }
    }
}
