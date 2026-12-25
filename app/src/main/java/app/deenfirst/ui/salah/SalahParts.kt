// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.salah

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.deenfirst.DeenFirstApp
import app.deenfirst.R
import app.deenfirst.data.PrayerChoices
import app.deenfirst.domain.Prayer
import app.deenfirst.domain.PrayerState
import app.deenfirst.domain.PrayerTimes
import app.deenfirst.domain.Salah
import app.deenfirst.domain.SalahCompany
import app.deenfirst.domain.SalahMark
import app.deenfirst.domain.SalahState
import app.deenfirst.ui.ChoiceRow
import app.deenfirst.ui.components.Chips
import app.deenfirst.ui.components.RowLine
import app.deenfirst.ui.localDay
import app.deenfirst.ui.localTime
import app.deenfirst.ui.prayer.nameOf
import app.deenfirst.ui.prayer.rememberNow
import app.deenfirst.ui.quran.localNumber
import app.deenfirst.ui.shortTime
import app.deenfirst.ui.theme.Space
import app.deenfirst.ui.theme.tight
import app.deenfirst.ui.today.rememberTap
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.launch

@StringRes
internal fun nameOf(s: SalahState?): Int = when (s) {
    SalahState.DONE -> R.string.salah_done
    SalahState.ON_TIME -> R.string.salah_on_time
    SalahState.LATE -> R.string.salah_late
    null -> R.string.salah_none
}

@StringRes
internal fun nameOf(c: SalahCompany): Int = if (c == SalahCompany.JAMAAH) R.string.salah_jamaah else R.string.salah_alone

@Composable
internal fun markText(mark: SalahMark?): String =
    listOfNotNull(stringResource(nameOf(mark?.state)), mark?.company?.let { stringResource(nameOf(it)) }).joinToString(", ")

/** The day whose prayers are being prayed now, on the clock of the chosen place. */
@Composable
fun rememberSalahDay(choices: PrayerChoices?): LocalDate {
    val now = rememberNow()
    return remember(now, choices) { Salah.day(now, choices?.zone ?: ZoneId.systemDefault(), choices?.toSettings()) }
}

/**
 * Marks prayers of [day]. The first touch says "prayed" and nothing more. A prayer that is already marked opens its
 * sheet instead, so that a second touch by accident takes nothing away.
 */
@Composable
internal fun rememberMarking(app: DeenFirstApp, day: LocalDate, marks: Map<Prayer, SalahMark>): (Prayer) -> Unit {
    val scope = rememberCoroutineScope()
    val tap = rememberTap(app)
    var open by remember(day) { mutableStateOf<Prayer?>(null) }
    open?.let { p ->
        MarkSheet(day, p, marks[p], { open = null }) { mark -> scope.launch { app.salah.set(day, p, mark) } }
    }
    return { p ->
        if (marks[p] != null) open = p
        else { tap(); scope.launch { app.salah.set(day, p, SalahMark(SalahState.DONE)) } }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MarkSheet(day: LocalDate, prayer: Prayer, mark: SalahMark?, onDismiss: () -> Unit, onChange: (SalahMark?) -> Unit) {
    ModalBottomSheet(onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = MaterialTheme.colorScheme.surfaceContainerHigh) {
        MarkChoices(day, prayer, mark, onChange)
    }
}

@Composable
internal fun MarkChoices(day: LocalDate, prayer: Prayer, mark: SalahMark?, onChange: (SalahMark?) -> Unit) {
    Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 20.dp)) {
        Column(Modifier.padding(horizontal = Space.inside).padding(bottom = 8.dp), tight()) {
            Text(stringResource(nameOf(prayer)), Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
            Text(localDay(day), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Column(Modifier.selectableGroup()) {
            (SalahState.entries + null).forEach { s ->
                ChoiceRow(stringResource(nameOf(s)), mark?.state == s) { onChange(s?.let { SalahMark(it, mark?.company) }) }
            }
        }
        if (mark != null) {
            Text(
                stringResource(R.string.salah_company), Modifier.padding(horizontal = Space.inside).padding(top = 12.dp, bottom = 4.dp),
                style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            // Touching the chosen one again takes it back.
            Chips(SalahCompany.entries.map { it to stringResource(nameOf(it)) }, mark.company) { onChange(mark.copy(company = it.takeIf { c -> c != mark.company })) }
        }
    }
}

/** An open ring: nothing is written. Full with a check: prayed. A pale ground with a check: prayed late. */
@Composable
internal fun MarkCircle(state: SalahState?, size: Dp = 36.dp, edge: Color = MaterialTheme.colorScheme.outline) {
    val c = MaterialTheme.colorScheme
    val look = when (state) {
        null -> Modifier.border(2.dp, edge, CircleShape)
        SalahState.LATE -> Modifier.background(c.secondaryContainer, CircleShape).border(2.dp, c.primary, CircleShape)
        else -> Modifier.background(c.primary, CircleShape)
    }
    Box(Modifier.size(size).then(look), contentAlignment = Alignment.Center) {
        if (state != null) Icon(painterResource(R.drawable.ic_check), null, Modifier.size(size * 0.6f), tint = if (state == SalahState.LATE) c.primary else c.onPrimary)
    }
}

/** What TalkBack says about one prayer and what touching it does. */
@Composable
internal fun Modifier.markable(prayer: Prayer, mark: SalahMark?, about: String? = null, onMark: (Prayer) -> Unit): Modifier {
    val name = listOfNotNull(stringResource(nameOf(prayer)), about).joinToString(", ")
    val state = markText(mark)
    val action = stringResource(if (mark == null) R.string.salah_mark else R.string.salah_change)
    return clickable { onMark(prayer) }.clearAndSetSemantics {
        contentDescription = name
        stateDescription = state
        role = Role.Button
        onClick(action) { onMark(prayer); true }
    }
}

/** The user's own marks for the prayers on Today. */
class DayMarks(val marks: Map<Prayer, SalahMark>, val onOpen: () -> Unit, val onMark: (Prayer) -> Unit)

/**
 * The five prayers of [day] in one place on Today: the time of each, and what the user has noted. One of the two can be
 * missing: the times without a place, the notes when they are switched off for this page.
 */
@Composable
fun DayPrayers(day: LocalDate, choices: PrayerChoices?, record: DayMarks?, modifier: Modifier = Modifier, onTimes: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    val now = rememberNow()
    val zone = choices?.zone ?: ZoneId.systemDefault()
    val times = remember(choices, day) { choices?.toSettings()?.let { PrayerTimes.on(day, it) } }
    val states = remember(times, now) { times?.let { PrayerState.of(now, it) }.orEmpty() }
    val here = now.atZone(zone).toLocalDate() == day
    Column(modifier.fillMaxWidth().clip(MaterialTheme.shapes.large).background(c.surfaceContainerLow)) {
        if (record != null) DoorRow(stringResource(R.string.salah_open), record.onOpen) {
            FlowRow(Modifier.weight(1f).padding(end = 4.dp), Arrangement.SpaceBetween, itemVerticalAlignment = Alignment.CenterVertically) {
                // Between midnight and Fajr these are still the prayers of the evening before.
                Text(if (here) stringResource(R.string.salah_today) else localDay(day), Modifier.padding(end = 12.dp), style = type.titleMedium)
                val count = record.marks.size
                Text(
                    if (count == Salah.PRAYERS.size) stringResource(R.string.salah_all) else stringResource(R.string.salah_count, localNumber(count)),
                    style = type.bodySmall, color = if (count == Salah.PRAYERS.size) c.primary else c.onSurfaceVariant,
                )
            }
        }
        val large = LocalDensity.current.fontScale > 1.3f
        val each: @Composable (Prayer, Modifier) -> Unit = { p, room ->
            val at = times?.get(p)?.atZone(zone)?.toLocalTime()
            val next = states[p] == PrayerState.NEXT
            val said = when (states[p]) {
                PrayerState.PASSED -> stringResource(R.string.prayer_passed)
                PrayerState.NOW -> stringResource(R.string.prayer_now)
                PrayerState.NEXT -> stringResource(R.string.prayer_next_state)
                else -> null
            }
            val about = listOfNotNull(at?.let { localTime(it) }, said).joinToString(", ").ifEmpty { null }
            val name = stringResource(nameOf(p))
            val touch = if (record != null) Modifier.markable(p, record.marks[p], about, record.onMark)
            else Modifier.clearAndSetSemantics { contentDescription = listOfNotNull(name, about).joinToString(", ") }
            // The next one stands on its own ground; the present one is written stronger.
            val look = room.clip(MaterialTheme.shapes.medium).then(if (next) Modifier.background(c.secondaryContainer) else Modifier).then(touch)
            val weight = if (next || states[p] == PrayerState.NOW) FontWeight.Bold else null
            if (large) Row(look.heightIn(min = 52.dp).padding(horizontal = 12.dp), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
                if (record != null) MarkCircle(record.marks[p]?.state, 32.dp, if (next) c.primary else c.outline)
                Text(name, Modifier.weight(1f), style = type.bodyLarge, fontWeight = weight)
                if (at != null) Text(shortTime(at), style = type.bodyLarge, fontWeight = weight)
            } else Column(look.padding(vertical = 8.dp), Arrangement.spacedBy(4.dp), Alignment.CenterHorizontally) {
                Text(name, style = type.labelMedium, fontWeight = weight, maxLines = 1)
                if (record != null) MarkCircle(record.marks[p]?.state, edge = if (next) c.primary else c.outline)
                if (at != null) Text(shortTime(at), style = type.labelLarge, fontWeight = weight, maxLines = 1)
            }
        }
        val room = Modifier.fillMaxWidth().padding(horizontal = 8.dp).padding(top = if (record == null) 8.dp else 0.dp, bottom = 8.dp)
        if (large) Column(room) { Salah.PRAYERS.forEach { each(it, Modifier.fillMaxWidth()) } }
        else Row(room) { Salah.PRAYERS.forEach { each(it, Modifier.weight(1f)) } }
        if (times != null && choices != null) {
            RowLine()
            // What the times rest on, and the way to all of them.
            DoorRow(stringResource(R.string.today_timetable), onTimes) {
                Text(stringResource(R.string.today_calculated, stringResource(nameOf(choices.method))), Modifier.weight(1f).padding(end = 4.dp), style = type.bodySmall, color = c.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun DoorRow(label: String, onOpen: () -> Unit, content: @Composable RowScope.() -> Unit) = Row(
    Modifier.fillMaxWidth().clickable(onClickLabel = label, role = Role.Button, onClick = onOpen).heightIn(min = 48.dp).padding(start = Space.inside, end = 16.dp, top = 6.dp, bottom = 6.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    content()
    Icon(painterResource(R.drawable.ic_forward), null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
}
