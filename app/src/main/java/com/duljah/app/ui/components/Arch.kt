// SPDX-License-Identifier: GPL-3.0-or-later
// What the tops of Today, of the Quran and of Amal have in common: the arch, and the sheet of the page below it.
package com.duljah.app.ui.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.duljah.app.ui.theme.Palette

/** The rounded beginning of the sheet of a page that lies over its sky or its green, in dp. */
internal const val SHEET_CORNER = 26f

/** The sheet at the lower end of a ground of [size], [corner] high. */
internal fun sheetPath(size: Size, corner: Float) = Path().apply {
    addRoundRect(RoundRect(0f, size.height - corner, size.width, size.height + 1f, topLeftCornerRadius = CornerRadius(corner), topRightCornerRadius = CornerRadius(corner)))
}

/** The line of the arch: its point is at [point], its feet at [feet], and it reaches [half] to each side of [middle]. */
internal fun archPath(middle: Float, half: Float, point: Float, feet: Float) = Path().apply {
    val unit = half / ARCH_DRAWN
    moveTo(middle - half, feet)
    lineTo(middle - half, point + 110.9f * unit)
    cubicTo(middle - half, point + 59 * unit, middle - 54.3f * unit, point + 34.2f * unit, middle, point)
    cubicTo(middle + 54.3f * unit, point + 34.2f * unit, middle + half, point + 59 * unit, middle + half, point + 110.9f * unit)
    lineTo(middle + half, feet)
}

/** Half the width of the arch as it was drawn first, for Today. */
private const val ARCH_DRAWN = 118f

/**
 * The arch of light with two fainter lines around it. Its point is at [point], its feet at [feet], and it reaches [half] to each
 * side of [middle]. All of it is built once; [inside] is the light in it, [line] the light of its edge, [faint] the two lines outside.
 */
internal class LitArch(private val middle: Float, private val half: Float, private val point: Float, private val feet: Float, private val inside: Brush, private val line: Brush, private val faint: Pair<Float, Float>) {
    // Each line around it stands 15 further out and 3 higher.
    private val far = arch(half + 30, point - 6)
    private val near = arch(half + 15, point - 3)
    private val edge = arch(half, point)
    private val room = arch(half, point).apply { close() }
    private val way = PathMeasure().apply { setPath(edge, false) }
    private val drawn = Path()

    private fun arch(half: Float, point: Float) = archPath(middle, half, point, feet)

    /** [lit] is how much of the line of light is there; it grows from both feet to the point. */
    fun draw(scope: DrawScope, lit: Float = 1f) = with(scope) {
        drawPath(far, Color.White, faint.first, Stroke(1f))
        drawPath(near, Color.White, faint.second, Stroke(1f))
        drawPath(room, inside)
        if (lit >= 1f) drawPath(edge, line, style = Stroke(1.5f)) else if (lit > 0f) {
            drawn.reset()
            way.getSegment(0f, way.length * lit / 2, drawn, true)
            way.getSegment(way.length * (1 - lit / 2), way.length, drawn, true)
            drawPath(drawn, line, style = Stroke(1.5f, cap = StrokeCap.Round))
        }
    }

    companion object {
        /** The light of the edge, from the point of the arch to where it is almost gone. */
        fun edge(from: Float, to: Float, last: Float) = Brush.verticalGradient(listOf(Palette.Glow.copy(alpha = .95f), Palette.Glow.copy(alpha = last)), from, to)
    }
}
