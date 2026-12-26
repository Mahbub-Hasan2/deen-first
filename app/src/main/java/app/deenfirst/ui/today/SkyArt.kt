// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.today

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import app.deenfirst.domain.DayPart
import app.deenfirst.ui.components.path
import app.deenfirst.ui.theme.Palette
import app.deenfirst.ui.theme.skyOf
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos

/** How the drawing of design/today-v3 is moved for one screen, in dp. */
internal data class SkyPlan(
    /** How much lower the arch begins than in the drawing: a high status bar, or a greeting with large letters. */
    val down: Float = 0f,
    /** How much longer the arch is, so that larger words fit into it. */
    val longer: Float = 0f,
    /** Where the sheet of the page begins. */
    val sheet: Float = 412f,
) {
    companion object {
        /** The rounded beginning of the sheet that lies over the sky. */
        const val CORNER = 26f
    }
}

private const val WIDTH = 360f
private const val MIDDLE = WIDTH / 2

/** How high the bright horizon reaches. The drawing has 50, with which the time left is too pale by day (4.1 to 1). */
private const val LIGHT_BELOW = 38f
private const val SUN_AT = 129f

private val STARS = listOf(
    Triple(28f, 128f, 1f) to .6f, Triple(52f, 190f, .8f) to .5f, Triple(318f, 142f, 1.1f) to .7f, Triple(340f, 206f, .8f) to .5f, Triple(22f, 238f, .9f) to .4f,
    Triple(300f, 104f, .8f) to .5f, Triple(66f, 112f, .8f) to .5f, Triple(40f, 160f, .6f) to .45f, Triple(80f, 132f, .6f) to .5f, Triple(12f, 176f, .7f) to .5f,
    Triple(330f, 172f, .6f) to .5f, Triple(288f, 128f, .7f) to .6f, Triple(350f, 128f, .6f) to .45f, Triple(18f, 120f, .6f) to .5f, Triple(332f, 250f, .6f) to .4f,
    Triple(48f, 228f, .6f) to .4f,
)

/** The lit part of the moon on [day] of a Hijri month. A drawing for the eye, not a sighting and not a calculation of one. */
internal fun moonShare(day: Int): Float = ((1 - cos(moonAngle(day))) / 2).toFloat()

private fun moonAngle(day: Int) = 2 * PI * day / 29.53

/** What is lit, around the middle: from the right while it grows, from the left after the middle of the month. */
private fun moonPath(day: Int, r: Float): Path = Path().apply {
    val inner = (r * cos(moonAngle(day))).toFloat()
    val grows = day < 15
    arcTo(Rect(-r, -r, r, r), -90f, if (grows) 180f else -180f, true)
    // The edge of the shadow goes back up as half an ellipse, bent towards the light while less than half is lit.
    val half = abs(inner).coerceAtLeast(0.01f)
    arcTo(Rect(-half, -r, half, r), 90f, if (grows == (inner > 0)) -180f else 180f, false)
    close()
}

/**
 * The sky of Today: everything that stays the same from one minute to the next. It is built once for one part of the day, one
 * size and one Hijri day. Without a [part] no place is set, and there is neither sun nor moon.
 */
internal class SkyArt(size: Size, private val unit: Float, part: DayPart?, private val moonDay: Int?, private val plan: SkyPlan, private val page: Color) {
    private val look = skyOf(part)
    private val wide = size.width / unit
    private val left = (wide - WIDTH) / 2
    private val stretched = wide / WIDTH
    private val foot = plan.longer
    private val horizon = 312f + plan.down + foot
    private val bottom = plan.sheet + SkyPlan.CORNER
    private val sun = part == DayPart.DAY || part == DayPart.AFTERNOON

    // The light keeps its height when the arch grows, so that it stays below the words.
    private val sky = ((horizon - LIGHT_BELOW) / horizon).let { low -> Brush.verticalGradient(0f to look.sky[0], low / 2 to look.sky[1], low to look.sky[2], 1f to look.sky[3], startY = 0f, endY = horizon) }
    private val glow = Brush.radialGradient(listOf(look.glow, look.glow.copy(alpha = 0f)), Offset(wide / 2, horizon), 190f)
    private val inside = Brush.verticalGradient(
        0f to look.archTop.copy(alpha = .55f), (212f + foot - LIGHT_BELOW) / (212f + foot) to look.archTop.copy(alpha = .25f), 1f to look.archFoot.copy(alpha = .9f), startY = 100f, endY = 312f + foot,
    )
    private val line = Brush.verticalGradient(listOf(Palette.Glow.copy(alpha = .95f), Palette.Glow.copy(alpha = .12f)), 90f, 300f + foot)
    private val ground = Brush.verticalGradient(listOf(look.hillTop, look.hillFoot), horizon - 22f, bottom - 12f)

    private val feet = 330f + foot
    private val farArch = path("M32 ${feet}V231.1C32 166 111.9 134.9 180 92C248.1 134.9 328 166 328 231.1V$feet")
    private val nearArch = path("M47 ${feet}V220C47 161.5 118.8 133.6 180 95C241.2 133.6 313 161.5 313 220V$feet")
    private val arch = path("M62 ${feet}V208.9C62 157 125.7 132.2 180 98C234.3 132.2 298 157 298 208.9V$feet")
    private val room = path("M62 ${feet}V208.9C62 157 125.7 132.2 180 98C234.3 132.2 298 157 298 208.9V${feet}Z")
    // The line grows from both feet to the point of the arch.
    private val way = PathMeasure().apply { setPath(arch, false) }
    private val drawn = Path()

    private fun x(at: Float) = at * stretched
    private fun hill(vararg y: Float, x: List<Float>) = Path().apply {
        val d = horizon - 312f
        moveTo(0f, y[0] + d)
        cubicTo(x(x[0]), y[1] + d, x(x[1]), y[2] + d, x(x[2]), y[3] + d)
        // The second half goes on in the direction in which the first one arrives.
        cubicTo(x(2 * x[2] - x[1]), 2 * y[3] - y[2] + d, x(x[3]), y[4] + d, x(WIDTH), y[5] + d)
        lineTo(wide, bottom)
        lineTo(0f, bottom)
        close()
    }
    private val back = hill(292f, 276f, 285f, 291f, 280f, 288f, x = listOf(54f, 112f, 180f, 300f))
    private val front = hill(306f, 292f, 300f, 304f, 294f, 301f, x = listOf(70f, 130f, 196f, 300f))
    private val sheet = Path().apply { addRoundRect(RoundRect(0f, plan.sheet, wide, bottom + 1f, topLeftCornerRadius = CornerRadius(SkyPlan.CORNER), topRightCornerRadius = CornerRadius(SkyPlan.CORNER))) }

    private val halo = (if (sun) SUN_HALO to .6f else MOON_LIGHT to .34f).let { (color, strength) -> Brush.radialGradient(listOf(color.copy(alpha = strength), color.copy(alpha = 0f)), Offset.Zero, 46f) }
    private val moon = moonDay?.let { moonPath(it, 12f) }

    /** [lit] is how much of the line of light is there: 1, but for the first moment of the page. */
    fun draw(scope: DrawScope, lit: Float) = with(scope) {
        scale(unit, unit, Offset.Zero) {
            drawRect(sky, size = Size(wide, bottom))
            drawRect(glow, size = Size(wide, bottom))
            if (look.stars) STARS.forEach { (star, alpha) -> drawCircle(Color.White, star.third, Offset(x(star.first), star.second + plan.down), alpha) }
            translate(left, plan.down) {
                drawPath(farArch, Color.White, .07f, Stroke(1f))
                drawPath(nearArch, Color.White, .12f, Stroke(1f))
                drawPath(room, inside)
                if (lit >= 1f) drawPath(arch, line, style = Stroke(1.5f)) else if (lit > 0f) {
                    drawn.reset()
                    way.getSegment(0f, way.length * lit / 2, drawn, true)
                    way.getSegment(way.length * (1 - lit / 2), way.length, drawn, true)
                    drawPath(drawn, line, style = Stroke(1.5f, cap = StrokeCap.Round))
                }
                translate(MIDDLE, SUN_AT) { light() }
            }
            drawPath(back, look.hillTop, .72f)
            drawPath(front, ground)
            drawPath(sheet, page)
        }
    }

    private fun DrawScope.light() {
        if (sun) {
            drawCircle(halo, 46f, Offset.Zero)
            drawCircle(SUN, 11f, Offset.Zero)
        } else if (moon != null && look.moon) {
            drawCircle(halo, 46f, Offset.Zero, .3f + .7f * moonShare(moonDay!!))
            drawCircle(MOON_DARK, 12f, Offset.Zero)
            drawPath(moon, MOON_LIGHT)
            clipPath(moon) { MOON_MARKS.forEach { (at, r) -> drawCircle(MOON_MARK, r, at, .75f) } }
        }
    }

    private companion object {
        val SUN = Color(0xFFFFCB62)
        val SUN_HALO = Color(0xFFFFD27A)
        val MOON_LIGHT = Color(0xFFFFF1CC)
        val MOON_DARK = Color(0xFF5D7C78)
        val MOON_MARK = Color(0xFFE6D3A0)
        val MOON_MARKS = listOf(Offset(-4.5f, -3.5f) to 2.3f, Offset(1.5f, 4f) to 1.7f, Offset(3f, -5.5f) to 1.2f, Offset(-5.5f, 4.5f) to 1f)
    }
}
