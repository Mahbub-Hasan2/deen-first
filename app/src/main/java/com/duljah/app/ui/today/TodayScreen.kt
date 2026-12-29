// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app.ui.today

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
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
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.duljah.app.DuljahApp
import com.duljah.app.R
import com.duljah.app.content.QuranIndex
import com.duljah.app.data.ActivePlan
import com.duljah.app.data.ChangeKind
import com.duljah.app.data.GoalRepository
import com.duljah.app.data.ReaderSettings
import com.duljah.app.data.db.AmalKind
import com.duljah.app.data.db.AmalLabel
import com.duljah.app.domain.Day
import com.duljah.app.domain.FocusState
import com.duljah.app.domain.GoalProgress
import com.duljah.app.domain.GoalUnit
import com.duljah.app.domain.LockGoal
import com.duljah.app.domain.PlanUnit
import com.duljah.app.domain.QuranGoal
import com.duljah.app.domain.RamadanState
import com.duljah.app.domain.SharedAmal
import com.duljah.app.domain.mayHoldLater
import com.duljah.app.lock.LockController
import com.duljah.app.ui.PendingCard
import com.duljah.app.ui.amal.labelText
import com.duljah.app.ui.amal.rememberBegun
import com.duljah.app.ui.components.LineItem
import com.duljah.app.ui.components.MainButton
import com.duljah.app.ui.components.Notice
import com.duljah.app.ui.components.RowLine
import com.duljah.app.ui.components.outset
import com.duljah.app.ui.localDate
import com.duljah.app.ui.lock.NextPart
import com.duljah.app.ui.lock.nextPart
import com.duljah.app.ui.lock.partsDue
import com.duljah.app.ui.prayer.UnusualChoice
import com.duljah.app.ui.prayer.rememberByNow
import com.duljah.app.ui.quran.LoadState
import com.duljah.app.ui.quran.comma
import com.duljah.app.ui.quran.localNumber
import com.duljah.app.ui.quran.rememberQuran
import com.duljah.app.ui.quran.suraName
import com.duljah.app.ui.ramadan.RamadanToday
import com.duljah.app.ui.rememberOnResume
import com.duljah.app.ui.rememberRuleChange
import com.duljah.app.ui.salah.rememberMarking
import com.duljah.app.ui.salah.rememberSalahDay
import com.duljah.app.ui.theme.ClockOnSky
import com.duljah.app.ui.theme.Space
import com.duljah.app.ui.theme.rowName
import com.duljah.app.ui.theme.snug
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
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
fun TodayScreen(app: DuljahApp, links: TodayLinks) {
    val goals = app.goals
    val day = rememberToday()
    val scope = rememberCoroutineScope()
    val change = rememberRuleChange(app)
    val goal by goals.quranGoal.collectAsStateWithLifecycle(QuranGoal.DEFAULT)
    val quranProgress by remember(day) { app.lockStatus.quranProgress(day) }.collectAsStateWithLifecycle(null)
    // In a list, so that it is known whether there is one.
    val plans by remember(day) { app.lockStatus.activePlan(day).map(::listOf) }.collectAsStateWithLifecycle(null)
    val plan = plans?.first()
    val status by remember(day) { app.lockStatus.on(day) }.collectAsStateWithLifecycle(null)
    val amalDone by remember(day) { app.lockStatus.allAmalDone(day) }.collectAsStateWithLifecycle(false)
    val amalNow by goals.activeAmal.collectAsStateWithLifecycle(null)
    val amal = amalNow.orEmpty()
    val logs by remember(day) { goals.amalDay(day) }.collectAsStateWithLifecycle(null)
    val partsNow by remember(day) { app.lockStatus.partTimes(day).map(::listOf) }.collectAsStateWithLifecycle(null)
    val partTimes = partsNow?.first()
    val begun by rememberBegun(partTimes)
    val pausedNow by remember(day) { goals.pausedOn(day) }.collectAsStateWithLifecycle(null)
    val paused = pausedNow.orEmpty()
    val makeUpsNow by remember(day) { app.lockLog.makeUps(day) }.collectAsStateWithLifecycle(null)
    val makeUps = makeUpsNow.orEmpty()
    val confirmed by goals.confirmedDays.collectAsStateWithLifecycle(emptySet())
    val reader by app.readerPrefs.settings.collectAsStateWithLifecycle(ReaderSettings())
    val prayer by app.prayerPrefs.choices.collectAsStateWithLifecycle(null)
    val lock by app.lockPrefs.settings.collectAsStateWithLifecycle(null)
    val hijri by app.settings.hijri.collectAsStateWithLifecycle(null)
    val salahOn by app.settings.salahOnToday.collectAsStateWithLifecycle(null)
    val salahDay = rememberSalahDay(prayer)
    val salah by remember(salahDay) { app.salah.since(salahDay) }.collectAsStateWithLifecycle(null)
    val marking = rememberMarking(app, salahDay, salah?.get(salahDay).orEmpty(), links.salah)
    var editGoal by remember { mutableStateOf(false) }
    val quranFiles = rememberQuran(app.quran)
    val quran = (quranFiles as? LoadState.Ready)?.data?.index
    val read = { links.read(reader.lastIndex.coerceAtLeast(0)) }

    val quranPaused = GoalRepository.QURAN in paused
    val quranDone = quranPaused || quranProgress?.complete == true
    // The lock is only spoken of when it is in use.
    val context = LocalContext.current
    val access = rememberOnResume { LockController.access(context) }
    // Without its permission nothing is held back, so no goal is shown as if it were.
    val lockActive = lock?.let { it.enabled && it.packages.isNotEmpty() } == true && access.works
    val lockItems = status?.items.orEmpty()
    val allDone = quranDone && amalDone && status?.complete != false && !(quranPaused && amal.all { it.id in paused }) && makeUps.all { it.done >= it.target }

    val parts by remember(day) { app.lockStatus.asked(day) }.collectAsStateWithLifecycle(emptyList())

    val list = rememberLazyListState()
    val statusBar = WindowInsets.statusBars.getTop(LocalDensity.current)
    val underClock = with(LocalDensity.current) { SHEET_SHOWN.dp.roundToPx() } + statusBar
    // The sheet has come up to the phone's clock.
    val moved by remember(underClock) {
        derivedStateOf { list.firstVisibleItemIndex > 0 || list.layoutInfo.visibleItemsInfo.firstOrNull()?.let { it.size > 0 && it.offset + it.size <= underClock } == true }
    }
    if (!moved) ClockOnSky()
    val counted = parts.count { it.complete }
    val date = LocalDate.parse(day)
    val focus = lock?.let { FocusState.of(it, access.works, status) }

    // While parts of a shared Amal are to come, the tile never says that the goals are done.
    val nextLock = nextPart(app, status)
    val untilPart = nextLock?.let { if (lock?.mayHoldLater == true) stringResource(R.string.gate_done_part) else stringResource(R.string.today_lock_until, it.prayer) }

    // The user's own order: the Quran, the Khatm plan, make-ups, and the Amal as they are arranged there.
    val all = buildList {
        val quranFirst = lockActive && status?.items?.any { it.goal == LockGoal.QURAN } == true
        if (quranProgress != null || quranFiles is LoadState.Failed) add(quranGoal(quran, reader.lastIndex, goal, quranProgress, quranFirst, quranPaused, read) { close ->
            LineItem(stringResource(R.string.today_edit_goal), icon = R.drawable.ic_edit, onClick = { close(); editGoal = true })
            if (quranProgress?.complete == true && !quranPaused) {
                RowLine()
                Row(
                    Modifier.fillMaxWidth().toggleable(day in confirmed, role = Role.Checkbox, onValueChange = { scope.launch { goals.setConfirmed(day, it) } })
                        .heightIn(min = 64.dp).padding(horizontal = Space.inside),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(R.string.today_confirm), Modifier.weight(1f), style = MaterialTheme.typography.rowName)
                    Checkbox(checked = day in confirmed, onCheckedChange = null, Modifier.padding(start = 12.dp))
                }
            }
        })
        // The lock itself says whether it asks for the plan, for the reading goal, or for both.
        val khatmFirst = lockActive && status?.items?.any { it.goal == LockGoal.KHATM } == true
        plan?.let { add(planGoal(it, khatmFirst, read, links.plan)) }
        makeUps.forEach { u ->
            key("m", u.id) {
                add(countGoal(app, "m${u.id}", u.name, stringResource(R.string.make_up_label), u.createdDay < day && lockActive, false, u.kind, u.done, u.target, { links.makeUp(u.id) }, null, onMark = {
                    app.counting.run { app.lockLog.addToMakeUp(u.id, if ((app.lockLog.makeUps(day).first().find { it.id == u.id }?.done ?: 0) > 0) -1 else 1) }
                }) { app.counting.run { app.lockLog.addToMakeUp(u.id, it) } })
            }
        }
        amal.forEach { a ->
            key("a", a.id) {
                val note = if (a.label == AmalLabel.PERSONAL) null else labelText(a.label)
                val log = logs?.get(a.id)
                val first = a.lockTarget && lockActive
                val forLock = if (first) log?.forLock ?: 0 else log?.count ?: 0
                val shared = partTimes?.takeIf { a.inParts }?.let { SharedAmal(a.dailyTarget, forLock, it) }
                val parts = shared?.let { partsGoal(app, it, begun) }
                val lockLeft = if (shared == null && first && log != null && log.aside > 0 && forLock < a.dailyTarget) stringResource(R.string.part_for_lock, localNumber(a.dailyTarget - forLock)) else null
                add(countGoal(app, "a${a.id}", a.name, note, first, a.id in paused, a.kind, log?.count ?: 0, a.dailyTarget, { links.counter(a.id) }, links.amal, parts, lockLeft, onMark = {
                    // What is stored decides, so that two quick touches mark it and take the mark away.
                    app.counting.run { goals.addToAmal(a, if ((goals.amalLogs(day).first()[a.id] ?: 0) > 0) -1 else 1, day) }
                }) { app.counting.run { goals.addToAmal(a, it, day) } })
            }
        }
    }
    // All goals are known before any is shown: their order is made once.
    val known = status != null && logs != null && plans != null && amalNow != null && pausedNow != null && makeUpsNow != null && partsNow != null && lock != null
    val ready = known && quranProgress != null
    // Everything is read from the phone first; what was already done is not news, and nothing slides into place.
    var settled by remember(day) { mutableStateOf(false) }
    LaunchedEffect(day, ready) { if (ready) { delay(600); settled = true } }
    val news = rememberNews(day, all.filter { it.done }, settled)
    val today = rememberByNow(prayer) { it.atZone(prayer?.zone ?: ZoneId.systemDefault()).toLocalDate() }
    // While the fast lasts, its two times belong near the top.
    val ramadan = remember(hijri, today) { hijri?.let { RamadanState.on(today, it) } }
    val wide = Modifier.widthIn(max = Space.maxWidth).padding(horizontal = Space.edge)
    val hijriToday = hijri?.of(date)

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box {
            LazyColumn(Modifier.fillMaxSize(), list, horizontalAlignment = Alignment.CenterHorizontally) {
                item(key = "sky") {
                    // Both are read from the phone in a moment; until then nothing is said about them.
                    val marks = if (salahOn == true) DayMarks(salah?.get(salahDay).orEmpty(), { if (salah != null) marking.mark(it) }, marking.open) else null
                    TodaySky(date, hijriToday, salahDay, prayer.takeIf { salahOn != null }, marks, links)
                }
                // While Ramadan lasts, its two times stand first on the sheet.
                (ramadan as? RamadanState.Running)?.let { r -> item(key = "ramadan") { prayer?.let { RamadanToday(r, it, wide.padding(bottom = 16.dp), links.ramadan) } } }
                item(key = "notices") {
                    Column(wide, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        prayer?.let { c -> UnusualChoice(app, c, today) }
                        WelcomeBackCard(app, day, read)
                        PendingCard(app, setOf(ChangeKind.QURAN_GOAL, ChangeKind.AMAL, ChangeKind.PAUSE, ChangeKind.KHATM))
                    }
                }
                item(key = "goals") {
                    Column(Modifier.widthIn(max = Space.maxWidth).padding(horizontal = 16.dp)) {
                        GoalsTitle(allDone, counted, parts.size, news, links.amal)
                        if (ready || known && quranFiles is LoadState.Failed) TodayGoals(day, all) else Spacer(Modifier.height(184.dp))
                    }
                }
                // Both are read from the phone in a moment, and then stand beside each other from the beginning.
                if (hijri != null) item(key = "tiles") {
                    val choices = prayer ?: return@item
                    val rules = lock ?: return@item
                    TodayTiles(focus, rules.packages.size, untilPart, ramadan, choices, links.lock, links.ramadan, Modifier.widthIn(max = Space.maxWidth).fillMaxWidth().padding(horizontal = 16.dp).padding(top = 20.dp))
                }
                item(key = "more") {
                    val more = listOf(
                        More(R.drawable.ic_duas, R.string.dua_title, links.duas, R.string.today_duas), More(R.drawable.ic_beads, R.string.more_tasbih_title, links.amal, R.string.today_tasbih),
                        More(R.drawable.ic_calendar, R.string.calendar_title, links.calendar, R.string.today_calendar), More(R.drawable.ic_all, R.string.more_all, links.more, R.string.today_more),
                    )
                    MoreToFind(more, Modifier.widthIn(max = Space.maxWidth).padding(horizontal = 16.dp).padding(top = 16.dp, bottom = 22.dp))
                }
            }
            // The phone's clock stays readable when the list has moved up under it: first on the sky, then on the sheet.
            if (!moved) ClockGround(list, prayer)
            if (moved) Spacer(Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars).background(MaterialTheme.colorScheme.background))
        }
    }

    if (editGoal) {
        QuranGoalEditor(app) { editGoal = false }
    }
}

/** After some days away: a warm start, without counting what was missed (C11). */
@Composable
private fun WelcomeBackCard(app: DuljahApp, day: String, onRead: () -> Unit) {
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

/** The word follows its number: "1 page", "2 pages". */
@Composable
internal fun unitText(unit: GoalUnit, count: Int): String = if (count == 1) oneOf(unit) else unitText(unit)

@Composable
private fun oneOf(unit: GoalUnit): String = stringResource(
    when (unit) {
        GoalUnit.PAGES, GoalUnit.JUZ -> R.string.unit_page
        GoalUnit.AYAHS -> R.string.unit_ayah
        GoalUnit.MINUTES -> R.string.unit_minute
    },
)

@Composable
fun planUnitText(unit: PlanUnit): String = stringResource(if (unit == PlanUnit.AYAHS) R.string.unit_ayahs else R.string.unit_pages)

@Composable
internal fun progressText(p: GoalProgress, unit: String): String =
    stringResource(R.string.today_progress, localNumber(p.done.coerceAtMost(p.target)), localNumber(p.target), unit)

/** The name of a goal for a few seconds after it was reached, also when it was reached on another page. */
@Composable
private fun rememberNews(day: String, finished: List<TodayGoal>, settled: Boolean): String? {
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

/** What today is about, how many of its goals are done, and the way to add one. A goal that was just reached is named here for a moment. */
@Composable
private fun GoalsTitle(allDone: Boolean, done: Int, all: Int, news: String?, onAdd: () -> Unit) = Row(
    Modifier.fillMaxWidth().heightIn(min = 43.dp).padding(start = 4.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically,
) {
    val c = MaterialTheme.colorScheme
    FlowRow(Modifier.weight(1f).padding(bottom = 7.dp), Arrangement.spacedBy(9.dp), itemVerticalAlignment = Alignment.CenterVertically) {
        Text(
            stringResource(if (allDone) R.string.today_all_done else R.string.today_goals),
            Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp).snug(),
        )
        val said = stringResource(R.string.today_done_of, localNumber(done), localNumber(all))
        val text = when {
            allDone -> stringResource(R.string.today_praise)
            news != null -> stringResource(R.string.today_goal_done, news)
            all > 0 -> stringResource(R.string.today_count, localNumber(done), localNumber(all))
            else -> return@FlowRow
        }
        val told = allDone || news != null
        Text(
            text, Modifier.semantics { liveRegion = LiveRegionMode.Polite; if (!told) contentDescription = said },
            style = MaterialTheme.typography.bodySmall.snug(), color = if (told) c.primary else c.onSurfaceVariant,
        )
    }
    val add = stringResource(R.string.amal_add)
    Row(
        // Large enough for a finger, without moving the card below it.
        Modifier.layout { m, room -> m.measure(room).let { p -> layout(p.width, p.height - 5.dp.roundToPx()) { p.place(0, 0) } } }
            .outset(6.dp).clip(MaterialTheme.shapes.small).clickable(role = Role.Button, onClick = onAdd).semantics { contentDescription = add }.heightIn(min = 48.dp).padding(start = 14.dp, end = 10.dp, bottom = 12.dp),
        Arrangement.spacedBy(3.dp), Alignment.CenterVertically,
    ) {
        Icon(painterResource(R.drawable.ic_add), null, Modifier.size(19.dp), tint = c.primary)
        Text(stringResource(R.string.today_add), style = MaterialTheme.typography.bodySmall.snug(), fontWeight = FontWeight.SemiBold, color = c.primary)
    }
}

/** "1/4 pages": what stands below a ring. TalkBack hears the words of [progressText] instead. */
@Composable
private fun shortProgress(p: GoalProgress, unit: String? = null): String =
    localNumber(p.done.coerceAtMost(p.target)) + "/" + localNumber(p.target) + unit?.let { " $it" }.orEmpty()

/** The daily reading. [last] is below zero for someone who has not read here yet; nothing is made up for them. */
@Composable
private fun quranGoal(
    index: QuranIndex?, last: Int, goal: QuranGoal, progress: GoalProgress?, lock: Boolean, paused: Boolean, read: () -> Unit, more: @Composable ColumnScope.(() -> Unit) -> Unit,
): TodayGoal {
    val name = stringResource(R.string.today_quran_title)
    val unit = unitText(goal.unit, progress?.target ?: 0)
    val done = progress?.complete == true && !paused
    val sura = if (last >= 0) index?.suraOf(last) else null
    val rest = stringResource(R.string.paused)
    val left = progress?.let { it.target - it.done } ?: 0
    // Where the reader goes on.
    val place = if (sura != null && index != null) suraName(sura) + comma() + stringResource(R.string.today_ayah_page, localNumber(index.ayaOf(last)), localNumber(index.pageOf(last)))
    else stringResource(R.string.today_quran_begin)
    return TodayGoal(
        "quran", R.drawable.ic_quran, name, if (paused) rest else progress?.let { shortProgress(it, unit) }.orEmpty(), if (paused) rest else progress?.let { progressText(it, unit) }.orEmpty(),
        progress?.fraction ?: 0f, done, paused, lock, if (progress == null) "" else stringResource(R.string.today_left, localNumber(left), unitText(goal.unit, left)), place,
        stringResource(if (paused) R.string.goal_options else R.string.goal_read), if (paused) null else read,
    ) { close ->
        // A touch on a paused goal comes here, so this is the way to the reader.
        if (paused) { LineItem(stringResource(R.string.today_read), icon = R.drawable.ic_quran, onClick = { close(); read() }); RowLine() }
        more(close)
    }
}

/** Today's share of the Khatm plan. */
@Composable
private fun planGoal(p: ActivePlan, lock: Boolean, read: () -> Unit, open: () -> Unit): TodayGoal {
    val name = stringResource(R.string.khatm_title)
    val unit = planUnitText(p.plan.unit)
    val rest = p.today.restDay
    val progress = p.today.progress
    val said = if (rest) stringResource(R.string.plan_rest_today) else progressText(progress, unit)
    return TodayGoal(
        "khatm", R.drawable.ic_flag, name, if (rest) stringResource(R.string.today_rest) else shortProgress(progress, unit), said,
        if (rest) 0f else progress.fraction, progress.complete && !rest, rest, lock,
        stringResource(R.string.today_left, localNumber(progress.target - progress.done), if (progress.target - progress.done == 1) stringResource(if (p.plan.unit == PlanUnit.AYAHS) R.string.unit_ayah else R.string.unit_page) else unit),
        if (!rest && !progress.complete && p.today.behind > 0) stringResource(R.string.today_plan_behind, localNumber(p.today.behind), unit) else null,
        stringResource(R.string.goal_read), read,
        brief = if (rest) stringResource(R.string.today_rest) else shortProgress(progress),
    ) { close ->
        if (p.today.behind > 0 || p.today.suggested != null) Column(Modifier.padding(horizontal = Space.inside).padding(bottom = 8.dp), Arrangement.spacedBy(6.dp)) { PlanNotes(p) }
        LineItem(stringResource(R.string.plan_title), icon = R.drawable.ic_flag, onClick = { close(); open() })
    }
}

/** What a shared Amal is about now: [due] of it, or when the next part begins. */
private class PartsGoal(val due: GoalProgress?, val name: String?, val next: NextPart?)

/** [begun] is how many parts have begun; when that changes, something else is due. */
@Composable
private fun partsGoal(app: DuljahApp, shared: SharedAmal, begun: Int): PartsGoal {
    val now = remember(shared, begun) { Instant.now() }
    return PartsGoal(shared.progress(now).takeIf { shared.isOpen(now) }, partsDue(shared, now), nextPart(app, shared.next(now)))
}

/** An Amal or a make-up commitment. A counter opens its own page; one that is only done or not is marked here, or the mark is taken back. */
@Composable
private fun countGoal(
    app: DuljahApp, key: String, name: String, note: String?, lock: Boolean, paused: Boolean, kind: AmalKind, count: Int, target: Int,
    onCounter: () -> Unit, onEdit: (() -> Unit)?, parts: PartsGoal? = null, lockLeft: String? = null, onMark: () -> Unit, onChange: (Int) -> Unit,
): TodayGoal {
    val due = parts?.due
    val done = count >= target && due == null
    val feel = rememberCountHaptics(app, target)
    val counter = kind == AmalKind.COUNTER
    val rest = stringResource(R.string.paused)
    val open = stringResource(R.string.goal_open)
    val said = if (paused) rest else if (counter) stringResource(R.string.counter_of, localNumber(count), localNumber(target)) else if (done) stringResource(R.string.today_adhkar_done) else open
    val mark = { onMark(); if (!done) feel(target) }
    val shown = due ?: GoalProgress(count, target)
    val next = parts?.next?.takeIf { !paused && due == null && !done }?.let { stringResource(R.string.part_next, it.prayer, it.time) }
    val left = next ?: if (!counter) open else listOfNotNull(parts?.name?.takeIf { due != null }, stringResource(R.string.amal_of_target, localNumber(shown.target))).joinToString(comma())
    val notes = if (paused || parts == null) listOfNotNull(lockLeft, note) else if (due != null) listOf(stringResource(R.string.counter_of, localNumber(count), localNumber(target))) else listOfNotNull(next ?: note)
    val told = if (paused || due == null) said else parts.name + comma() + stringResource(R.string.counter_of, localNumber(due.done), localNumber(due.target))
    return TodayGoal(
        key, if (counter) R.drawable.ic_beads else R.drawable.ic_amal, name, if (paused || !counter) said else shortProgress(shown), told,
        // Of a shared Amal the lock asks only for what is due.
        shown.fraction, done && !paused, paused, lock && (parts == null || due != null), left, notes.joinToString(comma()).ifEmpty { null },
        stringResource(if (paused) R.string.goal_options else if (counter) R.string.counter_open else if (done) R.string.goal_unmark else R.string.goal_mark),
        if (paused) null else if (counter) onCounter else mark, number = if (counter) shown.done else null,
    ) { close ->
        val rows = buildList<@Composable () -> Unit> {
            if (counter && !paused) add { LineItem(stringResource(R.string.amal_add_one), icon = R.drawable.ic_add, onClick = { onChange(1); feel(count + 1) }) }
            // A touch on a paused goal comes here, so this is the way to count or to mark it all the same.
            if (counter && paused) add { LineItem(stringResource(R.string.counter_open), icon = R.drawable.ic_beads, onClick = { close(); onCounter() }) }
            if (!counter && (paused || done)) add { LineItem(stringResource(if (done) R.string.today_undo else R.string.goal_mark), icon = if (done) R.drawable.ic_undo else R.drawable.ic_check, onClick = { close(); mark() }) }
            // The target, a pause and the lock are changed where all Amal are.
            if (onEdit != null) add { LineItem(stringResource(R.string.amal_edit), icon = R.drawable.ic_edit, onClick = { close(); onEdit() }) }
        }
        rows.forEachIndexed { i, row -> if (i > 0) RowLine(); row() }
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
