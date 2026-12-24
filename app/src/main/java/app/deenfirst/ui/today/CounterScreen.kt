// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.today

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.deenfirst.DeenFirstApp
import app.deenfirst.R
import app.deenfirst.domain.GoalProgress
import app.deenfirst.ui.quran.localNumber
import kotlinx.coroutines.launch

@Composable
fun AmalCounter(app: DeenFirstApp, id: Long, onBack: () -> Unit) {
    val day = rememberToday()
    val scope = rememberCoroutineScope()
    val amal by app.goals.activeAmal.collectAsStateWithLifecycle(emptyList())
    val logs by remember(day) { app.goals.amalLogs(day) }.collectAsStateWithLifecycle(emptyMap())
    val a = amal.find { it.id == id } ?: return
    Counter(app, a.name, logs[id] ?: 0, a.dailyTarget, onBack) { scope.launch { app.goals.addToAmal(a, it, day) } }
}

@Composable
fun MakeUpCounter(app: DeenFirstApp, id: Long, onBack: () -> Unit) {
    val day = rememberToday()
    val scope = rememberCoroutineScope()
    val all by remember(day) { app.lockLog.makeUps(day) }.collectAsStateWithLifecycle(emptyList())
    val m = all.find { it.id == id }
    // An older commitment leaves the list once it is done.
    if (m != null) Counter(app, m.name, m.done, m.target, onBack) { scope.launch { app.lockLog.addToMakeUp(id, it) } }
    else TextButton(onClick = onBack, Modifier.padding(16.dp)) { Text(stringResource(R.string.back)) }
}

/** The whole middle of the screen counts, so that it works without looking. */
@Composable
private fun Counter(app: DeenFirstApp, name: String, count: Int, target: Int, onBack: () -> Unit, onChange: (Int) -> Unit) {
    val vibrate by app.settings.countVibrate.collectAsStateWithLifecycle(true)
    val haptic = LocalHapticFeedback.current
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Row(Modifier.fillMaxWidth()) {
            TextButton(onClick = onBack) { Text(stringResource(R.string.back)) }
            Box(Modifier.weight(1f))
            TextButton(onClick = { onChange(-1) }, enabled = count > 0) { Text(stringResource(R.string.amal_remove_one)) }
        }
        Column(
            Modifier.fillMaxWidth().weight(1f).clickable(onClickLabel = stringResource(R.string.amal_add_one)) {
                onChange(1)
                val next = count + 1
                if (vibrate && (next % 100 == 0 || next % 100 % 33 == 0 || next == target)) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically),
        ) {
            Text(name, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
            Box(contentAlignment = Alignment.Center) {
                CircularProgressIndicator(progress = { GoalProgress(count, target).fraction }, Modifier.size(220.dp), strokeWidth = 8.dp)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(localNumber(count), Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = MaterialTheme.typography.displayLarge)
                    Text("/ " + localNumber(target), style = MaterialTheme.typography.titleLarge)
                }
            }
            Text(
                stringResource(if (count >= target) R.string.counter_done else R.string.counter_hint),
                style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center,
            )
        }
    }
}
