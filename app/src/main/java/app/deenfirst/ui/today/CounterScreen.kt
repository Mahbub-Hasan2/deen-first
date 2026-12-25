// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.today

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.deenfirst.DeenFirstApp
import app.deenfirst.R
import app.deenfirst.domain.GoalProgress
import app.deenfirst.ui.components.BackButton
import app.deenfirst.ui.components.Door
import app.deenfirst.ui.components.IconAction
import app.deenfirst.ui.quran.localNumber
import kotlinx.coroutines.launch

@Composable
fun AmalCounter(app: DeenFirstApp, id: Long, onBack: () -> Unit) {
    val day = rememberToday()
    val scope = rememberCoroutineScope()
    val amal by app.goals.activeAmal.collectAsStateWithLifecycle(emptyList())
    val logs by remember(day) { app.goals.amalLogs(day) }.collectAsStateWithLifecycle(emptyMap())
    val a = amal.find { it.id == id }
    if (a != null) Counter(app, a.name, logs[id] ?: 0, a.dailyTarget, onBack) { scope.launch { app.goals.addToAmal(a, it, day) } }
    else OnlyBack(onBack)
}

@Composable
fun MakeUpCounter(app: DeenFirstApp, id: Long, onBack: () -> Unit) {
    val day = rememberToday()
    val scope = rememberCoroutineScope()
    val all by remember(day) { app.lockLog.makeUps(day) }.collectAsStateWithLifecycle(emptyList())
    val m = all.find { it.id == id }
    // An older commitment leaves the list once it is done.
    if (m != null) Counter(app, m.name, m.done, m.target, onBack) { scope.launch { app.lockLog.addToMakeUp(id, it) } }
    else OnlyBack(onBack)
}

/** While the counter is being read, and when what it counted is gone. */
@Composable
private fun OnlyBack(onBack: () -> Unit) = Box(Modifier.fillMaxSize().safeDrawingPadding().padding(4.dp)) { BackButton(onBack) }

/** The whole middle of the screen counts, so that it works without looking. */
@Composable
private fun Counter(app: DeenFirstApp, name: String, count: Int, target: Int, onBack: () -> Unit, onChange: (Int) -> Unit) {
    val feel = rememberCountHaptics(app, target)
    Column(Modifier.fillMaxSize().safeDrawingPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth().padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
            BackButton(onBack)
            Text(name, Modifier.weight(1f).padding(horizontal = 4.dp).semantics { heading() }, style = MaterialTheme.typography.titleLarge)
            IconAction(R.drawable.ic_remove, stringResource(R.string.amal_remove_one), { onChange(-1) }, enabled = count > 0)
        }
        BoxWithConstraints(
            Modifier.fillMaxWidth().weight(1f).clickable(onClickLabel = stringResource(R.string.amal_add_one)) {
                onChange(1)
                feel(count + 1)
            },
            contentAlignment = Alignment.Center,
        ) {
            val high = minOf(maxHeight * 0.68f, maxWidth * 0.92f, 420.dp)
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(24.dp)) {
                Door(GoalProgress(count, target).fraction, Modifier.size(high * 0.74f, high), line = 4.dp) {
                    Column(Modifier.padding(top = high * 0.16f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(localNumber(count), Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = MaterialTheme.typography.displayLarge)
                        Text("/ " + localNumber(target), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Text(
                    stringResource(if (count >= target) R.string.counter_done else R.string.counter_hint), Modifier.padding(horizontal = 32.dp),
                    style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center,
                    color = if (count >= target) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
