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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import app.deenfirst.domain.Prayer
import app.deenfirst.domain.ReminderSettings
import app.deenfirst.ui.SwitchRow
import app.deenfirst.ui.TimeDialog
import app.deenfirst.ui.localTime
import app.deenfirst.ui.prayer.nameOf
import app.deenfirst.ui.rememberOnResume
import app.deenfirst.ui.screens.SubScreen
import app.deenfirst.ui.screens.openSettings
import java.time.LocalTime
import kotlinx.coroutines.launch

private enum class Editing { QURAN, AMAL, KHATM }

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
        if (s.anyOn && !allowed && !asked && Build.VERSION.SDK_INT >= 33) ask.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    SubScreen(stringResource(R.string.reminders_title), onBack) {
        val s = settings ?: return@SubScreen
        Text(stringResource(R.string.reminders_text), style = MaterialTheme.typography.bodyMedium)
        if (s.anyOn && !allowed) {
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
        ReminderRow(stringResource(R.string.khatm_title), s.khatmOn, s.khatmMinute, { editing = Editing.KHATM }) { save(s.copy(khatmOn = it)) }
        Text(stringResource(R.string.reminders_amal_each), style = MaterialTheme.typography.bodySmall)
        ReminderRow(stringResource(R.string.reminders_prayers), s.prayersOn, null, {}) { save(s.copy(prayersOn = it)) }
        if (s.prayersOn) {
            Prayer.entries.filter { it != Prayer.SUNRISE }.forEach { p ->
                SwitchRow(stringResource(nameOf(p)), p !in s.mutedPrayers) { on ->
                    save(s.copy(mutedPrayers = if (on) s.mutedPrayers - p else s.mutedPrayers + p))
                }
            }
        }
        if (s.prayersOn && prayer != null && prayer?.toSettings() == null) {
            Text(stringResource(R.string.prayer_place_needed), style = MaterialTheme.typography.bodyMedium)
            OutlinedButton(onClick = onPrayer) { Text(stringResource(R.string.prayer_set_place)) }
        }
        if (s.anyOn && !exact && Build.VERSION.SDK_INT >= 31) {
            Text(stringResource(R.string.reminders_exact_text), Modifier.padding(top = 12.dp), style = MaterialTheme.typography.bodyMedium)
            OutlinedButton(onClick = {
                context.openSettings(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}")))
            }) { Text(stringResource(R.string.reminders_exact_allow)) }
        }
        editing?.let { e ->
            val minute = when (e) {
                Editing.QURAN -> s.quranMinute
                Editing.AMAL -> s.amalMinute
                Editing.KHATM -> s.khatmMinute
            }
            TimeDialog(stringResource(R.string.reminders_time), minute, onDismiss = { editing = null }) { m ->
                save(
                    when (e) {
                        Editing.QURAN -> s.copy(quranMinute = m)
                        Editing.AMAL -> s.copy(amalMinute = m)
                        Editing.KHATM -> s.copy(khatmMinute = m)
                    },
                )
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
