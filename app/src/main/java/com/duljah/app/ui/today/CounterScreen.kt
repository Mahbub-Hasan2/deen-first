// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app.ui.today

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.duljah.app.DuljahApp
import com.duljah.app.R
import com.duljah.app.data.db.MakeUpEntity
import com.duljah.app.domain.HandReading
import com.duljah.app.ui.amal.AddedLine
import com.duljah.app.ui.amal.BeadStage
import com.duljah.app.ui.amal.StageRoom
import com.duljah.app.ui.amal.Counted
import com.duljah.app.ui.amal.HandActs
import com.duljah.app.ui.amal.HandSheets
import com.duljah.app.ui.amal.HandState
import com.duljah.app.ui.amal.HandStep
import com.duljah.app.ui.amal.HandWords
import com.duljah.app.ui.amal.Tally
import com.duljah.app.ui.amal.leaveOut
import com.duljah.app.ui.amal.rememberCounted
import com.duljah.app.ui.amal.rememberDayRules
import com.duljah.app.ui.amal.rememberHandState
import com.duljah.app.ui.amal.rememberHandTime
import com.duljah.app.ui.components.IconAction
import com.duljah.app.ui.components.NamedAction
import com.duljah.app.ui.theme.ClockOnSky
import com.duljah.app.ui.theme.Green
import com.duljah.app.ui.theme.Palette
import com.duljah.app.ui.theme.snug
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

@Composable
fun AmalCounter(app: DuljahApp, id: Long, onBack: () -> Unit) {
    val day = rememberToday()
    val amal by app.goals.activeAmal.collectAsStateWithLifecycle(null)
    val logs = remember(day) { app.goals.amalDay(day).map { day to it } }.collectAsStateWithLifecycle(null)
    val rules by rememberDayRules(app, day)
    val known by remember(day) { derivedStateOf { logs.value?.first == day } }
    val a = amal?.find { it.id == id }
    val r = rules
    val hands by remember { app.hand.reading.map { listOf(it) } }.collectAsStateWithLifecycle(null)
    val counted = if (a != null && known && r != null && hands != null) rememberCounted(app, a, day, r) { logs.value?.second?.get(id) } else null
    val hand = rememberHandState()
    Counter(counted, onBack, if (a == null) null else InHand(app, hand, hands?.first()?.takeIf { it.amal == id }))
    if (a != null && counted != null) HandSheets(app, hand, a, counted, hands?.first(), day)
}

/** The ways to read this Amal with beads in the hand, and its [reading] while one runs. */
private class InHand(val app: DuljahApp, val state: HandState, val reading: HandReading?)

@Composable
fun MakeUpCounter(app: DuljahApp, id: Long, onBack: () -> Unit) {
    val day = rememberToday()
    val all by remember(day) { app.lockLog.makeUps(day) }.collectAsStateWithLifecycle(null)
    // An older commitment leaves the list once it is done; its counter stays, so that the end can be seen and one can be taken back.
    val last = remember { arrayOfNulls<MakeUpEntity>(1) }
    val m = all?.find { it.id == id }?.also { last[0] = it } ?: last[0]
    Counter(m?.let { key(day) { counted(app, it, day) } }, onBack)
}

@Composable
private fun counted(app: DuljahApp, m: MakeUpEntity, day: String): Counted {
    val tally = remember(m.id) {
        Tally(m.target, m.done, m.target, app.counting, { app.lockLog.makeUps(day).first().find { it.id == m.id }?.done ?: m.target }) { app.lockLog.addToMakeUp(m.id, it) }
    }
    LaunchedEffect(tally) { tally.follow(app.lockLog.makeUps(day)) }
    val feel = rememberCountHaptics(app, m.target)
    val less = rememberLessHaptics(app)
    return remember(tally, m.name, feel, less) { Counted(m.name, tally, feel, feelLess = less) }
}

/**
 * The arch of beads as large as the screen allows. All of the page counts, so that it works without looking.
 * While the counter is being read, and when what it counted is gone, only the way back is there.
 */
@Composable
private fun Counter(counted: Counted?, onBack: () -> Unit, hand: InHand? = null) {
    ClockOnSky(navigationToo = true)
    Box(Modifier.fillMaxSize().background(Green.TOP)) {
        val density = LocalDensity.current
        val safe = WindowInsets.safeDrawing
        var head by remember { mutableIntStateOf(0) }
        var full by remember { mutableIntStateOf(0) }
        val time = hand?.reading?.let { rememberHandTime(hand.app, it) }
        if (counted != null) {
            val room = remember(density, safe) { StageRoom({ full }, { head }, { safe.getBottom(density) }, handle = false) }
            BeadStage(
                counted, { head }, MaterialTheme.colorScheme.background, room, Modifier.layout { m, c -> full = c.maxHeight; m.measure(c).let { layout(it.width, it.height) { it.place(0, 0) } } }, open = { 1f },
                hint = if (time == null) ({ CounterHint(counted) }) else null, words = time?.let { { HandWords(it, 1f) } },
                acts = if (time != null) ({ HandActs(time, { hand.state.step = HandStep.NUMBER }) { leaveOut(hand.app, hand.state, hand.reading) } }) else null,
            )
        }
        CounterHead(counted, time != null, onBack, hand?.let { h -> { h.state.step = HandStep.WAYS } }, Modifier.onSizeChanged { head = it.height })
        if (hand != null) AddedLine(hand.app, hand.state, Modifier.align(Alignment.BottomCenter).windowInsetsPadding(safe.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)))
    }
}

/** The way back and the name, and at the end what else can be done, out of the way of the thumb. While it is [read] in the hand only the way back is there. */
@Composable
internal fun CounterHead(counted: Counted?, read: Boolean, onBack: () -> Unit, onHand: (() -> Unit)?, modifier: Modifier = Modifier) = Row(
    modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)).fillMaxWidth().padding(4.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    IconAction(R.drawable.ic_back, stringResource(R.string.back), onBack, tint = Color.White)
    if (counted != null) {
        Text(counted.name, Modifier.weight(1f).padding(start = 4.dp, end = 12.dp).semantics { heading() }, Color.White, style = MaterialTheme.typography.titleLarge.snug())
        if (!read) {
            val some by remember(counted) { derivedStateOf { counted.tally.count > 0 } }
            NamedAction(R.drawable.ic_undo, stringResource(R.string.amal_undo), { counted.less() }, stringResource(R.string.amal_undo_said), some)
            if (onHand != null) NamedAction(R.drawable.ic_beads, stringResource(R.string.hand_read), onHand, size = 26.dp)
        }
    }
}

@Composable
internal fun CounterHint(counted: Counted) {
    val done by remember(counted) { derivedStateOf { counted.tally.shown >= counted.tally.target } }
    Text(
        stringResource(if (done) R.string.counter_done else R.string.counter_hint), color = if (done) Palette.Glow else Green.ON_TABS,
        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp).snug(), textAlign = TextAlign.Center,
    )
}
