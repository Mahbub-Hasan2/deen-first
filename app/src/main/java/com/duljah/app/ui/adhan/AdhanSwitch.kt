// SPDX-License-Identifier: GPL-3.0-or-later
// Turning the adhan on and off, and hearing a recording: the same on the page Adhan and in the settings.
package com.duljah.app.ui.adhan

import android.Manifest
import android.content.Intent
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import com.duljah.app.domain.Prayer
import com.duljah.app.domain.prayersAround
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.duljah.app.DuljahApp
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.window.DialogWindowProvider
import com.duljah.app.R
import com.duljah.app.adhan.AdhanPlayer
import com.duljah.app.domain.AdhanNeed
import com.duljah.app.domain.adhanIsOn
import com.duljah.app.domain.withAdhan
import com.duljah.app.ui.components.DetailSheet
import com.duljah.app.ui.components.MainButton
import com.duljah.app.ui.components.Notice
import com.duljah.app.ui.components.QuietButton
import com.duljah.app.ui.components.SheetTitle
import com.duljah.app.ui.components.outset
import com.duljah.app.ui.prayer.PlaceEditor
import com.duljah.app.ui.rememberOnResume
import com.duljah.app.ui.screens.openSettings
import com.duljah.app.ui.theme.snug
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The one switch for the adhan. [missing] says why it stayed off after a touch, until that is put right.
 * [change] is what a touch does, [repair] what the button beside [missing] does.
 */
internal class AdhanSwitch(val on: Boolean, val missing: AdhanNeed?, val change: (Boolean) -> Unit, val repair: () -> Unit)

/** Asks for what is missing, one after the other, before it turns the adhan on. [onTurnedOn] comes only after a touch here. */
@Composable
internal fun rememberAdhanSwitch(app: DuljahApp, onTurnedOn: () -> Unit = {}): AdhanSwitch {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val saved by app.reminderPrefs.settings.collectAsStateWithLifecycle(null)
    val place by app.prayerPrefs.choices.collectAsStateWithLifecycle(null)
    fun mayNotify() = NotificationManagerCompat.from(context).areNotificationsEnabled()
    val allowed = rememberOnResume { mayNotify() }
    var refused by rememberSaveable { mutableStateOf<AdhanNeed?>(null) }
    var askPlace by rememberSaveable { mutableStateOf(false) }
    val turnedOn by rememberUpdatedState(onTurnedOn)

    fun turnOn() {
        refused = null
        scope.launch {
            withContext(app.scope.coroutineContext) {
                app.reminderPrefs.change { it.withAdhan(true, app.adhan.usable(it.adhanFile)) }
                app.reminders.reschedule()
            }
            turnedOn()
        }
    }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { if (mayNotify()) turnOn() else refused = AdhanNeed.NOTIFICATIONS }
    fun next() {
        scope.launch {
            when (AdhanNeed.first(app.prayerPrefs.choices.first().toSettings() != null, mayNotify())) {
                AdhanNeed.PLACE -> askPlace = true
                AdhanNeed.NOTIFICATIONS -> if (Build.VERSION.SDK_INT >= 33) ask.launch(Manifest.permission.POST_NOTIFICATIONS) else refused = AdhanNeed.NOTIFICATIONS
                null -> turnOn()
            }
        }
    }

    place?.takeIf { askPlace }?.let { c ->
        DetailSheet({ askPlace = false; refused = AdhanNeed.PLACE }) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 20.dp)) {
                SheetTitle(stringResource(R.string.prayer_set_place), stringResource(R.string.prayer_place_needed))
                PlaceEditor(c) { chosen ->
                    scope.launch {
                        withContext(app.scope.coroutineContext) { app.prayerPrefs.setPlace(chosen); app.reminders.reschedule() }
                        askPlace = false
                        next()
                    }
                }
            }
        }
    }

    // Before the place is read nothing is said to be missing.
    val need = AdhanNeed.first(place == null || place?.toSettings() != null, allowed)
    return AdhanSwitch(
        on = saved?.let { it.adhanIsOn(app.adhan.has(it.adhanFile), need) } == true,
        missing = refused.takeIf { it == need },
        change = { on ->
            if (on) next()
            else {
                refused = null
                app.scope.launch { app.reminderPrefs.change { it.withAdhan(false, app.adhan.usable(it.adhanFile)) }; app.reminders.reschedule() }
            }
        },
        repair = {
            if (need == AdhanNeed.NOTIFICATIONS) context.openSettings(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName))
            else next()
        },
    )
}

/** Why the adhan stayed off, and the way to put it right. */
@Composable
internal fun AdhanMissing(switch: AdhanSwitch, modifier: Modifier = Modifier) {
    val place = when (switch.missing) { null -> return; AdhanNeed.PLACE -> true; AdhanNeed.NOTIFICATIONS -> false }
    Column(modifier) {
        Text(
            stringResource(if (place) R.string.adhan_needs_place else R.string.adhan_needs_notifications), Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            style = MaterialTheme.typography.bodySmall.snug(20.sp), color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        QuietButton(stringResource(if (place) R.string.prayer_set_place else R.string.open_settings), switch.repair, Modifier.outset(12.dp))
    }
}

/** What the app says while Android does not allow exact alarms, and the way to allow them. */
@Composable
internal fun AdhanExact(app: DuljahApp, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val exact = rememberOnResume { app.reminders.canBeExact() }
    if (exact || Build.VERSION.SDK_INT < 31) return
    Notice(null, stringResource(R.string.adhan_exact), modifier, icon = R.drawable.ic_clock) {
        MainButton(stringResource(R.string.reminders_exact_allow), {
            context.openSettings(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}")))
        }, Modifier.padding(top = 8.dp))
    }
}

/** Lets one recording at a time be heard. */
@Stable
internal class AdhanTrial(private val app: DuljahApp) {
    private val player = AdhanPlayer(app) { clear() }
    private var id by mutableStateOf<String?>(null)
    private var held by mutableStateOf(false)

    fun plays(recording: String) = id == recording && !held

    /** Plays, holds or goes on. False when the recording cannot be played now. */
    fun press(recording: String, volume: Int): Boolean {
        if (plays(recording)) { player.pause(); held = true; return true }
        if (id == recording) { player.resume(); held = false; return true }
        stop()
        if (app.adhan.file(recording)?.let { player.start(it, volume) } != true) return false
        id = recording
        return true
    }

    fun setVolume(percent: Int) = player.setVolume(percent)
    fun stop() { player.stop(); clear() }
    private fun clear() { id = null; held = false }
}

/** Ends with the page or sheet it belongs to, and when the app leaves the screen. */
@Composable
internal fun rememberAdhanTrial(app: DuljahApp): AdhanTrial {
    val trial = remember { AdhanTrial(app) }
    DisposableEffect(Unit) { onDispose { trial.stop() } }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { trial.stop() }
    // The phone's volume keys now move the volume that the adhan is played with. A sheet has a window of its own.
    val activity = LocalActivity.current
    val window = (LocalView.current.parent as? DialogWindowProvider)?.window ?: activity?.window
    DisposableEffect(window) {
        val before = window?.volumeControlStream
        window?.volumeControlStream = AudioManager.STREAM_ALARM
        onDispose { before?.let { window.volumeControlStream = it } }
    }
    return trial
}

/** Whether the phone's volume for alarms is at nothing. The app does not raise it. */
@Composable
internal fun alarmsAreMute(): Boolean {
    val context = LocalContext.current
    fun mute() = context.getSystemService(AudioManager::class.java).getStreamVolume(AudioManager.STREAM_ALARM) == 0
    var mute by remember { mutableStateOf(mute()) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { mute = mute() }
    // The volume keys change it while the page is open.
    DisposableEffect(Unit) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) { override fun onChange(self: Boolean) { mute = mute() } }
        context.contentResolver.registerContentObserver(Settings.System.CONTENT_URI, true, observer)
        onDispose { context.contentResolver.unregisterContentObserver(observer) }
    }
    return mute
}

/** The next time of Fajr on the phone's own clock, by which the quiet hours go. */
@Composable
internal fun nextFajr(app: DuljahApp): LocalTime? {
    val choices by app.prayerPrefs.choices.collectAsStateWithLifecycle(null)
    val now = rememberOnResume { Instant.now() }
    return remember(choices, now) {
        choices?.let { c -> c.toSettings()?.let { s -> prayersAround(now, c.zone, s).firstOrNull { it.first == Prayer.FAJR && it.second > now } } }
            ?.second?.atZone(ZoneId.systemDefault())?.toLocalTime()
    }
}
