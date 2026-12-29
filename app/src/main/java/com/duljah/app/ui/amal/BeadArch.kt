// SPDX-License-Identifier: GPL-3.0-or-later
// The arch of beads of design/amal-v3: where the beads stand, what is drawn once, and the light that moves along them.
package com.duljah.app.ui.amal

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.duljah.app.ui.components.SHEET_CORNER
import com.duljah.app.ui.components.archPath
import com.duljah.app.ui.components.sheetPath
import com.duljah.app.ui.theme.Green
import kotlin.coroutines.coroutineContext
import kotlin.math.abs
import kotlin.math.roundToInt

/** How many beads there are. It is only a picture of the share of the goal and claims nothing. */
internal const val BEADS = 33

/** At least one as soon as something is counted, and all [of] them only when the goal is reached. */
internal fun litBeads(count: Int, target: Int, of: Int = BEADS): Int = when {
    count <= 0 -> 0
    count >= target -> of
    else -> (of.toLong() * count / target).toInt().coerceAtLeast(1)
}

/** The places of [count] beads at equal distances, from the beginning of the [line] to its end. */
internal fun beadsOn(line: Path, count: Int): List<Offset> = PathMeasure().apply { setPath(line, false) }.run { List(count) { getPosition(length * it / (count - 1)) } }

/** The light on a lit bead of the size [round] around [middle]. */
internal fun beadLight(middle: Offset, round: Float) =
    Brush.radialGradient(0f to Green.LIT[0], .55f to Green.LIT[1], 1f to Green.LIT[2], center = middle - Offset(.28f * round, .36f * round), radius = 1.6f * round)

/** The arch of [count] beads around [middle] with its point at [point] and its feet at [feet], reaching [half] to each side, in the units it was drawn in. */
internal data class BeadPlan(val middle: Float, val point: Float, val feet: Float, val half: Float = HALF, val count: Int = BEADS) {
    /** The bead at the point of the arch, which is larger. */
    private val top = count / 2

    /** The beads at equal distances, from the foot on the left over the point to the other foot. */
    val beads: List<Offset> by lazy { beadsOn(archPath(middle, half, point, feet), count) }

    /** True for a place between the two rows of beads. */
    fun holds(at: Offset): Boolean {
        if (at.y > feet || at.y < point) return false
        val above = (1..top).first { beads[it].y <= at.y || it == top }
        val (a, b) = beads[above - 1] to beads[above]
        val edge = b.x + (a.x - b.x) * ((at.y - b.y) / (a.y - b.y).coerceAtLeast(.01f)).coerceIn(0f, 1f)
        return abs(at.x - middle) <= middle - edge
    }

    private fun radius(bead: Int) = beadRadius(bead, count)

    /** The beads that are not lit. */
    fun draw(scope: DrawScope) = beads.forEachIndexed { i, at ->
        scope.drawCircle(Green.BEAD, radius(i), at)
        scope.drawCircle(Color.White, 1.2f, at - Offset(1.2f, 1.4f), .3f)
    }

    companion object {
        /** Half the width between the two rows of beads. */
        const val HALF = 131f
    }
}

/** Everything on the green that never changes: the light, the lines and the beads that are not lit. One [unit] is a dp of the drawing. */
internal class BeadArt(size: Size, density: Float, scale: Float, private val plan: BeadPlan, private val page: Color?) {
    private val unit = density * scale
    private val wide = size.width / unit
    private val high = size.height / unit
    private val ground = Brush.verticalGradient(0f to Green.TOP, Green.MIDDLE_AT to Green.MIDDLE, 1f to Green.FOOT, endY = high)
    private val lamp = Offset(plan.middle, plan.feet + 50).let { Brush.radialGradient(listOf(Green.BEADS_LAMP, Green.BEADS_LAMP.copy(alpha = 0f)), it, 150f) }
    private val room = archPath(plan.middle, 116f, plan.point + 18, plan.feet + 8).apply { close() }
    private val inside = Brush.verticalGradient(listOf(Green.BEADS_TOP, Green.BEADS_FOOT), plan.point, plan.feet + 8)
    private val thread = archPath(plan.middle, BeadPlan.HALF, plan.point, plan.feet)
    private val sheet = if (page == null) null else sheetPath(Size(wide, high), SHEET_CORNER / scale)

    fun draw(scope: DrawScope) = with(scope) {
        scale(unit, unit, Offset.Zero) {
            drawRect(ground, size = Size(wide, high))
            drawRect(lamp, size = Size(wide, high))
            drawPath(room, inside)
            drawPath(thread, Color.White, .16f, Stroke(1f))
            plan.draw(this)
            if (sheet != null && page != null) drawPath(sheet, page)
        }
    }
}

/** The one at the point of the arch is larger. */
private fun beadRadius(bead: Int, of: Int) = if (bead == of / 2) 6.4f else 4.7f

/** How bright each bead is, and the light that runs once along them when the goal is reached. */
@Stable
internal class BeadLights(lit: Int, count: Int = BEADS) {
    private val bright = List(count) { mutableFloatStateOf(if (it < lit) 1f else 0f) }
    private val wave = List(count) { mutableFloatStateOf(0f) }

    fun bright(bead: Int) = bright[bead].floatValue
    fun wave(bead: Int) = wave[bead].floatValue

    /** Brings the beads to where [lit] of them are lit, from wherever they are now. Only those that change are touched. */
    suspend fun follow(lit: Int) {
        val pace = LIGHT_UP * motion()
        var last = -1L
        while (bright.indices.any { bright(it) != goal(it, lit) }) {
            val step = if (pace == 0f) 1f else withFrameNanos { now -> (if (last < 0) 0f else (now - last) / 1e6f / pace).also { last = now } }
            for (i in bright.indices) bright[i].floatValue = goal(i, lit).let { if (it > bright(i)) minOf(it, bright(i) + step) else maxOf(it, bright(i) - step) }
        }
    }

    private fun goal(bead: Int, lit: Int) = if (bead < lit) 1f else 0f

    suspend fun run() {
        val time = WAVE * motion()
        if (time == 0f) return
        try {
            val start = withFrameNanos { it }
            var share = 0f
            while (share < 1f) {
                share = withFrameNanos { (it - start) / 1e6f / time }
                val at = share * (1 + 2 * WIDTH) - WIDTH
                for (i in wave.indices) wave[i].floatValue = (1 - abs(i / (wave.size - 1f) - at) / WIDTH).coerceAtLeast(0f)
            }
        } finally { wave.forEach { it.floatValue = 0f } }
    }

    /** The animator scale of the phone; 0 when the user has turned animations off. */
    private suspend fun motion() = coroutineContext[MotionDurationScale]?.scaleFactor ?: 1f

    private companion object {
        const val LIGHT_UP = 180f
        const val WAVE = 700f
        /** How far the running light reaches, as a share of the way. */
        const val WIDTH = .12f
    }
}

/**
 * The lit beads over the drawing. Each is a layer of its own that is drawn once; lighting up only changes how much of it is seen,
 * so that a touch never draws the green again. In Arabic they begin on the right.
 */
@Composable
internal fun LitBeads(plan: State<BeadPlan?>, unit: Float, lit: () -> Int, count: Int = BEADS, scale: () -> Float = { 1f }, reached: () -> Int) {
    val lights = remember { BeadLights(lit(), count) }
    val now = lit()
    val times = reached()
    LaunchedEffect(now) { lights.follow(now) }
    LaunchedEffect(times) { if (times > 0) lights.run() }
    val px = LocalDensity.current.density * unit
    Layout({ repeat(count) { LitBead(beadRadius(it, count), it, unit, lights) } }) { beads, c ->
        val placed = beads.map { it.measure(Constraints()) }
        layout(c.maxWidth, c.maxHeight) {
            val p = plan.value ?: return@layout
            val by = scale()
            placed.forEachIndexed { i, b ->
                val at = p.beads[if (layoutDirection == LayoutDirection.Rtl) count - 1 - i else i]
                b.placeWithLayer((at.x * px * by).roundToInt() - b.width / 2, (at.y * px * by).roundToInt() - b.height / 2) { scaleX = by; scaleY = by }
            }
        }
    }
}

@Composable
private fun LitBead(r: Float, bead: Int, unit: Float, lights: BeadLights) {
    val side = (2 * (r + 3.4f) * unit).dp
    Spacer(
        Modifier.size(side).graphicsLayer {
            val wave = lights.wave(bead)
            alpha = maxOf(lights.bright(bead), wave)
            scaleX = 1 + .45f * wave
            scaleY = scaleX
        }.drawWithCache {
            val round = r * unit * density
            val middle = Offset(size.width / 2, size.height / 2)
            val light = beadLight(middle, round)
            onDrawBehind {
                drawCircle(Green.LIT_AROUND, size.minDimension / 2, middle)
                drawCircle(light, round, middle)
            }
        },
    )
}
