// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app.ui.today

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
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
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.duljah.app.R
import com.duljah.app.ui.amal.BeadPlan
import com.duljah.app.ui.amal.BigNumber
import com.duljah.app.ui.amal.LitBeads
import com.duljah.app.ui.amal.litBeads
import com.duljah.app.ui.components.DetailSheet
import com.duljah.app.ui.components.SheetTitle
import com.duljah.app.ui.components.outset
import com.duljah.app.ui.quran.pressed
import com.duljah.app.ui.theme.Green
import com.duljah.app.ui.theme.Palette
import com.duljah.app.ui.theme.Space
import com.duljah.app.ui.theme.isLight
import com.duljah.app.ui.theme.snug
import kotlinx.coroutines.delay

/**
 * One goal of today. [resting] goals are paused or have their day off; [lock] ones come before the chosen apps.
 * [count] stands at the ring and [said] is the same in words; [brief] is the count for a narrow field. As the next goal it shows [number]
 * or its icon in the arch and [left] below its name. [open] is what a touch does, called [does] for TalkBack; a paused goal has none and shows
 * its options. These have [note] below the title and [more] as rows.
 */
internal class TodayGoal(
    val key: String, @param:DrawableRes val icon: Int, val name: String, val count: String, val said: String, val fraction: Float,
    val done: Boolean, val resting: Boolean, val lock: Boolean, val left: String, val note: String?, val does: String, val open: (() -> Unit)?,
    val number: Int? = null, val brief: String = count, val more: @Composable ColumnScope.(close: () -> Unit) -> Unit,
)

/** The grounds of the cards on Today and on the Quran tab, the edge of an [empty] place, three [dots], and the [grip] of a sheet that can be pulled. The dark theme has tones of its own here, as in both designs; checked in ColorContrastTest. */
internal class CardTones(val card: Color, val chosen: Color, val track: Color, val trackChosen: Color, val empty: Color, val dots: Color, val grip: Color)

internal val LightCard = CardTones(Color(0xFFF1F5EF), Color.White, Color(0xFFD8E3D5), Color(0xFFE3EBE0), Color(0xFFC3D2C6), Color(0xFF6B8075), Color(0xFFC3D0C6))
internal val DarkCard = CardTones(Color(0xFF16291F), Color(0xFF23402F), Color(0xFF2B463A), Color(0xFF33513F), Color(0xFF3E5B4C), Color(0xFF8FA89B), Color(0xFF3F5A4C))

@Composable
internal fun cardTones() = if (isLight(MaterialTheme.colorScheme)) LightCard else DarkCard

private val OrderSaver = listSaver<GoalOrder, String?>(save = { listOf(it.large) + it.keys }, restore = { GoalOrder(it.drop(1).filterNotNull(), it[0]) })

/** The fields stay where they are for this long after Today is opened: what was just counted may still be on its way. */
private const val ARRIVING = 300L

/**
 * The goals of today, each a field that opens with one touch. The next one is large. Their order is kept from the moment Today is opened or
 * come back to, so that nothing changes its place under the finger.
 */
@Composable
internal fun TodayGoals(day: String, goals: List<TodayGoal>, modifier: Modifier = Modifier) {
    if (goals.isEmpty()) return
    val now by rememberUpdatedState(goals)
    var order by rememberSaveable(day, stateSaver = OrderSaver) { mutableStateOf(orderOf(goals)) }
    var opened by remember { mutableIntStateOf(0) }
    val touched = remember { booleanArrayOf(false) }
    LifecycleResumeEffect(Unit) { touched[0] = false; opened++; onPauseOrDispose {} }
    LaunchedEffect(day, opened) {
        if (!touched[0]) order = orderOf(now)
        delay(ARRIVING)
        if (!touched[0]) order = orderOf(now)
    }
    var sheet by remember { mutableStateOf<String?>(null) }
    // The rings and the beads fill once, when Today is first seen.
    val still = LocalInspectionMode.current
    var seen by rememberSaveable { mutableStateOf(still) }
    LaunchedEffect(Unit) { seen = true }

    val shown = order.of(goals)
    BoxWithConstraints(
        modifier.fillMaxWidth().pointerInput(Unit) { awaitPointerEventScope { while (true) if (awaitPointerEvent(PointerEventPass.Initial).changes.any { it.pressed }) touched[0] = true } },
    ) {
        val letters = LocalDensity.current.fontScale
        val places = remember(goals.size, order.large == shown[0].key, maxWidth, letters) { goalPlaces(goals.size, order.large == shown[0].key, maxWidth.value, letters) }
        GoalFields(shown, places) { g, place -> GoalField(g, place, seen) { sheet = g.key } }
    }
    goals.find { it.key == sheet }?.let { g -> GoalSheet(g) { sheet = null } }
}

/** All fields at their [places], those of one line equally high. In a new order they move there from where they were. */
@Composable
private fun GoalFields(goals: List<TodayGoal>, places: List<GoalPlace>, field: @Composable (TodayGoal, GoalPlace) -> Unit) {
    val stood = remember { HashMap<String, IntOffset>() }
    val keys = goals.map { it.key }
    val from = remember(keys) { HashMap(stood) }
    val way = remember(keys) { Animatable(if (from.isEmpty()) 1f else 0f) }
    LaunchedEffect(way) { way.animateTo(1f, tween(250)) }
    Layout({ goals.forEachIndexed { i, g -> key(g.key) { field(g, places[i]) } } }, Modifier.fillMaxWidth()) { fields, c ->
        val gap = FIELD_GAP.dp.roundToPx()
        val wide = places.map { it.wide.dp.roundToPx() }
        val high = IntArray(places.maxOf { it.row + it.rows })
        val needs = places.mapIndexed { i, p -> maxOf(p.shape.least.dp.roundToPx(), fields[i].maxIntrinsicHeight(wide[i])) }
        places.forEachIndexed { i, p -> if (p.rows == 1) high[p.row] = maxOf(high[p.row], needs[i]) }
        fun of(p: GoalPlace) = (p.row until p.row + p.rows).sumOf { high[it] } + gap * (p.rows - 1)
        // The large field can be higher than the two beside it.
        places.forEachIndexed { i, p -> (needs[i] - of(p)).let { if (it > 0) for (r in 0 until p.rows) high[p.row + r] += (it + r) / p.rows } }
        val placed = places.mapIndexed { i, p -> fields[i].measure(Constraints.fixed(wide[i], of(p))) }
        layout(c.maxWidth, high.sum() + gap * (high.size - 1)) {
            val share = way.value
            placed.forEachIndexed { i, f ->
                val p = places[i]
                val to = IntOffset(p.at.dp.roundToPx(), (0 until p.row).sumOf { high[it] + gap })
                val at = from[goals[i].key]?.let { lerp(it, to, share) } ?: to
                stood[goals[i].key] = at
                f.placeRelative(at)
            }
        }
    }
}

private val GoalShape.least get() = when (this) { GoalShape.LARGE, GoalShape.TALL -> 184; GoalShape.WIDE -> 112; GoalShape.BESIDE -> 88; GoalShape.BELOW -> 0 }

/** One goal: a touch opens or marks it, a long one shows its options, and so do its three dots. */
@Composable
private fun GoalField(g: TodayGoal, place: GoalPlace, seen: Boolean, onMore: () -> Unit) {
    val large = place.shape == GoalShape.LARGE || place.shape == GoalShape.WIDE
    val more = stringResource(R.string.today_more_for, g.name)
    val reached = stringResource(R.string.today_adhkar_done)
    val said = listOfNotNull(g.name, g.said, reached.takeIf { g.done && g.said != it }, if (g.lock && !g.done) stringResource(R.string.amal_lock_badge) else null).joinToString(", ")
    val open = g.open ?: onMore
    val press = remember { MutableInteractionSource() }
    val tones = cardTones()
    Box(Modifier.pressed(press).clip(RoundedCornerShape(if (large) 24.dp else 22.dp)).then(if (large) Modifier.goalGround() else Modifier.background(tones.card))) {
        Box(
            Modifier.fillMaxSize().combinedClickable(press, LocalIndication.current, onLongClick = onMore, onClick = open).clearAndSetSemantics {
                contentDescription = said
                role = Role.Button
                onClick(g.does) { open(); true }
                onLongClick(more) { onMore(); true }
            },
        ) { if (large) NextGoal(g, place, seen) else SmallGoal(g, place, seen) }
        Dots(more, place.shape, if (large) Green.GOAL_DOTS else tones.dots, Modifier.align(if (place.shape == GoalShape.BESIDE) Alignment.CenterEnd else Alignment.TopEnd), onMore)
    }
}

/** They lie over the field, so that a touch on them never opens the goal. */
@Composable
private fun Dots(said: String, shape: GoalShape, color: Color, modifier: Modifier, onClick: () -> Unit) = Box(
    modifier.then(if (shape == GoalShape.BESIDE) Modifier.width(40.dp).fillMaxHeight() else Modifier.size(44.dp, 48.dp))
        .clickable(role = Role.Button, onClick = onClick).semantics { contentDescription = said }.padding(end = if (shape == GoalShape.LARGE || shape == GoalShape.WIDE) 7.dp else 4.dp),
    Alignment.CenterEnd,
) {
    Canvas(Modifier.size(20.dp)) { for (y in listOf(4.3f, 10f, 15.7f)) drawCircle(color, 1.6.dp.toPx(), Offset(size.width / 2, y.dp.toPx())) }
}

@Composable
private fun SmallGoal(g: TodayGoal, place: GoalPlace, seen: Boolean) {
    val tones = cardTones()
    when (place.shape) {
        GoalShape.BESIDE -> Row(Modifier.fillMaxSize().padding(start = 12.dp, end = 26.dp, top = 8.dp, bottom = 8.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
            GoalRing(g, seen, tones)
            GoalWords(g, place.wide.dp - 90.dp)
        }
        GoalShape.TALL -> Column(Modifier.fillMaxSize().padding(start = 14.dp, end = 12.dp, top = 14.dp, bottom = 14.dp), Arrangement.SpaceBetween) {
            GoalRing(g, seen, tones, Modifier.padding(bottom = 8.dp))
            GoalWords(g, place.wide.dp - 26.dp)
        }
        else -> Column(Modifier.fillMaxSize().padding(start = 12.dp, end = 6.dp, top = 12.dp, bottom = 12.dp)) {
            GoalRing(g, seen, tones, Modifier.padding(bottom = 8.dp))
            GoalWords(g, place.wide.dp - 18.dp)
        }
    }
}

/** Name and count, or that it is reached. */
@Composable
private fun GoalWords(g: TodayGoal, room: Dp) = Column {
    val c = MaterialTheme.colorScheme
    GoalName(g.name, 15.sp, room, if (g.resting) c.onSurfaceVariant else c.onSurface)
    if (g.done) Text(stringResource(R.string.today_adhkar_done), style = MaterialTheme.typography.bodySmall.copy(fontSize = 14.sp).snug(18.2.sp), color = c.primary)
    else Count(g, room)
}

/** Up to two lines. No word is broken: one that is wider than [room] gets smaller letters. */
@Composable
private fun GoalName(name: String, size: TextUnit, room: Dp, color: Color, align: TextAlign = TextAlign.Start) {
    val look = MaterialTheme.typography.bodyMedium.copy(fontSize = size, fontWeight = FontWeight.SemiBold)
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val share = remember(name, look, room, density) {
        val widest = name.split(' ').maxOf { measurer.measure(it, look, softWrap = false, maxLines = 1).size.width }
        (with(density) { room.toPx() } / widest.coerceAtLeast(1)).coerceIn(.7f, 1f)
    }
    Text(name, color = color, textAlign = align, maxLines = 2, overflow = TextOverflow.Ellipsis, style = look.copy(fontSize = size * share).snug(size * share * 1.3f))
}

/** The count with its unit, or without it where [room] is too narrow for both. */
@Composable
private fun Count(g: TodayGoal, room: Dp) {
    val style = MaterialTheme.typography.bodySmall.copy(fontSize = 14.sp).snug(18.2.sp)
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val text = remember(g.count, g.brief, style, room, density) {
        fun fits(text: String) = measurer.measure(text, style, softWrap = false).size.width <= with(density) { room.toPx() }
        // Where even the numbers are too wide for one line, they part after the stroke and never within a number.
        if (fits(g.count)) g.count else if (fits(g.brief)) g.brief else g.brief.replace("/", "/\u200B")
    }
    Text(text, style = style, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** The green of the next goal, the same in both themes. */
private fun Modifier.goalGround() = drawWithCache {
    // At 170 degrees, as CSS counts them, from edge to edge.
    val (x, y) = .1736f to .9848f
    val far = Offset(x, y) * ((size.width * x + size.height * y) / 2)
    val ground = Brush.linearGradient(Green.GOAL, size.center - far, size.center + far)
    onDrawBehind { drawRect(ground) }
}

/** The arch of the next goal has the drawing of the counter in this size, 156 dp wide. */
private const val ARCH_UNIT = .68f
private const val ARCH_BEADS = 21

/** From its [point] to its [feet] below the upper edge, in dp. */
private enum class NextArch(val point: Float, val feet: Float, val inside: Float, val high: Float) {
    ABOVE(17f, 112f, 56f, 118f), BESIDE(12f, 98f, 47f, 112f);

    val plan = BeadPlan(LARGE_WIDE / 2 / ARCH_UNIT, point / ARCH_UNIT, feet / ARCH_UNIT, half = 56 / ARCH_UNIT, count = ARCH_BEADS)
}

/** The next goal: its beads show how far it is, in them stand the count or its icon, and beside or below them its name and what is left. */
@Composable
private fun NextGoal(g: TodayGoal, place: GoalPlace, seen: Boolean) {
    val alone = place.shape == GoalShape.WIDE
    val arch = if (alone) NextArch.BESIDE else NextArch.ABOVE
    val words = @Composable { m: Modifier, room: Dp, align: TextAlign ->
        Column(m, horizontalAlignment = if (align == TextAlign.Center) Alignment.CenterHorizontally else Alignment.Start) {
            GoalName(g.name, 18.sp, room, Color.White, align)
            Text(
                if (g.done) stringResource(R.string.today_adhkar_done) else g.left, color = if (g.done) Palette.Glow else Green.GOAL_TEXT, textAlign = align,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 14.sp).snug(18.2.sp),
            )
        }
    }
    Box(
        Modifier.fillMaxSize().drawWithCache {
            val middle = if (!alone) size.width / 2 else (LARGE_WIDE / 2).dp.toPx().let { if (layoutDirection == LayoutDirection.Rtl) size.width - it else it }
            val lamp = Brush.radialGradient(listOf(Green.GOAL_LAMP, Green.GOAL_LAMP.copy(alpha = 0f)), Offset(middle, if (alone) size.height / 2 + 30.dp.toPx() else 112.dp.toPx()), 84.dp.toPx())
            onDrawBehind { drawRect(lamp) }
        },
    ) {
        if (alone) Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            GoalArch(g, arch, seen)
            words(Modifier.weight(1f).padding(start = 6.dp, end = 44.dp, top = 12.dp, bottom = 12.dp), place.wide.dp - (LARGE_WIDE + 50).dp, TextAlign.Start)
        } else Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            GoalArch(g, arch, seen)
            words(Modifier.padding(start = 10.dp, end = 10.dp, top = 4.dp, bottom = 12.dp), place.wide.dp - 20.dp, TextAlign.Center)
        }
        if (g.lock && !g.done) Icon(painterResource(R.drawable.ic_lock), null, Modifier.padding(start = 14.dp, top = 15.dp).size(17.dp), tint = Green.GOAL_DOTS)
    }
}

@Composable
private fun GoalArch(g: TodayGoal, arch: NextArch, seen: Boolean) = Box(Modifier.size(LARGE_WIDE.dp, arch.high.dp), Alignment.TopCenter) {
    val plan = remember(arch) { mutableStateOf<BeadPlan?>(arch.plan) }
    val lit = if (!seen) 0 else if (g.done) ARCH_BEADS else litBeads((g.fraction * 10_000).toInt(), 10_000, ARCH_BEADS)
    val shown = animateIntAsState(lit, tween(if (first(seen)) 800 else 350, easing = LinearEasing), label = "beads")
    Spacer(Modifier.matchParentSize().graphicsLayer().drawBehind { scale(density * ARCH_UNIT, density * ARCH_UNIT, Offset.Zero) { arch.plan.draw(this) } })
    LitBeads(plan, ARCH_UNIT, { shown.value }, ARCH_BEADS) { 0 }
    Box(Modifier.padding(top = arch.inside.dp).size(100.dp, 44.dp), Alignment.Center) {
        if (g.number != null) BigNumber({ g.number }, NUMBER * LocalDensity.current.fontScale.coerceIn(1f, 1.15f), Modifier.fillMaxSize())
        else Icon(painterResource(if (g.done) R.drawable.ic_check else g.icon), null, Modifier.size(36.dp), tint = Palette.Glow)
    }
}

/** 38 of the 88 that the count of the counter has. */
private const val NUMBER = 38f / 88

/** The soft edge below a field that is lifted from its card. */
internal val EDGE = Color(0x0D10211A)

/** How far a goal is. Reached, it is a full circle with a tick. */
@Composable
private fun GoalRing(g: TodayGoal, seen: Boolean, tones: CardTones, modifier: Modifier = Modifier, size: Int = 42) {
    val target = if (!seen || g.resting) 0f else if (g.done) 1f else g.fraction
    val shown = animateFloatAsState(ringPart(target), if (first(seen)) tween(800, easing = FastOutSlowInEasing) else tween(350), label = "ring")
    ProgressRing(g.icon, size, { shown.value }, g.done, g.resting, tones.track, modifier, inside = size / 48f) {
        if (g.lock && !g.done) Box(Modifier.align(Alignment.TopEnd).offset(5.dp, (-3).dp).size(20.dp).background(tones.card, CircleShape), Alignment.Center) {
            Icon(painterResource(R.drawable.ic_lock), null, Modifier.size(15.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** The round ends would close the ring just before the goal; a small gap says that something is left. */
internal fun ringPart(share: Float) = if (share >= 1f) 1f else share.coerceIn(0f, 0.95f)

/** A ring that is filled as far as [shown] says, with [icon] in it, [inside] times as large. When it is [done] it is a full circle with a tick. */
@Composable
internal fun ProgressRing(@DrawableRes icon: Int, size: Int, shown: () -> Float, done: Boolean, quiet: Boolean, track: Color, modifier: Modifier = Modifier, inside: Float = 1f, more: @Composable BoxScope.() -> Unit = {}) {
    val c = MaterialTheme.colorScheme
    Box(modifier.size(size.dp), Alignment.Center) {
        val tick = remember { Path().apply { moveTo(5.5f, 12.5f); lineTo(9.8f, 16.8f); lineTo(18.8f, 7.5f) } }
        Canvas(Modifier.fillMaxSize()) {
            if (done) {
                drawCircle(c.primary, this.size.width / 2)
                val u = density * inside
                translate(center.x - 12 * u, center.y - 12 * u) { scale(u, u, Offset.Zero) { drawPath(tick, c.onPrimary, style = Stroke(2.4f, cap = StrokeCap.Round, join = StrokeJoin.Round)) } }
                return@Canvas
            }
            val line = 3.5.dp.toPx()
            val radius = (size / 2 - 2).dp.toPx()
            drawCircle(track, radius, style = Stroke(line))
            val part = shown()
            if (part > 0f) drawArc(c.primary, -90f, 360f * part, false, center - Offset(radius, radius), Size(2 * radius, 2 * radius), style = Stroke(line, cap = StrokeCap.Round))
        }
        if (!done) Icon(painterResource(icon), null, Modifier.size((22 * inside).dp), tint = if (quiet) c.onSurfaceVariant else c.primary)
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

/** Everything else that can be done with a goal, from its three dots or a long press on it. */
@Composable
private fun GoalSheet(g: TodayGoal, onDismiss: () -> Unit) = DetailSheet(onDismiss) { GoalMore(g, onDismiss) }

@Composable
internal fun GoalMore(g: TodayGoal, onDismiss: () -> Unit) = Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 20.dp)) {
    Row(Modifier.padding(start = Space.inside), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
        GoalRing(g, true, cardTones(), Modifier.padding(bottom = 8.dp), size = 48)
        Box(Modifier.weight(1f).outset(Space.inside)) { SheetTitle(g.name, listOfNotNull(g.said, g.note).joinToString("\n")) }
    }
    g.more(this, onDismiss)
}
