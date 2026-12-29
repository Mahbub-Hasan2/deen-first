// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app.ui.lock

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.duljah.app.DuljahApp
import com.duljah.app.R
import com.duljah.app.content.ayahMarker
import com.duljah.app.content.drawn
import com.duljah.app.data.LineSpacing
import com.duljah.app.data.MakeUpChoice
import com.duljah.app.data.OpenReason
import com.duljah.app.data.db.AmalKind
import com.duljah.app.domain.DailyGoalMath
import com.duljah.app.domain.Emergency
import com.duljah.app.domain.GoalProgress
import com.duljah.app.domain.GoalUnit
import com.duljah.app.domain.Hold
import com.duljah.app.domain.LockDay
import com.duljah.app.domain.LockGoal
import com.duljah.app.domain.LockItem
import com.duljah.app.domain.LockRules
import com.duljah.app.domain.LockSettings
import com.duljah.app.domain.LockStatus
import com.duljah.app.domain.QuranGoal
import com.duljah.app.domain.mayHoldLater
import com.duljah.app.ui.ChoiceRow
import com.duljah.app.ui.amal.suggestions
import com.duljah.app.ui.components.Choice
import com.duljah.app.ui.components.FocusDoor
import com.duljah.app.ui.components.IconAction
import com.duljah.app.ui.quran.QuranFont
import com.duljah.app.ui.quran.localNumber
import com.duljah.app.ui.theme.GateTheme
import com.duljah.app.ui.theme.Palette
import com.duljah.app.ui.theme.rowName
import com.duljah.app.ui.theme.section
import com.duljah.app.ui.theme.snug
import com.duljah.app.ui.today.rememberToday
import java.time.Instant
import kotlin.time.TimeSource
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first

/** Longer ayahs are left out here rather than shortened. */
private const val MAX_AYAH_LENGTH = 220

@Composable
fun GateScreen(
    app: DuljahApp,
    appName: String,
    icon: ImageBitmap?,
    hold: Hold,
    reason: OpenReason?,
    onReason: (OpenReason) -> Unit,
    onRead: () -> Unit,
    onToday: () -> Unit,
    onCounter: (String) -> Unit,
    onContinue: () -> Unit,
    onOpenAnyway: () -> Unit,
    onEmergency: (MakeUpChoice) -> Unit,
    onHome: () -> Unit,
    /** Shown from the page of Deen Focus: how it looks while a goal is open, even when today's are done. */
    sample: Boolean = false,
) {
    if (hold == Hold.PAUSE) return PauseScreen(appName, icon, reason, onReason, onContinue, onHome)
    val day = rememberToday()
    val today by app.lockStatus.today.collectAsStateWithLifecycle(null)
    val settings by app.lockPrefs.settings.collectAsStateWithLifecycle(null)
    val used by remember(day) { app.lockLog.day(day) }.collectAsStateWithLifecycle(null)
    val goal by app.goals.quranGoal.collectAsStateWithLifecycle(QuranGoal.DEFAULT)
    val status = if (sample) today?.let { sampleOf(it, goal) } else today
    var emergency by remember { mutableStateOf(false) }
    val done = hold == Hold.GOALS && status?.complete == true
    val s = settings
    val part = nextPart(app, status)
    if (done) return DoneScreen(appName, icon, part, later = s?.mayHoldLater == true, onContinue, onHome)

    val goals = rememberFirstGoals(app, status.takeIf { hold == Hold.GOALS }).orEmpty()
    val next = goals.firstOrNull { !it.done }
    GatePage { height ->
        // The first screen ends with the ways out; the question and the ayah follow below it and look out a little.
        Column(Modifier.heightIn(min = height - 92.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(
                Modifier.background(Palette.Pill, CircleShape).padding(start = 8.dp, end = 18.dp, top = 8.dp, bottom = 8.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically,
            ) {
                AppIcon(icon, 40.dp, ground = Palette.Pill, held = true)
                Text(stringResource(R.string.gate_waits, appName), Modifier.weight(1f, fill = false), style = MaterialTheme.typography.rowName.snug())
            }
            Text(
                when (hold) {
                    Hold.FOCUS -> stringResource(R.string.gate_focus)
                    Hold.PRAYER -> stringResource(R.string.gate_prayer)
                    Hold.LIMIT -> stringResource(R.string.gate_limit, appName)
                    else -> stringResource(R.string.gate_text)
                },
                Modifier.padding(top = 20.dp, bottom = 18.dp).semantics { heading() }, style = MaterialTheme.typography.headlineSmall.copy(fontSize = 26.sp, lineBreak = LineBreak.Heading).snug(), textAlign = TextAlign.Center,
            )
            // The light stays at the foot of the door, so that the words above it can always be read.
            val large = LocalDensity.current.fontScale > 1.3f
            FocusDoor((next?.item?.progress?.fraction ?: 0f) * 0.4f, if (large) Modifier.fillMaxWidth().heightIn(min = 288.dp) else Modifier.size(226.dp, 288.dp)) {
                if (next != null) Column(Modifier.padding(horizontal = 16.dp).padding(top = if (large) 90.dp else 20.dp, bottom = if (large) 90.dp else 0.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(painterResource(next.icon), null, Modifier.size(38.dp), tint = Palette.Glow)
                    Text(next.name, Modifier.padding(horizontal = 10.dp).padding(top = 8.dp), style = MaterialTheme.typography.headlineSmall.copy(fontSize = 26.sp).snug(), color = Color.White, textAlign = TextAlign.Center)
                    if (next.item.goal == LockGoal.MAKE_UP) Text(stringResource(R.string.make_up_label), style = MaterialTheme.typography.bodyMedium.snug(), color = Palette.OnDeep, textAlign = TextAlign.Center)
                    Text(next.left, Modifier.padding(top = 4.dp), style = MaterialTheme.typography.section.copy(lineBreak = LineBreak.Heading).snug(), color = Palette.Glow, textAlign = TextAlign.Center)
                } else Icon(painterResource(if (hold == Hold.GOALS) R.drawable.ic_lock else if (hold == Hold.PRAYER) R.drawable.ic_salah else R.drawable.ic_clock), null, Modifier.size(38.dp), tint = Palette.Mint)
            }
            if (next != null) OtherGoals(goals, next, part, s?.mayHoldLater == true)
            Spacer(Modifier.height(20.dp))
            when {
                next != null -> when (next.place.kind) {
                    PlaceKind.READ -> MintButton(stringResource(R.string.today_read_now), onRead, high = 58.dp)
                    PlaceKind.COUNT -> MintButton(stringResource(R.string.gate_count_now), { next.place.route?.let(onCounter) }, high = 58.dp)
                    PlaceKind.TODAY -> MintButton(stringResource(R.string.gate_open_amal), onToday, high = 58.dp)
                }
                hold == Hold.FOCUS || hold == Hold.LIMIT -> MintButton(stringResource(R.string.today_read_now), onRead, high = 58.dp)
                hold == Hold.PRAYER -> MintButton(stringResource(R.string.gate_home), onHome, high = 58.dp)
            }
            Spacer(Modifier.weight(1f))
            WaysToOpen(s, used, showHome = hold != Hold.PRAYER, onHome, onOpenAnyway) { emergency = true }
            PhoneNote(R.string.gate_phone_note, Modifier.padding(top = 6.dp))
        }
        ReasonPicker(reason, onReason, Modifier.padding(top = 28.dp))
        NextAyah(app)
    }
    if (emergency && s != null) {
        EmergencyDialog(app, s, onDismiss = { emergency = false }, onConfirm = { emergency = false; onEmergency(it) })
    }
}

/** The same goals as today, all still open; without one, the Quran goal of the user. */
internal fun sampleOf(today: LockStatus, goal: QuranGoal, now: Instant = Instant.now()): LockStatus = when {
    today.items.isEmpty() -> LockStatus(listOf(LockItem(LockGoal.QURAN, null, GoalProgress(0, if (goal.unit == GoalUnit.JUZ) goal.amount * DailyGoalMath.PAGES_PER_JUZ else goal.amount))))
    today.complete -> LockStatus(today.items.map { it.shared?.let { s -> it.copy(shared = s.opened(now)).at(now) } ?: it.copy(progress = it.progress.copy(done = 0)) })
    else -> today
}

/** The gate stands on the deep green in both themes. */
@Composable
private fun GatePage(content: @Composable ColumnScope.(height: Dp) -> Unit) = Surface(Modifier.fillMaxSize()) {
    BoxWithConstraints(Modifier.safeDrawingPadding().fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).widthIn(max = 480.dp).fillMaxWidth().heightIn(min = maxHeight).padding(horizontal = 24.dp).padding(top = 28.dp, bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) { content(this@BoxWithConstraints.maxHeight) }
    }
}

/** What is already done, and what follows after the goal in the door. */
@Composable
private fun OtherGoals(goals: List<FirstGoal>, next: FirstGoal, part: NextPart?, later: Boolean) {
    val done = goals.filter { it.done }.map { it.name }
    val open = goals.filter { !it.done && it !== next }
    if (open.isEmpty()) Row(Modifier.padding(top = 18.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        if (done.isNotEmpty() && (part == null || later)) Icon(painterResource(R.drawable.ic_check), null, Modifier.size(22.dp), tint = Palette.Mint)
        Text(
            // "Open" is only promised when nothing else holds the app.
            if (part != null && !later) stringResource(R.string.gate_until, part.prayer, part.time) else if (done.isEmpty()) stringResource(R.string.gate_only_this) else stringResource(R.string.gate_then_open, joined(done)),
            Modifier.weight(1f, fill = false), style = MaterialTheme.typography.rowName.snug(), fontWeight = FontWeight.Normal, color = Palette.OnDeep, textAlign = TextAlign.Center,
        )
    } else Column(Modifier.padding(top = 10.dp).fillMaxWidth()) {
        goals.filter { it !== next }.forEachIndexed { i, g ->
            if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(vertical = 6.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                Icon(painterResource(if (g.done) R.drawable.ic_check else g.icon), null, Modifier.size(22.dp), tint = Palette.Mint)
                Text(g.name, Modifier.weight(1f), style = MaterialTheme.typography.rowName.snug())
                Text(if (g.done) stringResource(R.string.today_adhkar_done) else g.left, style = MaterialTheme.typography.bodyMedium.snug(), color = Palette.OnDeep)
            }
        }
    }
    if (later) Text(stringResource(R.string.focus_open_rules), Modifier.padding(top = 6.dp), style = MaterialTheme.typography.bodySmall.snug(), color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
}

/** The goals were done meanwhile: nothing asks for anything any more. */
@Composable
private fun DoneScreen(appName: String, icon: ImageBitmap?, part: NextPart?, later: Boolean, onContinue: () -> Unit, onHome: () -> Unit) = GatePage {
    Spacer(Modifier.height(28.dp))
    FocusDoor(1f, Modifier.size(226.dp, 288.dp)) { AppIcon(icon, 76.dp, Modifier.padding(top = 24.dp)) }
    Text(stringResource(if (part != null) R.string.gate_done_part else R.string.gate_done), Modifier.padding(top = 32.dp, bottom = 6.dp).semantics { heading() }, style = MaterialTheme.typography.headlineMedium.copy(fontSize = 28.sp).snug(), textAlign = TextAlign.Center)
    Text(stringResource(R.string.gate_praise), style = MaterialTheme.typography.section.copy(fontSize = 20.sp), color = Palette.Glow)
    Text(
        (if (part != null) stringResource(R.string.gate_done_part_text, part.prayer, part.time) else stringResource(R.string.gate_done_text)) + if (later) " " + stringResource(R.string.focus_open_rules) else "",
        Modifier.padding(vertical = 16.dp), style = MaterialTheme.typography.rowName.copy(lineBreak = LineBreak.Heading), fontWeight = FontWeight.Normal, color = Palette.OnDeep, textAlign = TextAlign.Center,
    )
    Spacer(Modifier.weight(1f))
    MintButton(stringResource(R.string.gate_open, appName), onContinue, high = 58.dp)
    QuietButton(stringResource(R.string.gate_home), onHome, Modifier.fillMaxWidth())
}

/** A few quiet seconds in which light fills the door. Leaving is possible at once; nothing here counts or judges. */
@Composable
private fun PauseScreen(appName: String, icon: ImageBitmap?, reason: OpenReason?, onReason: (OpenReason) -> Unit, onContinue: () -> Unit, onHome: () -> Unit) {
    var light by remember { mutableFloatStateOf(0f) }
    // By the clock and not as an animation: also with animations switched off it takes the five seconds.
    LaunchedEffect(Unit) {
        val start = TimeSource.Monotonic.markNow()
        while (light < 1f) withFrameMillis { light = (start.elapsedNow().inWholeMilliseconds / (LockRules.PAUSE_SECONDS * 1_000f)).coerceAtMost(1f) }
    }
    val wait = countdown(LockRules.PAUSE_SECONDS)
    GatePage {
        Spacer(Modifier.height(20.dp))
        FocusDoor(light, Modifier.size(200.dp, 256.dp)) {
            // Once the light has reached the number it is written dark.
            if (wait > 0) Text(
                localNumber(wait), Modifier.padding(top = 16.dp), style = MaterialTheme.typography.displayLarge.copy(fontSize = 84.sp / LocalDensity.current.fontScale.coerceAtLeast(1f), fontWeight = FontWeight.SemiBold).snug(),
                color = if (light > 0.45f) Palette.Deep else Color.White,
            ) else AppIcon(icon, 76.dp, Modifier.padding(top = 20.dp))
        }
        Text(stringResource(R.string.pause_title, appName), Modifier.padding(top = 28.dp, bottom = 22.dp).semantics { heading() }, style = MaterialTheme.typography.headlineMedium.snug(), textAlign = TextAlign.Center)
        ReasonPicker(reason, onReason)
        Spacer(Modifier.height(24.dp).weight(1f))
        MintButton(stringResource(R.string.pause_not_now), onHome, high = 58.dp)
        QuietButton(if (wait > 0) stringResource(R.string.pause_open_wait, appName, localNumber(wait)) else stringResource(R.string.gate_open, appName), onContinue, Modifier.fillMaxWidth(), enabled = wait == 0)
    }
}

@Composable
private fun QuietButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) = TextButton(
    onClick, modifier.heightIn(min = 48.dp), enabled, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
    colors = MaterialTheme.colorScheme.let { ButtonDefaults.textButtonColors(contentColor = it.onSurface, disabledContentColor = it.onSurfaceVariant) },
) { Text(text, textAlign = TextAlign.Center) }

/** Home, and exactly what the rules allow now. */
@Composable
private fun WaysToOpen(s: LockSettings?, used: LockDay?, showHome: Boolean, onHome: () -> Unit, onOpenAnyway: () -> Unit, onEmergency: () -> Unit) {
    val options = if (s != null && used != null) LockRules.options(s, used) else null
    val anyway = options?.openAnyway == true
    FlowRow(Modifier.fillMaxWidth().padding(top = 8.dp), if (anyway && showHome) Arrangement.SpaceBetween else Arrangement.Center) {
        if (showHome) QuietButton(stringResource(R.string.gate_home), onHome)
        if (anyway) {
            val wait = countdown(LockRules.OPEN_ANYWAY_WAIT_SECONDS)
            val left = options.opensLeft
            val text = if (left == null) stringResource(R.string.gate_open_anyway) else stringResource(R.string.gate_open_anyway_left, localNumber(left))
            QuietButton(if (wait > 0) text + "  " + localNumber(wait) else text, onOpenAnyway, enabled = wait == 0)
        }
    }
    if (options == null || s == null || used == null) return
    @Composable fun said(text: String) = Text(text, Modifier.padding(vertical = 4.dp), style = MaterialTheme.typography.bodyMedium.snug(), color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
    when (options.emergency) {
        Emergency.HIDDEN -> Unit
        Emergency.READY -> {
            QuietButton(stringResource(R.string.gate_emergency), onEmergency)
            said(stringResource(R.string.gate_emergency_left, localNumber(s.emergencyCount - used.emergencies), localNumber(s.emergencyMinutes)))
        }
        Emergency.USED_UP -> said(stringResource(R.string.gate_emergency_used))
        Emergency.MAKE_UP_FIRST -> said(stringResource(R.string.gate_emergency_make_up_first))
    }
}

/** What someone will see before a chosen app. Every button only closes it: nothing opens, and nothing is counted or kept. */
@Composable
internal fun GatePreview(app: DuljahApp, chosen: AppRow?, hold: Hold, onClose: () -> Unit) = Dialog(onClose, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
    GateTheme {
        Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            Row(Modifier.fillMaxWidth().background(Palette.Pill).windowInsetsPadding(WindowInsets.statusBars).padding(start = 24.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.gate_sample), Modifier.weight(1f).padding(vertical = 8.dp), style = MaterialTheme.typography.bodyMedium.snug(), color = MaterialTheme.colorScheme.onSurface)
                IconAction(R.drawable.ic_close, stringResource(R.string.close), onClose, tint = MaterialTheme.colorScheme.onSurface)
            }
            var reason by remember { mutableStateOf<OpenReason?>(null) }
            GateScreen(
                app, chosen?.label ?: stringResource(R.string.gate_some_app), chosen?.icon, hold, reason, { reason = if (reason == it) null else it },
                onClose, onClose, { onClose() }, onClose, onClose, { onClose() }, onClose, sample = true,
            )
        }
    }
}

@Composable
private fun countdown(seconds: Int): Int {
    var left by remember { mutableIntStateOf(seconds) }
    LaunchedEffect(Unit) { while (left > 0) { delay(1_000); left-- } }
    return left
}

/** The ayah at which the user's own reading continues, from the bundled verified text. */
@Composable
private fun NextAyah(app: DuljahApp) {
    val ayah by produceState<Pair<String, String>?>(null) {
        value = runCatching {
            val data = app.quran.load()
            val i = app.readerPrefs.settings.first().lastIndex.coerceIn(0, data.index.total - 1)
            (drawn(data.arabic[i]) + "\u00A0" + ayahMarker(data.index.ayaOf(i)))
                .takeIf { it.length <= MAX_AYAH_LENGTH }?.let { it to "${data.index.suraOf(i).index}:${data.index.ayaOf(i)}" }
        }.getOrNull()
    }
    val (text, place) = ayah ?: return
    Column(Modifier.padding(top = 28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Text(text, Modifier.fillMaxWidth(), textAlign = TextAlign.Center, fontFamily = QuranFont, fontSize = 24.sp, lineHeight = (24 * LineSpacing.NORMAL.factor).sp)
    }
    Text(stringResource(R.string.gate_your_place, place.split(':').map { localNumber(it.toInt()) }.joinToString(":")), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** "Why are you opening this?" Always optional; the answer stays on the phone (C18). */
@Composable
private fun ReasonPicker(selected: OpenReason?, onSelect: (OpenReason) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(stringResource(R.string.gate_why), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        FlowRow(Modifier.padding(top = 4.dp), Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Arrangement.spacedBy(4.dp)) {
            OpenReason.entries.forEach { r ->
                Choice(selected == r, reasonText(r)) { onSelect(r) }
            }
        }
    }
}

@Composable
fun reasonText(r: OpenReason): String = stringResource(
    when (r) {
        OpenReason.CONTACT -> R.string.reason_contact
        OpenReason.WORK -> R.string.reason_work
        OpenReason.HABIT -> R.string.reason_habit
        OpenReason.OTHER -> R.string.reason_other
    },
)

/** A short pause and a personal commitment, so that an emergency unlock is a decision and not a reflex. */
@Composable
private fun EmergencyDialog(app: DuljahApp, s: LockSettings, onDismiss: () -> Unit, onConfirm: (MakeUpChoice) -> Unit) {
    val amal by app.goals.activeAmal.collectAsStateWithLifecycle(null)
    val left = countdown(LockRules.EMERGENCY_WAIT_SECONDS)
    var chosen by remember { mutableStateOf<MakeUpChoice?>(null) }
    val own = amal?.map { MakeUpChoice(it.name, it.kind, it.dailyTarget) }
    // Someone without a list of their own can still commit to something simple.
    val choices = own?.ifEmpty { suggestions.map { MakeUpChoice(stringResource(it.name), it.kind, it.target) } }.orEmpty().distinct()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.gate_emergency)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(stringResource(R.string.gate_emergency_text, localNumber(s.emergencyMinutes)))
                Text(stringResource(R.string.make_up_choose), Modifier.padding(top = 16.dp), style = MaterialTheme.typography.titleSmall)
                choices.forEach { c ->
                    ChoiceRow(if (c.kind == AmalKind.COUNTER) c.name + ", " + localNumber(c.target) else c.name, chosen == c) { chosen = c }
                }
                Text(stringResource(R.string.make_up_note), style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            TextButton(enabled = left == 0 && chosen != null, onClick = { chosen?.let(onConfirm) }) {
                Text(if (left > 0) localNumber(left) else stringResource(R.string.gate_emergency_confirm))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
