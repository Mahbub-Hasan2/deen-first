// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.lock

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.deenfirst.R
import app.deenfirst.domain.LockItem
import app.deenfirst.domain.LockStatus
import app.deenfirst.ui.quran.localNumber
import kotlinx.coroutines.delay

/** A short pause, so an emergency unlock is a decision and not a reflex. */
private const val PAUSE_SECONDS = 10

@Composable
fun GateScreen(
    appName: String,
    status: LockStatus?,
    onRead: () -> Unit,
    onAmal: () -> Unit,
    onContinue: () -> Unit,
    onHome: () -> Unit,
    onEmergency: () -> Unit,
) {
    var emergency by remember { mutableStateOf(false) }
    Surface(Modifier.fillMaxSize()) {
        Column(
            Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(stringResource(R.string.tagline), style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
            if (status?.complete == true) {
                Text(stringResource(R.string.gate_done), style = MaterialTheme.typography.bodyLarge)
                Button(onClick = onContinue, Modifier.fillMaxWidth()) { Text(stringResource(R.string.gate_open, appName)) }
            } else {
                Text(stringResource(R.string.gate_text, appName), style = MaterialTheme.typography.bodyLarge)
                status?.items?.forEach { GoalCard(it) }
                val left = status?.items.orEmpty().filter { !it.progress.complete }
                if (left.any { it.name == null }) {
                    Button(onClick = onRead, Modifier.fillMaxWidth()) { Text(stringResource(R.string.today_read_now)) }
                }
                if (left.any { it.name != null }) {
                    OutlinedButton(onClick = onAmal, Modifier.fillMaxWidth()) { Text(stringResource(R.string.gate_open_amal)) }
                }
            }
            OutlinedButton(onClick = onHome, Modifier.fillMaxWidth()) { Text(stringResource(R.string.gate_home)) }
            if (status?.complete != true) {
                TextButton(onClick = { emergency = true }, Modifier.fillMaxWidth()) { Text(stringResource(R.string.gate_emergency)) }
                Text(stringResource(R.string.gate_phone_note), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
    if (emergency) EmergencyDialog(onDismiss = { emergency = false }, onConfirm = { emergency = false; onEmergency() })
}

@Composable
private fun GoalCard(item: LockItem) {
    val p = item.progress
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(item.name ?: stringResource(R.string.today_quran_title), style = MaterialTheme.typography.titleMedium)
            Text("${localNumber(p.done.coerceAtMost(p.target))} / ${localNumber(p.target)}")
            LinearProgressIndicator(progress = { p.fraction }, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun EmergencyDialog(onDismiss: () -> Unit, onConfirm: () -> Unit) {
    var left by remember { mutableIntStateOf(PAUSE_SECONDS) }
    LaunchedEffect(Unit) { while (left > 0) { delay(1_000); left-- } }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.gate_emergency)) },
        text = { Text(stringResource(R.string.gate_emergency_text)) },
        confirmButton = {
            TextButton(enabled = left == 0, onClick = onConfirm) {
                Text(if (left > 0) localNumber(left) else stringResource(R.string.gate_emergency_confirm))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
