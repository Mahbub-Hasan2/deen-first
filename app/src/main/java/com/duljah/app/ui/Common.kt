// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app.ui

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.duljah.app.DuljahApp
import com.duljah.app.R
import com.duljah.app.data.Change
import com.duljah.app.data.ChangeKind
import com.duljah.app.data.PendingChange
import com.duljah.app.domain.Hijri
import com.duljah.app.ui.components.Choice
import com.duljah.app.ui.components.FormField
import com.duljah.app.ui.components.IconAction
import com.duljah.app.ui.components.LineItem
import com.duljah.app.ui.components.Note
import com.duljah.app.ui.components.Notice
import com.duljah.app.ui.components.OnOff
import com.duljah.app.ui.quran.localNumber
import com.duljah.app.ui.theme.Space
import com.duljah.app.ui.theme.rowName
import com.duljah.app.ui.theme.snug
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.TextStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Changes a rule. When it has to wait, a short message says so; the lock screen lists what is waiting. */
@Composable
fun rememberRuleChange(app: DuljahApp): (Change) -> Unit {
    val context = LocalContext.current
    val message = stringResource(R.string.pending_toast)
    return { change ->
        app.scope.launch {
            val at = app.rules.request(change)
            if (at != null) withContext(Dispatchers.Main) { Toast.makeText(context, message, Toast.LENGTH_LONG).show() }
        }
    }
}

/** Softer rules that wait, each with its time and a way to cancel it (PRD 4.5). */
@Composable
fun PendingCard(app: DuljahApp, only: Set<ChangeKind>? = null) {
    val all by app.rules.pending.collectAsStateWithLifecycle(emptyList())
    val shown = all.filter { only == null || it.change.kind in only }
    if (shown.isEmpty()) return
    Notice(stringResource(R.string.pending_title), null, icon = R.drawable.ic_clock, waiting = true) {
        shown.forEach { p ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(pendingText(p), style = MaterialTheme.typography.bodyLarge)
                    Text(stringResource(R.string.pending_at, moment(p.at)), style = MaterialTheme.typography.bodySmall)
                }
                TextButton(onClick = { app.scope.launch { app.rules.cancel(p.change) } }) { Text(stringResource(R.string.pending_cancel)) }
            }
        }
    }
}

@Composable
private fun pendingText(p: PendingChange): String {
    val context = LocalContext.current
    fun appName(name: String) = runCatching {
        context.packageManager.run { getApplicationLabel(getApplicationInfo(name, 0)).toString() }
    }.getOrDefault(name)
    return when (p.change.kind) {
        ChangeKind.LOCK -> stringResource(R.string.pending_lock_off)
        ChangeKind.MODE -> stringResource(R.string.pending_mode)
        ChangeKind.APP -> stringResource(R.string.pending_app, appName(p.change.key))
        ChangeKind.LIMIT -> stringResource(R.string.pending_limit, appName(p.change.key))
        ChangeKind.FOCUS -> stringResource(R.string.pending_focus)
        ChangeKind.PRAYER_FOCUS -> stringResource(R.string.pending_prayer_focus)
        ChangeKind.PAUSE_FIRST -> stringResource(R.string.pending_pause_first)
        ChangeKind.EMERGENCY_COUNT, ChangeKind.EMERGENCY_MINUTES -> stringResource(R.string.pending_emergency)
        ChangeKind.DELAY -> stringResource(R.string.pending_delay)
        ChangeKind.QURAN_GOAL -> stringResource(R.string.pending_goal)
        ChangeKind.AMAL -> stringResource(R.string.pending_amal)
        ChangeKind.PAUSE -> stringResource(R.string.pending_pause)
        ChangeKind.KHATM -> stringResource(R.string.pending_khatm)
        ChangeKind.RESTORE -> stringResource(R.string.pending_restore)
        ChangeKind.DELETE_ALL -> stringResource(R.string.pending_delete)
    }
}

/** A moment today as a clock time, otherwise with its date. */
@Composable
fun moment(millis: Long): String {
    val t = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault())
    val clock = localTime(t.toLocalTime())
    return if (t.toLocalDate() == LocalDate.now()) clock else localDate(t.toLocalDate()) + ", " + clock
}

/** The whole row turns the switch, so that it is easy to hit and is read out as one thing. */
@Composable
fun SwitchRow(label: String, checked: Boolean, text: String? = null, onChange: (Boolean) -> Unit) {
    LineItem(label, Modifier.toggleable(checked, role = Role.Switch, onValueChange = onChange), text) {
        OnOff(checked, null, Modifier.padding(start = 12.dp))
    }
}

/** A name, what it is set to while it is on, and its switch. The value and the switch are touched on their own. */
@Composable
internal fun ReminderRow(title: String, on: Boolean, value: String, onValue: () -> Unit, text: String? = null, onChange: (Boolean) -> Unit) = LineItem(title, text = text) {
    if (on) Text(
        value, Modifier.widthIn(max = 160.dp).clip(MaterialTheme.shapes.small).clickable(role = Role.Button, onClick = onValue).heightIn(min = 48.dp).wrapContentHeight().padding(start = 8.dp, end = 14.dp),
        style = MaterialTheme.typography.labelLarge.snug(), color = MaterialTheme.colorScheme.primary, textAlign = TextAlign.End,
    )
    OnOff(on, onChange, Modifier.semantics { contentDescription = title })
}

/** A row with a value that opens an editor. */
@Composable
fun ValueRow(label: String, value: String, onClick: () -> Unit) = LineItem(label, value = value, onClick = onClick)

/** The round mark before one of several answers. */
@Composable
internal fun ChoiceMark(selected: Boolean) {
    val c = MaterialTheme.colorScheme
    Box(Modifier.size(24.dp).border(2.dp, if (selected) c.primary else c.outline, CircleShape), Alignment.Center) {
        if (selected) Box(Modifier.size(12.dp).background(c.primary, CircleShape))
    }
}

/** One of several answers. */
@Composable
fun ChoiceRow(label: String, selected: Boolean, text: String? = null, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().selectable(selected = selected, onClick = onClick, role = Role.RadioButton)
            .heightIn(min = 64.dp).padding(horizontal = Space.inside, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ChoiceMark(selected)
        Column(Modifier.padding(start = 14.dp)) {
            Text(label, style = MaterialTheme.typography.rowName.snug())
            if (text != null) Text(text, style = MaterialTheme.typography.bodySmall.snug(20.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimeDialog(title: String, minute: Int, onDismiss: () -> Unit, onSave: (Int) -> Unit) {
    val state = rememberTimePickerState(minute / 60, minute % 60)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { TimeInput(state) },
        confirmButton = { TextButton(onClick = { onSave(state.hour * 60 + state.minute) }) { Text(stringResource(R.string.save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

/** Asks for a whole number. With [none], an empty field is allowed and saves null. */
@Composable
fun NumberDialog(title: String, text: String?, value: Int?, range: IntRange, none: String? = null, onDismiss: () -> Unit, onSave: (Int?) -> Unit) {
    var input by remember { mutableStateOf(value?.toString().orEmpty()) }
    val number = input.toIntOrNull()?.takeIf { it in range }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (text != null) Text(text)
                FormField(input, { input = digits(it).take(4) }, localNumber(range.first) + " – " + localNumber(range.last), number = true)
            }
        },
        confirmButton = { TextButton(enabled = number != null, onClick = { onSave(number) }) { Text(stringResource(R.string.save)) } },
        dismissButton = {
            Row {
                if (none != null && value != null) TextButton(onClick = { onSave(null) }) { Text(none) }
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
            }
        },
    )
}

/** Keeps digits, also those typed in Bengali or Arabic, as 0-9. */
fun digits(text: String): String = text.mapNotNull { ch -> Character.digit(ch, 10).takeIf { it >= 0 }?.let { '0' + it } }.joinToString("")

/** Days of the week, starting with Saturday as in Bangladesh and most Muslim countries. */
@Composable
fun DaysPicker(selected: Set<DayOfWeek>, onChange: (Set<DayOfWeek>) -> Unit) {
    val locale = LocalConfiguration.current.locales[0]
    val c = MaterialTheme.colorScheme
    FlowRow(Modifier.fillMaxWidth().padding(horizontal = Space.inside), Arrangement.SpaceBetween, Arrangement.spacedBy(8.dp)) {
        (0L..6L).map { DayOfWeek.SATURDAY.plus(it) }.forEach { d ->
            val on = d in selected
            val name = d.getDisplayName(TextStyle.FULL_STANDALONE, locale)
            Box(
                // The circle has 44 dp and the area to touch 48.
                Modifier.heightIn(min = 48.dp).toggleable(on, role = Role.Checkbox, interactionSource = null, indication = null) { onChange(if (on) selected - d else selected + d) }.clearAndSetSemantics {
                    contentDescription = name
                    role = Role.Checkbox
                    toggleableState = ToggleableState(on)
                    onClick { onChange(if (on) selected - d else selected + d); true }
                },
                Alignment.Center,
            ) {
                Box(
                    Modifier.sizeIn(minWidth = 44.dp, minHeight = 44.dp).clip(CircleShape).then(if (on) Modifier.background(c.primary) else Modifier.border(1.dp, c.outline, CircleShape)).padding(horizontal = 6.dp),
                    Alignment.Center,
                ) { Text(d.getDisplayName(TextStyle.NARROW_STANDALONE, locale), style = MaterialTheme.typography.bodyMedium.snug(), fontWeight = if (on) FontWeight.Bold else null, color = if (on) c.onPrimary else c.onSurface) }
            }
        }
    }
}

/** Picks a date from [min] on. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateDialog(date: LocalDate, min: LocalDate, onDismiss: () -> Unit, onSave: (LocalDate) -> Unit) {
    fun millis(d: LocalDate) = d.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    val state = rememberDatePickerState(
        initialSelectedDateMillis = millis(maxOf(date, min)),
        yearRange = min.year..min.year + 10,
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis >= millis(min)
        },
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(enabled = state.selectedDateMillis != null, onClick = {
                onSave(Instant.ofEpochMilli(state.selectedDateMillis!!).atZone(ZoneOffset.UTC).toLocalDate())
            }) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    ) { DatePicker(state) }
}

/** Pausing a goal for some days. No reason is asked and nothing is counted as missed. [onPause] null ends the pause. */
@Composable
fun PauseRow(paused: Boolean, onPause: (LocalDate?) -> Unit) {
    var choosing by remember { mutableStateOf(false) }
    var pickDate by remember { mutableStateOf(false) }
    if (paused) {
        LineItem(stringResource(R.string.pause_end), onClick = { onPause(null) })
        return
    }
    LineItem(stringResource(R.string.pause), text = stringResource(R.string.pause_short), onClick = { choosing = !choosing })
    AnimatedVisibility(choosing) {
        Column {
            Note(stringResource(R.string.pause_text))
            FlowRow(Modifier.padding(horizontal = Space.inside), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(1, 3, 7).forEach { n ->
                    Choice(false, if (n == 1) stringResource(R.string.pause_today) else stringResource(R.string.days_n, localNumber(n))) { onPause(LocalDate.now().plusDays(n - 1L)) }
                }
                Choice(false, stringResource(R.string.choose_date)) { pickDate = true }
            }
        }
    }
    if (pickDate) DateDialog(LocalDate.now(), LocalDate.now(), onDismiss = { pickDate = false }) { onPause(it) }
}

@Composable
fun hijriMonthName(month: Int): String = stringResource(
    listOf(
        R.string.hijri_1, R.string.hijri_2, R.string.hijri_3, R.string.hijri_4, R.string.hijri_5, R.string.hijri_6,
        R.string.hijri_7, R.string.hijri_8, R.string.hijri_9, R.string.hijri_10, R.string.hijri_11, R.string.hijri_12,
    )[month - 1],
)

/** Day and month, where the year says nothing new. */
@Composable
fun hijriDay(h: Hijri): String = localNumber(h.day) + " " + hijriMonthName(h.month)

@Composable
fun hijriText(h: Hijri): String = stringResource(R.string.hijri_date, localNumber(h.day), hijriMonthName(h.month), localNumber(h.year))

/** A whole number that is moved up and down, such as minutes or days. */
@Composable
fun AdjustRow(label: String, value: Int, range: IntRange, text: String? = null, signed: Boolean = true, onChange: (Int) -> Unit) {
    val less = stringResource(R.string.less)
    val more = stringResource(R.string.more)
    LineItem(label, text = text) {
        IconAction(R.drawable.ic_remove, less, { onChange(value - 1) }, enabled = value > range.first)
        Text((if (signed && value > 0) "+" else "") + localNumber(value), Modifier.widthIn(min = 32.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium)
        IconAction(R.drawable.ic_add, more, { onChange(value + 1) }, enabled = value < range.last)
    }
}
