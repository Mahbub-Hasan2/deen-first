// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.lock

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.deenfirst.DeenFirstApp
import app.deenfirst.R
import app.deenfirst.data.Change
import app.deenfirst.data.LockPrefs
import app.deenfirst.domain.FocusTime
import app.deenfirst.domain.LockMode
import app.deenfirst.domain.LockSettings
import app.deenfirst.domain.LoosenDelay
import app.deenfirst.lock.LockController
import app.deenfirst.lock.SafeApps
import app.deenfirst.ui.DaysPicker
import app.deenfirst.ui.NumberDialog
import app.deenfirst.ui.PendingCard
import app.deenfirst.ui.TimeDialog
import app.deenfirst.ui.ValueRow
import app.deenfirst.ui.localTime
import app.deenfirst.ui.quran.localNumber
import app.deenfirst.ui.rememberOnResume
import app.deenfirst.ui.rememberRuleChange
import app.deenfirst.ui.screens.ChoiceRow
import app.deenfirst.ui.screens.SectionTitle
import app.deenfirst.ui.screens.SubScreen
import app.deenfirst.ui.screens.openSettings
import java.time.LocalTime
import java.time.format.TextStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private class AppRow(val packageName: String, val label: String, val icon: ImageBitmap, val messaging: Boolean)

/** Dialogs of this screen; one at a time. */
private sealed interface Editing {
    data object Count : Editing
    data object Minutes : Editing
    data class Limit(val app: AppRow) : Editing
    data class Messaging(val app: AppRow) : Editing
    data class Focus(val index: Int?) : Editing
    data object Reliable : Editing
}

@Composable
fun LockScreen(app: DeenFirstApp, onBack: () -> Unit) {
    val context = LocalContext.current
    val settings by app.lockPrefs.settings.collectAsStateWithLifecycle(null)
    val status by app.lockStatus.today.collectAsStateWithLifecycle(null)
    val access = rememberOnResume { LockController.access(context) }
    val hasReliable = remember { LockController.reliableModeExists(context) }
    val change = rememberRuleChange(app)
    var editing by remember { mutableStateOf<Editing?>(null) }
    val apps by produceState<List<AppRow>?>(null) {
        value = withContext(Dispatchers.IO) {
            SafeApps.choosable(context).map { AppRow(it.packageName, it.label, it.icon.toBitmap(96, 96).asImageBitmap(), it.messaging) }
        }
    }
    LaunchedEffect(access, settings) { LockController.sync(app) }

    SubScreen(stringResource(R.string.lock_title), onBack) {
        val s = settings ?: return@SubScreen
        Text(stringResource(R.string.lock_text), style = MaterialTheme.typography.bodyMedium)
        Text(stringResource(R.string.lock_limits_text), style = MaterialTheme.typography.bodySmall)
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.lock_enable), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            Switch(checked = s.enabled, onCheckedChange = { change(Change.lock(it)) })
        }
        PendingCard(app)
        if (s.enabled && status?.items?.isEmpty() == true) {
            Text(stringResource(R.string.lock_no_goals), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
        }
        if (s.enabled) {
            SectionTitle(stringResource(R.string.lock_access))
            if (access.works) {
                Text(stringResource(R.string.lock_ready), color = MaterialTheme.colorScheme.primary)
                if (s.packages.isNotEmpty()) Text(stringResource(R.string.lock_try), style = MaterialTheme.typography.bodyMedium)
            } else {
                Text(stringResource(R.string.lock_access_text), style = MaterialTheme.typography.bodyMedium)
            }
            if (!access.reliable) {
                AccessCard(R.string.lock_usage, R.string.lock_usage_text, access.usage) {
                    context.openSettings(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
                }
                AccessCard(R.string.lock_overlay, R.string.lock_overlay_text, access.overlay) {
                    context.openSettings(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}")))
                }
            }
            if (hasReliable) {
                AccessCard(R.string.lock_reliable, R.string.lock_reliable_text, access.reliable) { editing = Editing.Reliable }
            }
            BatteryCard()
        }

        SectionTitle(stringResource(R.string.lock_mode))
        ModeSection(s, change) { editing = it }

        SectionTitle(stringResource(R.string.lock_apps))
        Text(stringResource(R.string.lock_apps_text), style = MaterialTheme.typography.bodyMedium)
        val list = apps
        if (list == null) CircularProgressIndicator(Modifier.padding(16.dp))
        fun toggle(a: AppRow, on: Boolean) {
            if (on && a.messaging) editing = Editing.Messaging(a) else change(Change.app(a.packageName, on))
        }
        list?.filterNot { it.messaging }?.forEach { a -> AppLine(a, s, { toggle(a, it) }) { editing = Editing.Limit(a) } }
        val messaging = list?.filter { it.messaging }.orEmpty()
        if (messaging.isNotEmpty()) {
            SectionTitle(stringResource(R.string.lock_messaging))
            Text(stringResource(R.string.lock_messaging_text), style = MaterialTheme.typography.bodyMedium)
            messaging.forEach { a -> AppLine(a, s, { toggle(a, it) }) { editing = Editing.Limit(a) } }
        }
        if (s.limits.isNotEmpty() && !access.usage) {
            AccessCard(R.string.lock_usage, R.string.limit_needs_usage, false) { context.openSettings(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) }
        }

        SectionTitle(stringResource(R.string.focus_title))
        Text(stringResource(R.string.focus_text), style = MaterialTheme.typography.bodyMedium)
        s.focus.forEachIndexed { i, f ->
            ValueRow(focusText(f), stringResource(R.string.edit)) { editing = Editing.Focus(i) }
        }
        OutlinedButton(onClick = { editing = Editing.Focus(null) }) { Text(stringResource(R.string.focus_add)) }

        Dialogs(editing, s, change, hasUsage = access.usage) { editing = it }
    }
}

@Composable
private fun ModeSection(s: LockSettings, change: (Change) -> Unit, edit: (Editing) -> Unit) {
    listOf(
        Triple(LockMode.GENTLE, R.string.mode_gentle, R.string.mode_gentle_text),
        Triple(LockMode.BALANCED, R.string.mode_balanced, R.string.mode_balanced_text),
        Triple(LockMode.STRICT, R.string.mode_strict, R.string.mode_strict_text),
    ).forEach { (mode, name, text) ->
        ChoiceRow(stringResource(name), s.mode == mode) { change(Change.mode(mode)) }
        Text(stringResource(text), Modifier.padding(start = 44.dp, bottom = 8.dp), style = MaterialTheme.typography.bodySmall)
    }
    if (s.mode == LockMode.GENTLE) return
    ValueRow(stringResource(R.string.emergency_count), localNumber(s.emergencyCount)) { edit(Editing.Count) }
    ValueRow(stringResource(R.string.emergency_minutes), localNumber(s.emergencyMinutes)) { edit(Editing.Minutes) }
    SectionTitle(stringResource(R.string.delay_title))
    Text(stringResource(R.string.delay_text), style = MaterialTheme.typography.bodyMedium)
    listOf(
        LoosenDelay.TEN_MINUTES to R.string.delay_ten_minutes,
        LoosenDelay.ONE_HOUR to R.string.delay_one_hour,
        LoosenDelay.SIX_HOURS to R.string.delay_six_hours,
        LoosenDelay.MIDNIGHT to R.string.delay_midnight,
    ).forEach { (d, name) -> ChoiceRow(stringResource(name), s.delay == d) { change(Change.delay(d)) } }
}

@Composable
private fun AppLine(a: AppRow, s: LockSettings, onToggle: (Boolean) -> Unit, onLimit: () -> Unit) {
    val chosen = a.packageName in s.packages
    Row(
        Modifier.fillMaxWidth().toggleable(chosen, role = Role.Checkbox, onValueChange = onToggle).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(a.icon, contentDescription = null, modifier = Modifier.size(36.dp))
        Text(a.label, Modifier.weight(1f).padding(horizontal = 12.dp), style = MaterialTheme.typography.bodyLarge)
        Checkbox(checked = chosen, onCheckedChange = null)
    }
    if (chosen) {
        val limit = s.limits[a.packageName]
        TextButton(onClick = onLimit, Modifier.padding(start = 36.dp)) {
            Text(if (limit == null) stringResource(R.string.limit_add) else stringResource(R.string.limit_value, localNumber(limit)))
        }
    }
    HorizontalDivider()
}

@Composable
private fun focusText(f: FocusTime): String {
    val locale = LocalConfiguration.current.locales[0]
    val times = localTime(LocalTime.ofSecondOfDay(f.start * 60L)) + " – " + localTime(LocalTime.ofSecondOfDay(f.end * 60L))
    val days = if (f.days.size == 7) stringResource(R.string.every_day)
    else f.days.sorted().joinToString { it.getDisplayName(TextStyle.SHORT_STANDALONE, locale) }
    return "$times\n$days"
}

@Composable
private fun Dialogs(editing: Editing?, s: LockSettings, change: (Change) -> Unit, hasUsage: Boolean, show: (Editing?) -> Unit) {
    val context = LocalContext.current
    val close = { show(null) }
    when (editing) {
        null -> Unit
        Editing.Count -> NumberDialog(stringResource(R.string.emergency_count), null, s.emergencyCount, LockPrefs.EMERGENCY_COUNTS, onDismiss = close) {
            change(Change.emergencyCount(it!!)); close()
        }
        Editing.Minutes -> NumberDialog(stringResource(R.string.emergency_minutes), null, s.emergencyMinutes, LockPrefs.EMERGENCY_MINUTES, onDismiss = close) {
            change(Change.emergencyMinutes(it!!)); close()
        }
        is Editing.Limit -> NumberDialog(
            editing.app.label, stringResource(if (hasUsage) R.string.limit_text else R.string.limit_needs_usage),
            s.limits[editing.app.packageName], LockPrefs.LIMIT_MINUTES, none = stringResource(R.string.limit_none), onDismiss = close,
        ) { change(Change.limit(editing.app.packageName, it)); close() }
        is Editing.Messaging -> AlertDialog(
            onDismissRequest = close,
            title = { Text(editing.app.label) },
            text = { Text(stringResource(R.string.lock_messaging_warning)) },
            confirmButton = {
                TextButton(onClick = { change(Change.app(editing.app.packageName, true)); close() }) { Text(stringResource(R.string.lock_messaging_choose)) }
            },
            dismissButton = { TextButton(onClick = close) { Text(stringResource(R.string.cancel)) } },
        )
        is Editing.Focus -> FocusDialog(
            editing.index?.let(s.focus::getOrNull), onDismiss = close,
            onSave = { f -> change(Change.focus(s.focus.filterIndexed { i, _ -> i != editing.index } + f)); close() },
            onDelete = editing.index?.let { index -> { change(Change.focus(s.focus.filterIndexed { i, _ -> i != index })); close() } },
        )
        Editing.Reliable -> ReliableExplanation(onDismiss = close) {
            close()
            context.openSettings(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
    }
}

@Composable
private fun FocusDialog(focus: FocusTime?, onDismiss: () -> Unit, onSave: (FocusTime) -> Unit, onDelete: (() -> Unit)?) {
    var f by remember { mutableStateOf(focus ?: FocusTime(21 * 60, 6 * 60)) }
    var time by remember { mutableStateOf<Boolean?>(null) } // true: start, false: end
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.focus_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                ValueRow(stringResource(R.string.focus_from), localTime(LocalTime.ofSecondOfDay(f.start * 60L))) { time = true }
                ValueRow(stringResource(R.string.focus_to), localTime(LocalTime.ofSecondOfDay(f.end * 60L))) { time = false }
                DaysPicker(f.days) { f = f.copy(days = it) }
            }
        },
        confirmButton = {
            TextButton(enabled = f.days.isNotEmpty() && f.start != f.end, onClick = { onSave(f) }) { Text(stringResource(R.string.save)) }
        },
        dismissButton = {
            Row {
                if (onDelete != null) TextButton(onClick = onDelete) { Text(stringResource(R.string.delete)) }
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
            }
        },
    )
    time?.let { start ->
        TimeDialog(stringResource(if (start) R.string.focus_from else R.string.focus_to), if (start) f.start else f.end, onDismiss = { time = null }) {
            f = if (start) f.copy(start = it) else f.copy(end = it)
            time = null
        }
    }
}

/** Shown in full before Android's accessibility settings, so that nobody turns it on without knowing what it does (PRD 4.8). */
@Composable
private fun ReliableExplanation(onDismiss: () -> Unit, onContinue: () -> Unit) {
    Dialog(onDismiss, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Surface(Modifier.fillMaxSize()) {
            Column(
                Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(stringResource(R.string.lock_reliable), style = MaterialTheme.typography.headlineMedium)
                listOf(R.string.reliable_what, R.string.reliable_sees, R.string.reliable_never_reads, R.string.reliable_never_sends, R.string.reliable_off)
                    .forEach { Text(stringResource(it), style = MaterialTheme.typography.bodyLarge) }
                Button(onClick = onContinue, Modifier.fillMaxWidth()) { Text(stringResource(R.string.reliable_agree)) }
                OutlinedButton(onClick = onDismiss, Modifier.fillMaxWidth()) { Text(stringResource(R.string.cancel)) }
            }
        }
    }
}

/** Some phones stop background work to save battery; the steps differ by maker. */
@Composable
private fun BatteryCard() {
    val context = LocalContext.current
    val unrestricted = rememberOnResume { context.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(context.packageName) }
    val guide = remember { batteryGuide(Build.MANUFACTURER) }
    Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(R.string.battery_title), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.battery_text), style = MaterialTheme.typography.bodyMedium)
            Text(stringResource(guide), style = MaterialTheme.typography.bodyMedium)
            if (unrestricted) Text(stringResource(R.string.lock_allowed), color = MaterialTheme.colorScheme.primary)
            else OutlinedButton(onClick = { context.openSettings(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) }) {
                Text(stringResource(R.string.open_settings))
            }
        }
    }
}

@StringRes
internal fun batteryGuide(maker: String): Int = when (maker.lowercase(java.util.Locale.ROOT)) {
    "xiaomi", "redmi", "poco" -> R.string.battery_xiaomi
    "samsung" -> R.string.battery_samsung
    "oppo", "realme", "oneplus" -> R.string.battery_oppo
    "vivo", "iqoo" -> R.string.battery_vivo
    "huawei", "honor" -> R.string.battery_huawei
    else -> R.string.battery_other
}

@Composable
private fun AccessCard(@StringRes title: Int, @StringRes text: Int, granted: Boolean, onOpen: () -> Unit) {
    Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Column(Modifier.padding(16.dp)) {
            Text(stringResource(title), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(text), style = MaterialTheme.typography.bodyMedium)
            if (granted) Text(stringResource(R.string.lock_allowed), Modifier.padding(top = 8.dp), color = MaterialTheme.colorScheme.primary)
            else OutlinedButton(onClick = onOpen, Modifier.padding(top = 8.dp)) { Text(stringResource(R.string.open_settings)) }
        }
    }
}
