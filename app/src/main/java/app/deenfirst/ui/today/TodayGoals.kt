// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.today

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.deenfirst.R
import app.deenfirst.ui.components.DetailSheet
import app.deenfirst.ui.components.IconAction
import app.deenfirst.ui.components.SheetTitle
import app.deenfirst.ui.quran.QuranFont
import app.deenfirst.ui.quran.isArabicUi
import app.deenfirst.ui.theme.section
import app.deenfirst.ui.theme.snug
import kotlinx.coroutines.delay

/** The one thing to do for a goal. [again]: the goal is reached, so this only offers more, or takes the mark back. */
internal class GoalAction(val name: String, val said: String? = null, val again: Boolean = false, val run: () -> Unit)

/**
 * One goal of today. [resting] goals are paused or have their day off; [lock] ones come before the chosen apps.
 * [count] stands below the ring and [said] is the same in words. [title], [arabic] and [text] are what the bar says about it.
 * [more] is everything else that can be done with it.
 */
internal class TodayGoal(
    val key: String, @param:DrawableRes val icon: Int, val name: String, val count: String, val said: String, val fraction: Float,
    val done: Boolean, val resting: Boolean, val lock: Boolean, val title: String, val arabic: String?, val text: String,
    val action: GoalAction, val more: @Composable ColumnScope.(close: () -> Unit) -> Unit,
)

/** What the bar shows before anything is touched: the first open goal, those of the lock before others. */
internal fun firstChoice(goals: List<TodayGoal>): TodayGoal? {
    val open = goals.filter { !it.done && !it.resting }
    return open.firstOrNull { it.lock } ?: open.firstOrNull() ?: goals.firstOrNull()
}

/**
 * The goals of today as rings, and one bar with the one action of the chosen goal. A touch on a ring chooses it. A goal that was worked on
 * stays chosen when it is reached, so that the button never turns into that of another goal under the finger.
 */
@Composable
internal fun TodayGoals(day: String, goals: List<TodayGoal>, onAdd: (() -> Unit)?, modifier: Modifier = Modifier) {
    var touched by rememberSaveable(day) { mutableStateOf<String?>(null) }
    var sheet by remember { mutableStateOf<String?>(null) }
    val chosen = goals.find { it.key == touched } ?: firstChoice(goals) ?: return
    val scale = LocalDensity.current.fontScale
    val columns = if (scale > 1.6f) 2 else if (scale > 1.3f) 3 else 4
    // The rings fill once, when Today is first seen.
    val still = LocalInspectionMode.current
    var seen by rememberSaveable { mutableStateOf(still) }
    LaunchedEffect(Unit) { seen = true }

    Column(modifier) {
        // Null is the place of the ring that adds something.
        val rows = (if (onAdd != null) goals + null else goals).chunked(columns)
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            rows.forEach { row ->
                Row(Modifier.fillMaxWidth()) {
                    row.forEach { g ->
                        if (g != null) GoalRing(g, g === chosen, seen, Modifier.weight(1f), { touched = g.key }) { touched = g.key; sheet = g.key }
                        else if (onAdd != null) AddRing(Modifier.weight(1f), onAdd)
                    }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
        // The pointer can only point at a ring that is right above the bar.
        val spot = rows.last().indexOf(chosen).takeIf { it >= 0 }?.let { (it + .5f) / columns }
        GoalBar(chosen, spot, Modifier.padding(top = 14.dp), { touched = chosen.key }) { touched = chosen.key; sheet = chosen.key }
    }
    goals.find { it.key == sheet }?.let { g -> GoalSheet(g) { sheet = null } }
}

@Composable
private fun GoalRing(g: TodayGoal, chosen: Boolean, seen: Boolean, modifier: Modifier, onChoose: () -> Unit, onMore: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val more = stringResource(R.string.today_more_for, g.name)
    val said = listOfNotNull(g.name, g.said, if (g.lock && !g.done) stringResource(R.string.amal_lock_badge) else null).joinToString(", ")
    Column(
        modifier.clip(MaterialTheme.shapes.medium).combinedClickable(onLongClick = onMore, onClick = onChoose).clearAndSetSemantics {
            contentDescription = said
            selected = chosen
            role = Role.Tab
            onClick { onChoose(); true }
            onLongClick(more) { onMore(); true }
        }.padding(horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // The round ends would close the ring just before the goal; a small gap says that something is left.
        val target = if (!seen || g.resting) 0f else if (g.done) 1f else g.fraction.coerceIn(0f, 0.95f)
        val shown by animateFloatAsState(target, if (first(seen)) tween(1000, 500, FastOutSlowInEasing) else tween(350), label = "ring")
        Box(Modifier.size(64.dp), Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val line = 5.dp.toPx()
                val radius = 29.dp.toPx()
                drawCircle(if (g.done) c.surfaceContainerLow else c.background, radius)
                drawCircle(c.surfaceContainerHighest, radius, style = Stroke(line))
                val corner = center - Offset(radius, radius)
                if (shown > 0f) drawArc(c.primary, -90f, 360f * shown, false, corner, Size(2 * radius, 2 * radius), style = Stroke(line, cap = StrokeCap.Round))
            }
            Icon(painterResource(if (g.done) R.drawable.ic_check else g.icon), null, Modifier.size(26.dp), tint = if (g.resting) c.onSurfaceVariant else c.primary)
            if (g.lock && !g.done) Box(Modifier.align(Alignment.TopEnd).offset(4.dp, (-2).dp).size(24.dp).background(c.background, CircleShape), Alignment.Center) {
                Icon(painterResource(R.drawable.ic_lock), null, Modifier.size(16.dp), tint = c.onSurfaceVariant)
            }
        }
        RingName(g.name, chosen, g.resting)
        Text(g.count, style = small(), color = c.onSurfaceVariant, textAlign = TextAlign.Center)
    }
}

/** True until the first filling of the rings has had its time. */
@Composable
private fun first(seen: Boolean): Boolean {
    var over by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(seen) { if (seen) { delay(1600); over = true } }
    return !over
}

@Composable
private fun small() = MaterialTheme.typography.bodySmall.snug(17.5.sp)

@Composable
private fun RingName(name: String, chosen: Boolean, quiet: Boolean) = Text(
    name, Modifier.padding(top = 8.dp), style = small(), fontWeight = if (chosen) FontWeight.Bold else FontWeight.Medium, textAlign = TextAlign.Center,
    color = MaterialTheme.colorScheme.let { if (quiet) it.onSurfaceVariant else it.onSurface },
)

/** For someone who only has the Quran on the list so far. */
@Composable
private fun AddRing(modifier: Modifier, onAdd: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val said = stringResource(R.string.amal_add)
    Column(
        modifier.clip(MaterialTheme.shapes.medium).combinedClickable(onClick = onAdd).clearAndSetSemantics { contentDescription = said; role = Role.Button; onClick { onAdd(); true } }.padding(horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(64.dp), Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) { drawCircle(c.surfaceContainerHighest, 29.dp.toPx(), style = Stroke(5.dp.toPx())) }
            Icon(painterResource(R.drawable.ic_add), null, Modifier.size(26.dp), tint = c.primary)
        }
        RingName(stringResource(R.string.library_add), chosen = false, quiet = false)
    }
}

/** The chosen goal and its one action. [spot] is where its ring stands above, as a share of the width. */
@Composable
private fun GoalBar(g: TodayGoal, spot: Float?, modifier: Modifier, onAct: () -> Unit, onMore: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val mirrored = LocalLayoutDirection.current == LayoutDirection.Rtl
    val at by animateFloatAsState(spot ?: 0f, tween(250), label = "pointer")
    Row(
        modifier.fillMaxWidth().drawBehind {
            if (spot != null) {
                val x = size.width * if (mirrored) 1 - at else at
                val half = 8.dp.toPx()
                // A small square standing on its corner, with its upper corner rounded; the bar covers its lower half.
                val y = 1.dp.toPx()
                val square = Path().apply { addRoundRect(RoundRect(Rect(x - half, y - half, x + half, y + half), topLeft = CornerRadius(4.dp.toPx()))) }
                rotate(45f, Offset(x, y)) { drawPath(square, c.surfaceContainerLow) }
            }
        }.background(c.surfaceContainerLow, RoundedCornerShape(22.dp)).heightIn(min = 76.dp).padding(start = 20.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
        Arrangement.spacedBy(4.dp), Alignment.CenterVertically,
    ) {
        val large = LocalDensity.current.fontScale > 1.3f
        val words = @Composable { m: Modifier ->
            Column(m) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(g.title, Modifier.weight(1f, fill = false), style = MaterialTheme.typography.section.snug())
                    // The name as the Mushaf writes it; in Arabic it already stands beside it.
                    if (g.arabic != null && !isArabicUi()) Text(
                        g.arabic, color = c.primary, maxLines = 1, softWrap = false,
                        style = TextStyle(
                            fontFamily = QuranFont, fontSize = 22.sp, lineHeight = 22.sp,
                            lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both, LineHeightStyle.Mode.Tight),
                        ),
                    )
                }
                Text(g.text, style = MaterialTheme.typography.bodySmall.snug(), color = c.onSurfaceVariant)
            }
        }
        val buttons = @Composable {
            IconAction(R.drawable.ic_more, stringResource(R.string.today_more_for, g.name), onMore, tint = c.onSurfaceVariant)
            val act = { onAct(); g.action.run() }
            val said = g.action.said
            val m = if (said != null) Modifier.semantics { contentDescription = said } else Modifier
            if (g.action.again) SideAction(g.action.name, act, m) else MainAction(g.action.name, act, m)
        }
        if (large) Column(Modifier.weight(1f)) {
            words(Modifier.fillMaxWidth())
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), Arrangement.End, Alignment.CenterVertically) { buttons() }
        } else { words(Modifier.weight(1f)); buttons() }
    }
}

private val ActionPadding = PaddingValues(horizontal = 20.dp)

@Composable
private fun MainAction(text: String, onClick: () -> Unit, modifier: Modifier) =
    Button(onClick, modifier.heightIn(min = 52.dp).widthIn(min = 72.dp), contentPadding = ActionPadding) { Text(text) }

/** On the tonal ground of the bar, a quiet button is an outline. */
@Composable
private fun SideAction(text: String, onClick: () -> Unit, modifier: Modifier) =
    OutlinedButton(onClick, modifier.heightIn(min = 52.dp).widthIn(min = 72.dp), contentPadding = ActionPadding) { Text(text) }

/** Everything else that can be done with a goal, from the button in the bar or a long press on its ring. */
@Composable
private fun GoalSheet(g: TodayGoal, onDismiss: () -> Unit) = DetailSheet(onDismiss) { GoalMore(g, onDismiss) }

@Composable
internal fun GoalMore(g: TodayGoal, onDismiss: () -> Unit) = Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 20.dp)) {
    SheetTitle(g.name, g.said)
    g.more(this, onDismiss)
}
