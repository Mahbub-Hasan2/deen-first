// SPDX-License-Identifier: GPL-3.0-or-later
// How a page of the Quran gives way to the next. The text itself is never bent, scaled or slanted.
package com.duljah.app.ui.quran

import android.provider.Settings
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.zIndex
import com.duljah.app.data.PageTurn
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/** Time a page needs once the finger has let go or a button was pressed. */
internal const val TURN_MILLIS = 240

/** Broadest part of the paper seen from behind, as a part of the page. */
private const val FLAP = 0.16f

/** The phone's own "remove animations" setting. */
@Composable
internal fun lessMotion(): Boolean {
    val resolver = LocalContext.current.contentResolver
    return remember { Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }
}

/** How far [page] is turned: 0 lies open, 1 is gone, and below 0 it still waits under the open page. */
private fun PagerState.turned(page: Int): Float = currentPage - page + currentPageOffsetFraction

/** Draws the page as [style] asks. [paper] and [under] are the front and the back of the sheet. Pages run from right to left. */
internal fun Modifier.turning(style: PageTurn, pager: PagerState, page: Int, paper: Color, under: Color): Modifier = when (style) {
    PageTurn.SLIDE, PageTurn.SCROLL -> this
    // Out through the empty paper and in again, so that two texts never stand over each other.
    PageTurn.FADE -> graphicsLayer { translationX = -pager.turned(page) * size.width }.graphicsLayer {
        compositingStrategy = CompositingStrategy.ModulateAlpha
        alpha = (1f - 2f * abs(pager.turned(page))).coerceIn(0f, 1f)
    }
    // The left edge is taken over to the right; the next page lies ready below.
    PageTurn.FOLD -> zIndex(-page.toFloat())
        .graphicsLayer {
            val turned = pager.turned(page)
            translationX = -turned * size.width
            alpha = if (abs(turned) >= 1f) 0f else 1f
        }
        .drawWithContent {
            val turned = pager.turned(page).coerceIn(0f, 1f)
            val fold = turned * size.width
            clipRect(left = fold) {
                drawRect(paper)
                this@drawWithContent.drawContent()
            }
            if (turned > 0f) {
                val flap = FLAP * size.width * sin(turned * PI).toFloat()
                val shade = flap * 0.5f
                drawRect(Brush.horizontalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.10f)), fold - shade, fold), Offset(fold - shade, 0f), Size(shade, size.height))
                clipRect {
                    drawRect(Brush.horizontalGradient(listOf(paper, under), fold, fold + flap), Offset(fold, 0f), Size(flap, size.height))
                    drawRect(Brush.horizontalGradient(listOf(Color.Black.copy(alpha = 0.12f), Color.Transparent), fold + flap, fold + flap + shade), Offset(fold + flap, 0f), Size(shade, size.height))
                }
            }
        }
}
