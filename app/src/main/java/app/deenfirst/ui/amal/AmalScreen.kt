// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.amal

import android.Manifest
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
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
import app.deenfirst.domain.AmalParts
import app.deenfirst.domain.LockGoal
import app.deenfirst.domain.LockItem
import app.deenfirst.i18n.SupportedLanguages
import app.deenfirst.ui.PauseRow
import app.deenfirst.ui.PendingCard
import app.deenfirst.ui.ReminderRow
import app.deenfirst.ui.SwitchRow
import app.deenfirst.ui.TimeDialog
import app.deenfirst.ui.components.Chips
import app.deenfirst.ui.components.FormField
import app.deenfirst.ui.components.FormSheet
import app.deenfirst.ui.components.GroupTitle
import app.deenfirst.ui.components.Note
import app.deenfirst.ui.components.Pills
import app.deenfirst.ui.components.RowLine
import app.deenfirst.ui.digits
import app.deenfirst.ui.localTime
import app.deenfirst.ui.quran.GreenFrame
import app.deenfirst.ui.quran.GreenPage
import app.deenfirst.ui.quran.GreenTop
import app.deenfirst.ui.quran.OnSheet
import app.deenfirst.ui.rememberRuleChange
import app.deenfirst.ui.theme.Green
import app.deenfirst.ui.theme.Space
import app.deenfirst.ui.today.rememberTap
import app.deenfirst.ui.today.rememberToday
import java.time.LocalDate
import java.time.LocalTime
import java.util.Locale
import kotlinx.coroutines.flow.first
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

/** What [name] is called in each language of the app, for names that were stored in one of them. */
internal fun inAllLanguages(context: Context, name: Int): List<String> = SupportedLanguages.all.map {
    context.createConfigurationContext(Configuration(context.resources.configuration).apply { setLocale(Locale.forLanguageTag(it.tag)) }).getString(name)
}

@Composable
fun AmalScreen(app: DeenFirstApp, onDuas: () -> Unit, onSettings: () -> Unit, onCounter: (Long) -> Unit, onPlace: () -> Unit = {}) {
    val change = rememberRuleChange(app)
    val day = rememberToday()
    val pausedNow by remember(day) { app.goals.pausedOn(day) }.collectAsStateWithLifecycle(null)
    val amalNow by app.goals.activeAmal.collectAsStateWithLifecycle(null)
    // The day comes with the counts, so that those of yesterday are never taken for today's.
    val stored = remember(day) { app.goals.amalDay(day).map { day to it } }.collectAsStateWithLifecycle(null)
    val logs = remember(day) { derivedStateOf { stored.value?.takeIf { it.first == day }?.second } }
    val counts = remember(day) { derivedStateOf { logs.value?.mapValues { it.value.count } } }
    val rules by rememberDayRules(app, day)
    // In a list, so that it is known whether one runs.
    val hands by remember { app.hand.reading.map { listOf(it) } }.collectAsStateWithLifecycle(null)
    val reading = hands?.first()
    val hand = rememberHandState()
    val scope = rememberCoroutineScope()
    val tap = rememberTap(app)
    // Kept while the user is away to choose a place for the prayer times.
    var editing by rememberSaveable(stateSaver = DraftSaver) { mutableStateOf<AmalEntity?>(null) }

    val amal = amalNow.orEmpty()
    val paused = pausedNow.orEmpty()
    val known by remember(day) { derivedStateOf { counts.value != null && amalNow != null && pausedNow != null && rules != null && hands != null } }

    // The last chosen counter of today, otherwise the first open one. While the page is open it stays, whatever happens to the others.
    var picked by rememberSaveable { mutableStateOf<Long?>(null) }
    var pickedOn by rememberSaveable { mutableStateOf("") }
    var opened by remember { mutableStateOf(false) }
    // The counts are looked at only while nothing is picked: this page must not be built again with every touch.
    if (known) {
        if (!opened) {
            picked = reading?.amal?.takeIf { id -> id !in paused && amal.any { it.id == id && it.kind == AmalKind.COUNTER } } ?: pickAtOpening(amal, paused, counts.value.orEmpty(), picked.takeIf { pickedOn == day })
            opened = true
        } else if (amal.isEmpty()) picked = null
        else if (picked == null) picked = firstOpen(amal, paused, counts.value.orEmpty())
        pickedOn = day
    }
    val arch by remember(day) { derivedStateOf { if (!known) null else inArch(amalNow.orEmpty(), pausedNow.orEmpty(), counts.value.orEmpty(), picked) } }
    val counted = (arch as? InArch.Counter)?.amal?.let { a -> rules?.let { r -> key(a.id) { rememberCounted(app, a, day, r) { logs.value?.get(a.id) } } } }

    val runs = reading?.takeIf { it.amal == (arch as? InArch.Counter)?.amal?.id }
    val time = runs?.let { rememberHandTime(app, it) }

    val add = { editing = AmalEntity(name = "", kind = AmalKind.COUNTER, dailyTarget = 33, sortOrder = amal.size) }
    val names = suggestions.associate { it.name to stringResource(it.name) }
    val suggest = { s: Suggestion -> editing = AmalEntity(name = names.getValue(s.name), kind = s.kind, dailyTarget = s.target, sortOrder = amal.size) }
    // The one in the arch is ahead of the store while a touch is written.
    val latest by rememberUpdatedState(counted)
    val inArchNow by rememberUpdatedState((arch as? InArch.Counter)?.amal?.id)
    val count = remember(day) { { id: Long -> latest?.takeIf { id == inArchNow }?.tally?.count ?: counts.value?.get(id) ?: 0 } }

    val list = rememberLazyListState()
    val top = remember { GreenTop() }
    val button = remember { mutableIntStateOf(Int.MAX_VALUE) }
    val away by remember { derivedStateOf { list.firstVisibleItemIndex > 0 || button.intValue - list.firstVisibleItemScrollOffset < top.end } }
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box {
        GreenFrame(top, list, { 0f }, null, { Box(OnSheet) { AmalHead(counted.takeIf { runs == null }, { away }, onSettings, if (counted != null && runs == null) ({ hand.step = HandStep.WAYS }) else null, (arch as? InArch.Counter)?.amal?.takeIf { runs == null }?.let { a -> { onCounter(a.id) } }) } }, HEAD_BELOW) {
            GreenPage(top, list, { 0f }, {
                BeadStage(
                    counted, { top.end }, MaterialTheme.colorScheme.background, StageRoom({ 0 }, { 0 }, { 0 }, handle = false), lit = if (arch == InArch.AllDone) BEADS else 0,
                    onButton = { button.intValue = it },
                    acts = if (runs != null && time != null) ({ HandActs(time, { hand.step = HandStep.NUMBER }) { leaveOut(app, hand, runs) } }) else null,
                    words = { if (time != null) HandWords(time, 1f) else arch?.let { ArchWords(it, amal.any { a -> a.kind == AmalKind.COUNTER && a.id !in paused }) } },
                )
            }, Green.HEAD, HEAD_BELOW) {
                item(key = "pending") { Box(OnSheet.padding(horizontal = 16.dp)) { PendingCard(app, setOf(ChangeKind.AMAL, ChangeKind.PAUSE)) } }
                // Until the list is known, neither it nor the way to a first one is shown.
                if (known && amal.isEmpty()) item(key = "first") { Box(OnSheet.padding(horizontal = 16.dp)) { FirstAmal(suggestions, names, add, suggest) } }
                if (known && amal.isNotEmpty()) {
                    item(key = "amal") {
                        Box(OnSheet.padding(horizontal = 16.dp)) {
                            TodaysAmal(amal, paused, count, (arch as? InArch.Counter)?.amal?.id, onTouch = { a ->
                                when {
                                    a.kind == AmalKind.CHECK -> { tap(); app.counting.run { app.goals.addToAmal(a, if ((app.goals.amalLogs(day).first()[a.id] ?: 0) > 0) -1 else 1, day) } }
                                    // A paused one is not asked for today; whoever wants to count it all the same has its own page.
                                    a.id in paused -> onCounter(a.id)
                                    else -> { picked = a.id; scope.launch { list.animateScrollToItem(0) } }
                                }
                            }) { editing = it }
                        }
                    }
                    item(key = "add") { Box(OnSheet) { QuickAdd(suggestions.filter { s -> amal.none { it.name == names[s.name] } }, names, add, suggest) } }
                }
                item(key = "duas") { Box(OnSheet.padding(bottom = 16.dp)) { DuasTile(onDuas) } }
            }
        }
        AddedLine(app, hand, Modifier.align(Alignment.BottomCenter))
        }
    }

    val inHand = (arch as? InArch.Counter)?.amal
    if (counted != null && inHand != null) HandSheets(app, hand, inHand, counted, reading, day)
    editing?.let { a ->
        // A saved form is there again before the lists are read.
        if (known) AmalDialog(
            app, initial = a,
            others = { it.any { item -> item.goal != LockGoal.AMAL } || amal.any { o -> o.id != a.id && o.lockTarget && o.id !in paused } },
            onPlace = { editing = it; onPlace() },
            onDismiss = { editing = null },
            onSave = { change(Change.amal(it)); editing = null },
            paused = a.id in paused,
            onPause = { change(Change.pause(a.id, it)); editing = null },
            onDelete = if (a.id != 0L) ({ change(Change.deleteAmal(a.id)); editing = null }) else null,
        )
    }
}

private val DraftSaver = listSaver<AmalEntity?, Any>(
    save = { a -> if (a == null) emptyList() else Change.amal(a).let { listOf(it.key, it.value) } },
    restore = { (id, text) -> Change.amalOf(id as String, text as String) },
)

/** The solid green of the head ends this far below it. */
private const val HEAD_BELOW = 4f

@Composable
private fun AmalDialog(
    app: DeenFirstApp,
    initial: AmalEntity,
    /** Whether something else is in the lock as well, given all that is in it. */
    others: (List<LockItem>) -> Boolean,
    onPlace: (AmalEntity) -> Unit,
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
    var shared by remember { mutableStateOf(initial.shared) }
    val choices by app.prayerPrefs.choices.collectAsStateWithLifecycle(null)
    val status by app.lockStatus.today.collectAsStateWithLifecycle(null)
    val parsedTarget = if (kind == AmalKind.CHECK) 1 else target.toIntOrNull()?.takeIf { it in 1..99_999 }
    val valid = name.isNotBlank() && parsedTarget != null
    val inParts = shared && kind == AmalKind.COUNTER && (parsedTarget == null || parsedTarget >= AmalParts.LEAST)
    fun made(count: Int) = initial.copy(name = name.trim(), kind = kind, dailyTarget = count, label = label, lockTarget = lock, reminderMinute = reminder, shared = inParts)

    FormSheet(
        stringResource(if (initial.id == 0L) R.string.amal_add else R.string.amal_edit), onDismiss,
        canSave = valid, onDelete = onDelete,
        onSave = { onSave(made(parsedTarget!!)) },
    ) {
        val field = Modifier.padding(horizontal = Space.inside, vertical = 6.dp)
        FormField(name, { name = it.take(60) }, stringResource(R.string.amal_name), field)
        Pills(listOf(AmalKind.COUNTER to stringResource(R.string.amal_kind_counter), AmalKind.CHECK to stringResource(R.string.amal_kind_check)), kind, Modifier.padding(vertical = 6.dp)) { kind = it }
        if (kind == AmalKind.COUNTER) FormField(target, { target = digits(it).take(5) }, stringResource(R.string.amal_target), field, number = true)
        if (kind == AmalKind.COUNTER) {
            // Until it is known whether there is a place, nothing is said about it.
            HowToRead(shared, parsedTarget, place = choices?.let { it.toSettings() != null } ?: true, onPlace = { onPlace(made(parsedTarget ?: initial.dailyTarget)) }) { shared = it }
            Spacer(Modifier.height(10.dp))
            RowLine()
        }
        val rule = if (!inParts || !lock) null else stringResource(R.string.amal_shared_lock) + if (others(status?.items.orEmpty())) "\n" + stringResource(R.string.amal_shared_lock_others) else ""
        SwitchRow(stringResource(R.string.goal_lock_target), lock, rule) { lock = it }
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

