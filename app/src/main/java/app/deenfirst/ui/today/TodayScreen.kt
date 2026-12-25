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
import androidx.compose.foundation.layout.height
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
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
import app.deenfirst.domain.FocusState
import app.deenfirst.domain.GoalProgress
import app.deenfirst.domain.GoalUnit
import app.deenfirst.domain.LockGoal
import app.deenfirst.domain.PlanUnit
import app.deenfirst.domain.QuranGoal
import app.deenfirst.domain.RamadanState
import app.deenfirst.lock.LockController
import app.deenfirst.ui.PendingCard
import app.deenfirst.ui.amal.labelText
import app.deenfirst.ui.components.Bar
import app.deenfirst.ui.components.DoneLine
import app.deenfirst.ui.components.GoalLine
import app.deenfirst.ui.components.Group
import app.deenfirst.ui.components.IconAction
import app.deenfirst.ui.components.MainButton
import app.deenfirst.ui.components.Notice
import app.deenfirst.ui.components.RowLine
import app.deenfirst.ui.hijriText
import app.deenfirst.ui.localDate
import app.deenfirst.ui.prayer.UnusualChoice
import app.deenfirst.ui.prayer.rememberNow
import app.deenfirst.ui.quran.LoadState
import app.deenfirst.ui.quran.localNumber
import app.deenfirst.ui.quran.rememberQuran
import app.deenfirst.ui.ramadan.RamadanRow
import app.deenfirst.ui.ramadan.RamadanToday
import app.deenfirst.ui.ramadan.onToday
import app.deenfirst.ui.rememberOnResume
import app.deenfirst.ui.rememberRuleChange
import app.deenfirst.ui.salah.DayMarks
import app.deenfirst.ui.salah.DayPrayers
import app.deenfirst.ui.salah.rememberMarking
import app.deenfirst.ui.salah.rememberSalahDay
import app.deenfirst.ui.theme.DarkTop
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
    val quran: () -> Unit,
    val search: () -> Unit,
    val duas: () -> Unit,
    val fasting: () -> Unit,
    val reminders: () -> Unit,
    val adhan: () -> Unit,
    val more: () -> Unit,
)

@Composable
fun TodayScreen(app: DeenFirstApp, links: TodayLinks) {
    // Asked for by the page and not by the panel, which leaves the list when it is moved away.
    DarkTop()
    val goals = app.goals
    val day = rememberToday()
    val scope = rememberCoroutineScope()
    val change = rememberRuleChange(app)
    val goal by goals.quranGoal.collectAsStateWithLifecycle(QuranGoal.DEFAULT)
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
    val context = LocalContext.current
    val access = rememberOnResume { LockController.access(context) }
    // Without its permission nothing is held back, so no goal is shown as if it were.
    val lockActive = lock?.let { it.enabled && it.packages.isNotEmpty() } == true && access.works
    val lockItems = status?.items.orEmpty()
    val allDone = quranDone && amalDone && status?.complete != false && !(quranPaused && amal.all { it.id in paused })

    val parts by remember(day) { app.lockStatus.asked(day) }.collectAsStateWithLifecycle(emptyList())

    val part = rememberDayPart(prayer)
    val list = rememberLazyListState()
    val moved by remember { derivedStateOf { list.canScrollBackward } }
    val counted = parts.count { it.complete }
    val date = LocalDate.parse(day)
    val quranTitle = stringResource(R.string.today_quran_title)
    val focus = lock?.let { FocusState.of(it, access.works, status) }
    val focusClosed by app.settings.focusHintClosed.collectAsStateWithLifecycle(true)
    val khatmTitle = stringResource(R.string.khatm_title)
    val adhkar = rememberAdhkarNames()

    // One list, in the user's own order. What is done moves to its own part below.
    val lines = buildList {
        // The lock itself says whether it asks for the plan, for the reading goal, or for both.
        val khatmFirst = lockActive && status?.items?.any { it.goal == LockGoal.KHATM } == true
        plan?.let { p -> add(Line("khatm", khatmTitle, p.today.progress.complete && !p.today.restDay, p.today.restDay, khatmFirst) { m -> PlanLine(p, khatmFirst, m, links.plan) }) }
        makeUps.forEach { u ->
            add(Line("m${u.id}", u.name, u.done >= u.target, false, u.createdDay < day && lockActive) { mod ->
                CountLine(app, u.name, stringResource(R.string.make_up_label), u.createdDay < day && lockActive, false, u.kind, u.done, u.target, mod, { links.makeUp(u.id) }) {
                    scope.launch { app.lockLog.addToMakeUp(u.id, it) }
                }
            })
        }
        amal.forEach { a ->
            val count = logs?.get(a.id) ?: 0
            add(Line("a${a.id}", a.name, count >= a.dailyTarget && a.id !in paused, a.id in paused, a.lockTarget && lockActive) { mod ->
                CountLine(app, a.name, if (a.label == AmalLabel.PERSONAL) null else labelText(a.label), a.lockTarget && lockActive, a.id in paused, a.kind, count, a.dailyTarget, mod, { links.counter(a.id) }, links.duas.takeIf { a.name in adhkar }) {
                    scope.launch { goals.addToAmal(a, it, day) }
                }
            })
        }
    }
    // Reading has a place of its own above the list, and stays there when it is done.
    val quranLine = Line("quran", quranTitle, quranProgress?.complete == true && !quranPaused, quranPaused, false) {}
    val finished = lines.filter { it.done }
    val ready = quranProgress != null && status != null && logs != null
    // Everything is read from the phone first; what was already done is not news, and nothing slides into place.
    var settled by remember(day) { mutableStateOf(false) }
    LaunchedEffect(day, ready) { if (ready) { delay(600); settled = true } }
    val news = rememberNews(day, (listOf(quranLine) + lines).filter { it.done }, settled)
    val shown = if (ready) lines else emptyList()
    // Only a goal that is reached moves, down to the others that are done.
    val move = if (settled) spring(stiffness = Spring.StiffnessMediumLow, visibilityThreshold = IntOffset.VisibilityThreshold) else null

    val today = rememberNow().atZone(prayer?.zone ?: ZoneId.systemDefault()).toLocalDate()
    // While the fast lasts, its two times belong near the top.
    val fasting = remember(hijri, today) { hijri?.let { RamadanState.on(today, it) } } is RamadanState.Running
    val ramadanNear = remember(hijri, today) { hijri?.let { RamadanState.on(today, it) }?.onToday() == true }
    val part12 = Modifier.widthIn(max = Space.maxWidth).padding(horizontal = Space.edge).padding(top = 12.dp)
    val part24 = Modifier.widthIn(max = Space.maxWidth).padding(horizontal = Space.edge).padding(top = Space.between)

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box {
            LazyColumn(Modifier.fillMaxSize(), list, horizontalAlignment = Alignment.CenterHorizontally) {
                // The prayers lie half on the sky, so that the hour and the day belong together.
                item(key = "sky") {
                    val (top, horizon) = skyOf(part)
                    Box(Modifier.fillMaxWidth()) {
                        Box(
                            Modifier.matchParentSize().padding(bottom = if (prayer == null || (salahOn != true && prayer?.toSettings() == null)) 0.dp else 72.dp)
                                .background(Brush.verticalGradient(listOf(top, horizon)), RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp)),
                        )
                        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                            Sky(date, salahDay, hijri?.of(date)?.let { hijriText(it) }, prayer, links.prayer, links.qibla, links.calendar, links.settings)
                            val record = if (salahOn == true) DayMarks(salah?.get(salahDay).orEmpty(), links.salah) { if (salah != null) markSalah(it) } else null
                            if (prayer != null && (record != null || prayer?.toSettings() != null)) DayPrayers(salahDay, prayer, record, part12, links.prayer)
                            else Spacer(Modifier.height(16.dp))
                        }
                    }
                }
                prayer?.let { c ->
                    item(key = "unusual") {
                        UnusualChoice(app, c, rememberNow().atZone(c.zone).toLocalDate(), Modifier.widthIn(max = Space.maxWidth).padding(horizontal = Space.edge).padding(top = 12.dp))
                    }
                }
                if (fasting) item(key = "ramadan") { hijri?.let { RamadanToday(it, prayer, part12, links.ramadan) } }
                item(key = "day") { DayProgress(allDone, counted, parts.size, news) }
                item(key = "notices") {
                    Column(Modifier.widthIn(max = Space.maxWidth).padding(horizontal = Space.edge), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        WelcomeBackCard(app, day, read)
                        PendingCard(app, setOf(ChangeKind.QURAN_GOAL, ChangeKind.AMAL, ChangeKind.PAUSE, ChangeKind.KHATM))
                    }
                }
                item(key = "quran") {
                    if (ready || quran == null) QuranCompanion(
                        quran, reader.lastIndex, goal, quranProgress, lockActive && status?.items?.any { it.goal == LockGoal.QURAN } == true, quranPaused, day in confirmed,
                        Modifier.widthIn(max = Space.maxWidth).padding(horizontal = Space.edge), read, { editGoal = true },
                    ) { scope.launch { goals.setConfirmed(day, it) } }
                }
                val open = shown.filter { !it.done && !it.resting } + shown.filter { it.resting }
                val (first, also) = open.partition { it.first }
                if (first.isNotEmpty()) item(key = "first") { PartTitle(stringResource(R.string.today_first), Modifier.animateItem(null, move, null), lock = true) }
                segment(first, move)
                if (also.isNotEmpty()) {
                    item(key = "also") { PartTitle(stringResource(R.string.today_also), Modifier.animateItem(null, move, null)) }
                    segment(also, move)
                }
                if (ready && finished.isNotEmpty()) {
                    item(key = "finished") {
                        PartTitle(stringResource(R.string.today_finished), Modifier.animateItem(null, move, null))
                    }
                    segment(finished, move)
                }
                // Two quiet rows for what is not of today's list. Put aside, the invitation is still found behind "Show all".
                val lockRow = focus != null && !(focus == FocusState.OFF && focusClosed)
                if (ready && (lockRow || (ramadanNear && !fasting))) item(key = "near") {
                    Group(modifier = part24) {
                        if (lockRow) lock?.let { FocusRow(focus, it, status, links.lock) { scope.launch { app.settings.closeFocusHint() } } }
                        if (ramadanNear && !fasting) {
                            if (lockRow) RowLine()
                            hijri?.let { RamadanRow(it, prayer, links.ramadan) }
                        }
                    }
                }
                item(key = "more") {
                    MoreToFind(links, Modifier.widthIn(max = Space.maxWidth).padding(horizontal = Space.edge).padding(vertical = Space.between))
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
internal fun progressText(p: GoalProgress, unit: String): String =
    stringResource(R.string.today_progress, localNumber(p.done.coerceAtMost(p.target)), localNumber(p.target), unit)

/** One goal of today. [resting] goals are paused or have their day off; [first] ones come before the chosen apps. */
private class Line(val key: String, val name: String, val done: Boolean, val resting: Boolean, val first: Boolean, val view: @Composable (Modifier) -> Unit)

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

/** The name of a part of the list. The lock beside it says that these goals come before the chosen apps. */
@Composable
private fun PartTitle(text: String, modifier: Modifier, lock: Boolean = false) = Row(
    modifier.widthIn(max = Space.maxWidth).fillMaxWidth().padding(horizontal = Space.inside).padding(top = Space.between, bottom = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    val quiet = MaterialTheme.colorScheme.onSurfaceVariant
    if (lock) Icon(painterResource(R.drawable.ic_lock), null, Modifier.padding(end = 6.dp).size(16.dp), tint = quiet)
    Text(text, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleSmall, color = quiet)
}

/** How many of the day's goals are done, in words and as a line. */
@Composable
private fun DayProgress(allDone: Boolean, done: Int, all: Int, news: String?) {
    Column(Modifier.widthIn(max = Space.maxWidth).fillMaxWidth().padding(horizontal = Space.inside).padding(top = Space.between, bottom = 14.dp), tight()) {
        Text(
            stringResource(if (allDone) R.string.today_done_all else R.string.today_goals),
            Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge,
        )
        if (!allDone && all > 0) {
            Text(
                news?.let { stringResource(R.string.today_goal_done, it) } ?: stringResource(R.string.today_done_of, localNumber(done), localNumber(all)),
                Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary,
            )
            GoalSteps(done, all, Modifier.padding(top = 12.dp))
        }
    }
}

/** Today's share of the Khatm plan. */
@Composable
private fun PlanLine(p: ActivePlan, first: Boolean, modifier: Modifier, onOpen: () -> Unit) {
    val t = p.today.progress
    val rest = p.today.restDay
    val title = stringResource(R.string.khatm_title)
    val open = modifier.clickable(role = Role.Button, onClick = onOpen)
    val text = if (rest) stringResource(R.string.plan_rest_today) else progressText(t, planUnitText(p.plan.unit))
    val forward = @Composable { Icon(painterResource(R.drawable.ic_forward), null, Modifier.padding(end = 4.dp).size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant) }
    if (!rest && t.complete) DoneLine(title, text, open, forward)
    else GoalLine(
        title, text, if (rest) 0f else t.fraction, false, open, lock = first,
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
    modifier: Modifier, onOpen: () -> Unit, onPassages: (() -> Unit)? = null, onChange: (Int) -> Unit,
) {
    val done = count >= target
    val feel = rememberCountHaptics(app, target)
    val counter = kind == AmalKind.COUNTER
    val open = if (counter) modifier.clickable(onClickLabel = stringResource(R.string.counter_open), onClick = onOpen)
    else modifier.toggleable(done, role = Role.Checkbox) { onChange(if (it) 1 else -1); if (it) feel(target) }
    val amount = if (counter) stringResource(R.string.counter_of, localNumber(count), localNumber(target)) else null
    // The adhkar of the morning and the evening lead to their passages from the Quran.
    val passages = @Composable { onPassages?.let { IconAction(R.drawable.ic_quran, stringResource(R.string.today_adhkar_text), it, tint = MaterialTheme.colorScheme.primary) }; Unit }
    if (done && !paused) DoneLine(name, amount ?: note, open, passages)
    else GoalLine(name, if (paused) stringResource(R.string.paused) else amount, GoalProgress(count, target).fraction, false, open, note = note, lock = lock) {
        if (counter) FilledTonalIconButton(onClick = { onChange(1); feel(count + 1) }, Modifier.size(48.dp)) {
            val addOne = stringResource(R.string.amal_add_one)
            Text("+" + localNumber(1), Modifier.semantics { contentDescription = addOne }, style = MaterialTheme.typography.titleMedium)
        } else passages()
    }
}

/** One step for each goal of the day, as long as they can be told apart. The words above say the same. */
@Composable
private fun GoalSteps(done: Int, all: Int, modifier: Modifier) {
    if (all > 10) return Bar(done.toFloat() / all, modifier, 6.dp)
    val c = MaterialTheme.colorScheme
    Row(modifier.fillMaxWidth(), Arrangement.spacedBy(4.dp)) {
        repeat(all) { Box(Modifier.weight(1f).height(6.dp).background(if (it < done) c.primary else c.surfaceContainerHighest, CircleShape)) }
    }
}
