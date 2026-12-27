// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.progress

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.deenfirst.DeenFirstApp
import app.deenfirst.R
import app.deenfirst.content.QuranIndex
import app.deenfirst.domain.DailyGoalMath
import app.deenfirst.domain.Day
import app.deenfirst.domain.DayState
import app.deenfirst.domain.DayStates
import app.deenfirst.domain.GoalProgress
import app.deenfirst.domain.QuranGoal
import app.deenfirst.ui.components.DayLook
import app.deenfirst.ui.components.DayView
import app.deenfirst.ui.components.Group
import app.deenfirst.ui.components.LineItem
import app.deenfirst.ui.components.MonthGrid
import app.deenfirst.ui.components.MonthHead
import app.deenfirst.ui.components.MonthLegend
import app.deenfirst.ui.components.Note
import app.deenfirst.ui.components.Numbers
import app.deenfirst.ui.components.RowLine
import app.deenfirst.ui.localDate
import app.deenfirst.ui.lock.reasonText
import app.deenfirst.ui.quran.localNumber
import app.deenfirst.ui.theme.Space
import app.deenfirst.ui.theme.rowName
import app.deenfirst.ui.theme.snug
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
    Group(modifier = Modifier.widthIn(max = Space.maxWidth)) {
        MonthHead(month.month.getDisplayName(TextStyle.FULL_STANDALONE, locale) + " " + localNumber(month.year), before = back < MONTHS_BACK, after = back > 0) { back -= it }
        MonthGrid(month.atDay(1), month.lengthOfMonth()) { d ->
            val state = states[d.dayOfMonth - 1]
            val future = d > today
            DayView(
                localNumber(d.dayOfMonth),
                listOfNotNull(if (d == today) stringResource(R.string.tab_today) else null, localDate(d)).joinToString(", ") + if (future) "" else ": " + stringResource(nameOf(state)),
                when (state) { DayState.COMPLETE -> DayLook.FULL; DayState.PARTIAL -> DayLook.PALE; DayState.PAUSED -> DayLook.EDGE; DayState.EMPTY -> DayLook.PLAIN },
                ring = d == today, strong = d == today, quiet = future,
            )
        }
        val looks = listOf(DayLook.FULL to R.string.day_complete, DayLook.PALE to R.string.day_partial, DayLook.PLAIN to R.string.day_empty) +
            if (DayState.PAUSED in states) listOf(DayLook.EDGE to R.string.paused) else emptyList()
        MonthLegend(*looks.toTypedArray())
        Text(
            stringResource(R.string.progress_days_30, localNumber(active.count { it >= last30 })), Modifier.padding(horizontal = Space.inside).padding(top = 10.dp),
            style = MaterialTheme.typography.bodySmall.snug(), color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

internal fun nameOf(s: DayState): Int = when (s) {
    DayState.COMPLETE -> R.string.day_complete
    DayState.PARTIAL -> R.string.day_partial
    DayState.EMPTY -> R.string.day_empty
    DayState.PAUSED -> R.string.paused
}

/** Minutes always have two digits behind the colon. */
@Composable
private fun localTwo(n: Int): String = if (n < 10) localNumber(0) + localNumber(n) else localNumber(n)

/** Everything so far. Milestones appear only once they are reached; nothing says what is missing. */
@Composable
fun TotalsCard(app: DeenFirstApp, completedKhatms: Int) {
    val ayahs by app.goals.totalAyahs.collectAsStateWithLifecycle(0)
    val seconds by app.goals.totalSeconds.collectAsStateWithLifecycle(0)
    val active by app.goals.activeDays.collectAsStateWithLifecycle(emptyList())
    if (ayahs == 0 && active.isEmpty()) return
    val milestone = listOf(6236, 3000, 1000, 500, 100).find { ayahs >= it }
    Group(stringResource(R.string.progress_total), Modifier.widthIn(max = Space.maxWidth)) {
        Numbers(
            localNumber(ayahs) to stringResource(R.string.total_ayahs), stringResource(R.string.hours_short, localNumber(seconds / 3600), localTwo(seconds / 60 % 60)) to stringResource(R.string.total_hours),
            localNumber(active.size) to stringResource(R.string.total_days),
        )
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
        reasons.entries.sortedBy { it.key }.forEachIndexed { i, (reason, n) ->
            if (i > 0) RowLine()
            LineItem(reasonText(reason)) { Text(localNumber(n), style = MaterialTheme.typography.rowName, color = MaterialTheme.colorScheme.primary) }
        }
    }
}
