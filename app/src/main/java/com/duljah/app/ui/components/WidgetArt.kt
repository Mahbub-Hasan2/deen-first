// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app.ui.components

import android.graphics.Bitmap
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.duljah.app.domain.DayPart
import com.duljah.app.ui.theme.Palette
import com.duljah.app.ui.theme.doorSkyOf
import kotlin.math.roundToInt

/** The pictures of the widget. It can only be given finished ones, so they are drawn here for the size it has now. */
internal object WidgetArt {
    private const val DOOR_WIDE = 104f
    private const val DOOR_HIGH = 130f

    /** The sky of one hour in the whole rounded widget. The bright horizon stays under the texts, also when the widget is low. */
    fun ground(width: Float, height: Float, unit: Float, part: DayPart?, mirrored: Boolean): Bitmap = picture(width, height, unit) {
        val outline = Path().apply { addRoundRect(RoundRect(0f, 0f, width, height, CornerRadius(28f))) }
        TallDoorArt(Size(width * unit, height * unit), unit, doorSkyOf(part), outline, (height * .18f).coerceAtMost(30f)).draw(this, mirrored)
    }

    /** The outline of the door; its light goes round as far as today's goals are done. */
    fun door(share: Float, unit: Float): Bitmap = picture(DOOR_WIDE, DOOR_HIGH, unit) {
        scale(unit, unit, Offset.Zero) {
            val line = doorOutline(DOOR_WIDE, DOOR_HIGH, .5f, 9f, 2f)
            drawPath(line, Color.White, alpha = .25f, style = Stroke(3f))
            val way = PathMeasure().apply { setPath(line, false) }
            val lit = Path()
            // As on the drawing the light begins and ends a little beside the corner, until everything is done.
            if (share >= 1f) lit.addPath(line) else if (share > 0f) way.getSegment(way.length * .04f, way.length * (.04f + .92f * share), lit)
            drawPath(lit, Palette.Gold, style = Stroke(3f, cap = StrokeCap.Round))
        }
    }

    private fun picture(width: Float, height: Float, unit: Float, draw: DrawScope.() -> Unit): Bitmap {
        val made = Bitmap.createBitmap((width * unit).roundToInt().coerceAtLeast(1), (height * unit).roundToInt().coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        CanvasDrawScope().draw(Density(unit), LayoutDirection.Ltr, Canvas(made.asImageBitmap()), Size(width * unit, height * unit), draw)
        return made
    }
}
