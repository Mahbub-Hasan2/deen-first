// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.ramadan

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.deenfirst.DeenFirstApp
import app.deenfirst.R
import app.deenfirst.data.PrayerChoices
import app.deenfirst.domain.FastTimes
import app.deenfirst.domain.HijriCalendar
import app.deenfirst.domain.NextFastTime
import app.deenfirst.domain.Prayer
import app.deenfirst.domain.PrayerTimes
import app.deenfirst.domain.RamadanState
import app.deenfirst.ui.AdjustRow
import app.deenfirst.ui.calendar.sourceText
import app.deenfirst.ui.components.Group
import app.deenfirst.ui.components.LineItem
import app.deenfirst.ui.components.Note
import app.deenfirst.ui.components.Notice
import app.deenfirst.ui.components.RowLine
import app.deenfirst.ui.localDay
import app.deenfirst.ui.localTime
import app.deenfirst.ui.prayer.OtherClockNote
import app.deenfirst.ui.prayer.leftText
import app.deenfirst.ui.prayer.nameOf
import app.deenfirst.ui.prayer.rememberNow
import app.deenfirst.ui.quran.localNumber
import app.deenfirst.ui.screens.SubScreen
import app.deenfirst.ui.theme.Palette
import app.deenfirst.ui.theme.Space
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
internal fun RamadanState.onToday() = this !is RamadanState.Coming || days <= 60

/** Ramadan on Today while it lasts: what comes next, and the times of the fast. */
@Composable
fun RamadanToday(calendar: HijriCalendar, choices: PrayerChoices?, modifier: Modifier, onOpen: () -> Unit) {
    if (choices == null) return
    val now = rememberNow()
    val today = now.atZone(choices.zone).toLocalDate()
    val state = remember(today, calendar) { RamadanState.on(today, calendar) } as? RamadanState.Running ?: return
    val fast = remember(choices, today) { choices.fastOn(today) } ?: return Group(modifier = modifier) { RamadanRow(calendar, choices, onOpen) }
    Surface(modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.primaryContainer) {
        Column(Modifier.clickable(role = Role.Button, onClick = onOpen).semantics(mergeDescendants = true) {}.padding(horizontal = Space.inside, vertical = 14.dp), Arrangement.spacedBy(8.dp)) {
            FastPanel(state, now, today, choices, fast)
        }
    }
}

/** The same before and after it, and without a place: one quiet row. */
@Composable
fun RamadanRow(calendar: HijriCalendar, choices: PrayerChoices?, onOpen: () -> Unit) {
    if (choices == null) return
    val today = rememberNow().atZone(choices.zone).toLocalDate()
    val state = remember(today, calendar) { RamadanState.on(today, calendar) }?.takeIf { it.onToday() } ?: return
    val (title, text) = words(state)
    LineItem(title, text = listOfNotNull(firstSuhoor(state, choices), text).joinToString("\n"), icon = R.drawable.ic_calendar, onClick = onOpen)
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

@Composable
fun RamadanScreen(app: DeenFirstApp, onBack: () -> Unit, onPrayer: () -> Unit, onCalendar: () -> Unit, onFasting: () -> Unit, onReminders: () -> Unit) {
    val hijri by app.settings.hijri.collectAsStateWithLifecycle(null)
    val choices by app.prayerPrefs.choices.collectAsStateWithLifecycle(null)
    val scope = rememberCoroutineScope()
    fun change(block: suspend () -> Unit) { scope.launch { block(); app.reminders.reschedule() } }
    SubScreen(stringResource(R.string.ramadan_title), onBack) {
        val calendar = hijri ?: return@SubScreen
        val c = choices ?: return@SubScreen
        val now = rememberNow()
        val today = now.atZone(c.zone).toLocalDate()
        val state = remember(today, calendar) { RamadanState.on(today, calendar) } ?: return@SubScreen
        val fast = remember(c, today) { c.fastOn(today) }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.primaryContainer) {
                Column(Modifier.padding(horizontal = Space.inside, vertical = 18.dp), Arrangement.spacedBy(10.dp)) {
                    if (state is RamadanState.Running && fast != null) FastPanel(state, now, today, c, fast)
                    else words(state).let { (title, text) ->
                        Text(title, style = MaterialTheme.typography.headlineSmall)
                        firstSuhoor(state, c)?.let { Text(it, style = MaterialTheme.typography.titleMedium, color = Palette.Glow) }
                        Text(text, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
            Column(Modifier.padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                c.placeName?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                OtherClockNote(c)
                if (c.toSettings() != null) Text(stringResource(R.string.prayer_used, stringResource(nameOf(c.method)), stringResource(nameOf(c.asr))), style = MaterialTheme.typography.bodyMedium)
                Text(stringResource(R.string.ramadan_local), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (c.toSettings() == null) Group {
                LineItem(stringResource(R.string.prayer_set_place), text = stringResource(R.string.prayer_place_needed), icon = R.drawable.ic_place, onClick = onPrayer)
            } else if (fast == null) Notice(null, stringResource(R.string.prayer_unavailable), icon = R.drawable.ic_info)
        }

        Group {
            LineItem(stringResource(R.string.ramadan_first_day), text = localDay(state.first) + ", " + sourceText(calendar, state.month), icon = R.drawable.ic_calendar, onClick = onCalendar)
            RowLine()
            LineItem(stringResource(R.string.fasting_title), text = stringResource(R.string.fasting_entry), icon = R.drawable.ic_today, onClick = onFasting)
            RowLine()
            LineItem(stringResource(R.string.reminders_title), text = stringResource(R.string.ramadan_reminders), icon = R.drawable.ic_bell, onClick = onReminders)
        }

        Group(stringResource(R.string.ramadan_care)) {
            Note(stringResource(R.string.ramadan_care_text), color = MaterialTheme.colorScheme.onSurface)
            val zone = c.zone
            AdjustRow(
                stringResource(R.string.ramadan_care_suhoor), c.suhoorBefore, FastTimes.CARE,
                fast?.let { stringResource(R.string.ramadan_care_suhoor_now, localTime(it.fajr.atZone(zone).toLocalTime()), localTime(it.suhoorEnds.atZone(zone).toLocalTime())) }, false,
            ) { change { app.prayerPrefs.setSuhoorBefore(it) } }
            AdjustRow(
                stringResource(R.string.ramadan_care_iftar), c.iftarAfter, FastTimes.CARE,
                fast?.let { stringResource(R.string.ramadan_care_iftar_now, localTime(it.maghrib.atZone(zone).toLocalTime()), localTime(it.iftar.atZone(zone).toLocalTime())) }, false,
            ) { change { app.prayerPrefs.setIftarAfter(it) } }
        }

        val settings = c.toSettings()
        val days = remember(calendar, state.month) { calendar.days(state.month) }.orEmpty()
        if (settings != null && days.isNotEmpty()) Group(stringResource(R.string.ramadan_timetable)) {
            Note(stringResource(R.string.ramadan_timetable_text))
            var open by rememberSaveable { mutableStateOf(-1) }
            val all = remember(c, days) { days.map { PrayerTimes.on(it, settings) } }
            days.forEachIndexed { i, d ->
                if (i > 0) RowLine()
                DayRow(i + 1, d, all[i], c, d == today, open == i) { open = if (open == i) -1 else i }
            }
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
            .semantics(mergeDescendants = true) {}.heightIn(min = 56.dp).padding(horizontal = Space.inside, vertical = 8.dp),
        Arrangement.spacedBy(4.dp),
    ) {
        FlowRow(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, itemVerticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.widthIn(min = 120.dp), tight()) {
                Text(stringResource(R.string.ramadan_day, localNumber(number)) + if (isToday) ", " + stringResource(R.string.tab_today) else "", style = MaterialTheme.typography.bodyLarge)
                Text(localDay(date), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            }
            if (fast != null) FlowRow(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                TimeOf(stringResource(R.string.ramadan_suhoor_ends), fast.suhoorEnds, c.zone)
                TimeOf(stringResource(R.string.ramadan_iftar), fast.iftar, c.zone)
            }
        }
        if (times == null) Text(stringResource(R.string.prayer_unavailable), style = MaterialTheme.typography.bodySmall)
        else if (open) FlowRow(Modifier.padding(top = 4.dp), Arrangement.spacedBy(20.dp), Arrangement.spacedBy(6.dp)) {
            times.forEach { (p, at) -> TimeOf(stringResource(nameOf(p)), at, c.zone) }
        }
    }
}
