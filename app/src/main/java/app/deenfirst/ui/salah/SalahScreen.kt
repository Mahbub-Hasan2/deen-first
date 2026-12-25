// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.salah

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.deenfirst.DeenFirstApp
import app.deenfirst.R
import app.deenfirst.domain.Prayer
import app.deenfirst.domain.PrayerTimes
import app.deenfirst.domain.Salah
import app.deenfirst.domain.SalahMark
import app.deenfirst.domain.SalahMarks
import app.deenfirst.domain.SalahPeriod
import app.deenfirst.domain.SalahState
import app.deenfirst.domain.SalahSummary
import app.deenfirst.ui.SwitchRow
import app.deenfirst.ui.components.Bar
import app.deenfirst.ui.components.Chips
import app.deenfirst.ui.components.Group
import app.deenfirst.ui.components.IconAction
import app.deenfirst.ui.components.LineItem
import app.deenfirst.ui.components.Note
import app.deenfirst.ui.components.RowLine
import app.deenfirst.ui.localDate
import app.deenfirst.ui.localDay
import app.deenfirst.ui.localTime
import app.deenfirst.ui.prayer.nameOf
import app.deenfirst.ui.quran.localNumber
import app.deenfirst.ui.screens.SubScreen
import app.deenfirst.ui.theme.Space
import app.deenfirst.ui.theme.tight
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.launch

private const val MONTHS_BACK = 24
private const val WEEKS = 8
private const val MONTHS = 6

/**
 * A private journal of the five prayers: a day to write in, a calendar to look back, and what was recorded.
 * It shows no percentages, no streaks and nothing that is missing (C11).
 */
@Composable
fun SalahScreen(app: DeenFirstApp, onBack: () -> Unit) {
    val choices by app.prayerPrefs.choices.collectAsStateWithLifecycle(null)
    val onToday by app.settings.salahOnToday.collectAsStateWithLifecycle(true)
    val scope = rememberCoroutineScope()
    val scroll = rememberScrollState()
    SubScreen(stringResource(R.string.salah_title), onBack, scroll) {
        val c = choices ?: return@SubScreen
        val today = rememberSalahDay(c)
        val first = YearMonth.from(today).minusMonths(MONTHS_BACK.toLong()).atDay(1)
        val marks by remember(first) { app.salah.since(first) }.collectAsStateWithLifecycle(emptyMap())
        // Kept as "days back", so that the page moves on by itself when a new day begins.
        var back by rememberSaveable { mutableIntStateOf(0) }
        val day = today.minusDays(back.toLong())
        val mark = rememberMarking(app, day, marks[day].orEmpty())
        // The times belong to the place chosen now; for other days nobody knows where the user was.
        val times = remember(c, day) { if (day == today) c.toSettings()?.let { PrayerTimes.on(day, it) } else null }

        DayCard(day, today, day > first, marks[day].orEmpty(), { p -> times?.get(p)?.atZone(c.zone)?.toLocalTime() }, { back -= it }, mark)
        if (day == today && LocalDate.now(c.zone) != today) Note(stringResource(R.string.salah_before_fajr))
        SalahCalendar(marks, today, day) { d ->
            back = ChronoUnit.DAYS.between(d, today).toInt()
            scope.launch { scroll.animateScrollTo(0) }
        }
        SummaryCard(marks, today)
        Group {
            SwitchRow(stringResource(R.string.salah_on_today), onToday) { scope.launch { app.settings.setSalahOnToday(it) } }
            Note(stringResource(R.string.salah_private))
        }
    }
}

@Composable
private fun DayCard(
    day: LocalDate, today: LocalDate, more: Boolean, marks: Map<Prayer, SalahMark>, timeOf: (Prayer) -> LocalTime?,
    onMove: (Int) -> Unit, onMark: (Prayer) -> Unit,
) {
    val c = MaterialTheme.colorScheme
    val large = LocalDensity.current.fontScale > 1.3f
    Group {
        Row(Modifier.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconAction(R.drawable.ic_backward, stringResource(R.string.previous), { onMove(-1) }, enabled = more)
            Column(Modifier.weight(1f).semantics(mergeDescendants = true) { heading() }, tight(), Alignment.CenterHorizontally) {
                Text(if (day == today) stringResource(R.string.salah_today) else localDay(day), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                Text(if (day == today) localDay(day) else day.year.let { localNumber(it) }, style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant)
            }
            IconAction(R.drawable.ic_forward, stringResource(R.string.next), { onMove(1) }, enabled = day < today)
        }
        Column(Modifier.padding(horizontal = Space.inside).padding(top = 4.dp, bottom = 10.dp), Arrangement.spacedBy(6.dp)) {
            Bar(marks.size / 5f, height = 6.dp)
            Text(
                if (marks.size == 5) stringResource(R.string.salah_all)
                else stringResource(R.string.salah_count, localNumber(marks.size)) + "\n" + stringResource(R.string.salah_left, localNumber(5 - marks.size)),
                style = MaterialTheme.typography.bodyMedium, color = c.onSurfaceVariant,
            )
        }
        Salah.PRAYERS.forEach { p ->
            RowLine()
            val time = timeOf(p)?.let { localTime(it) }
            Row(
                Modifier.fillMaxWidth().markable(p, marks[p], onMark = onMark).heightIn(min = 60.dp).padding(horizontal = Space.inside, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MarkCircle(marks[p]?.state)
                Column(Modifier.weight(1f).padding(horizontal = 16.dp), tight()) {
                    Text(stringResource(nameOf(p)), style = MaterialTheme.typography.titleMedium)
                    if (time != null && large) Text(time, style = MaterialTheme.typography.bodyMedium, color = c.onSurfaceVariant)
                    Text(markText(marks[p]), style = MaterialTheme.typography.bodyMedium, color = if (marks[p] == null) c.onSurfaceVariant else c.primary)
                }
                if (time != null && !large) Text(time, style = MaterialTheme.typography.bodyMedium, color = c.onSurfaceVariant)
            }
        }
        RowLine()
        Note(stringResource(R.string.salah_hint))
    }
}

/** How a day looks in the calendar, for all prayers together or for one of them. */
private enum class Look { FULL, PALE, OPEN }

/** One month of marks. With one prayer chosen it is the history of that prayer. */
@Composable
private fun SalahCalendar(marks: SalahMarks, today: LocalDate, chosen: LocalDate, onDay: (LocalDate) -> Unit) {
    var back by rememberSaveable { mutableIntStateOf(0) }
    var only by rememberSaveable { mutableStateOf<Prayer?>(null) }
    val month = YearMonth.from(today).minusMonths(back.toLong())
    val locale = LocalConfiguration.current.locales[0]
    Group(stringResource(R.string.salah_history)) {
        Chips(listOf<Pair<Prayer?, String>>(null to stringResource(R.string.salah_all_prayers)) + Salah.PRAYERS.map { it to stringResource(nameOf(it)) }, only) { only = it }
        Column(Modifier.padding(horizontal = 12.dp, vertical = 4.dp), Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconAction(R.drawable.ic_backward, stringResource(R.string.previous), { back++ }, enabled = back < MONTHS_BACK)
                Text(
                    month.month.getDisplayName(TextStyle.FULL_STANDALONE, locale) + " " + localNumber(month.year),
                    Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium,
                )
                IconAction(R.drawable.ic_forward, stringResource(R.string.next), { back-- }, enabled = back > 0)
            }
            Row {
                (0L..6L).forEach { i ->
                    Text(
                        DayOfWeek.SATURDAY.plus(i).getDisplayName(TextStyle.NARROW_STANDALONE, locale), Modifier.weight(1f).clearAndSetSemantics {},
                        textAlign = TextAlign.Center, style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
            val blanks = (month.atDay(1).dayOfWeek.value - DayOfWeek.SATURDAY.value + 7) % 7
            (List(blanks) { null } + (1..month.lengthOfMonth()).map { month.atDay(it) }).chunked(7).forEach { week ->
                Row {
                    week.forEach { d -> if (d == null) Box(Modifier.weight(1f)) else DayCell(d, marks[d].orEmpty(), only, d == today, d == chosen, Salah.canMark(d, today), Modifier.weight(1f)) { onDay(d) } }
                    repeat(7 - week.size) { Box(Modifier.weight(1f)) }
                }
            }
            FlowRow(Modifier.padding(start = 8.dp, top = 6.dp, bottom = 8.dp), Arrangement.spacedBy(16.dp)) {
                val names = if (only == null) listOf(Look.FULL to R.string.salah_five, Look.PALE to R.string.salah_any) else listOf(Look.FULL to R.string.salah_done, Look.PALE to R.string.salah_late)
                (names + (Look.OPEN to R.string.salah_none)).forEach { (look, name) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(12.dp).look(look, legend = true))
                        Text(stringResource(name), Modifier.padding(start = 6.dp), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun Modifier.look(look: Look, legend: Boolean = false): Modifier {
    val c = MaterialTheme.colorScheme
    return clip(CircleShape).then(
        when (look) {
            Look.FULL -> Modifier.background(c.primary)
            Look.PALE -> Modifier.background(c.primary.copy(alpha = 0.3f))
            Look.OPEN -> if (legend) Modifier.border(1.dp, c.outline, CircleShape) else Modifier
        },
    )
}

@Composable
private fun DayCell(
    date: LocalDate, marks: Map<Prayer, SalahMark>, only: Prayer?, isToday: Boolean, chosen: Boolean, canOpen: Boolean, modifier: Modifier, onOpen: () -> Unit,
) {
    val c = MaterialTheme.colorScheme
    val look = when {
        only != null -> when (marks[only]?.state) { null -> Look.OPEN; SalahState.LATE -> Look.PALE; else -> Look.FULL }
        marks.size == 5 -> Look.FULL
        marks.isNotEmpty() -> Look.PALE
        else -> Look.OPEN
    }
    val said = if (only != null) markText(marks[only]) else stringResource(R.string.salah_count, localNumber(marks.size))
    val label = listOfNotNull(if (isToday) stringResource(R.string.tab_today) else null, localDate(date), said.takeIf { canOpen }).joinToString(", ")
    val ring = if (chosen) Modifier.border(2.dp, c.primary, CircleShape).padding(3.dp) else Modifier
    Box(
        modifier.aspectRatio(1f).clip(CircleShape).then(if (canOpen) Modifier.selectable(chosen, role = Role.Button, onClick = onOpen) else Modifier)
            .clearAndSetSemantics {
                contentDescription = label
                if (canOpen) { selected = chosen; role = Role.Button; onClick { onOpen(); true } }
            }.padding(2.dp).then(ring).look(look),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            localNumber(date.dayOfMonth), softWrap = false, overflow = TextOverflow.Visible, style = MaterialTheme.typography.bodyMedium, fontWeight = if (isToday) FontWeight.Bold else null,
            color = when { look == Look.FULL -> c.onPrimary; !canOpen -> c.outline; else -> c.onSurface },
        )
    }
}

/** Weeks or months beside each other, and in words what was recorded in the chosen one. */
@Composable
private fun SummaryCard(marks: SalahMarks, today: LocalDate) {
    var months by rememberSaveable { mutableStateOf(false) }
    val periods = remember(months, today) { if (months) SalahPeriod.months(MONTHS, today) else SalahPeriod.weeks(WEEKS, today) }
    var chosen by rememberSaveable(months) { mutableIntStateOf(periods.lastIndex) }
    val all = remember(marks, periods) { periods.map { SalahSummary.of(marks, it) } }
    val s = all[chosen]
    val c = MaterialTheme.colorScheme
    val locale = LocalConfiguration.current.locales[0]
    Group(stringResource(R.string.salah_summary)) {
        Chips(listOf(false to stringResource(R.string.salah_weeks), true to stringResource(R.string.salah_months)), months) { months = it }
        val max = all.maxOf { it.recorded }.coerceAtLeast(1)
        Row(Modifier.fillMaxWidth().padding(horizontal = Space.inside).padding(top = 10.dp)) {
            all.forEachIndexed { i, one ->
                val p = periods[i]
                val label = stringResource(R.string.salah_period, localDate(p.from), localDate(p.to)) + ": " + stringResource(R.string.salah_recorded) + " " + localNumber(one.recorded)
                Column(
                    Modifier.weight(1f).clip(MaterialTheme.shapes.small).selectable(i == chosen, role = Role.Tab) { chosen = i }
                        .clearAndSetSemantics { contentDescription = label; selected = i == chosen; role = Role.Tab; onClick { chosen = i; true } },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(Modifier.height(80.dp), contentAlignment = Alignment.BottomCenter) {
                        if (one.recorded > 0) Box(
                            Modifier.width(22.dp).height((80f * one.recorded / max).coerceAtLeast(4f).dp).clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                .background(if (i == chosen) c.primary else c.primary.copy(alpha = 0.4f)),
                        )
                    }
                    HorizontalDivider(color = c.outlineVariant)
                    Text(
                        if (months) p.from.month.getDisplayName(TextStyle.SHORT_STANDALONE, locale) else localNumber(p.from.dayOfMonth),
                        Modifier.padding(vertical = 8.dp), style = MaterialTheme.typography.labelMedium, maxLines = 1,
                        fontWeight = if (i == chosen) FontWeight.Bold else null,
                    )
                }
            }
        }
        Text(
            stringResource(R.string.salah_period, localDate(periods[chosen].from), localDate(periods[chosen].to)),
            Modifier.padding(horizontal = Space.inside, vertical = 4.dp), style = MaterialTheme.typography.titleSmall,
        )
        LineItem(stringResource(R.string.salah_recorded), value = localNumber(s.recorded))
        listOf(
            R.string.salah_on_time to s.onTime, R.string.salah_late to s.late, R.string.salah_untimed to s.untimed,
            R.string.salah_jamaah to s.jamaah, R.string.salah_alone to s.alone,
        ).filter { it.second > 0 }.forEach { (name, n) -> Count(stringResource(name), n) }
        if (s.recorded > 0) {
            RowLine()
            Salah.PRAYERS.forEach { p -> Count(stringResource(nameOf(p)), s.perPrayer[p] ?: 0) }
        }
        Note(stringResource(R.string.salah_honest))
    }
}

@Composable
private fun Count(name: String, n: Int) = Row(Modifier.fillMaxWidth().padding(horizontal = Space.inside, vertical = 6.dp).semantics(mergeDescendants = true) {}) {
    Text(name, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
    Text(localNumber(n), style = MaterialTheme.typography.bodyMedium)
}
