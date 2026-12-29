// SPDX-License-Identifier: GPL-3.0-or-later
// The green top of the Quran tab, design/quran-v3: head and tabs over it, and the sheet of each page below.
package com.duljah.app.ui.quran

import androidx.annotation.StringRes
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LocalPinnableContainer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.duljah.app.R
import com.duljah.app.ui.components.IconAction
import com.duljah.app.ui.components.SHEET_CORNER
import com.duljah.app.ui.components.sheetPath
import com.duljah.app.ui.theme.ClockOnSky
import com.duljah.app.ui.theme.Green
import com.duljah.app.ui.theme.Space
import com.duljah.app.ui.theme.snug

// Places of the drawing, in dp from the top.
private const val STATUS = 36f
private const val HEAD = 40f
private const val TABS_BELOW_HEAD = 8f
/** Where the tabs stay while the page is scrolled. */
private const val TABS_STAY = 44f
/** The solid green ends this far below the tabs. */
internal const val GREEN_BELOW_TABS = 8f
/** Over so many dp of scrolling the solid green comes, where nothing moves away. */
private const val SOLID_AFTER = 16f
/** The sheet of the lists begins this far below the tabs. */
private const val SHEET_BELOW_TABS = 6f

/** Where head and tabs are, in pixels. Large letters and a high status bar need more room than the drawing has. */
@Stable
internal class GreenTop {
    /** The lower edge of the tabs at rest. */
    var end by mutableIntStateOf(0)
    /** How far the tabs move up until they stay. */
    var way by mutableIntStateOf(0)

    /** How far they have moved with a page that is scrolled as [list] is. */
    fun moved(list: LazyListState): Float = if (list.firstVisibleItemIndex > 0) way.toFloat() else list.firstVisibleItemScrollOffset.coerceAtMost(way).toFloat()
}

/**
 * Head and tabs over the [pages]. While a page is scrolled the head goes away and the tabs stay below the phone's clock.
 * Both are only moved: neither they nor the page are built again. Without a [head] the [tabs] stand in its place and always stay there.
 */
@Composable
internal fun GreenFrame(top: GreenTop, scrolled: LazyListState, moved: () -> Float, head: (@Composable () -> Unit)?, tabs: @Composable () -> Unit, below: Float = GREEN_BELOW_TABS, pages: @Composable () -> Unit) {
    ClockOnSky()
    val status = WindowInsets.statusBars
    // Whoever takes hold of the green moves the page below it, and never touches what lies hidden under it.
    val hold = Modifier.scrollable(scrolled, Orientation.Vertical, reverseDirection = true)
    Layout(
        contents = listOf(
            { Box(Modifier.semantics { isTraversalGroup = true; traversalIndex = 1f }) { pages() } },
            { Spacer(hold) },
            { if (head != null) Box(hold.semantics { isTraversalGroup = true; traversalIndex = -1f }, Alignment.Center) { Box(Modifier.widthIn(max = Space.maxWidth)) { head() } } },
            { Box(hold.semantics { isTraversalGroup = true }, Alignment.Center) { tabs() } },
        ),
        Modifier.fillMaxSize(),
    ) { (page, ground, first, second), c ->
        val wide = c.maxWidth
        val high = (status.getTop(this) - STATUS.dp.roundToPx()).coerceAtLeast(0)
        val row = Constraints(minWidth = wide, maxWidth = wide)
        val h = first.firstOrNull()?.measure(row)
        val t = second.first().measure(row)
        val headAt = HEAD.dp.roundToPx() + high
        val tabsAt = if (h == null) headAt else headAt + h.height + TABS_BELOW_HEAD.dp.roundToPx()
        top.end = tabsAt + t.height
        top.way = if (h == null) 0 else tabsAt - TABS_STAY.dp.roundToPx() - high
        val g = ground.first().measure(Constraints.fixed(wide, top.end + below.dp.roundToPx()))
        val p = page.first().measure(c)
        layout(wide, c.maxHeight) {
            p.place(0, 0)
            g.placeWithLayer(0, 0) { translationY = -moved() }
            h?.placeWithLayer(0, headAt) {
                // Gone before it reaches the clock; then it is out of the way of the finger, too.
                val shown = 1f - moved() / 16.dp.toPx()
                alpha = shown.coerceAtLeast(0f)
                translationY = if (shown > 0f) -moved() else -(headAt + h.height).toFloat()
            }
            t.placeWithLayer(0, tabsAt) { translationY = -moved() }
        }
    }
}

/** The [name] of the page, with the ways to the search, where there is one, and to the settings. */
@Composable
internal fun GreenHead(@StringRes name: Int, onSearch: (() -> Unit)?, onSettings: () -> Unit, more: (@Composable () -> Unit)? = null) = Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(start = Space.edge, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
    Text(
        stringResource(name), Modifier.weight(1f).semantics { heading() },
        style = MaterialTheme.typography.headlineMedium.copy(fontSize = 24.sp, fontWeight = FontWeight.SemiBold).snug(), color = Color.White,
    )
    if (onSearch != null) IconAction(R.drawable.ic_search, stringResource(R.string.library_search_title), onSearch, tint = Color.White)
    more?.invoke()
    IconAction(R.drawable.ic_settings, stringResource(R.string.settings), onSettings, tint = Color.White)
}

/** One of the four pages: its green with the sheet, what is on the sheet, and the solid green that keeps the way to the clock free. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun GreenPage(top: GreenTop, list: LazyListState, moved: () -> Float, first: @Composable () -> Unit = { GreenGround(top) }, solid: Color = Green.STAYS, belowTabs: Float = GREEN_BELOW_TABS, scrolls: Boolean = true, content: LazyListScope.() -> Unit) = Box(Modifier.fillMaxSize()) {
    val below = with(LocalDensity.current) { belowTabs.dp.toPx() }
    // What is reached with keys or TalkBack comes to stand below the tabs, not behind them.
    val spec = remember(top, below) {
        object : BringIntoViewSpec {
            override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float {
                val from = top.end - top.way + below
                return when {
                    offset < from && offset + size <= containerSize -> offset - from
                    offset + size > containerSize -> minOf(offset + size - containerSize, offset - from).coerceAtLeast(0f)
                    else -> 0f
                }
            }
        }
    }
    CompositionLocalProvider(LocalBringIntoViewSpec provides spec) {
        LazyColumn(Modifier.fillMaxSize(), list, contentPadding = PaddingValues(bottom = 24.dp), horizontalAlignment = Alignment.CenterHorizontally, userScrollEnabled = scrolls) {
            item(key = "green") {
                // It is kept while it is out of sight, so that nothing of it is drawn a second time.
                val place = LocalPinnableContainer.current
                DisposableEffect(place) {
                    val held = place?.pin()
                    onDispose { held?.release() }
                }
                first()
            }
            content()
        }
    }
    Spacer(
        Modifier.fillMaxSize().graphicsLayer().drawWithCache {
            val stays = (top.end - top.way).toFloat() + below
            val brush = Brush.verticalGradient(listOf(Green.TOP, solid), 0f, stays)
            onDrawBehind {
                val share = if (top.way > 0) top.moved(list) / top.way else if (list.firstVisibleItemIndex > 0) 1f else (list.firstVisibleItemScrollOffset / SOLID_AFTER.dp.toPx()).coerceAtMost(1f)
                if (share > 0f) drawRect(brush, size = Size(size.width, top.end + below - moved()), alpha = share)
            }
        },
    )
}

/** The green above a list, and the rounded beginning of the sheet. */
@Composable
internal fun GreenGround(top: GreenTop) {
    val page = MaterialTheme.colorScheme.background
    Spacer(
        Modifier.layout { m, c ->
            val sheet = top.end + SHEET_BELOW_TABS.dp.roundToPx()
            val p = m.measure(Constraints.fixed(c.maxWidth, sheet + SHEET_CORNER.dp.roundToPx()))
            // The rows begin beside the round corners.
            layout(p.width, sheet + 8.dp.roundToPx()) { p.place(0, 0) }
        }.graphicsLayer().drawWithCache {
            val ground = Brush.verticalGradient(listOf(Green.TOP, Green.MIDDLE))
            val sheet = sheetPath(size, SHEET_CORNER.dp.toPx())
            onDrawBehind {
                drawRect(ground)
                drawPath(sheet, page)
            }
        },
    )
}
