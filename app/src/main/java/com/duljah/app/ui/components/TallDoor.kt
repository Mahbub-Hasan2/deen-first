// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.LayoutDirection
import com.duljah.app.domain.DayPart
import com.duljah.app.ui.theme.DoorSky
import com.duljah.app.ui.theme.Palette
import com.duljah.app.ui.theme.doorSkyOf

/**
 * The outline of the door in any size, as on the drawings of the timetable (350 x 580), the day of Ramadan (250 x 300) and the widget.
 * [arch] is the height of the arch as a share of the width; [inset] moves the line inwards.
 */
internal fun doorOutline(width: Float, height: Float, arch: Float, corner: Float, inset: Float = 0f): Path = Path().apply {
    val l = inset
    val r = width - inset
    val b = height - inset
    val shoulder = width * arch
    val middle = width / 2
    moveTo(l + corner, b)
    quadraticTo(l, b, l, b - corner)
    lineTo(l, shoulder)
    cubicTo(l, shoulder * .5f, width * .22f, shoulder * .3f + inset, middle, inset)
    cubicTo(width * .78f, shoulder * .3f + inset, r, shoulder * .5f, r, shoulder)
    lineTo(r, b - corner)
    quadraticTo(r, b, r - corner, b)
    close()
}

/** Where the stars stand, as shares of the width and the height, and how large they are. */
private val STARS = listOf(
    Offset(.3f, .17f) to 1.2f, Offset(.4f, .1f) to .9f, Offset(.63f, .12f) to 1.3f, Offset(.74f, .2f) to .9f, Offset(.14f, .3f) to 1.2f,
    Offset(.88f, .33f) to 1.3f, Offset(.07f, .52f) to .9f, Offset(.94f, .55f) to 1f, Offset(.1f, .72f) to 1f, Offset(.9f, .74f) to 1f,
)

/** One hill: heights above the ground at the places of the drawing, which is 350 wide. [lift] is added to all of them. */
private fun hill(width: Float, height: Float, lift: Float, y: List<Float>, x: List<Float>) = Path().apply {
    fun up(i: Int) = height - y[i] - lift
    moveTo(0f, up(0))
    cubicTo(width * x[0], up(1), width * x[1], up(2), width * x[2], up(3))
    // The second half goes on in the direction in which the first one arrives.
    val turn = Offset(width * (2 * x[2] - x[1]), 2 * up(3) - up(2))
    cubicTo(turn.x, turn.y, width * x[3], up(4), width, up(5))
    lineTo(width, height)
    lineTo(0f, height)
    close()
}

private val BACK = listOf(20f, 36f, 28f, 19f, 35f, 26f) to listOf(.146f, .309f, .503f, .846f)
private val FRONT = listOf(4f, 20f, 12f, 7f, 18f, 13f) to listOf(.197f, .386f, .58f, .88f)

private val LOW_BACK = listOf(5f, 13f, 9f, 5f, 13f, 8f)
private val LOW_FRONT = listOf(-3f, 5f, 1f, -1f, 4f, 2f)

/**
 * The sky of one hour in a door as large as the space. No text stands in the lowest part: [bright] is how high the light at the horizon reaches,
 * and it stays that high when large letters make the door taller. [unit] is the size of one dp.
 */
internal class TallDoorArt private constructor(
    size: Size, private val unit: Float, private val look: DoorSky, private val outline: Path, private val line: Path?, bright: Float, ground: Float, back: Path, front: Path,
) {
    constructor(size: Size, unit: Float, look: DoorSky, shape: DoorShape, edge: Boolean) : this(
        size, unit, look, doorOutline(size.width / unit, size.height / unit, shape.arch, shape.corner),
        if (edge) doorOutline(size.width / unit, size.height / unit, shape.arch, shape.corner, 1f) else null, shape.bright, 26f + shape.lift,
        hill(size.width / unit, size.height / unit, shape.lift, BACK.first, BACK.second), hill(size.width / unit, size.height / unit, shape.lift, FRONT.first, FRONT.second),
    )

    /** The low hills of the widget, in an [outline] of its own. */
    constructor(size: Size, unit: Float, look: DoorSky, outline: Path, bright: Float) : this(
        size, unit, look, outline, null, bright, 8f,
        hill(size.width / unit, size.height / unit, 0f, LOW_BACK, BACK.second), hill(size.width / unit, size.height / unit, 0f, LOW_FRONT, FRONT.second),
    )

    private val w = size.width / unit
    private val h = size.height / unit
    private val sky = (h - bright).coerceAtLeast(h * .5f).let { dark ->
        val end = h - ground
        Brush.verticalGradient(
            0f to look.sky[0], dark * DoorSky.STOPS[1] / DoorSky.STOPS[2] / end to look.sky[1], dark / end to look.sky[2], 1f to look.sky[3],
            startY = 0f, endY = end,
        )
    }
    private val ink = Brush.verticalGradient(listOf(Palette.Mint.copy(alpha = .2f), Palette.Mint.copy(alpha = 0f)), 0f, h * .55f)
    private val pattern = Path().apply {
        val star = path(STAR)
        for (x in 0..(w / 46).toInt()) for (y in 0..(h * .55f / 46).toInt()) addPath(star, Offset(46f * x, 46f * y))
    }
    private val back = back
    private val front = front

    fun draw(scope: DrawScope, mirrored: Boolean) = with(scope) {
        withTransform({ scale(unit, unit, Offset.Zero) }) {
            fun turned(block: DrawScope.() -> Unit) = if (mirrored) scale(-1f, 1f, Offset(w / 2, 0f), block) else block()
            clipPath(outline) {
                drawRect(sky, size = Size(w, h))
                drawPath(pattern, ink, style = Stroke(1f))
                turned {
                    if (look.stars > 0f) STARS.forEach { (at, r) -> drawCircle(STAR_LIGHT, r, Offset(at.x * w, at.y * h), alpha = look.stars) }
                    drawPath(back, look.hillBack)
                    drawPath(front, look.hillFront)
                }
            }
            if (line != null) drawPath(line, Palette.Mint, alpha = .4f, style = Stroke(2f))
        }
    }

    private companion object {
        val STAR_LIGHT = Color(0xFFFFF6DF)
    }
}

/** The numbers of one drawing. */
internal class DoorShape(val arch: Float, val corner: Float, val bright: Float, val lift: Float) {
    companion object {
        val TIMETABLE = DoorShape(156.6f / 350, 28f, 104f, 0f)
        val FAST = DoorShape(.48f, 16f, 68f, 4f)
    }
}

/** The tall door as a ground: the whole of what stands on it is inside the door. Only decoration. */
@Composable
internal fun Modifier.tallDoor(part: DayPart?, shape: DoorShape): Modifier {
    val dark = MaterialTheme.colorScheme.background.luminance() < .5f
    return drawWithCache {
        val art = TallDoorArt(size, density, doorSkyOf(part), shape, edge = dark)
        onDrawBehind { art.draw(this, layoutDirection == LayoutDirection.Rtl) }
    }
}
