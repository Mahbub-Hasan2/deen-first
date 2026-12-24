// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.reminders

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.deenfirst.DeenFirstApp
import app.deenfirst.R
import app.deenfirst.domain.ReminderSettings
import app.deenfirst.ui.localTime
import app.deenfirst.ui.rememberOnResume
import app.deenfirst.ui.screens.SubScreen
import app.deenfirst.ui.screens.openSettings
import java.time.LocalTime
import kotlinx.coroutines.launch

private enum class Editing { QURAN, AMAL }

@Composable
fun RemindersScreen(app: DeenFirstApp, onBack: () -> Unit, onPrayer: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings by app.reminderPrefs.settings.collectAsStateWithLifecycle(null)
    val prayer by app.prayerPrefs.choices.collectAsStateWithLifecycle(null)
    var editing by remember { mutableStateOf<Editing?>(null) }
    var asked by remember { mutableStateOf(false) }
    val allowed = rememberOnResume { NotificationManagerCompat.from(context).areNotificationsEnabled() }
    val exact = rememberOnResume { app.reminders.canBeExact() }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { asked = true }

    fun save(s: ReminderSettings) {
        scope.launch { app.reminderPrefs.set(s); app.reminders.reschedule() }
        val any = s.quranOn || s.amalOn || s.prayersOn
        if (any && !allowed && !asked && Build.VERSION.SDK_INT >= 33) ask.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    SubScreen(stringResource(R.string.reminders_title), onBack) {
        val s = settings ?: return@SubScreen
        Text(stringResource(R.string.reminders_text), style = MaterialTheme.typography.bodyMedium)
        if ((s.quranOn || s.amalOn || s.prayersOn) && !allowed) {
            Card(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                Column(Modifier.padding(16.dp)) {
                    Text(stringResource(R.string.reminders_blocked))
                    Button(onClick = {
                        context.openSettings(
                            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
                        )
                    }) { Text(stringResource(R.string.open_settings)) }
                }
            }
        }
        ReminderRow(stringResource(R.string.today_quran_title), s.quranOn, s.quranMinute, { editing = Editing.QURAN }) { save(s.copy(quranOn = it)) }
        ReminderRow(stringResource(R.string.tab_amal), s.amalOn, s.amalMinute, { editing = Editing.AMAL }) { save(s.copy(amalOn = it)) }
        ReminderRow(stringResource(R.string.reminders_prayers), s.prayersOn, null, {}) { save(s.copy(prayersOn = it)) }
        if (s.prayersOn && prayer != null && prayer?.toSettings() == null) {
            Text(stringResource(R.string.prayer_place_needed), style = MaterialTheme.typography.bodyMedium)
            OutlinedButton(onClick = onPrayer) { Text(stringResource(R.string.prayer_set_place)) }
        }
        if ((s.quranOn || s.amalOn || s.prayersOn) && !exact && Build.VERSION.SDK_INT >= 31) {
            Text(stringResource(R.string.reminders_exact_text), Modifier.padding(top = 12.dp), style = MaterialTheme.typography.bodyMedium)
            OutlinedButton(onClick = {
                context.openSettings(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}")))
            }) { Text(stringResource(R.string.reminders_exact_allow)) }
        }
        editing?.let { e ->
            TimeDialog(if (e == Editing.QURAN) s.quranMinute else s.amalMinute, onDismiss = { editing = null }) { minute ->
                save(if (e == Editing.QURAN) s.copy(quranMinute = minute) else s.copy(amalMinute = minute))
                editing = null
            }
        }
    }
}

@Composable
private fun ReminderRow(title: String, on: Boolean, minute: Int?, onTime: () -> Unit, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
        if (minute != null) TextButton(onClick = onTime) { Text(localTime(LocalTime.ofSecondOfDay(minute * 60L))) }
        Switch(checked = on, onCheckedChange = onChange)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimeDialog(minute: Int, onDismiss: () -> Unit, onSave: (Int) -> Unit) {
    val state = rememberTimePickerState(minute / 60, minute % 60)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.reminders_time)) },
        text = { TimeInput(state) },
        confirmButton = { TextButton(onClick = { onSave(state.hour * 60 + state.minute) }) { Text(stringResource(R.string.save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
