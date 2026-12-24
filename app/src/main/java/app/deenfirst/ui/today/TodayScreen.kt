// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.today

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.deenfirst.R
import app.deenfirst.content.QuranRepository
import app.deenfirst.data.GoalRepository
import app.deenfirst.data.PrayerPrefs
import app.deenfirst.data.ReaderPrefs
import app.deenfirst.data.ReaderSettings
import app.deenfirst.data.db.AmalEntity
import app.deenfirst.data.db.AmalKind
import app.deenfirst.domain.DailyGoalMath
import app.deenfirst.domain.Day
import app.deenfirst.domain.GoalProgress
import app.deenfirst.domain.GoalUnit
import app.deenfirst.domain.QuranGoal
import app.deenfirst.ui.amal.labelText
import app.deenfirst.ui.prayer.NextPrayerCard
import app.deenfirst.ui.quran.LoadState
import app.deenfirst.ui.quran.localNumber
import app.deenfirst.ui.quran.rememberQuran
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

@Composable
fun TodayScreen(
    goals: GoalRepository,
    quran: QuranRepository,
    readerPrefs: ReaderPrefs,
    onRead: (Int) -> Unit,
    onOpenAmal: () -> Unit,
    prayerPrefs: PrayerPrefs,
    onOpenPrayer: () -> Unit,
) {
    val day = rememberToday()
    val scope = rememberCoroutineScope()
    val goal by goals.quranGoal.collectAsStateWithLifecycle(QuranGoal.DEFAULT)
    val quranIsLock by goals.quranGoalIsLockTarget.collectAsStateWithLifecycle(true)
    val ayahs by remember(day) { goals.ayahsReadOn(day) }.collectAsStateWithLifecycle(emptySet())
    val seconds by remember(day) { goals.secondsOn(day) }.collectAsStateWithLifecycle(0)
    val amal by goals.activeAmal.collectAsStateWithLifecycle(emptyList())
    val logs by remember(day) { goals.amalLogs(day) }.collectAsStateWithLifecycle(emptyMap())
    val reader by readerPrefs.settings.collectAsStateWithLifecycle(ReaderSettings())
    val quranState = rememberQuran(quran)
    val prayer by prayerPrefs.choices.collectAsStateWithLifecycle(null)
    var editGoal by remember { mutableStateOf(false) }

    val quranProgress = (quranState as? LoadState.Ready)?.let {
        DailyGoalMath.progress(goal, it.data.index, ayahs, seconds)
    }

    // Lock targets (C30): the Quran goal (if chosen) plus Amal marked as lock goals.
    val lockItems = buildList {
        if (quranIsLock) add(quranProgress?.complete == true)
        amal.filter { it.lockTarget }.forEach { add((logs[it.id] ?: 0) >= it.dailyTarget) }
    }
    val allDone = (quranProgress?.complete == true) && amal.all { (logs[it.id] ?: 0) >= it.dailyTarget }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(
                when {
                    allDone -> stringResource(R.string.today_done_all)
                    lockItems.isNotEmpty() -> stringResource(
                        R.string.today_lock_status,
                        localNumber(lockItems.count { it }),
                        localNumber(lockItems.size),
                    )
                    else -> ""
                },
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        item { NextPrayerCard(prayer, onOpenPrayer) }
        item {
            QuranGoalCard(goal, quranProgress, quranIsLock,
                onRead = { onRead(if (reader.lastIndex >= 0) reader.lastIndex else 0) },
                onEdit = { editGoal = true })
        }
        if (amal.isEmpty()) {
            item {
                OutlinedButton(onClick = onOpenAmal, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.today_no_amal))
                }
            }
        }
        items(amal, key = { it.id }) { a ->
            AmalCard(a, logs[a.id] ?: 0) { delta -> scope.launch { goals.addToAmal(a, delta, day) } }
        }
    }

    if (editGoal) {
        GoalDialog(goal, quranIsLock, onDismiss = { editGoal = false }) { g, lock ->
            scope.launch { goals.setQuranGoal(g); goals.setQuranGoalLockTarget(lock) }
            editGoal = false
        }
    }
}

@Composable
private fun unitText(unit: GoalUnit): String = stringResource(
    when (unit) {
        GoalUnit.PAGES, GoalUnit.JUZ -> R.string.unit_pages
        GoalUnit.AYAHS -> R.string.unit_ayahs
        GoalUnit.MINUTES -> R.string.unit_minutes
    },
)

@Composable
private fun QuranGoalCard(goal: QuranGoal, progress: GoalProgress?, isLock: Boolean, onRead: () -> Unit, onEdit: () -> Unit) {
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.today_quran_title), Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                if (isLock) Text(
                    stringResource(R.string.amal_lock_badge),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            if (progress != null) {
                Text(stringResource(R.string.today_progress, localNumber(progress.done.coerceAtMost(progress.target)), localNumber(progress.target), unitText(goal.unit)))
                LinearProgressIndicator(progress = { progress.fraction }, modifier = Modifier.fillMaxWidth())
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onRead) { Text(stringResource(R.string.today_read_now)) }
                TextButton(onClick = onEdit) { Text(stringResource(R.string.today_edit_goal)) }
            }
        }
    }
}

@Composable
private fun AmalCard(a: AmalEntity, count: Int, onChange: (Int) -> Unit) {
    val haptic = LocalHapticFeedback.current
    val done = count >= a.dailyTarget
    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(a.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    labelText(a.label) + if (a.lockTarget) " · " + stringResource(R.string.amal_lock_badge) else "",
                    style = MaterialTheme.typography.bodySmall,
                )
                if (a.kind == AmalKind.COUNTER) {
                    Text("${localNumber(count)} / ${localNumber(a.dailyTarget)}", style = MaterialTheme.typography.bodyLarge)
                    LinearProgressIndicator(
                        progress = { (count.toFloat() / a.dailyTarget).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            when (a.kind) {
                AmalKind.CHECK -> Checkbox(checked = done, onCheckedChange = { onChange(if (it) 1 else -1) })
                AmalKind.COUNTER -> Row(Modifier.padding(start = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { onChange(-1) }) { Text("−") }
                    FilledTonalButton(onClick = {
                        onChange(1)
                        if (count + 1 == a.dailyTarget) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    }) { Text("+1") }
                }
            }
        }
    }
}
