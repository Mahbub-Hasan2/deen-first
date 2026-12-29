// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.duljah.app.ui.theme.snug

/** A drawing as it is written in an SVG. */
internal fun path(data: String): Path = PathParser().parsePathString(data).toPath()

/** The eight-pointed star of the app's patterns, 46 wide and high. */
internal const val STAR = "M46 23L39.26 29.73V39.26H29.73L23 46L16.27 39.26H6.74V29.73L0 23L6.74 16.27V6.74H16.27L23 0L29.73 6.74H39.26V16.27Z"
private const val STAR_SIZE = 46f
private val star by lazy { path(STAR) }

/** The number of a sura or an ayah in a star. */
@Composable
fun StarNumber(number: String, modifier: Modifier = Modifier, size: Dp = 40.dp) {
    val c = MaterialTheme.colorScheme
    Box(
        // It grows a little with large letters, so that three digits stay inside.
        modifier.size(size * LocalDensity.current.fontScale.coerceIn(1f, 1.6f)).drawBehind {
            val unit = this.size.width / (STAR_SIZE + 2)
            scale(unit, unit, Offset.Zero) {
                translate(1f, 1f) {
                    drawPath(star, c.surfaceContainerLow)
                    drawPath(star, c.surfaceContainerHighest, style = Stroke(1f))
                }
            }
        },
        contentAlignment = Alignment.Center,
    ) { Text(number, style = MaterialTheme.typography.bodySmall.snug(), fontWeight = FontWeight.SemiBold, color = c.primary, maxLines = 1, softWrap = false) }
}

/** The pattern of stars on a deep panel. It appears towards the end of the panel, away from the words at its start. */
internal fun Modifier.starPattern(ink: Color): Modifier = drawWithCache {
    val unit = density
    val tile = STAR_SIZE * unit
    val across = (size.width / tile).toInt() + 1
    val down = (size.height / tile).toInt() + 1
    val all = Path().apply { for (x in 0..across) for (y in 0..down) addPath(star, Offset(STAR_SIZE * x, STAR_SIZE * y)) }
    val shades = arrayOf(0.35f to ink.copy(alpha = 0f), 1f to ink)
    val width = size.width / unit
    val brush = if (layoutDirection == LayoutDirection.Rtl) Brush.horizontalGradient(*shades, startX = width, endX = 0f) else Brush.horizontalGradient(*shades, startX = 0f, endX = width)
    onDrawBehind { scale(unit, unit, Offset.Zero) { drawPath(all, brush, style = Stroke(1f)) } }
}
