// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.lock

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.deenfirst.DeenFirstApp
import app.deenfirst.R
import app.deenfirst.content.ayahMarker
import app.deenfirst.data.MakeUpChoice
import app.deenfirst.data.OpenReason
import app.deenfirst.data.db.AmalKind
import app.deenfirst.domain.Emergency
import app.deenfirst.domain.GoalUnit
import app.deenfirst.domain.Hold
import app.deenfirst.domain.LockDay
import app.deenfirst.domain.LockGoal
import app.deenfirst.domain.LockItem
import app.deenfirst.domain.LockRules
import app.deenfirst.domain.LockSettings
import app.deenfirst.domain.PlanUnit
import app.deenfirst.domain.QuranGoal
import app.deenfirst.ui.amal.suggestions
import app.deenfirst.ui.quran.QuranFont
import app.deenfirst.ui.quran.localNumber
import app.deenfirst.ui.screens.ChoiceRow
import app.deenfirst.ui.today.rememberToday
import app.deenfirst.ui.quran.QURAN_LINE_HEIGHT
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first

/** Longer ayahs are left out here rather than shortened. */
private const val MAX_AYAH_LENGTH = 220

@Composable
fun GateScreen(
    app: DeenFirstApp,
    appName: String,
    hold: Hold,
    reason: OpenReason?,
    onReason: (OpenReason) -> Unit,
    onRead: () -> Unit,
    onToday: () -> Unit,
    onContinue: () -> Unit,
    onOpenAnyway: () -> Unit,
    onEmergency: (MakeUpChoice) -> Unit,
    onHome: () -> Unit,
) {
    val day = rememberToday()
    val status by app.lockStatus.today.collectAsStateWithLifecycle(null)
    val settings by app.lockPrefs.settings.collectAsStateWithLifecycle(null)
    val used by remember(day) { app.lockLog.day(day) }.collectAsStateWithLifecycle(null)
    var emergency by remember { mutableStateOf(false) }
    val done = hold == Hold.GOALS && status?.complete == true

    Surface(Modifier.fillMaxSize()) {
        Column(
            Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(stringResource(R.string.tagline), style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
            if (done) {
                Text(stringResource(R.string.gate_done), style = MaterialTheme.typography.bodyLarge)
                Button(onClick = onContinue, Modifier.fillMaxWidth()) { Text(stringResource(R.string.gate_open, appName)) }
            } else {
                Text(
                    when (hold) {
                        Hold.GOALS -> stringResource(R.string.gate_text, appName)
                        Hold.FOCUS -> stringResource(R.string.gate_focus)
                        Hold.LIMIT -> stringResource(R.string.gate_limit, appName)
                    },
                    style = MaterialTheme.typography.bodyLarge,
                )
                NextAyah(app)
                val left = status?.items.orEmpty().filter { !it.progress.complete }.takeIf { hold == Hold.GOALS }.orEmpty()
                left.forEach { GoalCard(app, it) }
                ReasonPicker(reason, onReason)
                if (left.isEmpty() || left.any { it.goal == LockGoal.QURAN || it.goal == LockGoal.KHATM }) {
                    Button(onClick = onRead, Modifier.fillMaxWidth()) { Text(stringResource(R.string.today_read_now)) }
                }
                if (left.any { it.goal == LockGoal.AMAL || it.goal == LockGoal.MAKE_UP }) {
                    OutlinedButton(onClick = onToday, Modifier.fillMaxWidth()) { Text(stringResource(R.string.gate_open_amal)) }
                }
            }
            OutlinedButton(onClick = onHome, Modifier.fillMaxWidth()) { Text(stringResource(R.string.gate_home)) }
            val s = settings
            val u = used
            if (!done && s != null && u != null) {
                WaysToOpen(s, u, onOpenAnyway) { emergency = true }
                Text(stringResource(R.string.gate_phone_note), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
    val s = settings
    if (emergency && s != null) {
        EmergencyDialog(app, s, onDismiss = { emergency = false }, onConfirm = { emergency = false; onEmergency(it) })
    }
}

@Composable
private fun WaysToOpen(s: LockSettings, used: LockDay, onOpenAnyway: () -> Unit, onEmergency: () -> Unit) {
    val options = LockRules.options(s, used)
    if (options.openAnyway) {
        val wait = countdown(LockRules.OPEN_ANYWAY_WAIT_SECONDS)
        TextButton(enabled = wait == 0, onClick = onOpenAnyway, modifier = Modifier.fillMaxWidth()) {
            Text(if (wait > 0) stringResource(R.string.gate_open_anyway_wait, localNumber(wait)) else stringResource(R.string.gate_open_anyway))
        }
        options.opensLeft?.let { Text(stringResource(R.string.gate_opens_left, localNumber(it)), style = MaterialTheme.typography.bodySmall) }
    }
    when (options.emergency) {
        Emergency.HIDDEN -> Unit
        Emergency.READY -> {
            TextButton(onClick = onEmergency, Modifier.fillMaxWidth()) { Text(stringResource(R.string.gate_emergency)) }
            Text(
                stringResource(R.string.gate_emergency_left, localNumber(s.emergencyCount - used.emergencies), localNumber(s.emergencyMinutes)),
                style = MaterialTheme.typography.bodySmall,
            )
        }
        Emergency.USED_UP -> Text(stringResource(R.string.gate_emergency_used), style = MaterialTheme.typography.bodyMedium)
        Emergency.MAKE_UP_FIRST -> Text(stringResource(R.string.gate_emergency_make_up_first), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun countdown(seconds: Int): Int {
    var left by remember { mutableIntStateOf(seconds) }
    LaunchedEffect(Unit) { while (left > 0) { delay(1_000); left-- } }
    return left
}

/** The ayah at which the user's own reading continues, from the bundled verified text. */
@Composable
private fun NextAyah(app: DeenFirstApp) {
    val ayah by produceState<Pair<String, String>?>(null) {
        value = runCatching {
            val data = app.quran.load()
            val i = app.readerPrefs.settings.first().lastIndex.coerceIn(0, data.index.total - 1)
            (data.arabic[i] + " " + ayahMarker(data.index.ayaOf(i)))
                .takeIf { it.length <= MAX_AYAH_LENGTH }?.let { it to "${data.index.suraOf(i).index}:${data.index.ayaOf(i)}" }
        }.getOrNull()
    }
    val (text, place) = ayah ?: return
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Text(text, Modifier.fillMaxWidth(), fontFamily = QuranFont, fontSize = 24.sp, lineHeight = (24 * QURAN_LINE_HEIGHT).sp)
    }
    Text(stringResource(R.string.gate_your_place, place.split(':').map { localNumber(it.toInt()) }.joinToString(":")), style = MaterialTheme.typography.bodySmall)
}

/** "Why are you opening this?" Always optional; the answer stays on the phone (C18). */
@Composable
private fun ReasonPicker(selected: OpenReason?, onSelect: (OpenReason) -> Unit) {
    Column {
        Text(stringResource(R.string.gate_why), style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OpenReason.entries.forEach { r ->
                FilterChip(selected = selected == r, onClick = { onSelect(r) }, label = { Text(reasonText(r)) })
            }
        }
    }
}

@Composable
fun reasonText(r: OpenReason): String = stringResource(
    when (r) {
        OpenReason.CONTACT -> R.string.reason_contact
        OpenReason.WORK -> R.string.reason_work
        OpenReason.HABIT -> R.string.reason_habit
        OpenReason.OTHER -> R.string.reason_other
    },
)

@Composable
private fun GoalCard(app: DeenFirstApp, item: LockItem) {
    val goal by app.goals.quranGoal.collectAsStateWithLifecycle(QuranGoal.DEFAULT)
    val plan by app.goals.khatmPlan.collectAsStateWithLifecycle(null)
    val p = item.progress
    val unit = when (item.goal) {
        LockGoal.QURAN -> when (goal.unit) {
            GoalUnit.PAGES, GoalUnit.JUZ -> R.string.unit_pages
            GoalUnit.AYAHS -> R.string.unit_ayahs
            GoalUnit.MINUTES -> R.string.unit_minutes
        }
        LockGoal.KHATM -> if (plan?.unit == PlanUnit.AYAHS) R.string.unit_ayahs else R.string.unit_pages
        else -> null
    }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                item.name ?: stringResource(if (item.goal == LockGoal.KHATM) R.string.khatm_title else R.string.today_quran_title),
                style = MaterialTheme.typography.titleMedium,
            )
            if (item.goal == LockGoal.MAKE_UP) Text(stringResource(R.string.make_up_label), style = MaterialTheme.typography.bodySmall)
            val left = localNumber(p.target - p.done)
            Text(if (unit != null) stringResource(R.string.gate_left, left, stringResource(unit)) else stringResource(R.string.gate_left_times, left))
            LinearProgressIndicator(progress = { p.fraction }, modifier = Modifier.fillMaxWidth())
        }
    }
}

/** A short pause and a personal commitment, so that an emergency unlock is a decision and not a reflex. */
@Composable
private fun EmergencyDialog(app: DeenFirstApp, s: LockSettings, onDismiss: () -> Unit, onConfirm: (MakeUpChoice) -> Unit) {
    val amal by app.goals.activeAmal.collectAsStateWithLifecycle(null)
    val left = countdown(LockRules.EMERGENCY_WAIT_SECONDS)
    var chosen by remember { mutableStateOf<MakeUpChoice?>(null) }
    val own = amal?.map { MakeUpChoice(it.name, it.kind, it.dailyTarget) }
    // Someone without a list of their own can still commit to something simple.
    val choices = own?.ifEmpty { suggestions.map { MakeUpChoice(stringResource(it.name), it.kind, it.target) } }.orEmpty().distinct()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.gate_emergency)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.gate_emergency_text, localNumber(s.emergencyMinutes)))
                Text(stringResource(R.string.make_up_choose), style = MaterialTheme.typography.titleSmall)
                choices.forEach { c ->
                    ChoiceRow(if (c.kind == AmalKind.COUNTER) c.name + " · " + localNumber(c.target) else c.name, chosen == c) { chosen = c }
                }
                Text(stringResource(R.string.make_up_note), style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            TextButton(enabled = left == 0 && chosen != null, onClick = { chosen?.let(onConfirm) }) {
                Text(if (left > 0) localNumber(left) else stringResource(R.string.gate_emergency_confirm))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
