// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app.ui.qibla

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
import com.duljah.app.R
import com.duljah.app.domain.CompassTrust
import com.duljah.app.domain.turn
import com.duljah.app.ui.quran.lessMotion
import com.duljah.app.ui.theme.Palette
import com.duljah.app.ui.theme.section
import com.duljah.app.ui.theme.snug
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sign
import kotlin.math.sin

/** The gold band of the Kiswah, and the cloth itself. */
private val Band = Color(0xFFE0B45A)
private val Cloth = Color(0xFF1B1A18)

/** The edge of the light inside the ring. */
private val Cream = Color(0xFFFFF9EC)
internal const val DIAL_WIDE = 350f
internal const val DIAL_HIGH = 340f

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
    val style = MaterialTheme.typography.section.snug()
    val names = listOf(R.string.dial_n, R.string.dial_e, R.string.dial_s, R.string.dial_w).map { stringResource(it) }
    val letters = remember(names, style) { names.map { measurer.measure(it, style) } }
    // Without a trusted compass the direction stays visible, but pale.
    val certain = state.trust.usable && state.flat || state.trust == CompassTrust.NONE
    val strength by animateFloatAsState(if (certain) 1f else 0.38f, tween(250), label = "certain")
    val light by animateFloatAsState(if (state.facing) 1f else 0f, tween(350), label = "facing")

    Canvas(modifier) {
        // The drawing is 350 wide, with the middle of the ring at 175 and 180.
        val u = min(size.width / DIAL_WIDE, size.height / DIAL_HIGH)
        val middle = Offset(size.width / 2, 180 * u)
        val r = 134 * u
        val heading = if (state.trust == CompassTrust.NONE) 0.0 else state.heading

        if (light > 0f) drawCircle(Brush.radialGradient(listOf(Palette.Glow.copy(alpha = light), Cream.copy(alpha = light)), middle, 118 * u), 118 * u, middle)
        drawCircle(lerp(c.secondaryContainer, c.primary, light), r, middle, style = Stroke(32 * u))

        val lines = lerp(c.onSurfaceVariant, Palette.Deep, light)
        rotate(-heading.toFloat(), middle) {
            for (i in 0 until 72) {
                val long = i % 6 == 0
                rotate(i * 5f, middle) {
                    drawLine(
                        lines.copy(alpha = if (long) 0.85f else 0.4f), middle - Offset(0f, 112 * u), middle - Offset(0f, (if (long) 103 else 107) * u),
                        (if (long) 2f else 1.2f) * u, StrokeCap.Round,
                    )
                }
            }
            // The needle ends before the letters, and makes room for the sign of calibration.
            if (state.trust != CompassTrust.LOW) needle(middle, u, bearing, lerp(c.primary, Palette.Emerald, light), strength)
            letters.forEachIndexed { i, text -> letter(text, middle, 88 * u, i * 90.0, heading, lerp(if (i == 0) c.primary else c.onSurface, if (i == 0) Palette.Emerald else Palette.Deep, light)) }
            if (sun != null) sun(around(middle, r, sun), 11 * u, lerp(c.tertiary, Palette.Glow, light))
            val at = around(middle, r, bearing)
            drawCircle(Color.White, (22 + 2 * light) * u, at)
            rotate(heading.toFloat(), at) { kaaba(at, (26 + 2 * light) * u, strength) }
        }

        // The shorter way to turn. The line begins beside the mark and ends just before the Kaaba.
        val off = turn(heading, bearing).toFloat()
        if (state.trust.usable && state.flat && !state.facing && abs(off) > 13) {
            val a = 172 * u
            val way = sign(off)
            drawArc(Palette.Gold, -90f + 4 * way, off - 12 * way, false, middle - Offset(a, a), Size(a * 2, a * 2), style = Stroke(4 * u, cap = StrokeCap.Round))
        }
        if (state.trust != CompassTrust.NONE) {
            val mark = Path().apply { moveTo(middle.x, 26 * u); lineTo(middle.x - 10 * u, 10 * u); lineTo(middle.x + 10 * u, 10 * u); close() }
            drawPath(mark, c.surface, style = Stroke(4 * u))
            drawPath(mark, c.primary)
        }
    }
}

private fun around(middle: Offset, radius: Float, degrees: Double): Offset {
    val a = Math.toRadians(degrees)
    return middle + Offset((sin(a) * radius).toFloat(), (-cos(a) * radius).toFloat())
}

/** From the middle towards the Kaaba. */
private fun DrawScope.needle(middle: Offset, u: Float, bearing: Double, color: Color, strength: Float) = rotate(bearing.toFloat(), middle) {
    val path = Path().apply {
        moveTo(middle.x, middle.y - 62 * u)
        lineTo(middle.x + 13 * u, middle.y + 14 * u)
        quadraticTo(middle.x, middle.y + 6 * u, middle.x - 13 * u, middle.y + 14 * u)
        close()
    }
    drawPath(path, color, alpha = strength)
}

/** The letters stay upright while the ring turns. */
private fun DrawScope.letter(text: TextLayoutResult, middle: Offset, radius: Float, degrees: Double, heading: Double, color: Color) {
    val at = around(middle, radius, degrees)
    rotate(heading.toFloat(), at) { drawText(text, color, at - Offset(text.size.width / 2f, text.size.height / 2f)) }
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
