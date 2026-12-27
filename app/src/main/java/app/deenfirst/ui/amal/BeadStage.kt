// SPDX-License-Identifier: GPL-3.0-or-later
// What stands in the arch of beads, on the tab Amal and on the counter page.
package app.deenfirst.ui.amal

import androidx.annotation.DrawableRes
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import app.deenfirst.R
import app.deenfirst.domain.AmalParts
import app.deenfirst.ui.quran.comma
import app.deenfirst.ui.quran.isArabicUi
import app.deenfirst.ui.quran.localNumber
import app.deenfirst.ui.theme.Green
import app.deenfirst.ui.theme.Palette
import app.deenfirst.ui.theme.snug
import kotlin.math.roundToInt

// Places of design/amal-v3/02-four.html, in dp below the head, which is higher with large letters.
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
/** The rows of the sheet begin beside its round corners. */
private const val ROWS_BELOW_SHEET = 16f

/** One thing that is counted: its [name], the count, and what a touch does. */
@Stable
internal class Counted(val name: String, val tally: Tally, val feel: (Int) -> Unit, private val begun: IntState? = null) {
    /** The end of a part is felt like the end of the goal. */
    fun one() {
        val before = tally.reached
        if (tally.add(1)) feel(if (tally.reached != before) tally.target else tally.here)
    }
    /** True while a part is counted whose prayer time has not begun. */
    val ahead: Boolean get() = begun != null && tally.portion.part.let { it != null && it >= begun.intValue }
    fun less() { tally.add(-1) }
}

/** A phone held in landscape: the buttons stand beside the arch, so that all of it is in sight. */
@Composable
internal fun lowScreen(): Boolean = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.run { width.toDp() >= 560.dp && height.toDp() < 480.dp } }

/**
 * The arch of beads with [counted] in it, or with some [words] when nothing is counted. It begins [from] below the top, in pixels.
 * With a [page] the sheet of the page begins at its end; without one it fills the height it is given, and all of it counts.
 * With [acts] below the arch, [counted] is only named and [words] stand in its place.
 * [onButton] says where the middle of the white button is.
 */
@Composable
internal fun BeadStage(
    counted: Counted?, from: () -> Int, page: Color?, modifier: Modifier = Modifier, unit: Float = 1f, lit: Int = 0, onHand: (() -> Unit)? = null,
    hint: (@Composable () -> Unit)? = null, bottom: Int = 0, onButton: (Int) -> Unit = {}, words: (@Composable () -> Unit)? = null,
    acts: (@Composable () -> Unit)? = null,
) {
    // While it is read with beads in the hand it cannot be counted by touch: its name and its parts stay known, but words and acts of their own stand there.
    val touched = counted.takeIf { acts == null }
    val beside = lowScreen()
    val plan = remember { mutableStateOf<BeadPlan?>(null) }
    val density = LocalDensity.current
    val press = remember { MutableInteractionSource() }
    var down by remember { mutableStateOf(false) }
    // The place of the white button in the drawing, for the touches; it is read with the plan.
    val button = remember { mutableStateOf(Offset.Zero) }
    Layout(
        contents = listOf(
            {
                Spacer(
                    Modifier.graphicsLayer().drawWithCache {
                        val art = plan.value?.let { BeadArt(size, this.density * unit, it, page) }
                        onDrawBehind { art?.draw(this) }
                    },
                )
            },
            { Beads(plan, unit, touched?.tally, lit) { counted?.tally?.reached ?: 0 } },
            { if (counted != null && (page != null || counted.tally.inParts)) NameText(counted, page != null) },
            { if (touched != null) CountText(touched, unit) else words?.invoke() },
            {
                if (touched != null) {
                    val px = density.density * unit
                    val everywhere = page == null
                    CountTouch(touched, press, scrolls = !everywhere, holds = { at ->
                        val p = at / px
                        everywhere || plan.value?.holds(p) == true || (p - button.value).getDistance() <= BUTTON / 2 + 8
                    }) { down = it }
                }
            },
            { if (touched != null) CountButton(unit, press) { down } },
            { if (touched != null) RoundAction(R.drawable.ic_undo, stringResource(R.string.amal_undo), stringResource(R.string.amal_remove_one), touched) },
            { if (touched != null && onHand != null) RoundAction(R.drawable.ic_beads, stringResource(R.string.hand_read), null, null, onHand) },
            { hint?.invoke() },
            { if (touched != null && touched.tally.inParts) PartsRow(touched) },
            { acts?.invoke() },
        ),
        modifier.fillMaxWidth(),
    ) { parts, c ->
        val (ground, beads, name, inside, touch) = parts
        val (white, undo, hand, below, five) = parts.drop(5)
        val px = this.density * unit
        fun of(v: Float) = (v * px).roundToInt()
        val wide = c.maxWidth
        val top = from()
        val middle = wide / 2
        val nameWide = name.firstOrNull()?.maxIntrinsicWidth(Constraints.Infinity) ?: 0
        // Large letters are too high for the narrow beginning, too.
        val low = nameWide > of(if (counted?.tally?.inParts == true) PART_NAME else NAME) || nameWide > 0 && fontScale > 1.3f
        val n = name.firstOrNull()?.measure(Constraints(maxWidth = of(if (low) WIDE_NAME else PART_NAME)))
        val nameAt = top + of(WORDS + if (low) WIDE_NAME_LOWER else 0f)
        val i = inside.firstOrNull()?.measure(Constraints(maxWidth = of(BeadPlan.HALF * 2 - 36)))
        val w = white.firstOrNull()?.measure(Constraints())
        val side = Constraints(maxWidth = if (beside) (wide / 2 - of(BeadPlan.HALF + 24)).coerceAtLeast(0) else ((wide - of(BUTTON + 16)) / 2 - of(8f)).coerceAtLeast(0))
        val u = undo.firstOrNull()?.measure(side)
        val f = hand.firstOrNull()?.measure(side)
        val h = below.firstOrNull()?.measure(if (beside) side else Constraints(maxWidth = wide - of(48f)))
        val a = parts[10].firstOrNull()?.measure(if (beside) side else Constraints(maxWidth = wide - 48.dp.roundToPx()))
        val five5 = five.firstOrNull()?.measure(Constraints(maxWidth = wide - 24.dp.roundToPx()))
        // Room that is left on a page of its own goes between the words and the buttons, and above and below.
        var insideAt = if (n != null) nameAt + n.height else top + of(if (counted != null) WORDS + 16 else WORDS)
        val wordsEnd = insideAt + (i?.height ?: 0)
        var row = maxOf(top + of(if (touched != null) BUTTONS else FEET), wordsEnd + of(if (touched != null) 14f else 24f))
        // From the upper edge of the buttons to the five parts, and to the end of all of it.
        val buttons = maxOf(u?.height ?: 0, f?.height ?: 0) + of(8f)
        val fiveAt = if (beside) of(FEET - BUTTONS + 14f) else maxOf(of(PARTS_BELOW_BUTTONS), buttons)
        val under = when {
            a != null && !beside -> of(ACTS_BELOW_FEET) + a.height
            touched == null -> of(if (beside) 12f else SHEET_BELOW_FEET)
            five5 != null -> maxOf(if (beside) 0 else of(SHEET_BELOW_PARTS), fiveAt + five5.height + of(6f))
            beside -> of(FEET - BUTTONS + 12f)
            else -> maxOf(of(SHEET_BELOW_BUTTONS), buttons)
        }
        val left = if (page == null) (c.maxHeight - bottom - row - (if (beside) (if (five5 != null) under else of(8f)) else under + (h?.height ?: 0) + of(16f))).coerceAtLeast(0) else 0
        val taller = minOf(left * 3 / 5, of(110f))
        row += taller
        insideAt += taller / 2
        val feet = if (touched != null) row + of(FEET - BUTTONS) else row
        // Beside the arch the buttons stand at half its height.
        val whiteX = if (!beside) middle else wide - (wide / 2 - of(BeadPlan.HALF)) / 2
        val whiteY = if (!beside) row + of(BUTTON / 2) else (top + feet) / 2 + of(8f)
        val sheet = row + under
        val high = if (page == null) c.maxHeight else sheet + of(26f)
        val new = BeadPlan(middle / px, (top + of(POINT)) / px, feet / px)
        if (plan.value != new) plan.value = new
        // Touches are not mirrored, the arch is the same from both sides, but the button beside it is not.
        val whiteAt = if (layoutDirection == LayoutDirection.Rtl) wide - whiteX else whiteX
        button.value = Offset(whiteAt / px, whiteY / px)
        if (w != null) onButton(whiteY)
        val all = Constraints.fixed(wide, high)
        val g = ground.first().measure(all)
        val b = beads.first().measure(all)
        val t = touch.firstOrNull()?.measure(all)
        layout(wide, if (page == null) high else sheet + of(ROWS_BELOW_SHEET)) {
            g.place(0, 0)
            b.placeRelative(0, 0)
            n?.placeRelative((wide - n.width) / 2, nameAt)
            i?.placeRelative((wide - i.width) / 2, insideAt)
            w?.placeRelative(whiteX - w.width / 2, whiteY - w.height / 2)
            t?.place(0, 0)
            a?.let { if (beside) it.placeRelative(whiteX - it.width / 2, maxOf((top + feet - it.height) / 2, top)) else it.placeRelative((wide - it.width) / 2, row + of(ACTS_BELOW_FEET)) }
            five5?.placeRelative((wide - five5.width) / 2, row + fiveAt)
            if (beside) {
                val startX = (wide / 2 - of(BeadPlan.HALF)) / 2
                val both = (u?.height ?: 0) + (f?.let { it.height + of(12f) } ?: 0) + (h?.let { it.height + of(12f) } ?: 0)
                var y = maxOf(whiteY - both / 2, top)
                u?.let { it.placeRelative(startX - it.width / 2, y); y += it.height + of(12f) }
                f?.let { it.placeRelative(startX - it.width / 2, y) }
                h?.let { it.placeRelative(startX - it.width / 2, y) }
            } else {
                // The middle of each stands 68 from the edge of the drawing, 112 from the middle.
                u?.placeRelative(middle - of(112f) - u.width / 2, row + ((of(BUTTON) - u.height) / 2).coerceAtLeast(0))
                f?.placeRelative(middle + of(112f) - f.width / 2, row + ((of(BUTTON) - f.height) / 2).coerceAtLeast(0))
                h?.placeRelative((wide - h.width) / 2, sheet + left / 5)
            }
        }
    }
}

@Composable
private fun Beads(plan: State<BeadPlan?>, unit: Float, tally: Tally?, still: Int, reached: () -> Int) {
    val lit by remember(tally, still) { derivedStateOf { if (tally == null) still else litBeads(tally.here, tally.portion.size) } }
    LitBeads(plan, unit, { lit }, reached = reached)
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
private fun CountText(counted: Counted, unit: Float) = Column(Modifier.clearAndSetSemantics {}, horizontalAlignment = Alignment.CenterHorizontally) {
    val tally = counted.tally
    val size by remember(tally) { derivedStateOf { tally.portion.size } }
    // Letters of this size need not grow as much as others do.
    val more = unit * LocalDensity.current.fontScale.coerceIn(1f, 1.15f)
    BigNumber({ tally.here }, more, Modifier.size((216 * unit).dp, (94 * more).dp))
    Text(
        stringResource(R.string.amal_of_target, localNumber(size)), color = Green.ON_TABS, textAlign = TextAlign.Center,
        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp * unit).snug(20.8.sp * unit),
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
private fun CountTouch(counted: Counted, press: MutableInteractionSource, scrolls: Boolean, holds: (Offset) -> Boolean, onPress: (Boolean) -> Unit) {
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
private fun CountButton(unit: Float, press: MutableInteractionSource, down: () -> Boolean) {
    val scale = animateFloatAsState(if (down()) .95f else 1f, tween(90), label = "press")
    val focused by press.collectIsFocusedAsState()
    Box(
        Modifier.size(((BUTTON + 2 * AROUND) * unit).dp).graphicsLayer { scaleX = scale.value; scaleY = scale.value }.drawWithCache {
            val u = unit * density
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
    ) { Icon(painterResource(R.drawable.ic_add), null, Modifier.size((44 * unit).dp), tint = Palette.Emerald) }
}

private const val AROUND = 26f
private val SHADOW = Color(0x59031A12)

/** A round button on the green with its name below it. With [less] it takes one away, and is off while there is nothing to take. */
@Composable
private fun RoundAction(@DrawableRes icon: Int, name: String, said: String?, less: Counted?, onClick: () -> Unit = {}) {
    val on by remember(less) { derivedStateOf { less == null || less.tally.count > 0 } }
    Column(
        Modifier.clip(MaterialTheme.shapes.small).clickable(enabled = on, role = Role.Button) { if (less != null) less.less() else onClick() }
            .padding(horizontal = 4.dp).graphicsLayer { alpha = if (on) 1f else .5f }.then(if (said != null) Modifier.semantics { contentDescription = said } else Modifier),
        Arrangement.spacedBy(4.dp), Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(50.dp).background(Green.ROUND, CircleShape), Alignment.Center) { Icon(painterResource(icon), null, Modifier.size(if (icon == R.drawable.ic_beads) 26.dp else 24.dp), tint = Color.White) }
        Text(name, if (said != null) Modifier.clearAndSetSemantics {} else Modifier, color = Green.ON_TABS, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall.copy(fontSize = 14.sp).snug(18.2.sp))
    }
}
