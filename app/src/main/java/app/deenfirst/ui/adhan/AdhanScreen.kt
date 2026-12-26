// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.adhan

import android.content.Intent
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.LocalActivity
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
import androidx.compose.runtime.DisposableEffect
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.deenfirst.DeenFirstApp
import app.deenfirst.R
import app.deenfirst.adhan.AdhanPlayer
import app.deenfirst.adhan.AdhanRecording
import app.deenfirst.domain.ReminderSettings
import app.deenfirst.ui.SwitchRow
import app.deenfirst.ui.ValueRow
import app.deenfirst.ui.components.ChoiceSheet
import app.deenfirst.ui.components.EmptyState
import app.deenfirst.ui.components.Group
import app.deenfirst.ui.components.IconAction
import app.deenfirst.ui.components.LightSlider
import app.deenfirst.ui.components.LineItem
import app.deenfirst.ui.components.MainButton
import app.deenfirst.ui.components.Note
import app.deenfirst.ui.components.Notice
import app.deenfirst.ui.components.RowLine
import app.deenfirst.ui.components.SideButton
import app.deenfirst.ui.components.outset
import app.deenfirst.ui.quran.localNumber
import app.deenfirst.ui.rememberOnResume
import app.deenfirst.ui.screens.SubScreen
import app.deenfirst.ui.screens.openSettings
import app.deenfirst.ui.theme.Space
import app.deenfirst.ui.theme.rowName
import app.deenfirst.ui.theme.snug
import java.io.IOException
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class Choosing { ALL, FAJR }

/** The recordings the user added, how they sound, and whether they are played at prayer times. */
@Composable
fun AdhanScreen(app: DeenFirstApp, onBack: () -> Unit) {
    val context = LocalContext.current
    val saved by app.reminderPrefs.settings.collectAsStateWithLifecycle(null)
    var recordings by remember { mutableStateOf(app.adhan.all()) }
    var message by remember { mutableStateOf<Int?>(null) }
    var busy by remember { mutableStateOf(false) }
    var choosing by remember { mutableStateOf<Choosing?>(null) }
    var removing by remember { mutableStateOf<AdhanRecording?>(null) }
    val exact = rememberOnResume { app.reminders.canBeExact() }

    // The recording being tried out, and whether it is held.
    var trying by remember { mutableStateOf<String?>(null) }
    var held by remember { mutableStateOf(false) }
    val player = remember { AdhanPlayer(context.applicationContext) { trying = null; held = false } }
    fun quiet() { player.stop(); trying = null; held = false }
    DisposableEffect(Unit) { onDispose { player.stop() } }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { quiet() }
    // The phone's volume keys now move the volume that the adhan is played with.
    val activity = LocalActivity.current
    DisposableEffect(activity) {
        val before = activity?.volumeControlStream
        activity?.volumeControlStream = AudioManager.STREAM_ALARM
        onDispose { before?.let { activity.volumeControlStream = it } }
    }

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
                    app.reminderPrefs.change { if (app.adhan.file(it.adhanFile) == null) it.copy(adhanFile = new.id) else it }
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

    SubScreen(stringResource(R.string.adhan_title), onBack) {
        val s = saved ?: return@SubScreen
        val chosen = recordings.find { it.id == s.adhanFile }
        val fajr = recordings.find { it.id == s.adhanFajr }
        if (recordings.isEmpty()) {
            Group {
                EmptyState(stringResource(R.string.adhan_empty), icon = R.drawable.ic_bell) {
                    MainButton(stringResource(if (busy) R.string.backup_working else R.string.adhan_add), ::add, enabled = !busy)
                }
                message?.let { Note(stringResource(it), color = MaterialTheme.colorScheme.primary) }
                Note(stringResource(R.string.adhan_rights))
            }
            return@SubScreen
        }
        Group {
            SwitchRow(stringResource(R.string.adhan_on), s.adhanOn && chosen != null, stringResource(R.string.adhan_on_text)) { on ->
                save { it.copy(adhanOn = on, prayersOn = it.prayersOn || on, adhanFile = it.adhanFile?.takeIf { f -> app.adhan.file(f) != null } ?: recordings.first().id) }
            }
            RowLine()
            ValueRow(stringResource(R.string.adhan_which), chosen?.name ?: stringResource(R.string.adhan_none)) { choosing = Choosing.ALL }
            RowLine()
            ValueRow(stringResource(R.string.adhan_fajr), fajr?.name ?: stringResource(R.string.adhan_same)) { choosing = Choosing.FAJR }
            RowLine()
            Volume(s.adhanVolume, player::setVolume) { v -> save { it.copy(adhanVolume = v) } }
        }
        if (s.adhanOn && !exact && Build.VERSION.SDK_INT >= 31) {
            Notice(null, stringResource(R.string.adhan_exact), icon = R.drawable.ic_clock) {
                MainButton(stringResource(R.string.reminders_exact_allow), {
                    context.openSettings(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}")))
                }, Modifier.padding(top = 8.dp))
            }
        }
        Group(stringResource(R.string.adhan_recordings)) {
            recordings.forEachIndexed { i, r ->
                if (i > 0) RowLine()
                val playing = trying == r.id && !held
                val press = {
                    message = null
                    when {
                        playing -> { player.pause(); held = true }
                        trying == r.id -> { player.resume(); held = false }
                        else -> {
                            quiet()
                            if (app.adhan.file(r.id)?.let { player.start(it, s.adhanVolume) } == true) trying = r.id else message = R.string.adhan_not_played
                        }
                    }
                }
                LineItem(
                    r.name, leading = {
                        FilledIconButton(press, Modifier.padding(end = 14.dp).size(44.dp)) {
                            Icon(painterResource(if (playing) R.drawable.ic_pause else R.drawable.ic_play), stringResource(if (playing) R.string.adhan_pause else R.string.adhan_play) + " " + r.name, Modifier.size(24.dp))
                        }
                    },
                ) { IconAction(R.drawable.ic_delete, stringResource(R.string.delete) + " " + r.name, { removing = r }, Modifier.outset(4.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            message?.let { Note(stringResource(it), color = MaterialTheme.colorScheme.primary) }
            SideButton(stringResource(if (busy) R.string.backup_working else R.string.adhan_add), ::add, Modifier.fillMaxWidth().padding(horizontal = Space.inside).padding(top = 14.dp), enabled = !busy)
        }
        Text(stringResource(R.string.adhan_rights) + "\n\n" + stringResource(R.string.adhan_respects), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

        choosing?.let { which ->
            val none = if (which == Choosing.FAJR) listOf<Pair<String?, String>>(null to stringResource(R.string.adhan_same)) else emptyList()
            ChoiceSheet(
                stringResource(if (which == Choosing.FAJR) R.string.adhan_fajr else R.string.adhan_which), none + recordings.map { it.id to it.name },
                if (which == Choosing.FAJR) fajr?.id else chosen?.id, { choosing = null },
            ) { id -> save { if (which == Choosing.FAJR) it.copy(adhanFajr = id) else it.copy(adhanFile = id) } }
        }
        removing?.let { r ->
            AlertDialog(
                onDismissRequest = { removing = null },
                title = { Text(r.name) },
                text = { Text(stringResource(R.string.adhan_delete_text)) },
                confirmButton = {
                    TextButton({
                        removing = null
                        quiet()
                        app.adhan.remove(r.id)
                        recordings = app.adhan.all()
                        save { x ->
                            x.copy(
                                adhanFile = if (x.adhanFile == r.id) recordings.firstOrNull()?.id else x.adhanFile,
                                adhanFajr = x.adhanFajr.takeIf { it != r.id }, adhanOn = x.adhanOn && recordings.isNotEmpty(),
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
