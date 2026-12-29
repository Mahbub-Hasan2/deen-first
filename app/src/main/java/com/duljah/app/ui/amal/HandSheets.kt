// SPDX-License-Identifier: GPL-3.0-or-later
// Reading with beads in the hand and entering the number (design/amal-split/04-beads-in-hand.html and 06-number.html).
package com.duljah.app.ui.amal

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.duljah.app.DuljahApp
import com.duljah.app.R
import com.duljah.app.data.db.AmalEntity
import com.duljah.app.domain.HandCount
import com.duljah.app.domain.HandCredit
import com.duljah.app.domain.HandReading
import com.duljah.app.ui.components.DetailSheet
import com.duljah.app.ui.components.MainButton
import com.duljah.app.ui.components.SheetTitle
import com.duljah.app.ui.components.SideButton
import com.duljah.app.ui.components.localDigits
import com.duljah.app.ui.digits
import com.duljah.app.ui.quran.comma
import com.duljah.app.ui.quran.localNumber
import com.duljah.app.ui.theme.Space
import com.duljah.app.ui.theme.rowName
import com.duljah.app.ui.theme.snug
import com.duljah.app.ui.today.rememberTap
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

internal enum class HandStep {
    /** The two ways: starting now, or already read. */
    WAYS,
    /** The number of what was read before. */
    BEFORE,
    /** The number at the end of a reading. */
    NUMBER,
    /** Whether to leave the reading out. */
    LEAVE,
}

/** A number that was entered and can be taken back for a few seconds. */
internal class Added(val amal: AmalEntity, val number: Int, val aside: Int, val day: String)

/** Where the user is with the beads in the hand, on one page. */
@Stable
internal class HandState(step: MutableState<HandStep?>) {
    var step by step
    var added by mutableStateOf<Added?>(null)
}

@Composable
internal fun rememberHandState(): HandState {
    val step = rememberSaveable { mutableStateOf<HandStep?>(null) }
    return remember { HandState(step) }
}

/** What stands over the page. [reading] is the one that runs, of whichever Amal. */
@Composable
internal fun HandSheets(app: DuljahApp, state: HandState, amal: AmalEntity, counted: Counted, reading: HandReading?, day: String) {
    val rules by app.lockPrefs.settings.collectAsStateWithLifecycle(null)
    val lock = rules ?: return
    val tap = rememberTap(app)
    val scope = rememberCoroutineScope()
    val close = { state.step = null }
    val ours = reading?.takeIf { it.amal == amal.id }
    when (state.step) {
        null -> Unit
        HandStep.WAYS -> {
            val other by produceState<String?>(null, reading) { value = reading?.takeIf { it.amal != amal.id }?.let { app.goals.amal(it.amal)?.name } }
            // Once it runs there is nothing left to choose.
            if (ours != null) LaunchedEffect(ours) { close() }
            else DetailSheet(close) {
                Ways(counted, HandCredit.of(lock, amal.lockTarget), other, { state.step = HandStep.BEFORE }) { scope.launch { app.hand.start(amal.id); tap(); close() } }
            }
        }
        HandStep.BEFORE -> DetailSheet(close) {
            var asked by rememberSaveable { mutableStateOf<Int?>(null) }
            fun add(number: Int, aside: Int) {
                close()
                tap()
                app.counting.run { app.goals.addToAmal(amal, number, day, aside); state.added = Added(amal, number, aside, day) }
            }
            Number(nameNow(counted), if (HandCredit.of(lock, amal.lockTarget) == HandCredit.DAY_ONLY) stringResource(R.string.hand_before_day) else null, stringResource(R.string.cancel), close, null) { n ->
                when (HandCredit.of(lock, amal.lockTarget)) {
                    HandCredit.NO_LOCK -> add(n, 0)
                    HandCredit.ASK -> asked = n
                    HandCredit.DAY_ONLY -> add(n, n)
                }
            }
            asked?.let { n ->
                AlertDialog(
                    onDismissRequest = { asked = null },
                    title = { Text(stringResource(R.string.hand_ask_lock)) },
                    confirmButton = { TextButton({ add(n, 0) }) { Text(stringResource(R.string.hand_ask_yes)) } },
                    dismissButton = { TextButton({ add(n, n) }) { Text(stringResource(R.string.hand_ask_no)) } },
                )
            }
        }
        HandStep.NUMBER -> if (ours == null) LaunchedEffect(Unit) { close() } else {
            // What is shown is what counts: the time is taken once, when the sheet comes.
            val seconds by produceState<Int?>(null, ours, day) { value = app.hand.seconds(ours) }
            val time = seconds
            if (time != null) DetailSheet(close) {
                val forLock = lock.isOn && amal.lockTarget
                val name = amal.name + comma() + timeInWords(time, LocalConfiguration.current.locales[0])
                Number(name, null, stringResource(R.string.hand_on), close, if (forLock) ({ HandCount.lockPart(it, time) }) else null) { n ->
                    val aside = if (forLock) n - HandCount.lockPart(n, time) else 0
                    close()
                    tap()
                    app.counting.run { if (app.hand.finish(ours, amal, n, aside, day)) state.added = Added(amal, n, aside, day) }
                }
            }
        }
        HandStep.LEAVE -> if (ours == null) LaunchedEffect(Unit) { close() } else AlertDialog(
            onDismissRequest = close,
            title = { Text(stringResource(R.string.hand_leave_ask)) },
            text = { Text(stringResource(R.string.hand_leave_text)) },
            confirmButton = { TextButton({ close(); app.counting.run { app.goals.endHand() } }) { Text(stringResource(R.string.hand_leave)) } },
            dismissButton = { TextButton(close) { Text(stringResource(R.string.hand_on)) } },
        )
    }
}

/** Leaves the [reading] out, after a question if it is longer than a minute. */
internal fun leaveOut(app: DuljahApp, state: HandState, reading: HandReading) {
    if (reading.shown(app.hand.now()) > HandReading.ASK_FROM) state.step = HandStep.LEAVE else app.counting.run { app.goals.endHand() }
}

/** [other]: the name of another Amal that is being read. */
@Composable
private fun Ways(counted: Counted, credit: HandCredit, other: String?, onBefore: () -> Unit, onStart: () -> Unit) = Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 28.dp)) {
    val c = MaterialTheme.colorScheme
    val left = counted.tally.run { portion.size - here }
    SheetTitle(stringResource(R.string.hand_title), nameNow(counted) + if (left > 0) comma() + stringResource(R.string.hand_left, localNumber(left)) else "")
    Column(Modifier.padding(horizontal = Space.inside), Arrangement.spacedBy(10.dp)) {
        Way(R.drawable.ic_beads, R.string.hand_start, if (other == null) stringResource(R.string.hand_start_text) else stringResource(R.string.hand_other, other), c.primary, c.onPrimary, c.onPrimary, c.onPrimary, other == null, onStart)
        Way(R.drawable.ic_edit, R.string.hand_before, stringResource(if (credit == HandCredit.DAY_ONLY) R.string.hand_before_day else R.string.hand_before_text), calm(), c.primary, c.onSurface, c.onSurfaceVariant, true, onBefore)
    }
}

@Composable
private fun Way(@DrawableRes icon: Int, name: Int, text: String, ground: Color, mark: Color, ink: Color, quiet: Color, enabled: Boolean, onClick: () -> Unit) = Row(
    // Where it cannot be begun, the text says why and has to be read: it is not made paler.
    Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large).background(if (enabled) ground else calm()).clickable(enabled = enabled, role = Role.Button, onClick = onClick).heightIn(min = 72.dp).padding(horizontal = 18.dp, vertical = 12.dp),
    Arrangement.spacedBy(16.dp), Alignment.CenterVertically,
) {
    val c = MaterialTheme.colorScheme
    Icon(painterResource(icon), null, Modifier.size(26.dp), tint = if (enabled) mark else c.onSurfaceVariant)
    Column(Modifier.weight(1f)) {
        Text(stringResource(name), color = if (enabled) ink else c.onSurfaceVariant, style = MaterialTheme.typography.rowName.copy(fontSize = 17.sp, fontWeight = FontWeight.SemiBold).snug())
        Text(text, color = if (enabled) quiet else c.onSurfaceVariant, style = MaterialTheme.typography.bodySmall.copy(fontSize = 14.sp).snug(18.5.sp))
    }
    if (enabled) Icon(painterResource(R.drawable.ic_forward), null, Modifier.size(20.dp), tint = if (ground == calm()) c.onSurfaceVariant else ink)
}

/** The number, and, with [lockPart], what of it counts for the lock and what goes into the day. */
@Composable
private fun Number(name: String, text: String?, back: String, onBack: () -> Unit, lockPart: ((Int) -> Int)?, onAdd: (Int) -> Unit) = Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 28.dp)) {
    val c = MaterialTheme.colorScheme
    var input by rememberSaveable { mutableStateOf("") }
    val number = input.toIntOrNull()?.takeIf { it in HandCount.NUMBERS }
    SheetTitle(stringResource(R.string.hand_how_many), name)
    Column(Modifier.padding(horizontal = Space.inside)) {
        val focus = remember { FocusRequester() }
        LaunchedEffect(Unit) { focus.requestFocus() }
        val said = stringResource(R.string.hand_number)
        val large = MaterialTheme.typography.displayMedium.copy(fontSize = 42.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, color = c.onSurface).snug(50.sp)
        BasicTextField(
            input, { input = digits(it).trimStart('0').take(5) },
            Modifier.padding(top = 6.dp).fillMaxWidth().focusRequester(focus).semantics { contentDescription = said },
            textStyle = large, singleLine = true, cursorBrush = SolidColor(c.primary), visualTransformation = localDigits(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { number?.let(onAdd) }),
            decorationBox = { inner -> Box(Modifier.border(2.dp, c.primary, MaterialTheme.shapes.large).heightIn(min = 76.dp).padding(horizontal = 16.dp, vertical = 8.dp), Alignment.Center) { inner() } },
        )
        if (text != null) Text(text, Modifier.padding(top = 10.dp), c.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp).snug())
        if (lockPart != null) {
            Column(Modifier.padding(top = 12.dp).fillMaxWidth().background(calm(), MaterialTheme.shapes.large).padding(horizontal = 16.dp, vertical = 4.dp)) {
                Share(R.string.hand_for_lock, number?.let(lockPart), c.primary)
                HorizontalDivider(color = c.outlineVariant)
                Share(R.string.hand_for_day, number, c.onSurface)
            }
            Text(stringResource(R.string.hand_note), Modifier.padding(top = 10.dp), c.onSurfaceVariant, style = MaterialTheme.typography.bodySmall.copy(fontSize = 14.sp).snug(19.6.sp))
        }
        val add = stringResource(R.string.hand_add)
        if (LocalDensity.current.fontScale > 1.3f) Column(Modifier.padding(top = 16.dp), Arrangement.spacedBy(8.dp)) {
            MainButton(add, { number?.let(onAdd) }, Modifier.fillMaxWidth(), enabled = number != null)
            SideButton(back, onBack, Modifier.fillMaxWidth())
        } else Row(Modifier.padding(top = 16.dp), Arrangement.spacedBy(10.dp)) {
            SideButton(back, onBack, Modifier.weight(1f))
            MainButton(add, { number?.let(onAdd) }, Modifier.weight(1.3f), enabled = number != null)
        }
    }
}

@Composable
private fun Share(name: Int, number: Int?, ink: Color) = Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).semantics(mergeDescendants = true) {}, Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
    Text(stringResource(name), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp).snug())
    Text(number?.let { localNumber(it) } ?: "–", color = ink, style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp, fontWeight = FontWeight.SemiBold).snug())
}

/** For a few seconds what was just added can be taken back. */
@Composable
internal fun AddedLine(app: DuljahApp, state: HandState, modifier: Modifier = Modifier) {
    val a = state.added ?: return
    val access = LocalAccessibilityManager.current
    LaunchedEffect(a) {
        delay(access?.calculateRecommendedTimeoutMillis(TAKE_BACK, containsText = true, containsControls = true) ?: TAKE_BACK)
        if (state.added === a) state.added = null
    }
    val c = MaterialTheme.colorScheme
    Row(
        modifier.padding(12.dp).fillMaxWidth().clip(MaterialTheme.shapes.medium).background(c.inverseSurface).heightIn(min = 56.dp).padding(start = 16.dp, end = 4.dp).semantics { liveRegion = LiveRegionMode.Polite },
        Arrangement.spacedBy(8.dp), Alignment.CenterVertically,
    ) {
        Text(stringResource(R.string.hand_added, localNumber(a.number)), Modifier.weight(1f).padding(vertical = 8.dp), c.inverseOnSurface, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp).snug())
        TextButton({ state.added = null; app.counting.run { app.goals.addToAmal(a.amal, -a.number, a.day, -a.aside) } }, Modifier.heightIn(min = 48.dp)) {
            Text(stringResource(R.string.hand_undo), color = c.inversePrimary, style = MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold).snug())
        }
    }
}

private const val TAKE_BACK = 8_000L
