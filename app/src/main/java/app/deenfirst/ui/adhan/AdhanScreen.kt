// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.adhan

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SliderState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.deenfirst.DeenFirstApp
import app.deenfirst.R
import app.deenfirst.adhan.AdhanLibrary
import app.deenfirst.adhan.AdhanRecording
import app.deenfirst.domain.ReminderSettings
import app.deenfirst.domain.quietCoversFajr
import app.deenfirst.ui.SwitchRow
import app.deenfirst.ui.ValueRow
import app.deenfirst.ui.components.ChoiceSheet
import app.deenfirst.ui.components.Group
import app.deenfirst.ui.components.IconAction
import app.deenfirst.ui.components.LightSlider
import app.deenfirst.ui.components.LineItem
import app.deenfirst.ui.components.Note
import app.deenfirst.ui.components.RowLine
import app.deenfirst.ui.components.SideButton
import app.deenfirst.ui.localTime
import app.deenfirst.ui.quran.localNumber
import app.deenfirst.ui.screens.CardScreen
import app.deenfirst.ui.theme.Space
import app.deenfirst.ui.theme.rowName
import app.deenfirst.ui.theme.snug
import java.io.IOException
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class Choosing { ALL, FAJR }

/** The app's adhan and the recordings the user added, how they sound, and whether they are played at prayer times. */
@Composable
fun AdhanScreen(app: DeenFirstApp, onBack: () -> Unit) {
    val context = LocalContext.current
    val saved by app.reminderPrefs.settings.collectAsStateWithLifecycle(null)
    var recordings by remember { mutableStateOf(app.adhan.all()) }
    var message by remember { mutableStateOf<Int?>(null) }
    var busy by remember { mutableStateOf(false) }
    var choosing by remember { mutableStateOf<Choosing?>(null) }
    var removing by remember { mutableStateOf<AdhanRecording?>(null) }
    val switch = rememberAdhanSwitch(app)
    val trial = rememberAdhanTrial(app)

    fun save(change: (ReminderSettings) -> ReminderSettings) {
        app.scope.launch { app.reminderPrefs.change(change); app.reminders.reschedule() }
    }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            busy = true
            message = null
            app.scope.launch {
                val result = try {
                    val new = app.adhan.add(uri)
                    // The first one is meant to be used; another one waits to be chosen.
                    app.reminderPrefs.change { if (app.adhan.forAll(it) == null) it.copy(adhanFile = new.id) else it }
                    R.string.adhan_added
                } catch (_: IOException) {
                    R.string.adhan_not_added
                } catch (_: SecurityException) {
                    R.string.adhan_not_added
                }
                withContext(Dispatchers.Main) { recordings = app.adhan.all(); message = result; busy = false }
            }
        }
    }
    fun add() = pick.launch(arrayOf("audio/*"))

    CardScreen(stringResource(R.string.adhan_title), onBack) {
        val s = saved ?: return@CardScreen
        val chosen = recordings.find { it.id == app.adhan.forAll(s) }
        val fajr = recordings.find { it.id == app.adhan.forFajr(s) }
        val same = stringResource(R.string.adhan_same)
        val onlyNotified = stringResource(R.string.adhan_fajr_quiet)
        // "The same" is said only of a recording that the user added: the app's own two are not the same.
        val sameAtFajr = chosen?.own == false && s.adhanFajr != AdhanLibrary.QUIET && !app.adhan.has(s.adhanFajr)
        Group {
            SwitchRow(stringResource(R.string.adhan_on), switch.on, stringResource(R.string.adhan_on_text), switch.change)
            AdhanMissing(switch, Modifier.padding(horizontal = Space.inside))
            RowLine()
            ValueRow(stringResource(R.string.adhan_which), chosen?.let { recordingName(it) } ?: stringResource(R.string.adhan_none)) { choosing = Choosing.ALL }
            RowLine()
            ValueRow(stringResource(R.string.adhan_fajr), if (sameAtFajr) same else fajr?.let { recordingName(it) } ?: onlyNotified) { choosing = Choosing.FAJR }
            if (fajr != null) {
                RowLine()
                SwitchRow(stringResource(R.string.adhan_fajr_silent), s.adhanFajrSilent, stringResource(R.string.adhan_fajr_silent_text) + "\n" + stringResource(R.string.adhan_fajr_volume)) { on -> save { it.copy(adhanFajrSilent = on) } }
                nextFajr(app)?.takeIf { switch.on && s.quietCoversFajr(it) }?.let { Note(stringResource(R.string.adhan_fajr_in_quiet, localTime(it)), Modifier.padding(bottom = 10.dp)) }
            }
            RowLine()
            if (alarmsAreMute()) Note(stringResource(R.string.adhan_no_volume), Modifier.padding(top = 10.dp), MaterialTheme.colorScheme.primary)
            Volume(s.adhanVolume, trial::setVolume) { v -> save { it.copy(adhanVolume = v) } }
        }
        if (switch.on) AdhanExact(app)
        Group(stringResource(R.string.adhan_recordings)) {
            recordings.forEachIndexed { i, r ->
                if (i > 0) RowLine()
                val playing = trial.plays(r.id)
                val called = recordingName(r)
                val press = { message = if (trial.press(r.id, s.adhanVolume)) null else R.string.adhan_not_played }
                LineItem(
                    called, text = if (r.own) stringResource(if (r.fajr) R.string.adhan_fajr_own_text else R.string.adhan_own_text) else null, leading = {
                        FilledIconButton(press, Modifier.padding(end = 14.dp).size(44.dp)) {
                            Icon(painterResource(if (playing) R.drawable.ic_pause else R.drawable.ic_play), stringResource(if (playing) R.string.adhan_pause else R.string.adhan_play) + " " + called, Modifier.size(24.dp))
                        }
                    },
                ) { if (!r.own) IconAction(R.drawable.ic_delete, stringResource(R.string.delete) + " " + called, { removing = r }, tint = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            message?.let { Note(stringResource(it), color = MaterialTheme.colorScheme.primary) }
            SideButton(stringResource(if (busy) R.string.backup_working else R.string.adhan_add), ::add, Modifier.fillMaxWidth().padding(horizontal = Space.inside).padding(top = 14.dp), enabled = !busy)
        }
        Text(stringResource(R.string.adhan_rights) + "\n\n" + stringResource(R.string.adhan_respects), Modifier.padding(horizontal = 16.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

        choosing?.let { which ->
            val names = recordings.map { it to recordingName(it) }
            if (which == Choosing.ALL) ChoiceSheet(stringResource(R.string.adhan_which), names.filter { !it.first.fajr }.map { (r, name) -> r.id to name }, chosen?.id, { choosing = null }) { id -> save { it.copy(adhanFile = id) } }
            else ChoiceSheet(
                stringResource(R.string.adhan_fajr),
                (if (chosen?.own == false) listOf<Pair<String?, String>>(null to same) else emptyList()) + names.filter { it.first.fajr }.map { (r, name) -> r.id to name } +
                    (AdhanLibrary.QUIET to onlyNotified) + names.filter { !it.first.fajr }.map { (r, name) -> r.id to name },
                if (sameAtFajr) null else fajr?.id ?: AdhanLibrary.QUIET, { choosing = null },
            ) { id -> save { it.copy(adhanFajr = id) } }
        }
        removing?.let { r ->
            AlertDialog(
                onDismissRequest = { removing = null },
                title = { Text(r.name) },
                text = { Text(stringResource(R.string.adhan_delete_text)) },
                confirmButton = {
                    TextButton({
                        removing = null
                        trial.stop()
                        app.adhan.remove(r.id)
                        recordings = app.adhan.all()
                        save { x ->
                            x.copy(
                                adhanFile = if (x.adhanFile == r.id) recordings.first().id else x.adhanFile,
                                adhanFajr = x.adhanFajr.takeIf { it != r.id },
                            )
                        }
                    }) { Text(stringResource(R.string.delete)) }
                },
                dismissButton = { TextButton({ removing = null }) { Text(stringResource(R.string.cancel)) } },
            )
        }
    }
}

@Composable
internal fun recordingName(r: AdhanRecording) = if (r.own) stringResource(if (r.fajr) R.string.adhan_fajr_own else R.string.adhan_own) else r.name

@Composable
private fun Volume(percent: Int, onMove: (Int) -> Unit, onSave: (Int) -> Unit) {
    val at = remember(percent) { SliderState(percent.toFloat(), 18, 5f..100f) }
    val name = stringResource(R.string.adhan_volume)
    val value = localNumber(at.value.roundToInt()) + "%"
    Column(Modifier.fillMaxWidth().padding(horizontal = Space.inside, vertical = 12.dp)) {
        Row {
            Column(Modifier.weight(1f)) {
                Text(name, style = MaterialTheme.typography.rowName.snug())
                Text(stringResource(R.string.adhan_volume_text), style = MaterialTheme.typography.bodySmall.snug(), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(value, Modifier.clearAndSetSemantics {}, style = MaterialTheme.typography.rowName.snug(), color = MaterialTheme.colorScheme.primary)
        }
        LightSlider(at, { at.value = it; onMove(it.roundToInt()) }, Modifier.semantics { contentDescription = name; stateDescription = value }) { onSave(at.value.roundToInt()) }
    }
}
