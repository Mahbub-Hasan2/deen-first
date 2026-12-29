// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app.ui.components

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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.duljah.app.R
import com.duljah.app.ui.theme.BarsOver
import kotlinx.coroutines.delay

private const val HOLD_MILLIS = 220L
private const val OPEN_MILLIS = 620

/** The first, lit stroke of drawable/ic_splash, in dp: its middle from the middle of the screen, and half its size. */
private const val STROKE_X = -34.78f
private const val HALF_WIDTH = 11.96f
private const val HALF_HEIGHT = 50f
private const val ICON = 288f

/**
 * The first second: the lit first stroke of the app icon opens, and Today appears through it. It continues exactly where the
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
    val wall = remember { Path() }
    // The stroke is larger than the screen in the end, also on a tablet.
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val most = maxOf((maxWidth.value / 2 - STROKE_X) / HALF_WIDTH, maxHeight.value / 2 / HALF_HEIGHT) * 1.1f
        Canvas(Modifier.fillMaxSize()) {
            val scale = 1f + (most - 1f) * open.value
            val middle = Offset(center.x + STROKE_X * density, center.y)
            val half = Offset(HALF_WIDTH * density * scale, HALF_HEIGHT * density * scale)
            wall.rewind()
            wall.fillType = PathFillType.EvenOdd
            wall.addRect(Rect(Offset.Zero, size))
            wall.addRect(Rect(middle - half, middle + half))
            drawPath(wall, ground)
        }
        Image(
            painterResource(R.drawable.ic_splash), null,
            Modifier.requiredSize(ICON.dp).graphicsLayer {
                val scale = 1f + (most - 1f) * open.value
                scaleX = scale
                scaleY = scale
                transformOrigin = TransformOrigin(0.5f + STROKE_X / ICON, 0.5f)
                alpha = (1f - open.value * 5f).coerceAtLeast(0f)
            },
        )
    }
}
