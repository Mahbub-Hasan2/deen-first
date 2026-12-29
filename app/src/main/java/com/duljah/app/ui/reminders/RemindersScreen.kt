// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app.ui.reminders

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.duljah.app.DuljahApp
import com.duljah.app.R
import com.duljah.app.domain.Prayer
import com.duljah.app.domain.ReminderSettings
import com.duljah.app.ui.ReminderRow
import com.duljah.app.ui.SwitchRow
import com.duljah.app.ui.TimeDialog
import com.duljah.app.ui.ValueRow
import com.duljah.app.ui.clockSpan
import com.duljah.app.ui.components.Choice
import com.duljah.app.ui.components.ChoiceSheet
import com.duljah.app.ui.components.DetailSheet
import com.duljah.app.ui.components.Group
import com.duljah.app.ui.components.LineItem
import com.duljah.app.ui.components.MainButton
import com.duljah.app.ui.components.Notice
import com.duljah.app.ui.components.RowLine
import com.duljah.app.ui.components.SheetTitle
import com.duljah.app.ui.components.SideButton
import com.duljah.app.ui.localTime
import com.duljah.app.ui.prayer.nameOf
import com.duljah.app.ui.quran.localNumber
import com.duljah.app.ui.rememberOnResume
import com.duljah.app.ui.screens.CardScreen
import com.duljah.app.ui.screens.openSettings
import com.duljah.app.ui.theme.Space
import java.time.LocalTime
import kotlinx.coroutines.launch

private enum class Editing { QURAN, AMAL, KHATM, QUIET_FROM, QUIET_TO }

@Composable
fun RemindersScreen(app: DuljahApp, onBack: () -> Unit, onPrayer: () -> Unit, onAdhan: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings by app.reminderPrefs.settings.collectAsStateWithLifecycle(null)
    val prayer by app.prayerPrefs.choices.collectAsStateWithLifecycle(null)
    var editing by remember { mutableStateOf<Editing?>(null) }
    var asked by remember { mutableStateOf(false) }
    var editBefore by remember { mutableStateOf(false) }
    var editLead by remember { mutableStateOf(false) }
    var editQuiet by remember { mutableStateOf(false) }
    val allowed = rememberOnResume { NotificationManagerCompat.from(context).areNotificationsEnabled() }
    val exact = rememberOnResume { app.reminders.canBeExact() }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { asked = true }

    fun save(s: ReminderSettings) {
        scope.launch { app.reminderPrefs.set(s); app.reminders.reschedule() }
        if (s.anyOn && !allowed && !asked && Build.VERSION.SDK_INT >= 33) ask.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    CardScreen(stringResource(R.string.reminders_title), onBack) {
        val s = settings ?: return@CardScreen
        Text(stringResource(R.string.reminders_text), Modifier.padding(horizontal = 16.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (s.anyOn && !allowed) {
            Notice(null, stringResource(R.string.reminders_blocked), icon = R.drawable.ic_bell, waiting = true) {
                SideButton(stringResource(R.string.open_settings), {
                    context.openSettings(
                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
                    )
                }, Modifier.padding(top = 8.dp))
            }
        }
        val at = @Composable { minute: Int -> localTime(LocalTime.ofSecondOfDay(minute * 60L)) }
        Group(stringResource(R.string.reminders_goals)) {
            ReminderRow(stringResource(R.string.today_quran_title), s.quranOn, at(s.quranMinute), { editing = Editing.QURAN }) { save(s.copy(quranOn = it)) }
            RowLine()
            ReminderRow(stringResource(R.string.tab_amal), s.amalOn, at(s.amalMinute), { editing = Editing.AMAL }) { save(s.copy(amalOn = it)) }
            RowLine()
            ReminderRow(stringResource(R.string.khatm_title), s.khatmOn, at(s.khatmMinute), { editing = Editing.KHATM }) { save(s.copy(khatmOn = it)) }
            Text(stringResource(R.string.reminders_amal_each), Modifier.padding(horizontal = Space.inside), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Group(stringResource(R.string.prayer_title)) {
            SwitchRow(stringResource(R.string.reminders_prayers), s.prayersOn) { save(s.copy(prayersOn = it)) }
            if (s.prayersOn) {
                FlowRow(Modifier.padding(horizontal = Space.inside).padding(top = 4.dp, bottom = 10.dp), Arrangement.spacedBy(8.dp), Arrangement.spacedBy(4.dp)) {
                    Prayer.entries.filter { it != Prayer.SUNRISE }.forEach { p ->
                        val on = p !in s.mutedPrayers
                        Choice(on, stringResource(nameOf(p))) { save(s.copy(mutedPrayers = if (on) s.mutedPrayers + p else s.mutedPrayers - p)) }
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
                text = stringResource(if (s.adhanOn && s.prayersOn && app.adhan.has(s.adhanFile)) R.string.adhan_is_on else R.string.adhan_entry),
            )
            if ((s.prayersOn || s.sunriseOn || s.fastingOn) && prayer != null && prayer?.toSettings() == null) {
                RowLine()
                LineItem(stringResource(R.string.prayer_set_place), text = stringResource(R.string.prayer_place_needed), icon = R.drawable.ic_place, onClick = onPrayer)
            }
        }
        Group(stringResource(R.string.ramadan_title)) {
            ReminderRow(stringResource(R.string.reminders_suhoor), s.suhoorOn, stringResource(R.string.ramadan_minutes, localNumber(s.suhoorLead)), { editLead = true }) { save(s.copy(suhoorOn = it)) }
            RowLine()
            SwitchRow(stringResource(R.string.reminders_iftar), s.iftarOn) { save(s.copy(iftarOn = it)) }
            RowLine()
            SwitchRow(stringResource(R.string.reminders_ramadan), s.ramadanOn, stringResource(R.string.reminders_ramadan_text)) { save(s.copy(ramadanOn = it)) }
            Text(stringResource(if (s.quietOn && s.fastingOn) R.string.reminders_fasting_quiet else R.string.reminders_fasting_text), Modifier.padding(horizontal = Space.inside), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (s.anyOn) Group {
            val (from, to) = clockSpan(LocalTime.ofSecondOfDay(s.quietFrom * 60L), LocalTime.ofSecondOfDay(s.quietTo * 60L), LocalConfiguration.current.locales[0], true)
            ReminderRow(stringResource(R.string.reminders_quiet), s.quietOn, "$from - $to", { editQuiet = true }, stringResource(R.string.reminders_quiet_short)) { save(s.copy(quietOn = it)) }
        }
        if (s.anyOn) Group(stringResource(R.string.reminders_sound)) {
            Text(stringResource(R.string.reminders_sound_text), Modifier.padding(horizontal = Space.inside), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            listOf(true to R.string.prayer_title, false to R.string.reminders_goals_channel).forEach { (prayers, name) ->
                if (!prayers) RowLine()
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
        if (editQuiet) DetailSheet({ editQuiet = false }) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 20.dp)) {
                SheetTitle(stringResource(R.string.reminders_quiet), stringResource(R.string.reminders_quiet_text))
                ValueRow(stringResource(R.string.reminders_quiet_from), at(s.quietFrom)) { editing = Editing.QUIET_FROM }
                RowLine()
                ValueRow(stringResource(R.string.reminders_quiet_to), at(s.quietTo)) { editing = Editing.QUIET_TO }
            }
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
