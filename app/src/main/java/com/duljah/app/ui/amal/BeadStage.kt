// SPDX-License-Identifier: GPL-3.0-or-later
// What stands in the arch of beads, on the tab Amal and on the counter page.
package com.duljah.app.ui.amal

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.IntState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.util.lerp
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.Placeable
import com.duljah.app.ui.components.SHEET_CORNER
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.duljah.app.R
import com.duljah.app.domain.AmalParts
import com.duljah.app.ui.quran.comma
import com.duljah.app.ui.quran.isArabicUi
import com.duljah.app.ui.quran.localNumber
import com.duljah.app.ui.theme.Green
import com.duljah.app.ui.theme.Palette
import com.duljah.app.ui.theme.snug
import com.duljah.app.ui.today.cardTones
import kotlin.math.roundToInt

// Places of design/amal-counter/01-small.html, in dp below the head, which is higher with large letters.
private const val POINT = 10f
private const val WORDS = 58f
/** A name too wide for the narrow beginning of the arch stands this much lower. */
private const val WIDE_NAME_LOWER = 24f
private const val NAME = 130f
/** Its letters are smaller. */
private const val PART_NAME = 146f
private const val WIDE_NAME = 192f
private const val BUTTONS = 228f
private const val FEET = 234f
private const val BUTTON = 92f
/** From the upper edge of the buttons to the sheet, and from the feet to it where there are none. */
private const val SHEET_BELOW_BUTTONS = 110f
private const val SHEET_BELOW_FEET = 44f
// With the five parts of design/amal-split/02-page.html.
private const val PARTS_BELOW_BUTTONS = 124f
private const val SHEET_BELOW_PARTS = 174f
// Of design/amal-split/05-reading.html.
private const val ACTS_BELOW_FEET = 24f
/** The rows of the sheet begin below its handle. */
private const val ROWS_BELOW_SHEET = 26f
private const val HANDLE_BELOW_SHEET = 10f

// Of design/amal-counter/03-large.html.
/** So far below the head of the large counter nothing counts. */
private const val BESIDE_HEAD = 8f
/** The feet of the large arch end a little above the white button. */
private const val LARGE_FEET = 226.5f
private const val BELOW_BUTTON = 100f
private const val HANDLE_ABOVE_END = 18f
/** Held in landscape the five parts lie at the end, and it stands between the feet of the arch, this much above them. */
private const val HANDLE_BESIDE = 6f
/** What the handle needs below the last line. */
private const val HANDLE_ROOM = 30f
/** The arch has its full size a little before the sheet is gone. */
private const val ARCH_BEFORE_SHEET = 1.2f

/** One thing that is counted: its [name], the count, and what a touch does. */
@Stable
internal class Counted(val name: String, val tally: Tally, val feel: (Int) -> Unit, private val begun: IntState? = null, private val feelLess: () -> Unit = {}) {
    /** The end of a part is felt like the end of the goal. */
    fun one() {
        val before = tally.reached
        if (tally.add(1)) feel(if (tally.reached != before) tally.target else tally.here)
    }
    /** True while a part is counted whose prayer time has not begun. */
    val ahead: Boolean get() = begun != null && tally.portion.part.let { it != null && it >= begun.intValue }
    fun less() { if (tally.add(-1)) feelLess() }
}

/** A phone held in landscape: the buttons stand beside the arch, so that all of it is in sight. */
@Composable
internal fun lowScreen(): Boolean = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.run { width.toDp() >= 560.dp && height.toDp() < 480.dp } }

/** The screen the large counter has: its whole height, and where its head and the edge of the phone at the bottom leave off, in pixels. */
internal class StageRoom(val full: () -> Int, val head: () -> Int, val bottom: () -> Int, val handle: Boolean)

/** Where everything stands, in pixels; [unit] is the size of the drawing. */
private class Places(
    val unit: Float, val top: Float, val name: Float, val inside: Float, val row: Float, val feet: Float, val whiteX: Float, val whiteY: Float, val parts: Float, val sheet: Float, val hint: Float,
) {
    fun to(o: Places, share: Float) = if (share <= 0f) this else if (share >= 1f) o else Places(
        lerp(unit, o.unit, share), lerp(top, o.top, share), lerp(name, o.name, share), lerp(inside, o.inside, share), lerp(row, o.row, share), lerp(feet, o.feet, share),
        lerp(whiteX, o.whiteX, share), lerp(whiteY, o.whiteY, share), lerp(parts, o.parts, share), lerp(sheet, o.sheet, share), lerp(hint, o.hint, share),
    )
}

/** What the drawing and the touches need of them. */
private class Shown(val plan: BeadPlan, val unit: Float, val top: Float, val row: Float, val sheet: Float, val white: Offset, val free: ClosedFloatingPointRange<Float>, val large: Boolean) {
    /** True for a place that counts, [px] pixels to a unit: all of the large counter; of the small one the arch, the white button and what lies free beside it. */
    fun holds(at: Offset, px: Float): Boolean = when {
        at.y < top || at.y >= sheet -> false
        large -> true
        else -> plan.holds(at / px) || (at - white).getDistance() <= (BUTTON / 2 + 8) * px || at.y >= row && at.x in free
    }
}

/**
 * The arch of beads with [counted] in it, or with some [words] when nothing is counted. It begins [from] below the top, in pixels.
 * The sheet of the [page] begins at its end. With [open] it becomes the large counter in the [room] of the whole screen, and all below the head counts;
 * between 0 and 1 everything stands between the two, and is only moved and scaled, not built again.
 * With [acts] below the arch, [counted] is only named and [words] stand in its place.
 * [onButton] says where the middle of the white button is, [onSheet] where the sheet begins.
 */
@Composable
internal fun BeadStage(
    counted: Counted?, from: () -> Int, page: Color, room: StageRoom, modifier: Modifier = Modifier, open: () -> Float = { 0f }, lit: Int = 0,
    hint: (@Composable () -> Unit)? = null, handle: () -> Float = { 0f }, onButton: (Int) -> Unit = {}, onSheet: (Int) -> Unit = {}, words: (@Composable () -> Unit)? = null,
    acts: (@Composable () -> Unit)? = null,
) {
    // While it is read with beads in the hand it cannot be counted by touch: its name and its parts stay known, but words and acts of their own stand there.
    val touched = counted.takeIf { acts == null }
    val beside = lowScreen()
    val shown = remember { mutableStateOf<Shown?>(null) }
    val plan = remember { derivedStateOf { shown.value?.plan } }
    val density = LocalDensity.current
    val press = remember { MutableInteractionSource() }
    var down by remember { mutableStateOf(false) }
    val way by rememberUpdatedState(open)
    // What only one of the two sizes has is there only when it can be seen.
    val small by remember { derivedStateOf { way() < 1f } }
    val large by remember { derivedStateOf { way() > 0f } }
    val inParts = counted?.tally?.inParts == true
    Layout(
        contents = listOf(
            {
                Spacer(
                    Modifier.graphicsLayer().drawWithCache {
                        val art = shown.value?.let { BeadArt(size, this.density, it.unit, it.plan, page) }
                        onDrawBehind { art?.draw(this) }
                    },
                )
            },
            { Beads(plan, { shown.value?.unit ?: 1f }, touched?.tally, lit) { counted?.tally?.reached ?: 0 } },
            { if (counted != null && small) NameText(counted, true) },
            { if (touched != null) CountText(touched) else words?.invoke() },
            {
                if (touched != null) CountTouch(
                    touched, press, scrolls = { way() == 0f }, holds = { at -> shown.value.let { it != null && it.holds(at, density.density * it.unit) } },
                ) { down = it }
            },
            { if (touched != null) CountButton(press) { down } },
            { if (touched != null && small) UndoAction(touched) },
            { if (large) hint?.invoke() },
            { if (touched != null && inParts) PartsRow(touched) },
            { acts?.invoke() },
            // The name stands in the head of the large counter; the part is still named here.
            { if (counted != null && inParts && large) NameText(counted, false) },
            { if (touched != null && room.handle && small) Handle(cardTones().grip) },
            { if (touched != null && room.handle && large) Handle(Color.White.copy(alpha = .45f)) },
        ),
        modifier.fillMaxWidth(),
    ) { parts, c ->
        val (ground, beads, name, inside, touch) = parts
        val (white, undo, below, five) = parts.drop(5)
        val dp = this.density
        fun of(v: Float) = (v * dp).roundToInt()
        val wide = c.maxWidth
        val share = way().coerceIn(0f, 1f)
        val full = room.full()
        val middle = wide / 2f
        val nameWide = (name.firstOrNull() ?: parts[10].firstOrNull())?.maxIntrinsicWidth(Constraints.Infinity) ?: 0
        // Large letters are too high for the narrow beginning, too.
        val low = nameWide > of(if (inParts) PART_NAME else NAME) || nameWide > 0 && fontScale > 1.3f
        val names = Constraints(maxWidth = of(if (low) WIDE_NAME else PART_NAME))
        val n = name.firstOrNull()?.measure(names)
        val partName = parts[10].firstOrNull()?.measure(names)
        val i = inside.firstOrNull()?.measure(Constraints(maxWidth = of(BeadPlan.HALF * 2 - 36)))
        val w = white.firstOrNull()?.measure(Constraints())
        val u = undo.firstOrNull()?.measure(Constraints(maxWidth = if (beside) (wide / 2 - of(BeadPlan.HALF + 24)).coerceAtLeast(0) else ((wide - of(BUTTON + 16)) / 2 - of(8f)).coerceAtLeast(0)))
        val five5 = five.firstOrNull()?.measure(Constraints(maxWidth = wide - of(24f)))
        // As drawn it is 360 wide; the words below it need more room when the letters are large.
        val bottom = full - room.bottom()
        val unit = if (share == 0f) 1f else {
            val high = (bottom - room.head()) / dp - BESIDE_HEAD
            val more = if (inParts) 24 + 26 * fontScale.coerceAtMost(1.3f) else 0f
            minOf(
                (wide / dp - 40) / (2 * BeadPlan.HALF + 16), 2.1f,
                when {
                    // Between the feet there is room for the handle.
                    beside -> (high - more - if (inParts) 12 else 0) / 242
                    acts != null -> (high - 60 - 110 * fontScale) / 262
                    else -> (high - more - HANDLE_ROOM - 14 - 30 * fontScale) / 344
                },
            ).coerceAtLeast(.6f)
        }
        val aside = Constraints(maxWidth = (wide / 2 - of(BeadPlan.HALF * unit + 24)).coerceAtLeast(0))
        val h = below.firstOrNull()?.measure(if (beside) aside else Constraints(maxWidth = wide - of(48f)))
        val a = parts[9].firstOrNull()?.measure(if (beside) aside else Constraints(maxWidth = wide - of(48f)))

        fun places(big: Boolean): Places {
            val s = if (big) unit else 1f
            fun at(v: Float) = v * s * dp
            val top = if (big) room.head() + BESIDE_HEAD * dp else from().toFloat()
            val nameAt = top + at(WORDS + if (low) WIDE_NAME_LOWER else 0f)
            val above = if (big) partName else n
            // Room that is left on a page of its own goes between the words and the buttons, and above and below.
            var insideAt = if (above != null) nameAt + above.height else top + at(if (counted != null) WORDS + 16 else WORDS)
            var row = maxOf(top + at(if (touched != null) BUTTONS else FEET), insideAt + (i?.height ?: 0) * s + at(if (touched != null) 14f else 24f))
            // From the upper edge of the buttons to the five parts, and to the end of all of it.
            val buttons = if (big) at(BELOW_BUTTON) else (u?.height ?: 0) + at(8f)
            val fiveAt = if (beside) at(FEET - BUTTONS + 14f) else maxOf(at(PARTS_BELOW_BUTTONS), buttons)
            val under = when {
                a != null && !beside -> at(ACTS_BELOW_FEET) + a.height
                touched == null -> at(if (beside) 12f else SHEET_BELOW_FEET)
                five5 != null -> maxOf(if (beside) 0f else at(SHEET_BELOW_PARTS), fiveAt + five5.height + at(6f))
                beside -> at(FEET - BUTTONS + 12f)
                big -> buttons
                else -> maxOf(at(SHEET_BELOW_BUTTONS), buttons)
            }
            val end = row + under
            val left = if (big) (bottom - end - (if (beside) 0 else h?.height ?: 0) - (if (touched != null) HANDLE_ROOM else 16f) * dp).coerceAtLeast(0f) else 0f
            val taller = if (touched != null && !beside) minOf(left * .79f, at(170f)) else minOf(left * .6f, at(110f))
            row += taller
            insideAt += taller * .46f
            val feet = if (touched == null) row else row + at((if (big && !beside) LARGE_FEET else FEET) - BUTTONS)
            return Places(
                s, top, nameAt + taller * .46f, insideAt, row, feet,
                // Beside the arch the buttons stand at half its height.
                whiteX = if (!beside) middle else wide - (middle - at(BeadPlan.HALF)) / 2,
                whiteY = if (!beside) row + at(BUTTON / 2) else (top + feet) / 2 + at(8f),
                parts = row + fiveAt, sheet = end, hint = end + taller + (left - taller) * .45f,
            )
        }
        val still = if (share < 1f || !room.handle) places(false) else null
        val whole = if (share > 0f) places(true) else null
        val at = if (whole == null) still!! else still?.to(whole, share * ARCH_BEFORE_SHEET) ?: whole
        // The sheet is where the finger is, whatever stands above it.
        val sheet = if (still == null || share >= 1f) full.toFloat() else lerp(still.sheet, full.toFloat(), share)
        val s = at.unit
        val px = dp * s
        // Touches are not mirrored, the arch is the same from both sides, but the button beside it is not.
        val rtl = layoutDirection == LayoutDirection.Rtl
        val whiteAt = Offset(if (rtl) wide - at.whiteX else at.whiteX, at.whiteY)
        shown.value = Shown(
            BeadPlan(middle / px, (at.top + POINT * px) / px, at.feet / px), s, at.top, at.row, sheet, whiteAt,
            if (beside) 1f..0f else if (rtl) 0f..whiteAt.x else whiteAt.x..wide.toFloat(), share > .5f,
        )
        if (w != null) onButton(at.whiteY.roundToInt())
        if (still != null) onSheet(still.sheet.roundToInt())
        val high = (sheet + SHEET_CORNER * dp).roundToInt()
        val g = ground.first().measure(Constraints.fixed(wide, high))
        val all = Constraints.fixed(wide, sheet.roundToInt())
        val b = beads.first().measure(all)
        val t = touch.firstOrNull()?.measure(all)
        // What belongs to the small counter goes first, what belongs to the large one comes last.
        val going = (1 - share * 3).coerceAtLeast(0f)
        val coming = ((share - .6f) / .4f).coerceAtLeast(0f)
        fun Placeable.PlacementScope.seen(p: Placeable?, x: Float, y: Float, seen: Float = 1f, by: Float = 1f) {
            if (p != null && seen > 0f) p.placeRelativeWithLayer((x - p.width / 2f).roundToInt(), y.roundToInt()) { alpha = seen; scaleX = by; scaleY = by; transformOrigin = TransformOrigin(.5f, 0f) }
        }
        layout(wide, if (c.hasBoundedHeight) c.maxHeight else (sheet + ROWS_BELOW_SHEET * dp * (1 - coming)).roundToInt()) {
            g.place(0, 0)
            b.place(0, 0)
            seen(n, middle, at.name, if (partName == null) (1 - (share - .35f) * 3).coerceIn(0f, 1f) else going)
            seen(partName, middle, at.name, if (n == null) 1f else 1 - going)
            seen(i, middle, at.inside, by = s)
            if (w != null) seen(w, at.whiteX, at.whiteY - w.height / 2f * s, by = s)
            t?.place(0, 0)
            if (a != null) if (beside) seen(a, at.whiteX, maxOf((at.top + at.feet - a.height) / 2, at.top)) else seen(a, middle, at.row + ACTS_BELOW_FEET * px)
            seen(five5, middle, at.parts)
            if (beside) {
                val startX = (middle - BeadPlan.HALF * px) / 2
                if (u != null) seen(u, startX, maxOf(at.whiteY - u.height / 2, at.top), going)
                if (h != null) seen(h, startX, maxOf(at.whiteY - h.height / 2, at.top), coming)
            } else {
                // Its middle stands 68 from the edge of the drawing, 112 from the middle.
                if (u != null) seen(u, middle - 112 * dp, at.row + ((BUTTON * dp - u.height) / 2).coerceAtLeast(0f), going)
                seen(h, middle, at.hint, coming)
            }
            seen(parts[11].firstOrNull()?.measure(Constraints()), middle, sheet + (HANDLE_BELOW_SHEET + handle()) * dp)
            seen(parts[12].firstOrNull()?.measure(Constraints()), middle, if (beside && five5 != null) at.feet - HANDLE_BESIDE * dp else bottom - HANDLE_ABOVE_END * dp, coming)
        }
    }
}

/** What can be pulled. For a screen reader "Full screen" does the same. */
@Composable
private fun Handle(color: Color) = Spacer(Modifier.size(36.dp, 4.dp).background(color, CircleShape))

@Composable
private fun Beads(plan: State<BeadPlan?>, scale: () -> Float, tally: Tally?, still: Int, reached: () -> Int) {
    val lit by remember(tally, still) { derivedStateOf { if (tally == null) still else litBeads(tally.here, tally.portion.size) } }
    LitBeads(plan, 1f, { lit }, scale = scale, reached = reached)
}

/** With parts it is as wide and high as the longest of their names, so that nothing moves when the next one stands there. */
@Composable
private fun NameText(counted: Counted, whole: Boolean) = Box(Modifier.clearAndSetSemantics {}, Alignment.TopCenter) {
    val parts = counted.tally.inParts
    val style = MaterialTheme.typography.titleMedium.copy(fontSize = if (parts) 16.sp else 18.sp, fontWeight = FontWeight.SemiBold).snug(if (parts) 20.8.sp else 23.4.sp)
    val before = if (whole) counted.name + comma() else ""
    if (parts) AmalParts.PRAYERS.indices.forEach { Text(before + stringResource(partName(it)), Modifier.alpha(0f), textAlign = TextAlign.Center, style = style) }
    val part by remember(counted) { derivedStateOf { counted.tally.portion.part } }
    Text(part?.let { before + stringResource(partName(it)) } ?: counted.name, color = Color.White, textAlign = TextAlign.Center, style = style)
}

/** What TalkBack says about what is counted now. */
@Composable
internal fun saidOf(counted: Counted): String =
    nameNow(counted) + comma() + stringResource(R.string.counter_of, localNumber(counted.tally.here), localNumber(counted.tally.portion.size))

/** The count, as large as the arch allows and never cut, and below it the goal or the size of the part. */
@Composable
private fun CountText(counted: Counted) = Column(Modifier.clearAndSetSemantics {}, horizontalAlignment = Alignment.CenterHorizontally) {
    val tally = counted.tally
    val size by remember(tally) { derivedStateOf { tally.portion.size } }
    // Letters of this size need not grow as much as others do.
    val more = LocalDensity.current.fontScale.coerceIn(1f, 1.15f)
    BigNumber({ tally.here }, more, Modifier.size(216.dp, (94 * more).dp))
    Text(
        stringResource(R.string.amal_of_target, localNumber(size)), color = Green.ON_TABS, textAlign = TextAlign.Center,
        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp).snug(20.8.sp),
    )
    val aside by remember(tally) { derivedStateOf { if (tally.forLock) tally.aside else 0 } }
    if (aside > 0) Quiet(stringResource(R.string.amal_aside, localNumber(aside)))
    // There is always room for this line, so that nothing moves under the finger when it comes.
    if (tally.inParts) {
        val ahead by remember(counted) { derivedStateOf { if (counted.ahead) tally.portion.part else null } }
        Quiet(ahead?.let { stringResource(R.string.amal_ahead, stringResource(partName(it))) }.orEmpty())
    }
}

@Composable
private fun Quiet(text: String) = Text(text, color = Green.ON_TABS, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall.copy(fontSize = 14.sp).snug(18.sp))

/** A layer of its own: a new number draws only itself again. A number too wide for its place gets smaller letters. */
@Composable
internal fun BigNumber(number: () -> Int, scale: Float, modifier: Modifier) = BoxWithConstraints(modifier.graphicsLayer(), Alignment.Center) {
    val n = number()
    val said = localNumber(n)
    val wanted = with(LocalDensity.current) { ((if (n < 1000) 88 else 72) * scale).dp.toSp() }
    val look = MaterialTheme.typography.displayLarge.copy(color = Color.White, fontWeight = FontWeight.SemiBold, letterSpacing = if (isArabicUi()) 0.em else (-.011).em, textAlign = TextAlign.Center)
    val measurer = rememberTextMeasurer()
    val room = constraints.maxWidth
    // Digits are not all as wide as each other, so the room for so many of the widest decides: the size stays while counting.
    val size = remember(said.length, wanted, room, look, measurer) {
        val widest = ('0'..'9').maxOf { d -> measurer.measure((said[0] - said[0].digitToInt() + (d - '0')).toString().repeat(said.length), look.copy(fontSize = wanted), softWrap = false, maxLines = 1).size.width }
        wanted * (room / widest.toFloat()).coerceAtMost(1f)
    }
    Text(said, Modifier.wrapContentSize(unbounded = true), maxLines = 1, softWrap = false, style = look.copy(fontSize = size).snug(size * 1.068f))
}

/** Arch and white button as one thing: what is touched, and what a screen reader or a key finds. */
@Composable
private fun CountTouch(counted: Counted, press: MutableInteractionSource, scrolls: () -> Boolean, holds: (Offset) -> Boolean, onPress: (Boolean) -> Unit) {
    val tally = counted.tally
    val said = saidOf(counted)
    val more = stringResource(R.string.amal_count_more)
    val act by rememberUpdatedState(counted)
    val inside by rememberUpdatedState(holds)
    Spacer(
        Modifier.semantics {
            contentDescription = said
            role = Role.Button
            liveRegion = LiveRegionMode.Polite
            onClick(more) { act.one(); true }
        }.countKeys { act.one() }.focusable(interactionSource = press)
            .countTouches(tally, scrolls, { inside(it) }, onPress) { counted.one() },
    )
}

/** Enter, space and the middle of a cross of keys count too. Holding a key counts once. */
internal fun Modifier.countKeys(onCount: () -> Unit) = onKeyEvent {
    (it.key == Key.Enter || it.key == Key.NumPadEnter || it.key == Key.Spacebar || it.key == Key.DirectionCenter).also { ours -> if (ours && it.type == KeyEventType.KeyUp) onCount() }
}

/** What the white button looks like; the touch lies over it. */
@Composable
private fun CountButton(press: MutableInteractionSource, down: () -> Boolean) {
    val scale = animateFloatAsState(if (down()) .95f else 1f, tween(90), label = "press")
    val focused by press.collectIsFocusedAsState()
    Box(
        Modifier.size((BUTTON + 2 * AROUND).dp).graphicsLayer { scaleX = scale.value; scaleY = scale.value }.drawWithCache {
            val u = density
            val middle = Offset(size.width / 2, size.height / 2)
            val low = middle + Offset(0f, 8 * u)
            val shadow = Brush.radialGradient(.7f to SHADOW, 1f to SHADOW.copy(alpha = 0f), center = low, radius = 55 * u)
            onDrawBehind {
                drawCircle(shadow, 55 * u, low)
                drawCircle(Color.White, (BUTTON / 2 + 8) * u, middle, .13f)
                drawCircle(Color.White, BUTTON / 2 * u, middle)
                if (focused) drawCircle(Color.White, (BUTTON / 2 + 8) * u, middle, style = Stroke(3 * u))
            }
        },
        Alignment.Center,
    ) { Icon(painterResource(R.drawable.ic_add), null, Modifier.size(44.dp), tint = Palette.Emerald) }
}

private const val AROUND = 26f
private val SHADOW = Color(0x59031A12)

/** Takes one away; off while there is nothing to take. */
@Composable
private fun UndoAction(counted: Counted) {
    val on by remember(counted) { derivedStateOf { counted.tally.count > 0 } }
    val said = stringResource(R.string.amal_undo_said)
    Column(
        Modifier.clip(MaterialTheme.shapes.small).clickable(enabled = on, role = Role.Button) { counted.less() }
            .padding(horizontal = 4.dp).graphicsLayer { alpha = if (on) 1f else .5f }.semantics { contentDescription = said },
        Arrangement.spacedBy(4.dp), Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(50.dp).background(Green.ROUND, CircleShape), Alignment.Center) { Icon(painterResource(R.drawable.ic_undo), null, Modifier.size(24.dp), tint = Color.White) }
        Text(stringResource(R.string.amal_undo), Modifier.clearAndSetSemantics {}, color = Green.ON_TABS, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall.copy(fontSize = 14.sp).snug(18.2.sp))
    }
}
