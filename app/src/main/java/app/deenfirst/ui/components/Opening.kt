// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import app.deenfirst.R
import app.deenfirst.ui.theme.BarsOver
import kotlinx.coroutines.delay

private const val HOLD_MILLIS = 220L
private const val OPEN_MILLIS = 620

/** The door of drawable/ic_splash, in dp from the middle of the screen. */
private const val HALF_WIDTH = 46f
private const val TOP = -67.85f
private const val SPRING = -3.45f
private const val BOTTOM = 67.85f

/**
 * The first second: the door of the app icon opens, and Today appears through it. It continues exactly where the
 * phone's own splash screen ends, waits for nothing but [ready], and never comes when a notification or the lock opened the app.
 * With the phone's animations turned off it is gone at once.
 */
@Composable
fun Opening(ready: Boolean, onDone: () -> Unit) {
    val open = remember { Animatable(0f) }
    val done by rememberUpdatedState(onDone)
    LaunchedEffect(ready) {
        if (!ready) return@LaunchedEffect
        delay(HOLD_MILLIS)
        open.animateTo(1f, tween(OPEN_MILLIS, easing = CubicBezierEasing(0.5f, 0f, 0.75f, 0.4f)))
        done()
    }
    BarsOver(dark = false)
    val ground = colorResource(R.color.splash_ground)
    val door = remember { Path() }
    val wall = remember { Path().apply { fillType = PathFillType.EvenOdd } }
    val grown = remember { Path() }
    // The door is far larger than the screen in the end, also on a tablet.
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val most = maxOf(maxWidth.value / HALF_WIDTH, maxHeight.value / BOTTOM) * 1.6f
        Canvas(Modifier.fillMaxSize()) {
            if (door.isEmpty) door.arch(density)
            val scale = 1f + (most - 1f) * open.value
            grown.rewind()
            grown.addPath(door)
            grown.transform(Matrix().apply { translate(center.x, center.y); scale(scale, scale) })
            wall.rewind()
            wall.fillType = PathFillType.EvenOdd
            wall.addRect(Rect(Offset.Zero, size))
            wall.addPath(grown)
            drawPath(wall, ground)
        }
        Image(
            painterResource(R.drawable.ic_splash), null,
            Modifier.requiredSize(288.dp).graphicsLayer {
                val scale = 1f + (most - 1f) * open.value
                scaleX = scale
                scaleY = scale
                alpha = (1f - open.value * 5f).coerceAtLeast(0f)
            },
        )
    }
}

private fun Path.arch(density: Float) {
    fun d(dp: Float) = dp * density
    val rise = SPRING - TOP
    moveTo(d(-HALF_WIDTH), d(BOTTOM))
    lineTo(d(-HALF_WIDTH), d(SPRING))
    cubicTo(d(-HALF_WIDTH), d(SPRING - rise * 0.55f), d(-HALF_WIDTH * 0.6f), d(TOP + rise * 0.32f), 0f, d(TOP))
    cubicTo(d(HALF_WIDTH * 0.6f), d(TOP + rise * 0.32f), d(HALF_WIDTH), d(SPRING - rise * 0.55f), d(HALF_WIDTH), d(SPRING))
    lineTo(d(HALF_WIDTH), d(BOTTOM))
    close()
}
