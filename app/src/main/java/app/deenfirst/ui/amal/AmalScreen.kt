// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.amal

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.deenfirst.DeenFirstApp
import app.deenfirst.R
import app.deenfirst.data.Change
import app.deenfirst.data.ChangeKind
import app.deenfirst.data.db.AmalEntity
import app.deenfirst.data.db.AmalKind
import app.deenfirst.data.db.AmalLabel
import app.deenfirst.ui.PauseRow
import app.deenfirst.ui.PendingCard
import app.deenfirst.ui.ReminderRow
import app.deenfirst.ui.SwitchRow
import app.deenfirst.ui.TimeDialog
import app.deenfirst.ui.components.AddChip
import app.deenfirst.ui.components.Chips
import app.deenfirst.ui.components.EmptyState
import app.deenfirst.ui.components.FormField
import app.deenfirst.ui.components.FormSheet
import app.deenfirst.ui.components.Group
import app.deenfirst.ui.components.GroupTitle
import app.deenfirst.ui.components.IconAction
import app.deenfirst.ui.components.LineItem
import app.deenfirst.ui.components.MainButton
import app.deenfirst.ui.components.NameWithLock
import app.deenfirst.ui.components.Note
import app.deenfirst.ui.components.Pills
import app.deenfirst.ui.components.Ring
import app.deenfirst.ui.components.RowLine
import app.deenfirst.ui.components.SideButton
import app.deenfirst.ui.digits
import app.deenfirst.ui.localTime
import app.deenfirst.ui.quran.GreenFrame
import app.deenfirst.ui.quran.GreenPage
import app.deenfirst.ui.quran.GreenTop
import app.deenfirst.ui.quran.OnSheet
import app.deenfirst.ui.quran.localNumber
import app.deenfirst.ui.rememberRuleChange
import app.deenfirst.ui.theme.Green
import app.deenfirst.ui.theme.Space
import app.deenfirst.ui.theme.snug
import app.deenfirst.ui.today.rememberTap
import app.deenfirst.ui.today.rememberToday
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

@Composable
fun labelText(label: AmalLabel): String = stringResource(
    when (label) {
        AmalLabel.FARD -> R.string.label_fard
        AmalLabel.SUNNAH -> R.string.label_sunnah
        AmalLabel.MUSTAHAB -> R.string.label_mustahab
        AmalLabel.PERSONAL -> R.string.label_personal
    },
)

/** Quick-add suggestions. They are personal goals by default: no ruling or number is claimed (C12). */
internal data class Suggestion(val name: Int, val kind: AmalKind, val target: Int)

internal val suggestions = listOf(
    Suggestion(R.string.sugg_istighfar, AmalKind.COUNTER, 100),
    Suggestion(R.string.sugg_durood, AmalKind.COUNTER, 100),
    Suggestion(R.string.sugg_tasbih, AmalKind.COUNTER, 33),
    Suggestion(R.string.sugg_morning, AmalKind.CHECK, 1),
    Suggestion(R.string.sugg_evening, AmalKind.CHECK, 1),
)

@Composable
fun AmalScreen(app: DeenFirstApp, onDuas: () -> Unit, onSettings: () -> Unit, onCounter: (Long) -> Unit) {
    val change = rememberRuleChange(app)
    val day = rememberToday()
    val pausedNow by remember(day) { app.goals.pausedOn(day) }.collectAsStateWithLifecycle(null)
    val amalNow by app.goals.activeAmal.collectAsStateWithLifecycle(null)
    // The day comes with the counts, so that those of yesterday are never taken for today's.
    val stored = remember(day) { app.goals.amalLogs(day).map { day to it } }.collectAsStateWithLifecycle(null)
    val counts = remember(day) { derivedStateOf { stored.value?.takeIf { it.first == day }?.second } }
    val scope = rememberCoroutineScope()
    val tap = rememberTap(app)
    var editing by remember { mutableStateOf<AmalEntity?>(null) }

    val amal = amalNow.orEmpty()
    val paused = pausedNow.orEmpty()
    val known by remember(day) { derivedStateOf { counts.value != null && amalNow != null && pausedNow != null } }

    // The last chosen counter of today, otherwise the first open one. While the page is open it stays, whatever happens to the others.
    var picked by rememberSaveable { mutableStateOf<Long?>(null) }
    var pickedOn by rememberSaveable { mutableStateOf("") }
    var opened by remember { mutableStateOf(false) }
    // The counts are looked at only while nothing is picked: this page must not be built again with every touch.
    if (known) {
        if (!opened) {
            picked = pickAtOpening(amal, paused, counts.value.orEmpty(), picked.takeIf { pickedOn == day })
            opened = true
        } else if (amal.isEmpty()) picked = null
        else if (picked == null) picked = firstOpen(amal, paused, counts.value.orEmpty())
        pickedOn = day
    }
    val arch by remember(day) { derivedStateOf { if (counts.value == null || amalNow == null || pausedNow == null) null else inArch(amalNow.orEmpty(), pausedNow.orEmpty(), counts.value.orEmpty(), picked) } }
    val counted = (arch as? InArch.Counter)?.amal?.let { a -> key(a.id) { rememberCounted(app, a, day) { counts.value?.get(a.id) ?: 0 } } }

    val add = { editing = AmalEntity(name = "", kind = AmalKind.COUNTER, dailyTarget = 33, sortOrder = amal.size) }
    val names = suggestions.associate { it.name to stringResource(it.name) }

    val list = rememberLazyListState()
    val top = remember { GreenTop() }
    val button = remember { mutableIntStateOf(Int.MAX_VALUE) }
    val away by remember { derivedStateOf { list.firstVisibleItemIndex > 0 || button.intValue - list.firstVisibleItemScrollOffset < top.end } }
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        GreenFrame(top, list, { 0f }, null, { Box(OnSheet) { AmalHead(counted, { away }, onSettings) } }, HEAD_BELOW) {
            GreenPage(top, list, { 0f }, {
                BeadStage(counted, { top.end }, MaterialTheme.colorScheme.background, onFull = (arch as? InArch.Counter)?.amal?.let { a -> { onCounter(a.id) } }, onButton = { button.intValue = it })
            }, Green.HEAD, HEAD_BELOW) {
                item(key = "pending") { Box(OnSheet.padding(horizontal = 16.dp)) { PendingCard(app, setOf(ChangeKind.AMAL, ChangeKind.PAUSE)) } }
                item {
                    Group(if (amal.isEmpty()) null else stringResource(R.string.amal_yours), OnSheet.padding(horizontal = Space.edge)) {
                        if (amal.isEmpty()) EmptyState(stringResource(R.string.amal_empty), icon = R.drawable.ic_amal)
                        amal.forEachIndexed { i, a ->
                            if (i > 0) RowLine()
                            key(a.id) {
                                val count = counts.value?.get(a.id) ?: 0
                                AmalRow(a, count, a.id in paused, (arch as? InArch.Counter)?.amal?.id == a.id, {
                                    if (a.kind == AmalKind.COUNTER) onCounter(a.id)
                                    else { tap(); scope.launch { app.goals.addToAmal(a, if (count > 0) -1 else 1, day) } }
                                }) { editing = a }
                            }
                        }
                    }
                }
                // Everything that adds to the list stands together: first what is not on it yet, then the user's own.
                item {
                    val more = suggestions.filter { s -> amal.none { it.name == names[s.name] } }
                    Group(stringResource(if (more.isEmpty()) R.string.amal_add else R.string.amal_suggestions), OnSheet.padding(horizontal = Space.edge).padding(top = Space.between)) {
                        Column(Modifier.padding(horizontal = Space.inside), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            if (more.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                more.forEach { s ->
                                    val name = names.getValue(s.name)
                                    AddChip(name) { editing = AmalEntity(name = name, kind = s.kind, dailyTarget = s.target, sortOrder = amal.size) }
                                }
                            }
                            if (amal.isEmpty()) MainButton(stringResource(R.string.amal_add_own), add, Modifier.fillMaxWidth())
                            else SideButton(stringResource(R.string.amal_add_own), add, Modifier.fillMaxWidth())
                        }
                    }
                }
                item {
                    Group(modifier = OnSheet.padding(horizontal = Space.edge).padding(top = Space.between)) {
                        LineItem(stringResource(R.string.dua_title), text = stringResource(R.string.dua_entry), icon = R.drawable.ic_duas, onClick = onDuas)
                    }
                }
            }
        }
    }

    editing?.let { a ->
        AmalDialog(
            initial = a,
            onDismiss = { editing = null },
            onSave = { change(Change.amal(it)); editing = null },
            paused = a.id in paused,
            onPause = { change(Change.pause(a.id, it)); editing = null },
            onDelete = if (a.id != 0L) ({ change(Change.deleteAmal(a.id)); editing = null }) else null,
        )
    }
}

/** The solid green of the head ends this far below it. */
private const val HEAD_BELOW = 4f

/** How far it is today, and how it is set. Touching it counts or marks; the pencil opens the form. */
@Composable
private fun AmalRow(a: AmalEntity, count: Int, paused: Boolean, counted: Boolean, onDo: () -> Unit, onEdit: () -> Unit) {
    val counter = a.kind == AmalKind.COUNTER
    val done = count >= a.dailyTarget && !paused
    val act = if (counter) Modifier.clickable(role = Role.Button, onClickLabel = stringResource(R.string.counter_open), onClick = onDo)
    else Modifier.toggleable(done, enabled = !paused, role = Role.Checkbox) { onDo() }
    val set = listOfNotNull(if (a.label == AmalLabel.PERSONAL) null else labelText(a.label), a.reminderMinute?.let { localTime(LocalTime.ofSecondOfDay(it * 60L)) })
    val state = when {
        paused -> stringResource(R.string.paused)
        // Its count already stands in the door above.
        counter && counted && set.isNotEmpty() -> null
        counter -> stringResource(R.string.counter_of, localNumber(count), localNumber(a.dailyTarget))
        else -> stringResource(if (done) R.string.amal_done else R.string.amal_not_yet)
    }
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(end = Space.inside), verticalAlignment = Alignment.CenterVertically) {
        Row(act.weight(1f).fillMaxHeight().heightIn(min = 64.dp).padding(start = Space.inside, top = 10.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Ring(if (paused) 0f else count.toFloat() / a.dailyTarget, done, if (paused) R.drawable.ic_pause else if (counter) R.drawable.ic_beads else R.drawable.ic_amal)
            Column(Modifier.weight(1f).padding(start = 14.dp, end = 8.dp)) {
                NameWithLock(a.name, a.lockTarget)
                Text(
                    (listOfNotNull(state) + set).joinToString(", "), style = MaterialTheme.typography.bodySmall.snug(),
                    color = if (done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        IconAction(R.drawable.ic_edit, stringResource(R.string.amal_edit) + ": " + a.name, onEdit, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun AmalDialog(
    initial: AmalEntity,
    onDismiss: () -> Unit,
    onSave: (AmalEntity) -> Unit,
    paused: Boolean,
    onPause: (LocalDate?) -> Unit,
    onDelete: (() -> Unit)?,
) {
    val context = LocalContext.current
    var reminder by remember { mutableStateOf(initial.reminderMinute) }
    var editTime by remember { mutableStateOf(false) }
    val askNotifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    var name by remember { mutableStateOf(initial.name) }
    var kind by remember { mutableStateOf(initial.kind) }
    var target by remember { mutableStateOf(initial.dailyTarget.toString()) }
    var label by remember { mutableStateOf(initial.label) }
    var lock by remember { mutableStateOf(initial.lockTarget) }
    val parsedTarget = if (kind == AmalKind.CHECK) 1 else target.toIntOrNull()?.takeIf { it in 1..99_999 }
    val valid = name.isNotBlank() && parsedTarget != null

    FormSheet(
        stringResource(if (initial.id == 0L) R.string.amal_add else R.string.amal_edit), onDismiss,
        canSave = valid, onDelete = onDelete,
        onSave = {
            onSave(initial.copy(name = name.trim(), kind = kind, dailyTarget = parsedTarget!!, label = label, lockTarget = lock, reminderMinute = reminder))
        },
    ) {
        val field = Modifier.padding(horizontal = Space.inside, vertical = 6.dp)
        FormField(name, { name = it.take(60) }, stringResource(R.string.amal_name), field)
        Pills(listOf(AmalKind.COUNTER to stringResource(R.string.amal_kind_counter), AmalKind.CHECK to stringResource(R.string.amal_kind_check)), kind, Modifier.padding(vertical = 6.dp)) { kind = it }
        if (kind == AmalKind.COUNTER) FormField(target, { target = digits(it).take(5) }, stringResource(R.string.amal_target), field, number = true)
        SwitchRow(stringResource(R.string.goal_lock_target), lock) { lock = it }
        RowLine()
        ReminderRow(stringResource(R.string.amal_reminder), reminder != null, reminder?.let { localTime(LocalTime.ofSecondOfDay(it * 60L)) }.orEmpty(), { editTime = true }) { on ->
            reminder = if (on) 9 * 60 else null
            if (on && Build.VERSION.SDK_INT >= 33 && !NotificationManagerCompat.from(context).areNotificationsEnabled()) {
                askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        if (initial.id != 0L) { RowLine(); PauseRow(paused, onPause) }
        Box(Modifier.padding(horizontal = Space.inside).padding(top = 12.dp)) { GroupTitle(stringResource(R.string.amal_label)) }
        Chips((listOf(AmalLabel.PERSONAL) + (AmalLabel.entries - AmalLabel.PERSONAL)).map { it to labelText(it) }, label) { label = it }
        if (label != AmalLabel.PERSONAL) Note(stringResource(R.string.amal_label_note))
    }
    if (editTime) {
        TimeDialog(stringResource(R.string.reminders_time), reminder ?: 0, onDismiss = { editTime = false }) { reminder = it; editTime = false }
    }
}

