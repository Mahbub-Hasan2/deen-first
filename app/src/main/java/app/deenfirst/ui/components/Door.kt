// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.deenfirst.ui.theme.Palette

private const val SPRING = 0.40f

/** The outline of a door with a pointed arch, [inset] pixels inside [size]. */
private fun doorPath(size: Size, inset: Float): Path {
    val l = inset
    val r = size.width - inset
    val t = inset * 1.25f
    val b = size.height - inset
    val w = r - l
    val spring = t + (b - t) * SPRING
    val rise = spring - t
    return Path().apply {
        moveTo(l, b)
        lineTo(l, spring)
        cubicTo(l, spring - rise * 0.50f, l + w * 0.22f, t + rise * 0.30f, l + w / 2, t)
        cubicTo(r - w * 0.22f, t + rise * 0.30f, r, spring - rise * 0.50f, r, spring)
        lineTo(r, b)
        close()
    }
}

/**
 * The mark of Deen First: a door in which light rises as the user's own goals for today are done.
 * It says how far the day's list is, never how good someone's worship is.
 * The phone's "remove animations" setting is respected by Compose itself.
 */
@Composable
fun Door(
    progress: Float,
    modifier: Modifier = Modifier,
    frame: Color = MaterialTheme.colorScheme.primary,
    light: Color = MaterialTheme.colorScheme.secondaryContainer,
    line: Dp = 2.5.dp,
    content: @Composable BoxScope.() -> Unit = {},
) {
    val level by animateFloatAsState(progress.coerceIn(0f, 1f), tween(450), label = "door")
    Box(
        modifier.drawWithCache {
            val stroke = line.toPx()
            val outer = doorPath(size, stroke / 2)
            val gap = stroke * 2.6f
            val inner = doorPath(size, gap)
            onDrawBehind {
                // The room behind the door is always there; the light is brightest where it arrives.
                drawPath(inner, frame.copy(alpha = 0.08f))
                if (level > 0f) clipPath(inner) {
                    val top = size.height - gap - (size.height - gap * 2.25f) * level
                    val fall = Brush.verticalGradient(listOf(lerp(light, Color.White, 0.55f), light), top, size.height - gap)
                    drawRect(fall, Offset(0f, top), Size(size.width, size.height - top))
                }
                drawPath(outer, frame, style = Stroke(stroke, join = StrokeJoin.Round))
            }
        },
        contentAlignment = Alignment.Center,
        content = content,
    )
}

/** The same door with the round foot of the drawings of Deen Focus. */
private fun roundDoor(size: Size, side: Float, top: Float, foot: Float): Path {
    val l = side
    val r = size.width - side
    val b = size.height - foot
    val w = r - l
    val rise = (b - top) * SPRING
    val spring = top + rise
    val round = minOf(size.width * 0.087f, w / 4)
    return Path().apply {
        moveTo(l + round, b)
        quadraticTo(l, b, l, b - round)
        lineTo(l, spring)
        cubicTo(l, spring - rise * 0.50f, l + w * 0.22f, top + rise * 0.30f, l + w / 2, top)
        cubicTo(r - w * 0.22f, top + rise * 0.30f, r, spring - rise * 0.50f, r, spring)
        lineTo(r, b - round)
        quadraticTo(r, b, r - round, b)
        close()
    }
}

/**
 * The door between a chosen app and the goals that come before it: gold rises in it from the foot. With [onDeep] it stands on
 * the deep green and the room behind it is dark; otherwise it stands on the page.
 */
@Composable
fun FocusDoor(level: Float, modifier: Modifier = Modifier, line: Dp = 5.dp, onDeep: Boolean = true, room: Color? = null, foot: Color = Palette.Gold, content: @Composable BoxScope.() -> Unit = {}) {
    val frame = if (onDeep) Palette.Mint else MaterialTheme.colorScheme.primary
    Box(
        modifier.drawWithCache {
            val s = line.toPx()
            val outer = roundDoor(size, s / 2, s / 2, s / 2)
            val inner = roundDoor(size, s * 2.2f, s * 2.9f, s * 1.75f)
            onDrawBehind {
                drawPath(inner, room ?: if (onDeep) Palette.Room else frame.copy(alpha = 0.09f))
                if (level > 0f) clipPath(inner) {
                    val top = lightTop(size.height, level.coerceAtMost(1f))
                    drawRect(Brush.verticalGradient(listOf(Palette.LightTop, foot), top, size.height), Offset(0f, top), Size(size.width, size.height - top))
                }
                drawPath(outer, frame, style = Stroke(s, join = StrokeJoin.Round))
            }
        },
        contentAlignment = Alignment.Center, content = content,
    )
}

/** Ink that can be read on the light in a door, in both themes. */
internal val OnLight = Color(0xFF10241C)
private val QuietOnLight = Color(0xFF51695E)

/**
 * A count in a door on the page: the light rises with it. What stands in the door is drawn in the ink of the page above the
 * light and in a dark one on it, so that it can be read at every height. [content] gets its strong and its quiet ink.
 */
@Composable
fun CountDoor(progress: Float, modifier: Modifier = Modifier, line: Dp = 3.dp, content: @Composable BoxScope.(Color, Color) -> Unit) {
    val level by animateFloatAsState(progress.coerceIn(0f, 1f), tween(450), label = "count")
    val c = MaterialTheme.colorScheme
    FocusDoor(level, modifier, line, onDeep = false, foot = Palette.Glow) {
        fun part(lit: Boolean) = Modifier.fillMaxSize().drawWithContent {
            val at = lightTop(size.height, level)
            clipRect(top = if (lit) at else 0f, bottom = if (lit) size.height else at) { this@drawWithContent.drawContent() }
        }
        Box(part(false), Alignment.Center) { content(c.onSurface, c.onSurfaceVariant) }
        if (level > 0f) Box(part(true).clearAndSetSemantics {}, Alignment.Center) { content(OnLight, QuietOnLight) }
    }
}

/** Where the light in a [FocusDoor] of this [height] begins. */
internal fun lightTop(height: Float, level: Float): Float = height * (1 - level)
