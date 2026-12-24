// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.qibla

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import app.deenfirst.R
import app.deenfirst.domain.CompassTrust
import app.deenfirst.domain.turn
import app.deenfirst.ui.quran.lessMotion
import app.deenfirst.ui.theme.Palette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** The gold band of the Kiswah, and the cloth itself. */
private val Band = Color(0xFFE0B45A)
private val Cloth = Color(0xFF1B1A18)

/** The Kaaba as a plain sign: the dark cloth, the gold band and the door. */
internal fun DrawScope.kaaba(middle: Offset, side: Float, alpha: Float = 1f) {
    val at = middle - Offset(side / 2, side / 2)
    drawRoundRect(Cloth, at, Size(side, side), CornerRadius(side * 0.08f), alpha = alpha)
    drawRect(Band, at + Offset(0f, side * 0.24f), Size(side, side * 0.13f), alpha = alpha)
    drawRect(Band, at + Offset(side * 0.60f, side * 0.56f), Size(side * 0.18f, side * 0.44f), alpha = alpha)
}

internal fun DrawScope.sun(middle: Offset, radius: Float, color: Color) {
    drawCircle(color, radius * 0.52f, middle)
    repeat(8) { i ->
        val a = i * PI / 4
        val way = Offset(cos(a).toFloat(), sin(a).toFloat())
        drawLine(color, middle + way * (radius * 0.74f), middle + way * radius, radius * 0.16f, StrokeCap.Round)
    }
}

/**
 * A compass that turns under a fixed mark. The Kaaba stands on the ring; when it is under the mark, the phone points to it,
 * and the ring fills with the same warm light as the door on Today.
 * The heading is only read while drawing, so that nothing else is worked out again with every movement.
 */
@Composable
internal fun QiblaDial(state: CompassState, bearing: Double, sun: Double?, modifier: Modifier = Modifier) {
    val c = MaterialTheme.colorScheme
    val measurer = rememberTextMeasurer()
    val style = MaterialTheme.typography.titleMedium
    val names = listOf(R.string.dial_n, R.string.dial_e, R.string.dial_s, R.string.dial_w).map { stringResource(it) }
    val letters = remember(names, style) { names.map { measurer.measure(it, style) } }
    // Without a trusted compass the direction stays visible, but pale.
    val certain = state.trust.usable && state.flat || state.trust == CompassTrust.NONE
    val strength by animateFloatAsState(if (certain) 1f else 0.38f, tween(250), label = "certain")
    val light by animateFloatAsState(if (state.facing) 1f else 0f, tween(350), label = "facing")

    Canvas(modifier) {
        val r = min(size.width, size.height) / 2 - 20.dp.toPx()
        val middle = center
        val track = r * 0.21f
        val heading = if (state.trust == CompassTrust.NONE) 0.0 else state.heading

        drawCircle(lerp(c.surfaceContainerLow, c.secondaryContainer, light * 0.6f), r, middle)
        if (light > 0f) drawCircle(Brush.radialGradient(listOf(Palette.Glow.copy(alpha = 0.6f * light), Palette.Glow.copy(alpha = 0f)), middle, r * 0.8f), r * 0.8f, middle)
        drawCircle(lerp(c.secondaryContainer, c.primary, light), r - track / 2, middle, style = Stroke(track))

        rotate(-heading.toFloat(), middle) {
            for (i in 0 until 72) {
                val long = i % 6 == 0
                val from = r - track - 4.dp.toPx()
                rotate(i * 5f, middle) {
                    drawLine(
                        c.onSurfaceVariant.copy(alpha = if (long) 0.8f else 0.35f), middle - Offset(0f, from), middle - Offset(0f, from - (if (long) 9.dp else 5.dp).toPx()),
                        (if (long) 1.8.dp else 1.2.dp).toPx(), StrokeCap.Round,
                    )
                }
            }
            // The needle ends before the letters, and makes room for the sign of calibration.
            if (state.trust != CompassTrust.LOW) beam(middle, r * 0.46f, bearing, c.primary, strength)
            letters.forEachIndexed { i, text -> letter(text, middle, r * 0.6f, i * 90.0, heading, if (i == 0) c.primary else c.onSurface) }
            if (sun != null) sun(around(middle, r - track / 2, sun), track * 0.34f, lerp(c.tertiary, Palette.Glow, light))
            val at = around(middle, r - track / 2, bearing)
            drawCircle(lerp(c.surfaceContainerLow, Palette.Glow, light), track * 0.62f, at)
            rotate(heading.toFloat(), at) { kaaba(at, track * 0.7f, strength) }
        }

        // The shorter way to turn.
        val off = turn(heading, bearing)
        if (state.trust.usable && state.flat && !state.facing) {
            val a = r + 6.dp.toPx()
            drawArc(c.primary, -90f, off.toFloat(), false, middle - Offset(a, a), Size(a * 2, a * 2), style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
        }
        if (state.trust != CompassTrust.NONE) mark(middle, r, track, if (light > 0.5f) Palette.Gold else c.primary, c.surface)
        if (state.trust != CompassTrust.LOW) drawCircle(c.primary, 5.dp.toPx(), middle)
    }
}

private fun around(middle: Offset, radius: Float, degrees: Double): Offset {
    val a = Math.toRadians(degrees)
    return middle + Offset((sin(a) * radius).toFloat(), (-cos(a) * radius).toFloat())
}

/** From the middle to the Kaaba, narrow like a needle. */
private fun DrawScope.beam(middle: Offset, length: Float, bearing: Double, color: Color, strength: Float) = rotate(bearing.toFloat(), middle) {
    val half = 7.dp.toPx()
    val path = Path().apply {
        moveTo(middle.x - half, middle.y)
        quadraticTo(middle.x - half * 0.7f, middle.y - length * 0.6f, middle.x, middle.y - length + 2.dp.toPx())
        quadraticTo(middle.x + half * 0.7f, middle.y - length * 0.6f, middle.x + half, middle.y)
        quadraticTo(middle.x, middle.y + half * 1.6f, middle.x - half, middle.y)
        close()
    }
    drawPath(path, color, alpha = strength)
}

/** The letters stay upright while the ring turns. */
private fun DrawScope.letter(text: TextLayoutResult, middle: Offset, radius: Float, degrees: Double, heading: Double, color: Color) {
    val at = around(middle, radius, degrees)
    rotate(heading.toFloat(), at) { drawText(text, color, at - Offset(text.size.width / 2f, text.size.height / 2f)) }
}

/** Where the phone points: it does not move. */
private fun DrawScope.mark(middle: Offset, r: Float, track: Float, color: Color, edge: Color) {
    val w = track * 0.34f
    val top = middle.y - r - 18.dp.toPx()
    val path = Path().apply {
        moveTo(middle.x - w, top)
        lineTo(middle.x + w, top)
        lineTo(middle.x, top + w * 1.35f)
        close()
    }
    drawPath(path, edge, style = Stroke(5.dp.toPx()))
    drawPath(path, color)
}

/** Shows how the phone is moved to calibrate the compass. */
@Composable
internal fun FigureOfEight(modifier: Modifier = Modifier) {
    val c = MaterialTheme.colorScheme
    val still = lessMotion()
    val moving: State<Float>? = if (still) null else rememberInfiniteTransition(label = "eight").animateFloat(0f, 1f, infiniteRepeatable(tween(3200, easing = LinearEasing)), label = "eight")
    Canvas(modifier.fillMaxSize().drawWithCache {
        val path = Path()
        for (i in 0..96) eight(i / 96f, size).let { if (i == 0) path.moveTo(it.x, it.y) else path.lineTo(it.x, it.y) }
        onDrawBehind { drawPath(path, c.primary.copy(alpha = 0.45f), style = Stroke(3.dp.toPx())) }
    }) {
        val t = moving?.value ?: 0.12f
        val at = eight(t, size)
        val phone = Size(18.dp.toPx(), 32.dp.toPx())
        rotate(30f * sin(t * 2 * PI).toFloat(), at) {
            drawRoundRect(c.surface, at - Offset(phone.width / 2, phone.height / 2), phone, CornerRadius(4.dp.toPx()))
            drawRoundRect(c.primary, at - Offset(phone.width / 2, phone.height / 2), phone, CornerRadius(4.dp.toPx()), style = Stroke(2.5.dp.toPx()))
        }
    }
}

private fun eight(t: Float, size: Size): Offset {
    val a = t * 2 * PI
    return Offset((size.width * (0.5 + 0.4 * sin(a))).toFloat(), (size.height * (0.5 + 0.32 * sin(2 * a))).toFloat())
}
