// SPDX-License-Identifier: GPL-3.0-or-later
// The rules beside the goals: at prayer times, focus times, the short pause and daily limits (design/SPEC.md, section 7).
package com.duljah.app.ui.lock

import android.content.Intent
import android.provider.Settings
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.duljah.app.R
import com.duljah.app.data.Change
import com.duljah.app.data.LockPrefs
import com.duljah.app.domain.FocusSteps
import com.duljah.app.domain.FocusTime
import com.duljah.app.domain.LockRules
import com.duljah.app.domain.LockSettings
import com.duljah.app.lock.UsageToday
import com.duljah.app.ui.DaysPicker
import com.duljah.app.ui.NumberDialog
import com.duljah.app.ui.TimeDialog
import com.duljah.app.ui.ValueRow
import com.duljah.app.ui.clockSpan
import com.duljah.app.ui.components.Bar
import com.duljah.app.ui.components.Choice
import com.duljah.app.ui.components.ChoiceSheet
import com.duljah.app.ui.components.FormSheet
import com.duljah.app.ui.components.IconAction
import com.duljah.app.ui.components.IconMark
import com.duljah.app.ui.components.LineItem
import com.duljah.app.ui.components.OnOff
import com.duljah.app.ui.components.PageCard
import com.duljah.app.ui.components.outset
import com.duljah.app.ui.localTime
import com.duljah.app.ui.quran.localNumber
import com.duljah.app.ui.rememberOnResume
import com.duljah.app.ui.screens.CardScreen
import com.duljah.app.ui.screens.openSettings
import com.duljah.app.ui.theme.Space
import com.duljah.app.ui.theme.rowName
import com.duljah.app.ui.theme.section
import com.duljah.app.ui.theme.snug
import java.time.LocalTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private sealed interface Editing {
    data class Focus(val index: Int?) : Editing
    data object WhichApp : Editing
    data class Limit(val app: AppRow) : Editing
    data object NoFocus : Editing
    data object NoLimits : Editing
}

@Composable
internal fun RulesPage(
    s: LockSettings, chosen: List<AppRow>, usage: Boolean, needsPlace: Boolean, change: (Change) -> Unit,
    onBack: () -> Unit, onPrayer: () -> Unit, onPreview: () -> Unit, pending: @Composable () -> Unit,
) {
    val context = LocalContext.current
    var editing by remember { mutableStateOf<Editing?>(null) }
    CardScreen(stringResource(R.string.focus_extra), onBack) {
        Column {
            Text(stringResource(R.string.focus_extra_text), Modifier.padding(horizontal = 16.dp), style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp).snug(21.6.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
            Box(Modifier.padding(top = 12.dp)) { pending() }
            Rule(R.drawable.ic_salah, R.string.prayer_focus, stringResource(R.string.prayer_focus_text), s.prayerFocus > 0, { change(Change.prayerFocus(if (it) 15 else 0)) }) {
                if (s.prayerFocus > 0) {
                    FlowRow(Modifier.padding(top = 10.dp).selectableGroup(), Arrangement.spacedBy(8.dp), itemVerticalAlignment = Alignment.CenterVertically) {
                        listOf(10, 15, 20, 30, 45).forEach { Choice(s.prayerFocus == it, localNumber(it)) { change(Change.prayerFocus(it)) } }
                        Text(stringResource(R.string.unit_minutes), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (needsPlace) LineItem(stringResource(R.string.prayer_set_place), Modifier.padding(top = 8.dp).outset(Space.inside), text = stringResource(R.string.prayer_place_needed), icon = R.drawable.ic_place, onClick = onPrayer)
                }
            }
            Rule(R.drawable.ic_clock, R.string.focus_title, stringResource(R.string.focus_text), s.focus.isNotEmpty(), { editing = if (it) Editing.Focus(null) else Editing.NoFocus }) {
                if (s.focus.isNotEmpty()) {
                    DayBar(s.focus, Modifier.padding(top = 12.dp))
                    s.focus.forEachIndexed { i, f ->
                        Row(Modifier.padding(top = 4.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(timesOf(f, false).let { (from, to) -> stringResource(R.string.focus_span, from, to, focusDays(f)) }, Modifier.weight(1f), style = MaterialTheme.typography.rowName.snug(), fontWeight = FontWeight.SemiBold)
                            IconAction(R.drawable.ic_edit, stringResource(R.string.edit), { editing = Editing.Focus(i) }, tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
                PlainButton(stringResource(if (s.focus.isEmpty()) R.string.focus_add else R.string.focus_add_more), { editing = Editing.Focus(null) }, Modifier.outset(12.dp), R.drawable.ic_add)
            }
            Rule(
                R.drawable.ic_pause, R.string.pause_first,
                stringResource(R.string.pause_first_text, localNumber(LockRules.PAUSE_SECONDS), localNumber((LockRules.PAUSE_REST_MILLIS / 60_000).toInt())), s.pauseFirst, { change(Change.pauseFirst(it)) },
            ) { PlainButton(stringResource(R.string.pause_preview), onPreview, Modifier.outset(12.dp)) }
            val limited = chosen.filter { it.packageName in s.limits }
            Rule(R.drawable.ic_progress_fill, R.string.limit_title, stringResource(R.string.limit_text), limited.isNotEmpty(), { editing = if (it) Editing.WhichApp else Editing.NoLimits }) {
                val used = rememberUsedMinutes(limited.map { it.packageName }, usage)
                limited.forEach { a -> LimitRow(a, s.limits.getValue(a.packageName), used[a.packageName]) { editing = Editing.Limit(a) } }
                if (limited.isNotEmpty() && !usage) Column(Modifier.outset(Space.inside)) {
                    AccessPart(stringResource(R.string.lock_usage), stringResource(R.string.limit_needs_usage), false) { context.openSettings(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) }
                }
                val rest = chosen.filter { it.packageName !in s.limits }
                if (rest.size == 1) PlainButton(stringResource(R.string.limit_add_to, rest.first().label), { editing = Editing.Limit(rest.first()) }, Modifier.outset(12.dp), R.drawable.ic_add)
                else if (rest.size > 1) PlainButton(stringResource(R.string.limit_add), { editing = Editing.WhichApp }, Modifier.outset(12.dp), R.drawable.ic_add)
            }
            Text(stringResource(R.string.lock_limits_text), Modifier.padding(top = 14.dp).padding(horizontal = 16.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    val close = { editing = null }
    when (val e = editing) {
        null -> Unit
        is Editing.Focus -> FocusDialog(
            e.index?.let(s.focus::getOrNull), onDismiss = close,
            onSave = { f -> change(Change.focus(s.focus.filterIndexed { i, _ -> i != e.index } + f)); close() },
            onDelete = e.index?.let { index -> { change(Change.focus(s.focus.filterIndexed { i, _ -> i != index })); close() } },
        )
        Editing.WhichApp -> chosen.filter { it.packageName !in s.limits }.let { rest ->
            if (rest.size == 1) LaunchedEffect(Unit) { editing = Editing.Limit(rest.first()) }
            else ChoiceSheet(stringResource(R.string.limit_which), rest.map { it to it.label }, null as AppRow?, { if (editing == e) close() }) { editing = Editing.Limit(it!!) }
        }
        is Editing.Limit -> NumberDialog(
            e.app.label, stringResource(if (usage) R.string.limit_text else R.string.limit_needs_usage),
            s.limits[e.app.packageName], LockPrefs.LIMIT_MINUTES, none = stringResource(R.string.limit_none), onDismiss = close,
        ) { change(Change.limit(e.app.packageName, it)); close() }
        Editing.NoFocus -> Remove(R.string.focus_remove_all, close) { change(Change.focus(emptyList())) }
        Editing.NoLimits -> Remove(R.string.limit_remove_all, close) { s.limits.keys.forEach { change(Change.limit(it, null)) } }
    }
}

/** Switching off a rule removes what was set in it, so it is said before. */
@Composable
private fun Remove(@StringRes text: Int, onDismiss: () -> Unit, onRemove: () -> Unit) = AlertDialog(
    onDismissRequest = onDismiss, text = { Text(stringResource(text)) },
    confirmButton = { TextButton({ onRemove(); onDismiss() }) { Text(stringResource(R.string.focus_remove)) } },
    dismissButton = { TextButton(onDismiss) { Text(stringResource(R.string.cancel)) } },
)

/** One rule: its name with a switch, one sentence, and what belongs to it. */
@Composable
private fun Rule(@DrawableRes icon: Int, @StringRes title: Int, text: String, on: Boolean, onChange: (Boolean) -> Unit, more: @Composable ColumnScope.() -> Unit) {
    PageCard(Modifier.padding(top = 10.dp)) { Column(Modifier.padding(horizontal = Space.inside, vertical = 8.dp)) {
        Row(Modifier.fillMaxWidth().toggleable(on, role = Role.Switch, onValueChange = onChange).heightIn(min = 48.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
            IconMark(icon)
            Text(stringResource(title), Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.section.snug())
            OnOff(on, null)
        }
        Text(text, Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodyMedium.snug(20.25.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
        more()
    } }
}

/** The day from midnight to midnight, with the focus times filled in. */
@Composable
private fun DayBar(times: List<FocusTime>, modifier: Modifier) = Column(modifier.fillMaxWidth().clearAndSetSemantics { }) {
    val c = MaterialTheme.colorScheme
    val mirrored = LocalLayoutDirection.current == LayoutDirection.Rtl
    Canvas(Modifier.fillMaxWidth().height(34.dp).clip(CircleShape).background(c.surfaceContainerLow)) {
        times.flatMap { FocusSteps.parts(it) }.forEach { (from, to) ->
            val width = size.width * (to - from) / DAY
            val x = size.width * from / DAY
            drawRoundRect(c.primary, Offset(if (mirrored) size.width - x - width else x, 0f), Size(width, size.height), CornerRadius(6.dp.toPx()))
        }
    }
    Row(Modifier.padding(top = 4.dp).fillMaxWidth(), Arrangement.SpaceBetween) {
        val marks = listOf(R.string.day_midnight, R.string.day_morning, R.string.day_noon, R.string.day_evening, R.string.day_midnight)
        marks.filterIndexed { i, _ -> i % 2 == 0 || LocalDensity.current.fontScale <= 1.3f }.forEach { Text(stringResource(it), style = MaterialTheme.typography.bodySmall.snug(), color = c.onSurfaceVariant) }
    }
}

private const val DAY = 24 * 60f

@Composable
private fun LimitRow(a: AppRow, limit: Int, used: Int?, onClick: () -> Unit) = Row(
    Modifier.padding(top = 6.dp).fillMaxWidth().clickable(role = Role.Button, onClickLabel = stringResource(R.string.edit), onClick = onClick).heightIn(min = 56.dp).padding(vertical = 6.dp),
    Arrangement.spacedBy(14.dp), Alignment.CenterVertically,
) {
    AppIcon(a.icon, 40.dp)
    Column(Modifier.weight(1f), Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(a.label, Modifier.weight(1f), style = MaterialTheme.typography.rowName.snug())
            Text(
                if (used == null) stringResource(R.string.minutes_value, localNumber(limit)) else stringResource(R.string.limit_used, localNumber(limit), localNumber(used)),
                style = MaterialTheme.typography.bodyMedium.snug(), fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary,
            )
        }
        if (used != null) Bar(used.toFloat() / limit, height = 7.dp)
    }
}

/** How long each app was in front today, as Android knows it. Empty without usage access: then nothing is said about it. */
@Composable
private fun rememberUsedMinutes(apps: List<String>, usage: Boolean): Map<String, Int> {
    val context = LocalContext.current
    val visit = rememberOnResume { Any() }
    val used by produceState(emptyMap<String, Int>(), apps, usage, visit) {
        value = if (!usage) emptyMap() else withContext(Dispatchers.IO) { UsageToday(context).let { today -> apps.associateWith { today.seconds(it) / 60 } } }
    }
    return used
}

@Composable
private fun clockAt(minute: Int): String = localTime(LocalTime.ofSecondOfDay(minute * 60L))

@Composable
private fun timesOf(f: FocusTime, brief: Boolean): Pair<String, String> =
    clockSpan(LocalTime.ofSecondOfDay(f.start * 60L), LocalTime.ofSecondOfDay(f.end * 60L), LocalConfiguration.current.locales[0], brief)

/** As short as it can be said, for the small tile. */
@Composable
internal fun focusTimes(f: FocusTime): String = timesOf(f, true).let { (from, to) -> "$from – $to" }

@Composable
private fun focusDays(f: FocusTime): String {
    val locale = LocalConfiguration.current.locales[0]
    return if (f.days.size == 7) stringResource(R.string.every_day)
    else f.days.sorted().joinToString { it.getDisplayName(java.time.format.TextStyle.SHORT_STANDALONE, locale) }
}

@Composable
private fun FocusDialog(focus: FocusTime?, onDismiss: () -> Unit, onSave: (FocusTime) -> Unit, onDelete: (() -> Unit)?) {
    var f by remember { mutableStateOf(focus ?: FocusTime(21 * 60, 6 * 60)) }
    var time by remember { mutableStateOf<Boolean?>(null) } // true: start, false: end
    FormSheet(stringResource(R.string.focus_title), onDismiss, canSave = f.days.isNotEmpty() && f.start != f.end, onSave = { onSave(f) }, onDelete = onDelete) {
        ValueRow(stringResource(R.string.focus_from), clockAt(f.start)) { time = true }
        ValueRow(stringResource(R.string.focus_to), clockAt(f.end)) { time = false }
        DaysPicker(f.days) { f = f.copy(days = it) }
    }
    time?.let { start ->
        TimeDialog(stringResource(if (start) R.string.focus_from else R.string.focus_to), if (start) f.start else f.end, onDismiss = { time = null }) {
            f = if (start) f.copy(start = it) else f.copy(end = it)
            time = null
        }
    }
}
