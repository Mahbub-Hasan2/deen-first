// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.prayer

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import app.deenfirst.ui.components.OnOff
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.deenfirst.DeenFirstApp
import app.deenfirst.R
import app.deenfirst.data.PrayerPrefs
import app.deenfirst.domain.AsrRule
import app.deenfirst.domain.CalculationMethod
import app.deenfirst.domain.HighLatitude
import app.deenfirst.domain.Prayer
import app.deenfirst.domain.PrayerTimes
import app.deenfirst.domain.RegionalProfile
import app.deenfirst.ui.AdjustRow
import app.deenfirst.ui.ChoiceRow
import app.deenfirst.ui.components.Group
import app.deenfirst.ui.components.LineItem
import app.deenfirst.ui.components.Note
import app.deenfirst.ui.components.QuietButton
import app.deenfirst.ui.components.RowLine
import app.deenfirst.ui.components.SideButton
import app.deenfirst.ui.components.outset
import app.deenfirst.ui.localTime
import app.deenfirst.ui.screens.CardScreen
import app.deenfirst.ui.theme.Space
import kotlinx.coroutines.launch

/** Everything the times rest on. Only the user changes it. */
@Composable
fun PrayerSettingsScreen(app: DeenFirstApp, onBack: () -> Unit, onCompare: () -> Unit) {
    val choices by app.prayerPrefs.choices.collectAsStateWithLifecycle(null)
    val scope = rememberCoroutineScope()
    val now = rememberNow()
    var allMethods by remember { mutableStateOf(false) }
    var restoring by remember { mutableStateOf(false) }
    /** Saves a choice, then moves the prayer reminder to the new times. */
    fun change(block: suspend () -> Unit) { scope.launch { block(); app.reminders.reschedule() } }

    CardScreen(stringResource(R.string.prayer_settings), onBack) {
        val c = choices ?: return@CardScreen
        val settings = c.toSettings()
        PlaceGroup(app, c)

        Group(stringResource(R.string.prayer_method)) {
            val profile = RegionalProfile.of(c.country)
            val usual = RegionalProfile.methodIn(c.country)
            ChoiceRow(
                stringResource(if (profile == null) R.string.prayer_method_common else R.string.prayer_method_usual, stringResource(nameOf(usual))),
                c.methodIsUsual, methodText(usual),
            ) { change { app.prayerPrefs.setMethod(null) } }
            CalculationMethod.entries.filter { allMethods || (it == c.method && !c.methodIsUsual) }.forEach { m ->
                RowLine()
                ChoiceRow(stringResource(nameOf(m)), c.method == m && !c.methodIsUsual, methodText(m)) { change { app.prayerPrefs.setMethod(m) } }
            }
            // A method chosen in one country stays after a journey. The app says so and changes nothing by itself.
            if (!c.methodIsUsual && profile != null && c.method != usual && settings != null) Note(stringResource(R.string.prayer_method_other), color = MaterialTheme.colorScheme.primary)
            QuietButton(stringResource(if (allMethods) R.string.prayer_methods_less else R.string.prayer_methods_all), { allMethods = !allMethods }, Modifier.outset(12.dp).padding(horizontal = Space.inside))
            if (settings != null) LineItem(stringResource(R.string.compare_title), text = stringResource(R.string.compare_entry), icon = R.drawable.ic_clock, onClick = onCompare)
        }
        Group(stringResource(R.string.prayer_asr_rule)) {
            val usual = RegionalProfile.asrIn(c.country)
            val today = now.atZone(c.zone).toLocalDate()
            if (RegionalProfile.of(c.country) != null) {
                ChoiceRow(stringResource(R.string.prayer_method_usual, stringResource(nameOf(usual))), c.asrIsUsual, asrToday(c, usual, today)) { change { app.prayerPrefs.setAsr(null) } }
                RowLine()
            }
            AsrRule.entries.forEachIndexed { i, a ->
                if (i > 0) RowLine()
                val on = c.asr == a && (!c.asrIsUsual || RegionalProfile.of(c.country) == null)
                ChoiceRow(stringResource(nameOf(a)), on, asrToday(c, a, today)) { change { app.prayerPrefs.setAsr(a) } }
            }
            Note(stringResource(R.string.asr_text))
        }
        if (HighLatitude.matters(c.latitude, c.method)) Group(stringResource(R.string.prayer_high)) {
            Note(stringResource(R.string.prayer_high_text))
            HighLatitude.entries.forEachIndexed { i, h ->
                if (i > 0) RowLine()
                ChoiceRow(
                    stringResource(when (h) { HighLatitude.ANGLE -> R.string.prayer_high_angle; HighLatitude.MIDDLE -> R.string.prayer_high_middle; HighLatitude.SEVENTH -> R.string.prayer_high_seventh }),
                    c.highLatitude == h,
                ) { change { app.prayerPrefs.setHighLatitude(h) } }
            }
        }

        Group(stringResource(R.string.prayer_adjust)) {
            Note(stringResource(R.string.prayer_adjust_text))
            val today = now.atZone(c.zone).toLocalDate()
            c.copy(usePublished = true).toSettings()?.correction(today)?.let { p ->
                LineItem(
                    stringResource(R.string.published_use), Modifier.toggleable(c.usePublished, role = Role.Switch) { change { app.prayerPrefs.setUsePublished(it) } },
                    text = stringResource(R.string.published_use_text, p.source, p.minutes.map { (prayer, m) -> stringResource(nameOf(prayer)) + " " + signed(m) }.joinToString()),
                    icon = R.drawable.ic_web,
                ) { OnOff(c.usePublished, null, Modifier.padding(start = 12.dp)) }
            }
            // Measured, not guessed, but on one day only: so it is offered and never taken by itself.
            RegionalProfile.of(c.country)?.takeIf { it.method == c.method }?.check?.let { check ->
                if (check.published.isNotEmpty() && check.published.any { (p, m) -> c.adjustments[p] != m }) LineItem(
                    stringResource(R.string.prayer_published), icon = R.drawable.ic_check,
                    text = stringResource(R.string.prayer_published_text, check.source, plainNumber(check.year), check.published.map { (p, m) -> stringResource(nameOf(p)) + " " + signed(m) }.joinToString()),
                    onClick = { change { app.prayerPrefs.setAdjustments(c.adjustments + check.published) } },
                )
            }
            val plain = remember(today, settings) { settings?.let { PrayerTimes.on(today, it.calculated) } }
            Prayer.entries.forEachIndexed { i, p ->
                if (i > 0) RowLine()
                val minutes = c.adjustments[p] ?: 0
                val before = plain?.get(p)?.atZone(c.zone)
                val text = before?.let {
                    val calculated = localTime(it.toLocalTime())
                    if (minutes == 0) stringResource(R.string.prayer_calculated, calculated)
                    else stringResource(R.string.prayer_calculated_shown, calculated, localTime(it.plusMinutes(minutes.toLong()).toLocalTime()))
                }
                AdjustRow(stringResource(nameOf(p)), minutes, PrayerPrefs.ADJUST, text) { change { app.prayerPrefs.setAdjustments(c.adjustments + (p to it)) } }
            }
        }
        if (!c.isUsual) SideButton(stringResource(R.string.prayer_restore), { restoring = true }, Modifier.fillMaxWidth())
        if (restoring) AlertDialog(
            onDismissRequest = { restoring = false },
            title = { Text(stringResource(R.string.prayer_restore)) },
            text = { Text(stringResource(R.string.prayer_restore_text, stringResource(nameOf(RegionalProfile.methodIn(c.country))), stringResource(nameOf(RegionalProfile.asrIn(c.country))))) },
            confirmButton = { TextButton({ restoring = false; change { app.prayerPrefs.restoreUsual() } }) { Text(stringResource(R.string.prayer_restore_do)) } },
            dismissButton = { TextButton({ restoring = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}
