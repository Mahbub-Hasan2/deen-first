// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.progress

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.deenfirst.DeenFirstApp
import app.deenfirst.R
import app.deenfirst.data.Change
import app.deenfirst.data.KhatmStart
import app.deenfirst.domain.Khatm
import app.deenfirst.ui.components.GreenTabs
import app.deenfirst.ui.quran.GreenFrame
import app.deenfirst.ui.quran.GreenHead
import app.deenfirst.ui.quran.GreenPage
import app.deenfirst.ui.quran.GreenTop
import app.deenfirst.ui.quran.LoadState
import app.deenfirst.ui.quran.OnSheet
import app.deenfirst.ui.quran.WithQuran
import app.deenfirst.ui.quran.localNumber
import app.deenfirst.ui.quran.rememberQuran
import app.deenfirst.ui.rememberRuleChange
import app.deenfirst.ui.today.rememberToday
import java.time.LocalDate
import kotlin.math.abs
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

/** Where the page leads. */
class ProgressLinks(
    val settings: () -> Unit, val plan: () -> Unit, val salah: () -> Unit, val fasting: () -> Unit, val calendar: () -> Unit, val lock: () -> Unit, val read: (Int) -> Unit,
)

private const val GLANCE = 0
private const val KHATM = 1
private const val DAILY = 2

/** Seen once since the app was started: then nothing moves by itself any more, also when the page is opened again. */
private var unfolded = false

/** First the arches fill, then the bars and the dots. The phone's own animation setting is respected by [Animatable]. */
@Composable
private fun rememberUnfolding(ready: Boolean): Pair<() -> Float, () -> Float> {
    val arches = remember { Animatable(if (unfolded) 1f else 0f) }
    val bars = remember { Animatable(if (unfolded) 1f else 0f) }
    LaunchedEffect(ready) {
        if (!ready || unfolded) return@LaunchedEffect
        unfolded = true
        arches.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
        bars.animateTo(1f, tween(400, easing = FastOutSlowInEasing))
    }
    return remember { { arches.value } to { bars.value } }
}

/** Three tabs under the green top: all of it at a glance, the Khatm, and the days. */
@Composable
fun ProgressScreen(app: DeenFirstApp, links: ProgressLinks) {
    val state = rememberQuran(app.quran)
    val data = (state as? LoadState.Ready)?.data
    val today = LocalDate.parse(rememberToday())
    val facts = remember(data, today) { if (data == null) flowOf(null) else progressFacts(app, data.index, today) }.collectAsStateWithLifecycle(null).value

    val latest by rememberUpdatedState(facts)
    val reader by app.readerPrefs.settings.collectAsStateWithLifecycle(null)
    // After a finished Khatm the next one begins without its plan; starting over keeps the current plan.
    val change = rememberRuleChange(app)

    val pager = rememberPagerState { 3 }
    val lists = List(3) { rememberLazyListState() }
    val top = remember { GreenTop() }
    val moved = {
        val at = pager.currentPage + pager.currentPageOffsetFraction
        val from = at.toInt().coerceIn(0, 2)
        lerp(top.moved(lists[from]), top.moved(lists[(from + 1).coerceAtMost(2)]), (at - from).coerceIn(0f, 1f))
    }
    val scope = rememberCoroutineScope()
    fun go(to: Int) { scope.launch { if (abs(to - pager.currentPage) > 1) pager.scrollToPage(to) else pager.animateScrollToPage(to) } }
    /** Opens the days at one of their parts, below the green that stays. */
    fun part(key: String) {
        val at = latest?.let(::dailyParts)?.indexOf(key) ?: return
        scope.launch {
            pager.scrollToPage(DAILY)
            // The green is the first item.
            lists[DAILY].scrollToItem(at + 1, top.way - top.end)
        }
    }
    val (arches, bars) = rememberUnfolding(facts != null)
    val glance = remember(links) { GlanceLinks({ go(KHATM) }, { go(DAILY) }, { part(AMAL) }, { part(MONTH) }, links.plan, links.salah, links.fasting, links.calendar, links.lock) }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        GreenFrame(
            top, lists[pager.currentPage], moved, { GreenHead(R.string.tab_progress, null, links.settings) },
            { GreenTabs(listOf(R.string.progress_glance, R.string.khatm_title, R.string.progress_daily), pager.targetPage, ::go) },
        ) {
            HorizontalPager(pager, Modifier.fillMaxSize(), verticalAlignment = Alignment.Top) { page ->
                val list = lists[page]
                when {
                    state == LoadState.Failed -> GreenPage(top, list, moved) { item { Box(OnSheet.heightIn(min = 80.dp), Alignment.Center) { WithQuran(state) {} } } }
                    page == GLANCE -> GlanceTab(facts, top, list, moved, glance, arches, bars)
                    page == KHATM -> KhatmTab(facts, reader?.lastIndex, top, list, moved, links) { change(Change.khatm(facts?.plan?.plan, KhatmStart.BEGINNING)) }
                    else -> DailyTab(app, facts, top, list, moved, links, bars)
                }
            }
        }
    }
}

@Composable
internal fun readingText(ayahs: Int, pages: Int, minutes: Int): String =
    stringResource(R.string.progress_reading, localNumber(ayahs), localNumber(pages), localNumber(minutes))
