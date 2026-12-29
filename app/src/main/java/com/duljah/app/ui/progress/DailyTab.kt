// SPDX-License-Identifier: GPL-3.0-or-later
// The tab "Daily", design/progress-v3/08 and 09: seven days as arches, the month, and everything so far.
package com.duljah.app.ui.progress

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.duljah.app.DuljahApp
import com.duljah.app.R
import com.duljah.app.data.OpenReason
import com.duljah.app.domain.DayFacts
import com.duljah.app.domain.DayState
import com.duljah.app.domain.Salah
import com.duljah.app.ui.components.DayLook
import com.duljah.app.ui.components.DayView
import com.duljah.app.ui.components.DetailSheet
import com.duljah.app.ui.components.MonthGrid
import com.duljah.app.ui.components.MonthHead
import com.duljah.app.ui.components.MonthLegend
import com.duljah.app.ui.components.SHEET_CORNER
import com.duljah.app.ui.components.sheetPath
import com.duljah.app.ui.hijriMonthName
import com.duljah.app.ui.localDate
import com.duljah.app.ui.localDayOfMonth
import com.duljah.app.ui.lock.reasonText
import com.duljah.app.ui.prayer.nameOf as prayerName
import com.duljah.app.ui.quran.GreenPage
import com.duljah.app.ui.quran.GreenTop
import com.duljah.app.ui.quran.OnSheet
import com.duljah.app.ui.quran.comma
import com.duljah.app.ui.quran.localNumber
import com.duljah.app.ui.theme.Green
import com.duljah.app.ui.theme.Palette
import com.duljah.app.ui.theme.Space
import com.duljah.app.ui.theme.progressTones
import com.duljah.app.ui.theme.snug
import com.duljah.app.ui.today.cardTones
import java.time.LocalDate
import java.time.format.TextStyle
import kotlinx.coroutines.flow.flowOf

internal const val MONTH = "month"
internal const val AMAL = "amal"
private const val TOTAL = "total"
private const val OWN = "own"
private const val REASONS = "reasons"
private const val MONTHS_BACK = 24

private val Edge = OnSheet.padding(horizontal = 16.dp)

/** The parts below the green in their order; one that holds nothing is not there. */
internal fun dailyParts(f: ProgressFacts): List<String> = listOfNotNull(
    MONTH, TOTAL.takeIf { f.ayahs > 0 || f.activeDays > 0 }, OWN, AMAL.takeIf { f.amal.isNotEmpty() }, REASONS.takeIf { f.reasons.isNotEmpty() },
)

@Composable
internal fun DailyTab(app: DuljahApp, f: ProgressFacts?, top: GreenTop, list: LazyListState, moved: () -> Float, links: ProgressLinks, bars: () -> Float) =
    GreenPage(top, list, moved, { DaysHero(f, top, bars) }) {
        if (f == null) return@GreenPage
        items(dailyParts(f), key = { it }) {
            when (it) {
                MONTH -> MonthPart(app, f)
                TOTAL -> TotalPart(f)
                OWN -> OwnPart(f, links)
                AMAL -> AmalPart(f)
                REASONS -> ReasonsPart(f.reasons)
            }
        }
    }

// Places of the drawing, in dp below the tabs.
private const val WORDS = 14f
private const val FEET = 242f
/** From the feet of the days to the sheet. */
private const val BELOW = 28f
private const val DAY_WIDE = 44.6f
private const val BAR_WIDE = 30f
private const val LOW = 26f
private const val GROWS = 72f
/** Room for a number over the highest day, in dp; it grows with the letters. */
@Composable
private fun numberRoom(): Float = maxOf(26f, with(LocalDensity.current) { 22.sp.toDp().value })

@Composable
private fun DaysHero(f: ProgressFacts?, top: GreenTop, bars: () -> Float) {
    // Today is shown first, also after midnight.
    var chosen by rememberSaveable(f?.today) { mutableIntStateOf(6) }
    val week = f?.week.orEmpty()
    val page = MaterialTheme.colorScheme.background
    val feet = remember { mutableFloatStateOf(0f) }
    val room = numberRoom()
    Layout(
        contents = listOf(
            {
                Spacer(
                    Modifier.graphicsLayer().drawWithCache {
                        val high = size.height / density
                        val wide = size.width / density
                        val ground = greenLight(high)
                        val lamp = Brush.radialGradient(listOf(Green.DAYS_LAMP, Green.DAYS_LAMP.copy(alpha = 0f)), Offset(wide / 2, feet.floatValue + 14), 190f)
                        val sheet = sheetPath(Size(wide, high), SHEET_CORNER)
                        onDrawBehind {
                            scale(density, density, Offset.Zero) {
                                drawRect(ground, size = Size(wide, high))
                                drawRect(lamp, size = Size(wide, high))
                                drawPath(sheet, page)
                            }
                        }
                    },
                )
            },
            { week.getOrNull(chosen)?.let { DayWords(it, f?.today) } },
            { if (week.isNotEmpty()) Days(week, chosen, bars) { chosen = it } },
        ),
        Modifier.fillMaxWidth(),
    ) { (ground, words, days), c ->
        fun px(dp: Float) = dp.dp.roundToPx()
        val wide = c.maxWidth
        val w = words.firstOrNull()?.measure(Constraints(maxWidth = wide - px(48f)))
        val d = days.firstOrNull()?.measure(Constraints())
        val chart = px(LOW + GROWS + room)
        val foot = maxOf(top.end + px(FEET), top.end + px(WORDS + 4) + (w?.height ?: 0) + chart)
        val sheet = foot + maxOf(px(BELOW), (d?.height ?: chart) - chart)
        feet.floatValue = foot.toDp().value
        val g = ground.first().measure(Constraints.fixed(wide, sheet + px(SHEET_CORNER)))
        layout(wide, sheet + px(4f)) {
            g.place(0, 0)
            w?.place((wide - w.width) / 2, top.end + px(WORDS))
            d?.place((wide - d.width) / 2, foot - chart)
        }
    }
}

/** What was read on the chosen day. */
@Composable
private fun DayWords(d: DayFacts, today: LocalDate?) {
    val type = MaterialTheme.typography
    val quiet = type.bodyMedium.copy(fontSize = 15.sp).snug(22.sp)
    Column(Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }, horizontalAlignment = Alignment.CenterHorizontally) {
        val date = localDayOfMonth(d.date)
        Text(if (d.date == today) stringResource(R.string.tab_today) + comma() + date else shortDay(d.date) + comma() + date, textAlign = TextAlign.Center, style = quiet, color = Green.ON_TABS)
        Text(
            localNumber(d.ayahs) + "\u00A0" + stringResource(wordFor(d.ayahs, R.string.unit_ayah, R.string.unit_ayahs)), textAlign = TextAlign.Center, softWrap = false,
            style = type.displaySmall.copy(fontSize = 40.sp, fontWeight = FontWeight.SemiBold).snug(50.sp), color = Color.White,
        )
        Text(
            stringResource(
                R.string.daily_pages_minutes, localNumber(d.pages) + " " + stringResource(wordFor(d.pages, R.string.unit_page, R.string.unit_pages)),
                localNumber(d.minutes) + " " + stringResource(wordFor(d.minutes, R.string.unit_minute, R.string.unit_minutes)),
            ), textAlign = TextAlign.Center, style = quiet, color = Green.ON_TABS,
        )
    }
}

/** Seven days as arches, today last. All of the height above a letter can be touched. */
@Composable
private fun Days(week: List<DayFacts>, chosen: Int, bars: () -> Float, onChoose: (Int) -> Unit) {
    val most = week.maxOf { it.ayahs }.coerceAtLeast(1)
    val type = MaterialTheme.typography.bodySmall.copy(fontSize = 14.sp).snug(16.8.sp)
    // The numbers are left out where two of them would touch.
    val fit = with(LocalDensity.current) { (most.toString().length * 9).sp.toDp() } < DAY_WIDE.dp
    val room = numberRoom()
    Row(Modifier.selectableGroup()) {
        week.forEachIndexed { i, d ->
            val on = i == chosen
            val share = d.ayahs.toFloat() / most
            Column(
                Modifier.width(DAY_WIDE.dp).dayField(localDate(d.date) + ": " + readingText(d.ayahs, d.pages, d.minutes), on) { onChoose(i) }, horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier.fillMaxWidth().height((LOW + GROWS + room).dp).drawWithCache {
                        val high = LOW + GROWS * share
                        val shape = dayArch(size.width / density / 2, size.height / density, high)
                        val light = Brush.verticalGradient(Green.DAY_CHOSEN, size.height / density - high, size.height / density)
                        onDrawBehind {
                            scale(density, density, Offset.Zero) {
                                val foot = size.height / density
                                if (d.ayahs == 0) drawRoundRect(Green.DAY_NONE, Offset(size.width / density / 2 - BAR_WIDE / 2, foot - 5), Size(BAR_WIDE, 5f), CornerRadius(2.5f))
                                else scale(1f, bars(), Offset(0f, foot)) { if (on) drawPath(shape, light) else drawPath(shape, Green.DAY) }
                            }
                        }
                    },
                    Alignment.BottomCenter,
                ) {
                    if (d.ayahs > 0 && fit) Text(
                        localNumber(d.ayahs), Modifier.padding(bottom = (LOW + GROWS * share + 5).dp), softWrap = false, color = if (on) Palette.Glow else Green.ON_TABS, style = type.copy(fontWeight = FontWeight.SemiBold),
                    )
                }
                Text(
                    d.date.dayOfWeek.getDisplayName(TextStyle.NARROW_STANDALONE, LocalConfiguration.current.locales[0]), Modifier.padding(top = 7.dp, bottom = 4.dp), softWrap = false,
                    color = if (on) Palette.Glow else Green.DAY_LETTER, style = type.copy(fontWeight = if (on) FontWeight.Bold else FontWeight.Medium),
                )
            }
        }
    }
}

/** A day with a point like the arch above the page. */
private fun dayArch(middle: Float, feet: Float, high: Float) = Path().apply {
    val half = BAR_WIDE / 2
    val point = feet - high
    moveTo(middle - half, feet)
    lineTo(middle - half, point + 12)
    cubicTo(middle - half, point + 6, middle - 6, point + 4, middle, point)
    cubicTo(middle + 6, point + 4, middle + half, point + 6, middle + half, point + 12)
    lineTo(middle + half, feet)
    close()
}

/** One month. An empty day is simply empty: no red, no broken streak (C11). A touch on a day opens what was written down on it. */
@Composable
private fun MonthPart(app: DuljahApp, f: ProgressFacts) {
    val today = f.today
    var back by rememberSaveable(today) { mutableIntStateOf(0) }
    var open by rememberSaveable(today) { mutableStateOf<String?>(null) }
    val month = f.month.minusMonths(back.toLong())
    // The present month is there already; another one is read when it is asked for.
    val other by remember(month) { if (back == 0) flowOf(emptyList()) else dayFacts(app, f.index, month.atDay(1), month.atEndOfMonth()) }.collectAsStateWithLifecycle(emptyList())
    val days = (if (back == 0) f.monthDays else other).associateBy { it.date }
    val some = progressTones().pale
    PartTitle(stringResource(R.string.daily_month), stringResource(R.string.daily_30, localNumber(f.active30)), 12.dp)
    Column(Edge.padding(top = 12.dp).fillMaxWidth().glanceCard(cardTones().card).padding(top = 8.dp, bottom = 14.dp)) {
        MonthHead(month.month.getDisplayName(TextStyle.FULL_STANDALONE, LocalConfiguration.current.locales[0]) + " " + localNumber(month.year), before = back < MONTHS_BACK, after = back > 0) { back -= it }
        MonthGrid(month.atDay(1), month.lengthOfMonth(), 40.dp, 34.dp, 10.dp, some) { date ->
            val d = days[date] ?: DayFacts(date)
            val future = date > today
            DayView(
                localNumber(date.dayOfMonth),
                listOfNotNull(if (date == today) stringResource(R.string.tab_today) else null, localDate(date)).joinToString(comma()) + if (future) "" else ": " + daySaid(d),
                when (d.state) { DayState.COMPLETE -> DayLook.FULL; DayState.PARTIAL -> DayLook.PALE; DayState.PAUSED -> DayLook.EDGE; DayState.EMPTY -> DayLook.PLAIN },
                ring = date == today, strong = date == today, quiet = future, onOpen = if (future) null else ({ open = date.toString() }),
            )
        }
        val looks = listOf(DayLook.FULL to R.string.day_complete, DayLook.PALE to R.string.day_partial, DayLook.PLAIN to R.string.day_empty) +
            if (days.values.any { it.state == DayState.PAUSED }) listOf(DayLook.EDGE to R.string.paused) else emptyList()
        MonthLegend(*looks.toTypedArray(), some = some)
    }
    val day = open?.let { days[LocalDate.parse(it)] }
    if (day != null) DaySheet(day, f) { open = null }
}

/** Everything that was written down on a day. What was not is not named. */
@Composable
private fun DaySheet(d: DayFacts, f: ProgressFacts, onDismiss: () -> Unit) = DetailSheet(onDismiss) {
    Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = Space.inside).padding(bottom = 24.dp), Arrangement.spacedBy(10.dp)) {
        Text(localDate(d.date), Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall.copy(fontSize = 20.sp, fontWeight = FontWeight.SemiBold).snug())
        Quiet(stringResource(nameOf(d.state)))
        @Composable fun line(name: Int, text: String) = Column(Modifier.semantics(mergeDescendants = true) {}) {
            Text(stringResource(name), style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold).snug())
            Text(text, style = MaterialTheme.typography.bodyMedium)
        }
        if (d.ayahs > 0 || d.minutes > 0) line(R.string.tab_quran, readingText(d.ayahs, d.pages, d.minutes))
        if (d.prayers.isNotEmpty()) line(R.string.progress_prayer, Salah.PRAYERS.filter { it in d.prayers }.map { stringResource(prayerName(it)) }.joinToString(comma()))
        val amal = f.amal.filter { (d.amal[it.id] ?: 0) > 0 }
        if (amal.isNotEmpty()) line(R.string.tab_amal, amal.map { it.name + " " + localNumber(d.amal[it.id] ?: 0) }.joinToString(comma()))
    }
}

/** Everything so far. Milestones appear only once they are reached; nothing says what is missing. */
@Composable
private fun TotalPart(f: ProgressFacts) {
    val c = MaterialTheme.colorScheme
    PartTitle(stringResource(R.string.progress_total))
    Column(Edge.padding(top = 12.dp).fillMaxWidth().glanceCard(cardTones().card).padding(horizontal = 6.dp, vertical = 14.dp)) {
        val hours = f.seconds / 3600
        val all = listOf(
            localNumber(f.ayahs) to R.string.daily_ayahs,
            (if (hours > 0) stringResource(R.string.daily_hours, localNumber(hours)) else stringResource(R.string.daily_minutes, localNumber(f.seconds / 60))) to R.string.daily_time,
            localNumber(f.activeDays) to R.string.total_days,
        )
        val one = @Composable { (number, name): Pair<String, Int>, m: Modifier ->
            Column(m.padding(horizontal = 4.dp).semantics(mergeDescendants = true) {}, horizontalAlignment = Alignment.CenterHorizontally) {
                Text(number, softWrap = false, style = MaterialTheme.typography.headlineSmall.copy(fontSize = 22.sp, fontWeight = FontWeight.SemiBold).snug(27.5.sp), color = c.primary)
                Quiet(stringResource(name), align = TextAlign.Center)
            }
        }
        if (LocalDensity.current.fontScale > 1.3f) Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) { all.forEach { one(it, Modifier.fillMaxWidth()) } }
        else Row(Modifier.height(IntrinsicSize.Min)) {
            all.forEachIndexed { i, n ->
                if (i > 0) VerticalDivider(color = cardTones().track)
                one(n, Modifier.weight(1f))
            }
        }
        if (f.completed > 0) Quiet(stringResource(R.string.khatm_completed_count, localNumber(f.completed)), Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(top = 12.dp), align = TextAlign.Center)
        val milestone = listOf(6236, 3000, 1000, 500, 100).find { f.ayahs >= it }
        if (milestone != null) Quiet(stringResource(R.string.progress_milestone, localNumber(milestone)), Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(top = 8.dp), c.primary, TextAlign.Center)
    }
}

/** What has a page of its own and is not mixed with the goals. */
@Composable
private fun OwnPart(f: ProgressFacts, links: ProgressLinks) {
    val h = f.hijri
    PartTitle(stringResource(R.string.daily_own))
    Tiles(
        listOf(
            SmallTile(R.drawable.ic_prayer, stringResource(R.string.progress_prayer), if (f.prayersThisWeek > 0) stringResource(R.string.daily_salah_week, localNumber(f.prayersThisWeek)) else stringResource(R.string.salah_entry), links.salah),
            SmallTile(R.drawable.ic_sunrise, stringResource(R.string.daily_fasting), stringResource(R.string.daily_calendar), links.fasting),
            SmallTile(R.drawable.ic_calendar, stringResource(R.string.daily_hijri), if (h == null) stringResource(R.string.daily_calendar) else localNumber(h.day) + " " + hijriMonthName(h.month), links.calendar),
        ), Edge.padding(top = 12.dp), cardTones().card, 112.dp,
    )
}

@Composable
private fun AmalPart(f: ProgressFacts) {
    val c = MaterialTheme.colorScheme
    val tones = cardTones()
    PartTitle(stringResource(R.string.tab_amal), stringResource(R.string.daily_last_7))
    val large = LocalDensity.current.fontScale > 1.3f
    val days = if (large) Modifier.fillMaxWidth() else Modifier.width(172.dp)
    Column(Edge.padding(top = 12.dp).fillMaxWidth().glanceCard(tones.card).padding(start = 16.dp, end = 14.dp, top = 12.dp, bottom = 6.dp)) {
        Row(days.align(Alignment.End).clearAndSetSemantics {}) { f.week.forEachIndexed { i, d -> DayLetter(d.date, i == 6, false, c.primary, Modifier.weight(1f)) } }
        f.amal.forEachIndexed { n, a ->
            if (n > 0) HorizontalDivider(color = tones.track)
            val done = f.week.map { (it.amal[a.id] ?: 0) >= a.dailyTarget }
            val said = a.name + ": " + stringResource(R.string.progress_amal_days, localNumber(done.count { it }))
            val name = @Composable { m: Modifier -> Text(a.name, m, style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp, fontWeight = FontWeight.Medium).snug()) }
            val dots = @Composable {
                Spacer(
                    days.height(16.dp).drawBehind {
                        done.forEachIndexed { i, on ->
                            val at = size.width / 7 * (i + .5f)
                            drawCircle(if (on) c.primary else tones.track, 8.dp.toPx(), Offset(if (layoutDirection == LayoutDirection.Rtl) size.width - at else at, size.height / 2))
                        }
                    },
                )
            }
            val row = Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(vertical = 6.dp).clearAndSetSemantics { contentDescription = said }
            if (large) Column(row, Arrangement.spacedBy(8.dp)) { name(Modifier); dots() }
            else Row(row, Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { name(Modifier.weight(1f)); dots() }
        }
    }
}

/** The user's own answers to "Why are you opening this?", without any comment on them. */
@Composable
private fun ReasonsPart(reasons: Map<OpenReason, Int>) {
    val tones = cardTones()
    val most = reasons.values.max().coerceAtLeast(1)
    val ink = progressTones().reasons
    PartTitle(stringResource(R.string.daily_reasons), stringResource(R.string.daily_last_30))
    Column(Edge.padding(top = 12.dp).fillMaxWidth().glanceCard(tones.card).padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 12.dp)) {
        reasons.entries.sortedBy { it.key }.forEach { (reason, n) ->
            Column(Modifier.fillMaxWidth().padding(vertical = 8.dp).semantics(mergeDescendants = true) {}) {
                FlowRow(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, itemVerticalAlignment = Alignment.CenterVertically) {
                    Text(reasonText(reason), Modifier.padding(end = 12.dp), style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp).snug())
                    Quiet(localNumber(n) + " " + stringResource(wordFor(n, R.string.unit_time, R.string.unit_times)))
                }
                Spacer(
                    Modifier.padding(top = 6.dp).fillMaxWidth().height(6.dp).drawBehind {
                        val round = CornerRadius(3.dp.toPx())
                        val wide = size.width * n / most
                        drawRoundRect(tones.track, cornerRadius = round)
                        drawRoundRect(ink, Offset(if (layoutDirection == LayoutDirection.Rtl) size.width - wide else 0f, 0f), Size(wide, size.height), round)
                    },
                )
            }
        }
    }
}

internal fun nameOf(s: DayState): Int = when (s) {
    DayState.COMPLETE -> R.string.day_complete
    DayState.PARTIAL -> R.string.day_partial
    DayState.EMPTY -> R.string.day_empty
    DayState.PAUSED -> R.string.paused
}
