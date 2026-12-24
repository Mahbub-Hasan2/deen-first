// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.progress

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.deenfirst.DeenFirstApp
import app.deenfirst.R
import app.deenfirst.content.QuranIndex
import app.deenfirst.data.OpenReason
import app.deenfirst.domain.DailyGoalMath
import app.deenfirst.domain.Day
import app.deenfirst.domain.DayState
import app.deenfirst.domain.DayStates
import app.deenfirst.domain.GoalProgress
import app.deenfirst.domain.QuranGoal
import app.deenfirst.ui.components.Group
import app.deenfirst.ui.components.IconAction
import app.deenfirst.ui.components.LineItem
import app.deenfirst.ui.components.Note
import app.deenfirst.ui.localDate
import app.deenfirst.ui.lock.reasonText
import app.deenfirst.ui.quran.localNumber
import app.deenfirst.ui.theme.Space
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle

private const val MONTHS_BACK = 24

/** One month. An empty day is simply empty: no red, no broken streak (C11). */
@Composable
fun CalendarCard(app: DeenFirstApp, index: QuranIndex, today: LocalDate) {
    var back by rememberSaveable { mutableIntStateOf(0) }
    val month = YearMonth.from(today).minusMonths(back.toLong())
    val from = Day.key(month.atDay(1))
    val results by remember(from) { app.goals.resultsSince(from) }.collectAsStateWithLifecycle(emptyMap())
    val ayahs by remember(from) { app.goals.ayahsReadSince(from) }.collectAsStateWithLifecycle(emptyMap())
    val seconds by remember(from) { app.goals.secondsSince(from) }.collectAsStateWithLifecycle(emptyMap())
    val pauses by remember(from) { app.goals.pausesSince(from) }.collectAsStateWithLifecycle(emptyList())
    val active by app.goals.activeDays.collectAsStateWithLifecycle(emptyList())
    val goal by app.goals.quranGoal.collectAsStateWithLifecycle(QuranGoal.DEFAULT)
    val states = remember(month, results, ayahs, seconds, pauses, active, goal) {
        val pausedDays = pauses.map { it.day }.toSet()
        val activeDays = active.toSet()
        (1..month.lengthOfMonth()).map { n ->
            val day = Day.key(month.atDay(n))
            val result = results[day]
            val counted = when {
                result != null -> List(result.total) { GoalProgress(if (it < result.done) 1 else 0, 1) }
                // Days before the app kept results are measured with today's Quran goal.
                day in activeDays -> listOf(DailyGoalMath.progress(goal, index, ayahs[day].orEmpty(), seconds[day] ?: 0))
                else -> emptyList()
            }
            DayStates.of(counted, day in activeDays, day in pausedDays)
        }
    }
    val last30 = Day.key(today.minusDays(29))
    val locale = LocalConfiguration.current.locales[0]
    Group(stringResource(R.string.progress_days_30, localNumber(active.count { it >= last30 })), Modifier.widthIn(max = Space.maxWidth)) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconAction(R.drawable.ic_backward, stringResource(R.string.previous), { back++ }, enabled = back < MONTHS_BACK)
                Text(
                    month.month.getDisplayName(TextStyle.FULL_STANDALONE, locale) + " " + localNumber(month.year),
                    Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center, style = MaterialTheme.typography.titleMedium,
                )
                IconAction(R.drawable.ic_forward, stringResource(R.string.next), { back-- }, enabled = back > 0)
            }
            Row {
                (0L..6L).forEach { i ->
                    val d = DayOfWeek.SATURDAY.plus(i)
                    Text(
                        d.getDisplayName(TextStyle.NARROW_STANDALONE, locale), Modifier.weight(1f).clearAndSetSemantics {},
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center, style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
            val blanks = DayOfWeek.SATURDAY.let { (month.atDay(1).dayOfWeek.value - it.value + 7) % 7 }
            (List(blanks) { null } + (1..month.lengthOfMonth())).chunked(7).forEach { week ->
                Row {
                    week.forEach { n ->
                        if (n == null) Box(Modifier.weight(1f)) else DayCell(month.atDay(n), states[n - 1], today, Modifier.weight(1f))
                    }
                    repeat(7 - week.size) { Box(Modifier.weight(1f)) }
                }
            }
            FlowRow(Modifier.padding(start = 8.dp, top = 6.dp, bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                listOf(DayState.COMPLETE, DayState.PARTIAL, DayState.PAUSED).forEach { s ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(12.dp).look(s))
                        Text(stringResource(nameOf(s)), Modifier.padding(start = 6.dp), style = MaterialTheme.typography.bodySmall)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(12.dp).border(2.dp, MaterialTheme.colorScheme.primary, CircleShape))
                    Text(stringResource(R.string.tab_today), Modifier.padding(start = 6.dp), style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

private fun nameOf(s: DayState): Int = when (s) {
    DayState.COMPLETE -> R.string.day_complete
    DayState.PARTIAL -> R.string.day_partial
    DayState.EMPTY -> R.string.day_empty
    DayState.PAUSED -> R.string.paused
}

@Composable
private fun Modifier.look(s: DayState): Modifier {
    val c = MaterialTheme.colorScheme
    return clip(CircleShape).then(
        when (s) {
            DayState.COMPLETE -> Modifier.background(c.primary)
            DayState.PARTIAL -> Modifier.background(c.primary.copy(alpha = 0.3f))
            DayState.PAUSED -> Modifier.background(c.surfaceContainerHighest)
            DayState.EMPTY -> Modifier
        },
    )
}

@Composable
private fun DayCell(date: LocalDate, state: DayState, today: LocalDate, modifier: Modifier) {
    val isToday = date == today
    val future = date > today
    val label = listOfNotNull(if (isToday) stringResource(R.string.tab_today) else null, localDate(date)).joinToString(", ") +
        if (future) "" else ": " + stringResource(nameOf(state))
    val colors = MaterialTheme.colorScheme
    // What was done fills the day; today has a ring around it, whatever its state; what is still to come is only a quiet number.
    val ring = if (isToday) Modifier.border(2.dp, colors.primary, CircleShape).padding(4.dp) else Modifier
    Box(modifier.aspectRatio(1f).padding(2.dp).then(ring).look(state).semantics { contentDescription = label }, contentAlignment = Alignment.Center) {
        Text(
            localNumber(date.dayOfMonth),
            Modifier.clearAndSetSemantics {},
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (isToday) androidx.compose.ui.text.font.FontWeight.Bold else null,
            color = when {
                state == DayState.COMPLETE -> colors.onPrimary
                future -> colors.outline
                else -> colors.onSurface
            },
        )
    }
}

/** Everything so far. Milestones appear only once they are reached; nothing says what is missing. */
@Composable
fun TotalsCard(app: DeenFirstApp, completedKhatms: Int) {
    val ayahs by app.goals.totalAyahs.collectAsStateWithLifecycle(0)
    val seconds by app.goals.totalSeconds.collectAsStateWithLifecycle(0)
    val active by app.goals.activeDays.collectAsStateWithLifecycle(emptyList())
    if (ayahs == 0 && active.isEmpty()) return
    val milestone = listOf(6236, 3000, 1000, 500, 100).find { ayahs >= it }
    Group(stringResource(R.string.progress_total), Modifier.widthIn(max = Space.maxWidth)) {
        LineItem(stringResource(R.string.total_ayahs), value = localNumber(ayahs))
        LineItem(stringResource(R.string.total_time), value = stringResource(R.string.hours_minutes, localNumber(seconds / 3600), localNumber(seconds / 60 % 60)))
        LineItem(stringResource(R.string.total_days), value = localNumber(active.size))
        if (completedKhatms > 0) Note(stringResource(R.string.khatm_completed_count, localNumber(completedKhatms)))
        if (milestone != null) Note(stringResource(R.string.progress_milestone, localNumber(milestone)), color = MaterialTheme.colorScheme.primary)
    }
}

/** The user's own answers to "Why are you opening this?", without any comment on them. */
@Composable
fun ReasonsCard(app: DeenFirstApp, today: LocalDate) {
    val from = Day.key(today.minusDays(29))
    val reasons by remember(from) { app.lockLog.reasonsSince(from) }.collectAsStateWithLifecycle(emptyMap())
    if (reasons.isEmpty()) return
    Group(stringResource(R.string.progress_reasons), Modifier.widthIn(max = Space.maxWidth)) {
        Column(Modifier.padding(horizontal = Space.inside, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            OpenReason.entries.forEach { r ->
                reasons[r]?.let { n ->
                    Row {
                        Text(reasonText(r), Modifier.weight(1f))
                        Text(localNumber(n))
                    }
                }
            }
        }
    }
}
