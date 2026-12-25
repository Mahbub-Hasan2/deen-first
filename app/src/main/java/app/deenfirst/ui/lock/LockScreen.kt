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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.deenfirst.DeenFirstApp
import app.deenfirst.R
import app.deenfirst.data.Change
import app.deenfirst.data.LockPrefs
import app.deenfirst.data.db.AmalKind
import app.deenfirst.domain.FocusState
import app.deenfirst.domain.FocusTime
import app.deenfirst.domain.GoalUnit
import app.deenfirst.domain.LockGoal
import app.deenfirst.domain.LockMode
import app.deenfirst.domain.LockRules
import app.deenfirst.domain.LockSettings
import app.deenfirst.domain.LockStatus
import app.deenfirst.domain.LoosenDelay
import app.deenfirst.lock.LockController
import app.deenfirst.lock.SafeApps
import app.deenfirst.ui.ChoiceRow
import app.deenfirst.ui.DaysPicker
import app.deenfirst.ui.NumberDialog
import app.deenfirst.ui.PendingCard
import app.deenfirst.ui.SwitchRow
import app.deenfirst.ui.TimeDialog
import app.deenfirst.ui.ValueRow
import app.deenfirst.ui.components.ChoiceSheet
import app.deenfirst.ui.components.Door
import app.deenfirst.ui.components.FormSheet
import app.deenfirst.ui.components.Group
import app.deenfirst.ui.components.LineItem
import app.deenfirst.ui.components.MainButton
import app.deenfirst.ui.components.Note
import app.deenfirst.ui.components.RowLine
import app.deenfirst.ui.components.SideButton
import app.deenfirst.ui.localTime
import app.deenfirst.ui.quran.localNumber
import app.deenfirst.ui.rememberOnResume
import app.deenfirst.ui.rememberRuleChange
import app.deenfirst.ui.screens.SubScreen
import app.deenfirst.ui.screens.openSettings
import app.deenfirst.ui.theme.Palette
import app.deenfirst.ui.theme.Space
import app.deenfirst.ui.today.focusLight
import app.deenfirst.ui.today.focusLines
import app.deenfirst.ui.today.focusTitle
import app.deenfirst.ui.today.rememberToday
import app.deenfirst.ui.today.unitText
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
    data object PrayerFocus : Editing
}

@Composable
fun LockScreen(app: DeenFirstApp, onBack: () -> Unit, onPrayer: () -> Unit, onAmal: () -> Unit) {
    val context = LocalContext.current
    val settings by app.lockPrefs.settings.collectAsStateWithLifecycle(null)
    val status by app.lockStatus.today.collectAsStateWithLifecycle(null)
    val access = rememberOnResume { LockController.access(context) }
    val hasReliable = remember { LockController.reliableModeExists(context) }
    val prayer by app.prayerPrefs.choices.collectAsStateWithLifecycle(null)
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
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            FocusHead(s, access.works, status) { change(Change.lock(it)) }
            PendingCard(app)
        }
        FirstGoals(app, status, change, onAmal)
        val permissions = @Composable {
            Group(stringResource(R.string.lock_access, localNumber(if (access.works) 3 else 2))) {
                if (access.works) {
                    LineItem(stringResource(R.string.lock_ready), icon = R.drawable.ic_check, text = if (s.packages.isNotEmpty()) stringResource(R.string.lock_try) else null)
                } else {
                    Note(stringResource(R.string.lock_access_text))
                }
                if (!access.reliable) {
                    RowLine()
                    AccessPart(R.string.lock_usage, R.string.lock_usage_text, access.usage) {
                        context.openSettings(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
                    }
                    RowLine()
                    AccessPart(R.string.lock_overlay, R.string.lock_overlay_text, access.overlay) {
                        context.openSettings(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}")))
                    }
                }
                if (hasReliable) {
                    RowLine()
                    AccessPart(R.string.lock_reliable, R.string.lock_reliable_text, access.reliable) { editing = Editing.Reliable }
                }
                RowLine()
                BatteryPart()
            }
        }
        // What is missing comes before the choice of apps; what is done comes after it.
        if (!access.works) permissions()

        val list = apps
        fun toggle(a: AppRow, on: Boolean) {
            if (on && a.messaging) editing = Editing.Messaging(a) else change(Change.app(a.packageName, on))
        }
        Group(stringResource(R.string.lock_apps, localNumber(if (access.works) 2 else 3))) {
            Note(stringResource(R.string.lock_apps_text))
            if (list == null) CircularProgressIndicator(Modifier.padding(Space.inside).align(Alignment.CenterHorizontally))
            list?.filterNot { it.messaging }?.forEach { a -> AppLine(a, s, { toggle(a, it) }) { editing = Editing.Limit(a) } }
        }
        val messaging = list?.filter { it.messaging }.orEmpty()
        if (messaging.isNotEmpty()) {
            Group(stringResource(R.string.lock_messaging)) {
                Note(stringResource(R.string.lock_messaging_text))
                messaging.forEach { a -> AppLine(a, s, { toggle(a, it) }) { editing = Editing.Limit(a) } }
            }
        }
        if (s.limits.isNotEmpty() && !access.usage) {
            Group { AccessPart(R.string.lock_usage, R.string.limit_needs_usage, false) { context.openSettings(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) } }
        }

        if (access.works) permissions()

        ModeSection(s, change) { editing = it }

        Group {
            SwitchRow(
                stringResource(R.string.pause_first), s.pauseFirst,
                stringResource(R.string.pause_first_text, localNumber(LockRules.PAUSE_SECONDS), localNumber((LockRules.PAUSE_REST_MILLIS / 60_000).toInt())),
            ) { change(Change.pauseFirst(it)) }
        }

        Group(stringResource(R.string.focus_title)) {
            Note(stringResource(R.string.focus_text))
            s.focus.forEachIndexed { i, f ->
                LineItem(focusTimes(f), text = focusDays(f), icon = R.drawable.ic_clock, onClick = { editing = Editing.Focus(i) }) {
                    Icon(painterResource(R.drawable.ic_edit), stringResource(R.string.edit), Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                RowLine()
            }
            LineItem(stringResource(R.string.focus_add), icon = R.drawable.ic_add, onClick = { editing = Editing.Focus(null) })
        }
        Group {
            ValueRow(stringResource(R.string.prayer_focus), prayerFocusText(s.prayerFocus)) { editing = Editing.PrayerFocus }
            Note(stringResource(R.string.prayer_focus_text))
            if (s.prayerFocus > 0 && prayer != null && prayer?.toSettings() == null) {
                RowLine()
                LineItem(stringResource(R.string.prayer_set_place), text = stringResource(R.string.prayer_place_needed), icon = R.drawable.ic_place, onClick = onPrayer)
            }
        }
        Text(stringResource(R.string.lock_limits_text), Modifier.padding(horizontal = 4.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

        Dialogs(editing, s, change, hasUsage = access.usage) { editing = it }
    }
}

/** What is true at this moment, the switch, and in four sentences how it goes on from there. */
@Composable
private fun FocusHead(s: LockSettings, works: Boolean, status: LockStatus?, onSwitch: (Boolean) -> Unit) {
    val state = FocusState.of(s, works, status)
    val items = status?.items.orEmpty()
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.primaryContainer) {
        Column(Modifier.padding(top = 18.dp, bottom = 8.dp)) {
            if (state != null) Row(Modifier.padding(horizontal = Space.inside).padding(bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).padding(end = 16.dp), Arrangement.spacedBy(2.dp)) {
                    Text(focusTitle(state), Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall)
                    focusLines(state, s, items).forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
                }
                Door(focusLight(state, items), Modifier.size(64.dp, 88.dp), frame = Palette.Mint, light = Palette.Glow) {
                    if (state != FocusState.DONE) Icon(painterResource(R.drawable.ic_lock), null, Modifier.size(22.dp), tint = Palette.Mint)
                }
            }
            LineItem(stringResource(R.string.lock_enable), Modifier.toggleable(s.enabled, role = Role.Switch, onValueChange = onSwitch), text = null) {
                Switch(checked = s.enabled, onCheckedChange = null, colors = SwitchDefaults.colors(checkedTrackColor = Palette.Mint, checkedThumbColor = Palette.Deep))
            }
        }
    }
    HowItWorks(s.enabled)
}

/** Open for someone who has not switched the lock on, folded for someone who uses it. */
@Composable
private fun HowItWorks(enabled: Boolean) {
    var open by rememberSaveable(enabled) { mutableStateOf(!enabled) }
    val state = stringResource(if (open) R.string.more_less else R.string.focus_how_show)
    Group(modifier = Modifier.padding(top = 12.dp)) {
        LineItem(stringResource(R.string.focus_how), icon = R.drawable.ic_info, value = state, onClick = { open = !open })
        if (open) listOf(R.string.focus_how_1, R.string.focus_how_2, R.string.focus_how_3, R.string.focus_how_4).forEach {
            Text(stringResource(it), Modifier.padding(horizontal = Space.inside, vertical = 6.dp), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/** The goals that come before the apps, all in one place. Each is the same setting as in its own form. */
@Composable
private fun FirstGoals(app: DeenFirstApp, status: LockStatus?, change: (Change) -> Unit, onAmal: () -> Unit) {
    val day = rememberToday()
    val goal by app.goals.quranGoal.collectAsStateWithLifecycle(null)
    val quranFirst by app.goals.quranGoalIsLockTarget.collectAsStateWithLifecycle(null)
    val plan by remember(day) { app.lockStatus.activePlan(day) }.collectAsStateWithLifecycle(null)
    val amal by app.goals.activeAmal.collectAsStateWithLifecycle(emptyList())
    Group(stringResource(R.string.focus_goals, localNumber(1))) {
        Note(stringResource(R.string.focus_goals_text))
        goal?.let { g -> quranFirst?.let { on ->
            // Of this goal and a serious plan in the same unit the lock asks only for the larger one.
            val covered = on && plan?.plan?.serious == true && status?.items?.count { it.goal == LockGoal.QURAN || it.goal == LockGoal.KHATM } == 1
            val amount = if (g.unit == GoalUnit.JUZ) stringResource(R.string.quran_tab_juz) else unitText(g.unit)
            SwitchRow(stringResource(R.string.today_quran_title), on, stringResource(R.string.settings_goal_value, localNumber(g.amount), amount) + if (covered) "\n" + stringResource(R.string.focus_goals_covered) else "") { change(Change.quranGoal(g, it)) }
        } }
        plan?.let {
            RowLine()
            LineItem(stringResource(R.string.khatm_title), text = stringResource(R.string.focus_goals_plan), value = stringResource(if (it.plan.serious) R.string.plan_serious else R.string.plan_normal))
        }
        amal.forEach { a ->
            RowLine()
            SwitchRow(a.name, a.lockTarget, if (a.kind == AmalKind.COUNTER) stringResource(R.string.amal_per_day, localNumber(a.dailyTarget)) else stringResource(R.string.amal_once)) { change(Change.amal(a.copy(lockTarget = it))) }
        }
        RowLine()
        LineItem(stringResource(R.string.focus_goals_amal), icon = R.drawable.ic_add, onClick = onAmal)
    }
}

@Composable
private fun ModeSection(s: LockSettings, change: (Change) -> Unit, edit: (Editing) -> Unit) {
    Group(stringResource(R.string.lock_mode)) {
        listOf(
            Triple(LockMode.GENTLE, R.string.mode_gentle, R.string.mode_gentle_text),
            Triple(LockMode.BALANCED, R.string.mode_balanced, R.string.mode_balanced_text),
            Triple(LockMode.STRICT, R.string.mode_strict, R.string.mode_strict_text),
        ).forEach { (mode, name, text) -> ChoiceRow(stringResource(name), s.mode == mode, stringResource(text)) { change(Change.mode(mode)) } }
        if (s.mode != LockMode.GENTLE) {
            RowLine()
            ValueRow(stringResource(R.string.emergency_count), localNumber(s.emergencyCount)) { edit(Editing.Count) }
            ValueRow(stringResource(R.string.emergency_minutes), localNumber(s.emergencyMinutes)) { edit(Editing.Minutes) }
        }
    }
    if (s.mode == LockMode.GENTLE) return
    Group(stringResource(R.string.delay_title)) {
        Note(stringResource(R.string.delay_text))
        listOf(
            LoosenDelay.TEN_MINUTES to R.string.delay_ten_minutes,
            LoosenDelay.ONE_HOUR to R.string.delay_one_hour,
            LoosenDelay.SIX_HOURS to R.string.delay_six_hours,
            LoosenDelay.MIDNIGHT to R.string.delay_midnight,
        ).forEach { (d, name) -> ChoiceRow(stringResource(name), s.delay == d) { change(Change.delay(d)) } }
    }
}

@Composable
private fun AppLine(a: AppRow, s: LockSettings, onToggle: (Boolean) -> Unit, onLimit: () -> Unit) {
    val chosen = a.packageName in s.packages
    Row(
        Modifier.fillMaxWidth().toggleable(chosen, role = Role.Checkbox, onValueChange = onToggle).heightIn(min = 56.dp).padding(horizontal = Space.inside, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(a.icon, contentDescription = null, modifier = Modifier.size(36.dp))
        Text(a.label, Modifier.weight(1f).padding(horizontal = 16.dp), style = MaterialTheme.typography.bodyLarge)
        Checkbox(checked = chosen, onCheckedChange = null)
    }
    if (chosen) {
        val limit = s.limits[a.packageName]
        TextButton(onClick = onLimit, Modifier.padding(start = 60.dp).heightIn(min = 48.dp)) {
            Text(if (limit == null) stringResource(R.string.limit_add) else stringResource(R.string.limit_value, localNumber(limit)))
        }
    }
}

@Composable
private fun prayerFocusText(minutes: Int): String =
    if (minutes == 0) stringResource(R.string.state_off) else stringResource(R.string.minutes_value, localNumber(minutes))

@Composable
private fun focusTimes(f: FocusTime): String =
    localTime(LocalTime.ofSecondOfDay(f.start * 60L)) + " – " + localTime(LocalTime.ofSecondOfDay(f.end * 60L))

@Composable
private fun focusDays(f: FocusTime): String {
    val locale = LocalConfiguration.current.locales[0]
    return if (f.days.size == 7) stringResource(R.string.every_day)
    else f.days.sorted().joinToString { it.getDisplayName(TextStyle.SHORT_STANDALONE, locale) }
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
        Editing.PrayerFocus -> ChoiceSheet(
            stringResource(R.string.prayer_focus), listOf(0, 10, 15, 20, 30, 45).map { it to prayerFocusText(it) }, s.prayerFocus, close,
        ) { change(Change.prayerFocus(it)) }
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
    FormSheet(stringResource(R.string.focus_title), onDismiss, canSave = f.days.isNotEmpty() && f.start != f.end, onSave = { onSave(f) }, onDelete = onDelete) {
        ValueRow(stringResource(R.string.focus_from), localTime(LocalTime.ofSecondOfDay(f.start * 60L))) { time = true }
        ValueRow(stringResource(R.string.focus_to), localTime(LocalTime.ofSecondOfDay(f.end * 60L))) { time = false }
        DaysPicker(f.days) { f = f.copy(days = it) }
    }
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
                MainButton(stringResource(R.string.reliable_agree), onContinue, Modifier.fillMaxWidth())
                SideButton(stringResource(R.string.cancel), onDismiss, Modifier.fillMaxWidth())
            }
        }
    }
}

/** Some phones stop background work to save battery; the steps differ by maker. */
@Composable
private fun BatteryPart() {
    val context = LocalContext.current
    val unrestricted = rememberOnResume { context.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(context.packageName) }
    val guide = remember { batteryGuide(Build.MANUFACTURER) }
    AccessPart(R.string.battery_title, stringResource(R.string.battery_text) + "\n" + stringResource(guide), unrestricted) {
        context.openSettings(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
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
private fun AccessPart(@StringRes title: Int, @StringRes text: Int, granted: Boolean, onOpen: () -> Unit) = AccessPart(title, stringResource(text), granted, onOpen)

/** A permission: what it is for, and whether it is given. */
@Composable
private fun AccessPart(@StringRes title: Int, text: String, granted: Boolean, onOpen: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = Space.inside, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(title), style = MaterialTheme.typography.titleMedium)
        Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (granted) Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(R.drawable.ic_check), null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
            Text(stringResource(R.string.lock_allowed), Modifier.padding(start = 6.dp), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        } else SideButton(stringResource(R.string.open_settings), onOpen, Modifier.padding(top = 6.dp))
    }
}
