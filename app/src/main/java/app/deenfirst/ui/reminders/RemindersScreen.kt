// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.reminders

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.deenfirst.DeenFirstApp
import app.deenfirst.R
import app.deenfirst.domain.Prayer
import app.deenfirst.domain.ReminderSettings
import app.deenfirst.ui.SwitchRow
import app.deenfirst.ui.TimeDialog
import app.deenfirst.ui.ValueRow
import app.deenfirst.ui.components.ChoiceSheet
import app.deenfirst.ui.components.Group
import app.deenfirst.ui.components.LineItem
import app.deenfirst.ui.components.MainButton
import app.deenfirst.ui.components.Note
import app.deenfirst.ui.components.Notice
import app.deenfirst.ui.components.RowLine
import app.deenfirst.ui.components.SideButton
import app.deenfirst.ui.localTime
import app.deenfirst.ui.prayer.nameOf
import app.deenfirst.ui.quran.localNumber
import app.deenfirst.ui.rememberOnResume
import app.deenfirst.ui.screens.SubScreen
import app.deenfirst.ui.screens.openSettings
import java.time.LocalTime
import kotlinx.coroutines.launch

private enum class Editing { QURAN, AMAL, KHATM, QUIET_FROM, QUIET_TO }

@Composable
fun RemindersScreen(app: DeenFirstApp, onBack: () -> Unit, onPrayer: () -> Unit, onAdhan: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings by app.reminderPrefs.settings.collectAsStateWithLifecycle(null)
    val prayer by app.prayerPrefs.choices.collectAsStateWithLifecycle(null)
    var editing by remember { mutableStateOf<Editing?>(null) }
    var asked by remember { mutableStateOf(false) }
    var editBefore by remember { mutableStateOf(false) }
    var editLead by remember { mutableStateOf(false) }
    val allowed = rememberOnResume { NotificationManagerCompat.from(context).areNotificationsEnabled() }
    val exact = rememberOnResume { app.reminders.canBeExact() }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { asked = true }

    fun save(s: ReminderSettings) {
        scope.launch { app.reminderPrefs.set(s); app.reminders.reschedule() }
        if (s.anyOn && !allowed && !asked && Build.VERSION.SDK_INT >= 33) ask.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    SubScreen(stringResource(R.string.reminders_title), onBack) {
        val s = settings ?: return@SubScreen
        if (s.anyOn && !allowed) {
            Notice(null, stringResource(R.string.reminders_blocked), icon = R.drawable.ic_bell, waiting = true) {
                SideButton(stringResource(R.string.open_settings), {
                    context.openSettings(
                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
                    )
                }, Modifier.padding(top = 8.dp))
            }
        }
        Group {
            ReminderRow(stringResource(R.string.today_quran_title), s.quranOn, s.quranMinute, { editing = Editing.QURAN }) { save(s.copy(quranOn = it)) }
            RowLine()
            ReminderRow(stringResource(R.string.tab_amal), s.amalOn, s.amalMinute, { editing = Editing.AMAL }) { save(s.copy(amalOn = it)) }
            RowLine()
            ReminderRow(stringResource(R.string.khatm_title), s.khatmOn, s.khatmMinute, { editing = Editing.KHATM }) { save(s.copy(khatmOn = it)) }
            Note(stringResource(R.string.reminders_amal_each))
        }
        Group(stringResource(R.string.prayer_title)) {
            SwitchRow(stringResource(R.string.reminders_prayers), s.prayersOn) { save(s.copy(prayersOn = it)) }
            if (s.prayersOn) {
                Prayer.entries.filter { it != Prayer.SUNRISE }.forEach { p ->
                    RowLine()
                    SwitchRow(stringResource(nameOf(p)), p !in s.mutedPrayers) { on ->
                        save(s.copy(mutedPrayers = if (on) s.mutedPrayers - p else s.mutedPrayers + p))
                    }
                }
                RowLine()
                ValueRow(stringResource(R.string.reminders_before), beforeText(s.prayersBefore)) { editBefore = true }
            }
            RowLine()
            SwitchRow(stringResource(R.string.prayer_sunrise), s.sunriseOn, stringResource(R.string.prayer_fajr_ends)) { save(s.copy(sunriseOn = it)) }
            RowLine()
            LineItem(
                stringResource(R.string.adhan_title), icon = R.drawable.ic_play, onClick = onAdhan,
                text = stringResource(if (s.adhanOn && s.prayersOn && app.adhan.file(s.adhanFile) != null) R.string.adhan_is_on else R.string.adhan_entry),
            )
            if ((s.prayersOn || s.sunriseOn || s.fastingOn) && prayer != null && prayer?.toSettings() == null) {
                RowLine()
                LineItem(stringResource(R.string.prayer_set_place), text = stringResource(R.string.prayer_place_needed), icon = R.drawable.ic_place, onClick = onPrayer)
            }
        }
        Group(stringResource(R.string.ramadan_title)) {
            SwitchRow(stringResource(R.string.reminders_suhoor), s.suhoorOn) { save(s.copy(suhoorOn = it)) }
            if (s.suhoorOn) ValueRow(stringResource(R.string.reminders_suhoor_lead), beforeText(s.suhoorLead)) { editLead = true }
            RowLine()
            SwitchRow(stringResource(R.string.reminders_iftar), s.iftarOn) { save(s.copy(iftarOn = it)) }
            RowLine()
            SwitchRow(stringResource(R.string.reminders_ramadan), s.ramadanOn, stringResource(R.string.reminders_ramadan_text)) { save(s.copy(ramadanOn = it)) }
            Note(stringResource(if (s.quietOn && s.fastingOn) R.string.reminders_fasting_quiet else R.string.reminders_fasting_text))
        }
        if (s.anyOn) Group {
            SwitchRow(stringResource(R.string.reminders_quiet), s.quietOn, stringResource(R.string.reminders_quiet_text)) { save(s.copy(quietOn = it)) }
            if (s.quietOn) {
                ValueRow(stringResource(R.string.reminders_quiet_from), localTime(LocalTime.ofSecondOfDay(s.quietFrom * 60L))) { editing = Editing.QUIET_FROM }
                ValueRow(stringResource(R.string.reminders_quiet_to), localTime(LocalTime.ofSecondOfDay(s.quietTo * 60L))) { editing = Editing.QUIET_TO }
            }
            RowLine()
            Note(stringResource(R.string.reminders_sound) + ": " + stringResource(R.string.reminders_sound_text))
            listOf(true to R.string.prayer_title, false to R.string.reminders_goals_channel).forEach { (prayers, name) ->
                LineItem(stringResource(name), icon = R.drawable.ic_bell, onClick = {
                    context.openSettings(
                        Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                            .putExtra(Settings.EXTRA_CHANNEL_ID, app.reminders.channel(prayers)),
                    )
                })
            }
        }
        if (s.anyOn && !exact && Build.VERSION.SDK_INT >= 31) {
            Notice(null, stringResource(R.string.reminders_exact_text), icon = R.drawable.ic_clock) {
                MainButton(stringResource(R.string.reminders_exact_allow), {
                    context.openSettings(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}")))
                }, Modifier.padding(top = 8.dp))
            }
        }
        Text(stringResource(R.string.reminders_text), Modifier.padding(horizontal = 4.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (editBefore) {
            ChoiceSheet(
                stringResource(R.string.reminders_before), listOf(0, 5, 10, 15, 20, 30).map { it to beforeText(it) }, s.prayersBefore, { editBefore = false },
            ) { save(s.copy(prayersBefore = it)) }
        }
        if (editLead) {
            ChoiceSheet(
                stringResource(R.string.reminders_suhoor_lead), listOf(10, 15, 20, 30, 45, 60, 90).map { it to beforeText(it) }, s.suhoorLead, { editLead = false },
            ) { save(s.copy(suhoorLead = it)) }
        }
        editing?.let { e ->
            val minute = when (e) {
                Editing.QURAN -> s.quranMinute
                Editing.AMAL -> s.amalMinute
                Editing.KHATM -> s.khatmMinute
                Editing.QUIET_FROM -> s.quietFrom
                Editing.QUIET_TO -> s.quietTo
            }
            TimeDialog(stringResource(when (e) { Editing.QUIET_FROM -> R.string.reminders_quiet_from; Editing.QUIET_TO -> R.string.reminders_quiet_to; else -> R.string.reminders_time }), minute, onDismiss = { editing = null }) { m ->
                save(
                    when (e) {
                        Editing.QURAN -> s.copy(quranMinute = m)
                        Editing.AMAL -> s.copy(amalMinute = m)
                        Editing.KHATM -> s.copy(khatmMinute = m)
                        Editing.QUIET_FROM -> s.copy(quietFrom = m)
                        Editing.QUIET_TO -> s.copy(quietTo = m)
                    },
                )
                editing = null
            }
        }
    }
}

@Composable
private fun beforeText(minutes: Int): String =
    if (minutes == 0) stringResource(R.string.state_off) else stringResource(R.string.reminders_before_value, localNumber(minutes))

@Composable
private fun ReminderRow(title: String, on: Boolean, minute: Int?, onTime: () -> Unit, onChange: (Boolean) -> Unit) {
    LineItem(title) {
        if (minute != null) TextButton(onClick = onTime) { Text(localTime(LocalTime.ofSecondOfDay(minute * 60L))) }
        Switch(checked = on, onCheckedChange = onChange, Modifier.semantics { contentDescription = title })
    }
}
