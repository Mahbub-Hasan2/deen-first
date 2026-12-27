// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.today

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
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
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.deenfirst.R
import app.deenfirst.ui.components.DetailSheet
import app.deenfirst.ui.components.SheetTitle
import app.deenfirst.ui.components.outset
import app.deenfirst.ui.quran.QuranFont
import app.deenfirst.ui.quran.isArabicUi
import app.deenfirst.ui.theme.isLight
import app.deenfirst.ui.theme.section
import app.deenfirst.ui.theme.snug
import kotlinx.coroutines.delay

/** The one thing to do for a goal. [again]: the goal is reached, so this only offers more, or takes the mark back. */
internal class GoalAction(val name: String, val said: String? = null, val again: Boolean = false, val run: () -> Unit)

/**
 * One goal of today. [resting] goals are paused or have their day off; [lock] ones come before the chosen apps.
 * [count] stands at the ring and [said] is the same in words; [brief] is the count for a narrow field. [title], [arabic] and [text] stand
 * beside the button, or only [line] when it is the only goal. [more] is everything else that can be done with it.
 */
internal class TodayGoal(
    val key: String, @param:DrawableRes val icon: Int, val name: String, val count: String, val said: String, val fraction: Float,
    val done: Boolean, val resting: Boolean, val lock: Boolean, val title: String, val arabic: String?, val text: String,
    val action: GoalAction, val brief: String = count, val line: String = text, val more: @Composable ColumnScope.(close: () -> Unit) -> Unit,
)

/** What the card shows before anything is touched: the first open goal, those of the lock before others. */
internal fun firstChoice(goals: List<TodayGoal>): TodayGoal? {
    val open = goals.filter { !it.done && !it.resting }
    return open.firstOrNull { it.lock } ?: open.firstOrNull() ?: goals.firstOrNull()
}

/** The space between two fields of the card, and around all of them. */
internal const val FIELD_GAP = 4f
internal const val CARD_EDGE = 6f

/** How much of the last field in sight is seen, when there are more. */
private const val PART = .4f

/**
 * How wide the field of one of [goals] is in a card of [card] dp. Up to four share the card, and also more of them where each has [least].
 * Otherwise they scroll, and the last one in sight is seen in part, so that it is clear that there are more.
 */
internal fun fieldWidth(card: Float, goals: Int, least: Float, share: Boolean = goals <= 4): Float {
    val equal = (card - 2 * CARD_EDGE - FIELD_GAP * (goals - 1)) / goals
    if (share || equal >= least) return equal
    val whole = ((card - CARD_EDGE) / (least + FIELD_GAP) - PART + .05f).toInt().coerceAtLeast(1)
    return (card - CARD_EDGE - FIELD_GAP * whole) / (whole + PART)
}

/** The grounds of the cards on Today and on the Quran tab, and the edge of an [empty] place. The dark theme has tones of its own here, as in both designs; checked in ColorContrastTest. */
internal class CardTones(val card: Color, val chosen: Color, val track: Color, val trackChosen: Color, val empty: Color)

internal val LightCard = CardTones(Color(0xFFF1F5EF), Color.White, Color(0xFFD8E3D5), Color(0xFFE3EBE0), Color(0xFFC3D2C6))
internal val DarkCard = CardTones(Color(0xFF16291F), Color(0xFF23402F), Color(0xFF2B463A), Color(0xFF33513F), Color(0xFF3E5B4C))

@Composable
internal fun cardTones() = if (isLight(MaterialTheme.colorScheme)) LightCard else DarkCard

/**
 * The goals of today in one card: above them the goals, below the one action of the chosen one. A touch on a goal chooses it. A goal that was
 * worked on stays chosen when it is reached, so that the button never turns into that of another goal under the finger.
 */
@Composable
internal fun TodayGoals(day: String, goals: List<TodayGoal>, modifier: Modifier = Modifier) {
    var touched by rememberSaveable(day) { mutableStateOf<String?>(null) }
    var sheet by remember { mutableStateOf<String?>(null) }
    val chosen = goals.find { it.key == touched } ?: firstChoice(goals) ?: return
    // The rings fill once, when Today is first seen.
    val still = LocalInspectionMode.current
    var seen by rememberSaveable { mutableStateOf(still) }
    LaunchedEffect(Unit) { seen = true }
    val more = { g: TodayGoal -> touched = g.key; sheet = g.key }

    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(cardTones().card)) {
        if (goals.size == 1) GoalAct(chosen, seen, { touched = chosen.key }) { more(chosen) }
        else {
            GoalFields(goals, chosen, seen, { touched = it.key }, more)
            GoalAct(chosen, null, { touched = chosen.key }) { more(chosen) }
        }
    }
    goals.find { it.key == sheet }?.let { g -> GoalSheet(g) { sheet = null } }
}

/** All goals beside each other. The ground of the chosen one moves to the next one that is touched. */
@Composable
private fun GoalFields(goals: List<TodayGoal>, chosen: TodayGoal, seen: Boolean, onChoose: (TodayGoal) -> Unit, onMore: (TodayGoal) -> Unit) = BoxWithConstraints(Modifier.fillMaxWidth()) {
    val scale = LocalDensity.current.fontScale
    val large = scale > 1.3f
    val field = fieldWidth(maxWidth.value, goals.size, 68f * scale.coerceIn(1f, 1.8f), share = goals.size <= if (large) 2 else 4).dp
    val beside = goals.size == 2 && !large
    val at = goals.indexOf(chosen)
    val moving = animateFloatAsState(at.toFloat(), tween(200), label = "chosen")
    val tones = cardTones()
    val scroll = rememberScrollState()
    val density = LocalDensity.current
    val seenWidth = constraints.maxWidth
    var shownOnce by remember { mutableStateOf(false) }
    // The chosen one is brought to the middle, unless all of it is in sight.
    LaunchedEffect(at, field, seenWidth) {
        val (from, to) = with(density) { (CARD_EDGE.dp + (field + FIELD_GAP.dp) * at).roundToPx().let { it to it + field.roundToPx() } }
        if (from < scroll.value || to > scroll.value + seenWidth) (from - (seenWidth - (to - from)) / 2).coerceAtLeast(0).let { if (shownOnce) scroll.animateScrollTo(it) else scroll.scrollTo(it) }
        shownOnce = true
    }
    Row(
        Modifier.horizontalScroll(scroll).padding(start = CARD_EDGE.dp, end = CARD_EDGE.dp, top = CARD_EDGE.dp).height(IntrinsicSize.Min).drawBehind {
            val step = (field + FIELD_GAP.dp).toPx() * moving.value
            val wide = Size(field.toPx(), size.height)
            val left = if (layoutDirection == LayoutDirection.Rtl) size.width - step - wide.width else step
            val corner = CornerRadius(18.dp.toPx())
            // A soft edge below, as the light card has it.
            drawRoundRect(EDGE, Offset(left, 1.5.dp.toPx()), wide, corner)
            drawRoundRect(tones.chosen, Offset(left, 0f), wide, corner)
        },
        Arrangement.spacedBy(FIELD_GAP.dp),
    ) {
        goals.forEach { g -> GoalField(g, field, g === chosen, beside, seen, tones, Modifier.width(field).fillMaxHeight(), { onChoose(g) }) { onMore(g) } }
    }
}

/** The soft edge below a field that is lifted from its card. */
internal val EDGE = Color(0x0D10211A)

@Composable
private fun GoalField(g: TodayGoal, field: Dp, chosen: Boolean, beside: Boolean, seen: Boolean, tones: CardTones, modifier: Modifier, onChoose: () -> Unit, onMore: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val more = stringResource(R.string.today_more_for, g.name)
    val said = listOfNotNull(g.name, g.said, if (g.lock && !g.done) stringResource(R.string.amal_lock_badge) else null).joinToString(", ")
    val touch = modifier.clip(RoundedCornerShape(18.dp)).combinedClickable(onLongClick = onMore, onClick = onChoose).clearAndSetSemantics {
        contentDescription = said
        selected = chosen
        role = Role.Tab
        onClick { onChoose(); true }
        onLongClick(more) { onMore(); true }
    }
    val words = @Composable { align: TextAlign ->
        val size = if (beside) 15.sp else 14.sp
        Text(
            g.name, style = MaterialTheme.typography.bodySmall.copy(fontSize = size).snug(size * 1.25f), fontWeight = if (chosen) FontWeight.Bold else FontWeight.Medium, textAlign = align,
            color = if (g.resting) c.onSurfaceVariant else c.onSurface,
        )
        Count(g, if (beside) field - 78.dp else field - 4.dp, align)
    }
    if (beside) Row(touch.padding(start = 12.dp, end = 8.dp, top = 12.dp, bottom = 12.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
        GoalRing(g, 48, seen, tones, chosen)
        Column(Modifier.weight(1f)) { words(TextAlign.Start) }
    } else Column(touch.padding(start = 2.dp, end = 2.dp, top = 11.dp, bottom = 9.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        GoalRing(g, 50, seen, tones, chosen, Modifier.padding(bottom = 7.dp))
        words(TextAlign.Center)
    }
}

/** The count with its unit, or without it where [room] is too narrow for both. */
@Composable
private fun Count(g: TodayGoal, room: Dp, align: TextAlign) {
    val style = MaterialTheme.typography.bodySmall.snug(17.5.sp)
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val text = remember(g.count, g.brief, style, room, density) {
        fun fits(text: String) = measurer.measure(text, style, softWrap = false).size.width <= with(density) { room.toPx() }
        // Where even the numbers are too wide for one line, they part after the stroke and never within a number.
        if (fits(g.count)) g.count else if (fits(g.brief)) g.brief else g.brief.replace("/", "/\u200B")
    }
    Text(text, style = style, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = align)
}

/** How far a goal is. Reached, it is a full circle with a tick. */
@Composable
private fun GoalRing(g: TodayGoal, size: Int, seen: Boolean, tones: CardTones, chosen: Boolean, modifier: Modifier = Modifier) {
    val target = if (!seen || g.resting) 0f else if (g.done) 1f else g.fraction
    val shown = animateFloatAsState(ringPart(target), if (first(seen)) tween(800, easing = FastOutSlowInEasing) else tween(350), label = "ring")
    ProgressRing(g.icon, size, { shown.value }, g.done, g.resting, if (chosen) tones.trackChosen else tones.track, modifier) {
        if (g.lock && !g.done) Box(Modifier.align(Alignment.TopEnd).offset(5.dp, (-3).dp).size(20.dp).background(if (chosen) tones.chosen else tones.card, CircleShape), Alignment.Center) {
            Icon(painterResource(R.drawable.ic_lock), null, Modifier.size(15.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** The round ends would close the ring just before the goal; a small gap says that something is left. */
internal fun ringPart(share: Float) = if (share >= 1f) 1f else share.coerceIn(0f, 0.95f)

/** A ring that is filled as far as [shown] says, with [icon] in it. When it is [done] it is a full circle with a tick. */
@Composable
internal fun ProgressRing(@DrawableRes icon: Int, size: Int, shown: () -> Float, done: Boolean, quiet: Boolean, track: Color, modifier: Modifier = Modifier, more: @Composable BoxScope.() -> Unit = {}) {
    val c = MaterialTheme.colorScheme
    Box(modifier.size(size.dp), Alignment.Center) {
        val tick = remember { Path().apply { moveTo(5.5f, 12.5f); lineTo(9.8f, 16.8f); lineTo(18.8f, 7.5f) } }
        Canvas(Modifier.fillMaxSize()) {
            if (done) {
                drawCircle(c.primary, this.size.width / 2)
                val u = density
                translate(center.x - 12 * u, center.y - 12 * u) { scale(u, u, Offset.Zero) { drawPath(tick, c.onPrimary, style = Stroke(2.4f, cap = StrokeCap.Round, join = StrokeJoin.Round)) } }
                return@Canvas
            }
            val line = 3.5.dp.toPx()
            val radius = (size / 2 - 2).dp.toPx()
            drawCircle(track, radius, style = Stroke(line))
            val part = shown()
            if (part > 0f) drawArc(c.primary, -90f, 360f * part, false, center - Offset(radius, radius), Size(2 * radius, 2 * radius), style = Stroke(line, cap = StrokeCap.Round))
        }
        if (!done) Icon(painterResource(icon), null, Modifier.size(22.dp), tint = if (quiet) c.onSurfaceVariant else c.primary)
        more()
    }
}

/** True until the first filling of the rings has had its time. */
@Composable
private fun first(seen: Boolean): Boolean {
    var over by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(seen) { if (seen) { delay(900); over = true } }
    return !over
}

/** The chosen goal and its one action; a touch on the words opens everything else. [ring] is not null for a goal that is alone, whose ring stands here too. */
@Composable
private fun GoalAct(g: TodayGoal, ring: Boolean?, onAct: () -> Unit, onMore: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    val large = LocalDensity.current.fontScale > 1.3f
    val tones = cardTones()
    val words = @Composable { m: Modifier ->
        Row(
            // The field is wider than the words by its rounding, so that no letter is cut and the words stay where they are.
            m.outset(10.dp).clip(MaterialTheme.shapes.small).combinedClickable(role = Role.Button, onClickLabel = stringResource(R.string.today_more_for, g.name), onLongClick = null, onClick = onMore).heightIn(min = 48.dp).padding(horizontal = 10.dp, vertical = 4.dp),
            Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
        ) {
            if (ring != null) GoalRing(g, 50, ring, tones, chosen = false)
            Column(Modifier.weight(1f)) {
                if (ring != null) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), itemVerticalAlignment = Alignment.CenterVertically) {
                    Text(g.name, style = type.section.copy(fontSize = 17.sp).snug())
                    Text(g.count, style = type.bodySmall.snug(), color = c.onSurfaceVariant)
                } else Row(horizontalArrangement = Arrangement.spacedBy(9.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(g.title, Modifier.weight(1f, fill = false), style = type.section.copy(fontSize = 17.sp).snug())
                    // The name as the Mushaf writes it; in Arabic it already stands beside it.
                    if (g.arabic != null && !isArabicUi()) Text(
                        g.arabic, color = c.primary, maxLines = 1, softWrap = false,
                        style = TextStyle(
                            fontFamily = QuranFont, fontSize = 21.sp, lineHeight = 21.sp,
                            lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both, LineHeightStyle.Mode.Tight),
                        ),
                    )
                }
                Text(if (ring != null) g.line else g.text, style = type.bodySmall.snug(), color = c.onSurfaceVariant)
            }
        }
    }
    val button = @Composable { m: Modifier ->
        val act = { onAct(); g.action.run() }
        val named = g.action.said?.let { said -> m.semantics { contentDescription = said } } ?: m
        val padding = PaddingValues(horizontal = if (ring != null) 24.dp else 28.dp)
        val text = @Composable { Text(g.action.name, style = type.labelLarge, textAlign = TextAlign.Center) }
        // On the tonal ground of the card, a quiet button is an outline.
        if (g.action.again) OutlinedButton(act, named.heightIn(min = 48.dp), shape = RoundedCornerShape(24.dp), contentPadding = padding) { text() }
        else Button(act, named.heightIn(min = 48.dp), shape = RoundedCornerShape(24.dp), contentPadding = padding) { text() }
    }
    val around = if (ring != null) Modifier.padding(start = 14.dp, end = 12.dp, top = 14.dp, bottom = 14.dp) else Modifier.padding(start = 18.dp, end = 12.dp, top = 12.dp, bottom = 12.dp)
    if (large) Column(around.fillMaxWidth(), Arrangement.spacedBy(8.dp)) { words(Modifier.fillMaxWidth()); button(Modifier.fillMaxWidth()) }
    else Row(around.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { words(Modifier.weight(1f)); button(Modifier) }
}

/** Everything else that can be done with a goal, from its words in the card or a long press on it. */
@Composable
private fun GoalSheet(g: TodayGoal, onDismiss: () -> Unit) = DetailSheet(onDismiss) { GoalMore(g, onDismiss) }

@Composable
internal fun GoalMore(g: TodayGoal, onDismiss: () -> Unit) = Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 20.dp)) {
    SheetTitle(g.name, g.said)
    g.more(this, onDismiss)
}
