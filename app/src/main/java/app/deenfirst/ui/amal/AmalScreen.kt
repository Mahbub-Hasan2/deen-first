// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.amal

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.deenfirst.DeenFirstApp
import app.deenfirst.R
import app.deenfirst.data.Change
import app.deenfirst.data.ChangeKind
import app.deenfirst.data.db.AmalEntity
import app.deenfirst.data.db.AmalKind
import app.deenfirst.data.db.AmalLabel
import app.deenfirst.domain.GoalProgress
import app.deenfirst.ui.PauseRow
import app.deenfirst.ui.PendingCard
import app.deenfirst.ui.SwitchRow
import app.deenfirst.ui.TimeDialog
import app.deenfirst.ui.ValueRow
import app.deenfirst.ui.components.AddChip
import app.deenfirst.ui.components.Chips
import app.deenfirst.ui.components.CountDoor
import app.deenfirst.ui.components.EmptyState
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
import app.deenfirst.ui.components.outset
import app.deenfirst.ui.digits
import app.deenfirst.ui.localTime
import app.deenfirst.ui.quran.localNumber
import app.deenfirst.ui.rememberRuleChange
import app.deenfirst.ui.theme.Space
import app.deenfirst.ui.theme.rowName
import app.deenfirst.ui.theme.snug
import app.deenfirst.ui.today.rememberCountHaptics
import app.deenfirst.ui.today.rememberTap
import app.deenfirst.ui.today.rememberToday
import java.time.LocalDate
import java.time.LocalTime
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
fun AmalScreen(app: DeenFirstApp, onDuas: () -> Unit, onCounter: (Long) -> Unit) {
    val change = rememberRuleChange(app)
    val day = rememberToday()
    val paused by remember(day) { app.goals.pausedOn(day) }.collectAsStateWithLifecycle(emptySet())
    val amal by app.goals.activeAmal.collectAsStateWithLifecycle(emptyList())
    val logs by remember(day) { app.goals.amalLogs(day) }.collectAsStateWithLifecycle(null)
    val scope = rememberCoroutineScope()
    val tap = rememberTap(app)
    var editing by remember { mutableStateOf<AmalEntity?>(null) }

    val add = { editing = AmalEntity(name = "", kind = AmalKind.COUNTER, dailyTarget = 33, sortOrder = amal.size) }

    val names = suggestions.associate { it.name to stringResource(it.name) }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = Space.edge, end = Space.edge, top = 4.dp, bottom = Space.between),
        verticalArrangement = Arrangement.spacedBy(Space.between),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item {
            Column(Modifier.widthIn(max = Space.maxWidth), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                PendingCard(app, setOf(ChangeKind.AMAL, ChangeKind.PAUSE))
                // Paused goals are not asked for, so they are not counted either.
                val asked = amal.filter { it.id !in paused }
                val done = asked.count { (logs?.get(it.id) ?: 0) >= it.dailyTarget }
                if (logs != null && asked.isNotEmpty()) Text(
                    stringResource(R.string.amal_today, localNumber(done), localNumber(asked.size)),
                    style = MaterialTheme.typography.rowName, color = MaterialTheme.colorScheme.primary,
                )
                // It stays while the page is open, so that a touch never counts for another one than the last touch did.
                var first by rememberSaveable(day) { mutableStateOf<Long?>(null) }
                val counters = asked.filter { it.kind == AmalKind.COUNTER }
                val chosen = counters.find { it.id == first } ?: counters.firstOrNull { (logs?.get(it.id) ?: 0) < it.dailyTarget }
                LaunchedEffect(chosen?.id, logs != null) { if (logs != null) first = chosen?.id }
                if (logs != null && chosen != null) {
                    val count = logs?.get(chosen.id) ?: 0
                    val feel = rememberCountHaptics(app, chosen.dailyTarget)
                    NextAmal(chosen, count, { scope.launch { app.goals.addToAmal(chosen, 1, day) }; feel(count + 1) }) { onCounter(chosen.id) }
                }
                Group(if (amal.isEmpty()) null else stringResource(R.string.amal_yours), Modifier.padding(top = 12.dp)) {
                    if (amal.isEmpty()) EmptyState(stringResource(R.string.amal_empty), icon = R.drawable.ic_amal)
                    amal.forEachIndexed { i, a ->
                        if (i > 0) RowLine()
                        key(a.id) {
                            val count = logs?.get(a.id) ?: 0
                            AmalRow(a, count, a.id in paused, a.id == chosen?.id, {
                                if (a.kind == AmalKind.COUNTER) onCounter(a.id)
                                else { tap(); scope.launch { app.goals.addToAmal(a, if (count > 0) -1 else 1, day) } }
                            }) { editing = a }
                        }
                    }
                }
            }
        }
        // Everything that adds to the list stands together: first what is not on it yet, then the user's own.
        item {
            val more = suggestions.filter { s -> amal.none { it.name == names[s.name] } }
            Group(stringResource(if (more.isEmpty()) R.string.amal_add else R.string.amal_suggestions), Modifier.widthIn(max = Space.maxWidth)) {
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
            Group(modifier = Modifier.widthIn(max = Space.maxWidth)) {
                LineItem(stringResource(R.string.dua_title), text = stringResource(R.string.dua_entry), icon = R.drawable.ic_quran, onClick = onDuas)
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

/** The counter that is next today, in its door, to count here or on a page of its own. */
@Composable
private fun NextAmal(a: AmalEntity, count: Int, onCount: () -> Unit, onOpen: () -> Unit) = Row(Modifier.fillMaxWidth().padding(top = 4.dp), Arrangement.spacedBy(20.dp), Alignment.CenterVertically) {
    val more = LocalDensity.current.fontScale.coerceIn(1f, 1.2f)
    val said = stringResource(R.string.counter_of, localNumber(count), localNumber(a.dailyTarget))
    CountDoor(GoalProgress(count, a.dailyTarget).fraction, Modifier.size(116.dp * more, 148.dp * more).clearAndSetSemantics {}) { ink, _ ->
        val size = if (count < 1000) 34.sp else 26.sp
        Text(localNumber(count), Modifier.padding(top = 26.dp), style = MaterialTheme.typography.displaySmall.copy(fontSize = size, fontWeight = FontWeight.SemiBold).snug(size * 1.05f), color = ink, softWrap = false)
    }
    Column(Modifier.weight(1f)) {
        Text(a.name, style = MaterialTheme.typography.titleLarge.copy(fontSize = 22.sp).snug())
        Text(said, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        FlowRow(Modifier.padding(top = 12.dp), Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp)) {
            val one = stringResource(R.string.amal_add_one)
            MainButton(stringResource(R.string.amal_plus_one, localNumber(1)), onCount, Modifier.widthIn(min = 72.dp).semantics { contentDescription = one })
            SideButton(stringResource(R.string.amal_enlarge), onOpen)
        }
    }
}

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
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), verticalAlignment = Alignment.CenterVertically) {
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
        IconAction(R.drawable.ic_edit, stringResource(R.string.amal_edit) + ": " + a.name, onEdit, Modifier.outset(4.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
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
        val field = Modifier.fillMaxWidth().padding(horizontal = Space.inside, vertical = 6.dp)
        OutlinedTextField(name, { name = it.take(60) }, field, label = { Text(stringResource(R.string.amal_name)) }, singleLine = true)
        Pills(listOf(AmalKind.COUNTER to stringResource(R.string.amal_kind_counter), AmalKind.CHECK to stringResource(R.string.amal_kind_check)), kind, Modifier.padding(vertical = 6.dp)) { kind = it }
        if (kind == AmalKind.COUNTER) {
            OutlinedTextField(
                target, { target = digits(it).take(5) }, field,
                label = { Text(stringResource(R.string.amal_target)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true,
            )
        }
        SwitchRow(stringResource(R.string.goal_lock_target), lock) { lock = it }
        RowLine()
        SwitchRow(stringResource(R.string.amal_reminder), reminder != null) { on ->
            reminder = if (on) 9 * 60 else null
            if (on && Build.VERSION.SDK_INT >= 33 && !NotificationManagerCompat.from(context).areNotificationsEnabled()) {
                askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        reminder?.let { m ->
            ValueRow(stringResource(R.string.reminders_time), localTime(LocalTime.ofSecondOfDay(m * 60L))) { editTime = true }
        }
        if (initial.id != 0L) { RowLine(); PauseRow(paused, onPause) }
        GroupTitle(stringResource(R.string.amal_label))
        Chips(AmalLabel.entries.map { it to labelText(it) }, label) { label = it }
        if (label != AmalLabel.PERSONAL) Note(stringResource(R.string.amal_label_note))
    }
    if (editTime) {
        TimeDialog(stringResource(R.string.reminders_time), reminder ?: 0, onDismiss = { editTime = false }) { reminder = it; editTime = false }
    }
}

