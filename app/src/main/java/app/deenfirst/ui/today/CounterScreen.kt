// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.today

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.deenfirst.DeenFirstApp
import app.deenfirst.R
import app.deenfirst.data.db.MakeUpEntity
import app.deenfirst.domain.HandReading
import app.deenfirst.ui.amal.AddedLine
import app.deenfirst.ui.amal.BeadPlan
import app.deenfirst.ui.amal.BeadStage
import app.deenfirst.ui.amal.Counted
import app.deenfirst.ui.amal.HandActs
import app.deenfirst.ui.amal.HandSheets
import app.deenfirst.ui.amal.HandState
import app.deenfirst.ui.amal.HandStep
import app.deenfirst.ui.amal.HandWords
import app.deenfirst.ui.amal.Tally
import app.deenfirst.ui.amal.leaveOut
import app.deenfirst.ui.amal.lowScreen
import app.deenfirst.ui.amal.rememberCounted
import app.deenfirst.ui.amal.rememberDayRules
import app.deenfirst.ui.amal.rememberHandState
import app.deenfirst.ui.amal.rememberHandTime
import app.deenfirst.ui.components.IconAction
import app.deenfirst.ui.theme.ClockOnSky
import app.deenfirst.ui.theme.Green
import app.deenfirst.ui.theme.Palette
import app.deenfirst.ui.theme.snug
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

@Composable
fun AmalCounter(app: DeenFirstApp, id: Long, onBack: () -> Unit) {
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
private class InHand(val app: DeenFirstApp, val state: HandState, val reading: HandReading?)

@Composable
fun MakeUpCounter(app: DeenFirstApp, id: Long, onBack: () -> Unit) {
    val day = rememberToday()
    val all by remember(day) { app.lockLog.makeUps(day) }.collectAsStateWithLifecycle(null)
    // An older commitment leaves the list once it is done; its counter stays, so that the end can be seen and one can be taken back.
    val last = remember { arrayOfNulls<MakeUpEntity>(1) }
    val m = all?.find { it.id == id }?.also { last[0] = it } ?: last[0]
    Counter(m?.let { key(day) { counted(app, it, day) } }, onBack)
}

@Composable
private fun counted(app: DeenFirstApp, m: MakeUpEntity, day: String): Counted {
    val tally = remember(m.id) {
        Tally(m.target, m.done, m.target, app.counting, { app.lockLog.makeUps(day).first().find { it.id == m.id }?.done ?: m.target }) { app.lockLog.addToMakeUp(m.id, it) }
    }
    LaunchedEffect(tally) { tally.follow(app.lockLog.makeUps(day)) }
    val feel = rememberCountHaptics(app, m.target)
    return remember(tally, m.name, feel) { Counted(m.name, tally, feel) }
}

/**
 * The arch of beads as large as the screen allows. All of the page counts, so that it works without looking.
 * While the counter is being read, and when what it counted is gone, only the way back is there.
 */
@Composable
private fun Counter(counted: Counted?, onBack: () -> Unit, hand: InHand? = null) {
    ClockOnSky(navigationToo = true)
    BoxWithConstraints(Modifier.fillMaxSize().background(Green.TOP)) {
        val density = LocalDensity.current
        val safe = WindowInsets.safeDrawing
        val bottom = safe.getBottom(density)
        var head by remember { mutableIntStateOf(0) }
        if (counted != null) {
            val low = lowScreen()
            val high = maxHeight - with(density) { (safe.getTop(density) + bottom).toDp() } - 56.dp
            // As drawn it is 360 wide; the words below it need more room when the letters are large.
            val time = hand?.reading?.let { rememberHandTime(hand.app, it) }
            val parts = if (counted.tally.inParts) 24 + 26 * density.fontScale.coerceAtMost(1.3f) else 0f
            val words = (if (low) 0f else 30 + 32 * density.fontScale) + parts
            val room = when {
                low -> (high.value - words) / 252
                time != null -> (high.value - 60 - 110 * density.fontScale) / 262
                else -> (high.value - words) / 356
            }
            val unit = minOf((maxWidth.value - 40) / (2 * BeadPlan.HALF + 16), room, 2.1f).coerceAtLeast(.6f)
            BeadStage(
                counted, { head }, null, Modifier.fillMaxSize(), unit, bottom = bottom, hint = if (time == null) ({ Hint(counted) }) else null,
                onHand = hand?.let { h -> { h.state.step = HandStep.WAYS } }, words = time?.let { { HandWords(it, unit) } },
                acts = if (time != null) ({ HandActs(time, { hand.state.step = HandStep.NUMBER }) { leaveOut(hand.app, hand.state, hand.reading) } }) else null,
            )
        }
        Row(
            Modifier.onSizeChanged { head = it.height }.windowInsetsPadding(safe.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)).fillMaxWidth().padding(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconAction(R.drawable.ic_back, stringResource(R.string.back), onBack, tint = Color.White)
            if (counted != null) Text(counted.name, Modifier.weight(1f).padding(start = 4.dp, end = 16.dp).semantics { heading() }, Color.White, style = MaterialTheme.typography.titleLarge.snug())
        }
        if (hand != null) AddedLine(hand.app, hand.state, Modifier.align(Alignment.BottomCenter).windowInsetsPadding(safe.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)))
    }
}

@Composable
private fun Hint(counted: Counted) {
    val done by remember(counted) { derivedStateOf { counted.tally.shown >= counted.tally.target } }
    Text(
        stringResource(if (done) R.string.counter_done else R.string.counter_hint), color = if (done) Palette.Glow else Green.ON_TABS,
        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp).snug(), textAlign = TextAlign.Center,
    )
}
