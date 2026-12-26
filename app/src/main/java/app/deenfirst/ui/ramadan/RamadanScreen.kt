// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.ramadan

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.deenfirst.DeenFirstApp
import app.deenfirst.R
import app.deenfirst.data.PrayerChoices
import app.deenfirst.domain.DayPart
import app.deenfirst.domain.FastTimes
import app.deenfirst.domain.HijriCalendar
import app.deenfirst.domain.NextFastTime
import app.deenfirst.domain.Prayer
import app.deenfirst.domain.PrayerTimes
import app.deenfirst.domain.RamadanState
import app.deenfirst.ui.AdjustRow
import app.deenfirst.ui.calendar.sourceText
import app.deenfirst.ui.components.DeepPanel
import app.deenfirst.ui.components.DetailSheet
import app.deenfirst.ui.components.DoorShape
import app.deenfirst.ui.components.FocusDoor
import app.deenfirst.ui.components.Group
import app.deenfirst.ui.components.LineItem
import app.deenfirst.ui.components.Notice
import app.deenfirst.ui.components.RowLine
import app.deenfirst.ui.components.SheetTitle
import app.deenfirst.ui.components.tallDoor
import app.deenfirst.ui.localDay
import app.deenfirst.ui.localTime
import app.deenfirst.ui.prayer.OtherClockNote
import app.deenfirst.ui.prayer.leftText
import app.deenfirst.ui.prayer.nameOf
import app.deenfirst.ui.prayer.rememberNow
import app.deenfirst.ui.quran.localNumber
import app.deenfirst.ui.screens.SubScreen
import app.deenfirst.ui.shortTime
import app.deenfirst.ui.theme.DeepLight
import app.deenfirst.ui.theme.Palette
import app.deenfirst.ui.theme.Space
import app.deenfirst.ui.theme.rowName
import app.deenfirst.ui.theme.section
import app.deenfirst.ui.theme.snug
import app.deenfirst.ui.theme.tight
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.launch

/** What there is to say about Ramadan on one day, in one line and a smaller one. */
@Composable
private fun words(s: RamadanState): Pair<String, String> = when (s) {
    is RamadanState.Coming ->
        (if (s.days == 1) stringResource(R.string.ramadan_tomorrow) else stringResource(R.string.ramadan_in_days, localNumber(s.days))) to
            stringResource(R.string.ramadan_expected, localDay(s.first))
    is RamadanState.Running -> stringResource(R.string.ramadan_day, localNumber(s.day)) to stringResource(if (s.mayEnd) R.string.ramadan_may_end else R.string.ramadan_greeting)
    is RamadanState.Ended -> stringResource(R.string.ramadan_ended) to stringResource(R.string.ramadan_ended_text)
}

/** On the day before Ramadan: when the first Suhoor would end. */
@Composable
private fun firstSuhoor(s: RamadanState, c: PrayerChoices): String? {
    if ((s as? RamadanState.Coming)?.days != 1) return null
    val fast = remember(s, c) { c.fastOn(s.first) } ?: return null
    return stringResource(R.string.ramadan_first_suhoor, localTime(fast.suhoorEnds.atZone(c.zone).toLocalTime()))
}

/** Whether Today speaks of Ramadan: in the two months before it, during it, and for a few days after. */
private fun RamadanState.onToday() = this !is RamadanState.Coming || days <= 60

/** Ramadan on Today: one quiet row before and after it, the two times of the fast during it and on the night before. */
@Composable
fun RamadanToday(calendar: HijriCalendar, choices: PrayerChoices?, modifier: Modifier, onOpen: () -> Unit) {
    if (choices == null) return
    val now = rememberNow()
    val today = now.atZone(choices.zone).toLocalDate()
    val state = remember(today, calendar) { RamadanState.on(today, calendar) }?.takeIf { it.onToday() } ?: return
    val fast = remember(choices, today) { choices.fastOn(today) }
    if (state is RamadanState.Running && fast != null) {
        DeepPanel(modifier) {
            Column(Modifier.clickable(role = Role.Button, onClick = onOpen).semantics(mergeDescendants = true) {}.padding(horizontal = Space.inside, vertical = 14.dp), Arrangement.spacedBy(8.dp)) {
                FastPanel(state, now, today, choices, fast)
            }
        }
    } else {
        val (title, full) = words(state)
        // How it may still change stands on its own page.
        val text = if (state is RamadanState.Coming) stringResource(R.string.today_ramadan_expected, localDay(state.first)) else full
        Group(modifier = modifier) { LineItem(title, text = listOfNotNull(firstSuhoor(state, choices), text).joinToString("\n"), icon = R.drawable.ic_calendar, onClick = onOpen) }
    }
}

/** The day of Ramadan, what comes next with the time left, and both times of the day. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FastPanel(state: RamadanState.Running, now: Instant, today: LocalDate, choices: PrayerChoices, fast: FastTimes) {
    val (title, text) = words(state)
    Column(verticalArrangement = tight()) {
        Text(title, style = MaterialTheme.typography.titleLarge)
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
    // After Iftar the next end of Suhoor is tomorrow's; on the last day it is not known whether there is one.
    val next = NextFastTime.after(now, today) { d -> if (d == today || !state.mayEnd) choices.fastOn(d) else null }
    if (next != null) {
        val name = stringResource(if (next.iftar) R.string.ramadan_iftar else if (next.day == today) R.string.ramadan_suhoor_ends else R.string.ramadan_suhoor_ends_tomorrow)
        Text(name + ", " + leftText(now, next.at), style = MaterialTheme.typography.titleMedium, color = Palette.Glow)
    }
    FlowRow(Modifier.fillMaxWidth(), Arrangement.spacedBy(16.dp), Arrangement.spacedBy(8.dp)) {
        TimeOf(stringResource(R.string.ramadan_suhoor_ends), fast.suhoorEnds, choices.zone, true)
        TimeOf(stringResource(R.string.ramadan_fajr_begins), fast.fajr, choices.zone)
        TimeOf(stringResource(R.string.ramadan_iftar), fast.iftar, choices.zone, true)
        if (fast.after > 0) TimeOf(stringResource(R.string.prayer_maghrib), fast.maghrib, choices.zone)
    }
}

@Composable
private fun TimeOf(name: String, at: Instant, zone: ZoneId, strong: Boolean = false) = Column(Modifier.semantics(mergeDescendants = true) {}, tight()) {
    Text(name, style = MaterialTheme.typography.bodySmall)
    Text(localTime(at.atZone(zone).toLocalTime()), style = MaterialTheme.typography.titleMedium, fontWeight = if (strong) FontWeight.Bold else FontWeight.Normal)
}

/** The days left until Ramadan, in a door whose light has only just begun. */
@Composable
private fun ComingDoor(s: RamadanState.Coming, c: PrayerChoices) = Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
    val more = LocalDensity.current.fontScale.coerceIn(1f, 1.4f)
    FocusDoor(0.14f, Modifier.size(180.dp * more, 214.dp * more).semantics(mergeDescendants = true) {}, 3.dp, room = DeepLight.first, foot = Palette.Glow) {
        Column(Modifier.padding(top = 34.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            // Only digits, so no language needs more height; with more, the words below would stand in the light.
            Text(localNumber(s.days), style = MaterialTheme.typography.displayLarge.copy(fontWeight = FontWeight.SemiBold, lineHeight = 66.sp, lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both, LineHeightStyle.Mode.Tight)), color = Color.White, softWrap = false)
            Text(stringResource(if (s.days == 1) R.string.ramadan_day_left else R.string.ramadan_days_left), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold).snug(), color = Palette.Glow, textAlign = TextAlign.Center)
        }
    }
    Text(
        stringResource(R.string.today_ramadan_expected, localDay(s.first)), Modifier.padding(top = 14.dp).semantics { heading() },
        style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp).snug(), textAlign = TextAlign.Center,
    )
    firstSuhoor(s, c)?.let { Text(it, style = MaterialTheme.typography.rowName.snug(), color = MaterialTheme.colorScheme.primary, textAlign = TextAlign.Center) }
    Text(stringResource(R.string.ramadan_moon), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
}

/** While Ramadan lasts: the time that comes next in the sky of this hour, and the times of the day below it. */
@Composable
private fun FastDoor(state: RamadanState.Running, now: Instant, today: LocalDate, choices: PrayerChoices, fast: FastTimes) = Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
    val type = MaterialTheme.typography
    val quiet = MaterialTheme.colorScheme.onSurfaceVariant
    val (title, text) = words(state)
    Text(title, Modifier.semantics { heading() }, style = type.headlineSmall.copy(fontSize = 24.sp).snug(), textAlign = TextAlign.Center)
    Text(text, style = type.labelLarge.copy(fontWeight = FontWeight.Normal), color = quiet, textAlign = TextAlign.Center)
    // After Iftar the next end of Suhoor is tomorrow's; on the last day it is not known whether there is one.
    val next = NextFastTime.after(now, today) { d -> if (d == today || !state.mayEnd) choices.fastOn(d) else null }
    if (next != null) {
        val times = remember(choices, today) { choices.toSettings()?.let { PrayerTimes.on(today, it) } }
        val more = LocalDensity.current.fontScale.coerceIn(1f, 1.3f)
        Column(
            Modifier.padding(top = 14.dp).width(250.dp * more).tallDoor(times?.let { DayPart.at(now, it) }, DoorShape.FAST).heightIn(min = 300.dp).semantics(mergeDescendants = true) {}
                .padding(start = 16.dp, end = 16.dp, top = 74.dp, bottom = 60.dp),
            Arrangement.Center, Alignment.CenterHorizontally,
        ) {
            Text(
                stringResource(if (next.iftar) R.string.ramadan_iftar else if (next.day == today) R.string.ramadan_suhoor_ends else R.string.ramadan_suhoor_ends_tomorrow),
                style = type.bodyLarge.snug(), color = Color.White, textAlign = TextAlign.Center,
            )
            Text(shortTime(next.at.atZone(choices.zone).toLocalTime()), style = type.displayMedium.copy(fontSize = 50.sp, fontWeight = FontWeight.SemiBold).snug(57.sp), color = Color.White, softWrap = false)
            Text(leftText(now, next.at), Modifier.padding(top = 6.dp), style = type.section.snug(), color = Palette.Glow, textAlign = TextAlign.Center)
        }
    }
    val all = listOfNotNull(
        R.string.ramadan_suhoor_ends to fast.suhoorEnds, R.string.ramadan_fajr_begins to fast.fajr, R.string.ramadan_iftar to fast.iftar,
        if (fast.after > 0) R.string.prayer_maghrib to fast.maghrib else null,
    )
    FlowRow(
        Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
        maxItemsInEachRow = if (LocalDensity.current.fontScale > 1.3f) 1 else if (all.size > 3) 2 else 3,
    ) {
        all.forEach { (name, at) ->
            Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}, horizontalAlignment = Alignment.CenterHorizontally) {
                Text(stringResource(name), style = type.bodySmall.snug(), color = quiet, textAlign = TextAlign.Center)
                Text(shortTime(at.atZone(choices.zone).toLocalTime()), style = type.titleLarge.copy(fontSize = 20.sp).snug())
            }
        }
    }
}

@Composable
fun RamadanScreen(app: DeenFirstApp, onBack: () -> Unit, onPrayer: () -> Unit, onCalendar: () -> Unit, onFasting: () -> Unit, onReminders: () -> Unit) {
    val hijri by app.settings.hijri.collectAsStateWithLifecycle(null)
    val choices by app.prayerPrefs.choices.collectAsStateWithLifecycle(null)
    SubScreen(stringResource(R.string.ramadan_title), onBack) {
        RamadanPage(app, hijri ?: return@SubScreen, choices ?: return@SubScreen, rememberNow(), onPrayer, onCalendar, onFasting, onReminders)
    }
}

/** The page at the moment [now], a part of the column of its screen. */
@Composable
internal fun RamadanPage(app: DeenFirstApp, calendar: HijriCalendar, c: PrayerChoices, now: Instant, onPrayer: () -> Unit, onCalendar: () -> Unit, onFasting: () -> Unit, onReminders: () -> Unit) {
    val scope = rememberCoroutineScope()
    fun change(block: suspend () -> Unit) { scope.launch { block(); app.reminders.reschedule() } }
    val today = now.atZone(c.zone).toLocalDate()
    val state = remember(today, calendar) { RamadanState.on(today, calendar) } ?: return
    val fast = remember(c, today) { c.fastOn(today) }

    val settings = c.toSettings()
    val running = state is RamadanState.Running && fast != null
    var whole by rememberSaveable { mutableStateOf(false) }
    /** What the times rest on, small and quiet below them. */
    val rests = @Composable { side: TextAlign ->
        Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(4.dp)) {
            OtherClockNote(c)
            val used = if (settings != null) stringResource(R.string.prayer_used, stringResource(nameOf(c.method)), stringResource(nameOf(c.asr))) else null
            Text(
                listOfNotNull(c.placeName?.let { it + stringResource(R.string.sentence_end) }, used, stringResource(R.string.ramadan_local)).joinToString(" "), Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = side,
            )
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        when {
            state is RamadanState.Running && fast != null -> { FastDoor(state, now, today, c, fast); rests(TextAlign.Center) }
            state is RamadanState.Coming -> ComingDoor(state, c)
            else -> words(state).let { (title, text) ->
                Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall)
                Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (settings == null) Group {
            LineItem(stringResource(R.string.prayer_set_place), text = stringResource(R.string.prayer_place_needed), icon = R.drawable.ic_place, onClick = onPrayer)
        } else if (fast == null) Notice(null, stringResource(R.string.prayer_unavailable), icon = R.drawable.ic_info)
        if (running) Group {
            RowLine()
            LineItem(stringResource(R.string.ramadan_write_fast), text = stringResource(R.string.ramadan_only_you), icon = R.drawable.ic_check, onClick = onFasting)
            RowLine()
            LineItem(stringResource(R.string.ramadan_timetable), icon = R.drawable.ic_calendar, onClick = { whole = !whole })
            if (!whole) RowLine()
        }
    }

    val days = remember(calendar, state.month) { calendar.days(state.month) }.orEmpty()
    if (settings != null && days.isNotEmpty() && (!running || whole)) Group(
        stringResource(R.string.ramadan_timetable), action = stringResource(if (whole) R.string.more_less else R.string.more_all) to { whole = !whole },
    ) {
        var open by rememberSaveable { mutableStateOf(-1) }
        val all = remember(c, days) { days.map { PrayerTimes.on(it, settings) } }
        days.take(if (whole) days.size else 3).forEachIndexed { i, d ->
            if (i > 0) RowLine()
            DayRow(i + 1, d, all[i], c, d == today, open == i) { open = if (open == i) -1 else i }
        }
        Column(Modifier.padding(horizontal = Space.inside).padding(top = 8.dp), Arrangement.spacedBy(6.dp)) {
            Text(stringResource(R.string.ramadan_timetable_text), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (!running) rests(TextAlign.Start)
        }
    }

    var care by remember { mutableStateOf(false) }
    Group(stringResource(R.string.ramadan_care)) {
        LineItem(stringResource(R.string.ramadan_care_suhoor), value = stringResource(R.string.ramadan_minutes, localNumber(c.suhoorBefore)), onClick = { care = true })
        RowLine()
        LineItem(stringResource(R.string.ramadan_care_iftar), value = stringResource(R.string.ramadan_minutes, localNumber(c.iftarAfter)), onClick = { care = true })
        Spacer(Modifier.height(10.dp))
        RowLine()
        LineItem(stringResource(R.string.reminders_title), text = stringResource(R.string.ramadan_reminders), icon = R.drawable.ic_bell, onClick = onReminders)
        if (!running) RowLine()
        if (!running) LineItem(stringResource(R.string.fasting_title), text = stringResource(R.string.fasting_entry), icon = R.drawable.ic_today, onClick = onFasting)
        RowLine()
        LineItem(stringResource(R.string.ramadan_first_day), text = localDay(state.first) + ", " + sourceText(calendar, state.month), icon = R.drawable.ic_calendar, onClick = onCalendar)
    }
    if (care) DetailSheet({ care = false }) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
            SheetTitle(stringResource(R.string.ramadan_care), stringResource(R.string.ramadan_care_text))
            val zone = c.zone
            AdjustRow(
                stringResource(R.string.ramadan_care_suhoor), c.suhoorBefore, FastTimes.CARE,
                fast?.let { stringResource(R.string.ramadan_care_suhoor_now, localTime(it.fajr.atZone(zone).toLocalTime()), localTime(it.suhoorEnds.atZone(zone).toLocalTime())) }, false,
            ) { change { app.prayerPrefs.setSuhoorBefore(it) } }
            RowLine()
            AdjustRow(
                stringResource(R.string.ramadan_care_iftar), c.iftarAfter, FastTimes.CARE,
                fast?.let { stringResource(R.string.ramadan_care_iftar_now, localTime(it.maghrib.atZone(zone).toLocalTime()), localTime(it.iftar.atZone(zone).toLocalTime())) }, false,
            ) { change { app.prayerPrefs.setIftarAfter(it) } }
        }
    }
}

/** One day of the timetable. The two times of the fast are always seen; a touch opens the others. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DayRow(number: Int, date: LocalDate, times: Map<Prayer, Instant>?, c: PrayerChoices, isToday: Boolean, open: Boolean, onTouch: () -> Unit) {
    val fast = times?.let { FastTimes.of(it, c.suhoorBefore, c.iftarAfter) }
    val colors = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxWidth().then(if (isToday) Modifier.background(colors.secondaryContainer) else Modifier)
            .clickable(role = Role.Button, onClickLabel = stringResource(R.string.ramadan_all_times), onClick = onTouch)
            .semantics(mergeDescendants = true) {}.heightIn(min = 64.dp).padding(horizontal = Space.inside, vertical = 10.dp),
        Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
    ) {
        FlowRow(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, itemVerticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.widthIn(min = 120.dp)) {
                Text(stringResource(R.string.ramadan_day, localNumber(number)) + if (isToday) ", " + stringResource(R.string.tab_today) else "", style = MaterialTheme.typography.rowName.snug())
                Text(localDay(date), style = MaterialTheme.typography.bodySmall.snug(), color = colors.onSurfaceVariant)
            }
            if (fast != null) FlowRow(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                ShortTimeOf(stringResource(R.string.ramadan_suhoor_ends), fast.suhoorEnds, c.zone)
                ShortTimeOf(stringResource(R.string.ramadan_iftar), fast.iftar, c.zone)
            }
        }
        if (times == null) Text(stringResource(R.string.prayer_unavailable), style = MaterialTheme.typography.bodySmall)
        else if (open) FlowRow(Modifier.padding(top = 4.dp), Arrangement.spacedBy(20.dp), Arrangement.spacedBy(6.dp)) {
            times.forEach { (p, at) -> TimeOf(stringResource(nameOf(p)), at, c.zone) }
        }
    }
}

@Composable
private fun ShortTimeOf(name: String, at: Instant, zone: ZoneId) = Column {
    Text(name, style = MaterialTheme.typography.bodySmall.snug(), color = MaterialTheme.colorScheme.onSurfaceVariant)
    Text(shortTime(at.atZone(zone).toLocalTime()), style = MaterialTheme.typography.labelLarge.snug())
}
