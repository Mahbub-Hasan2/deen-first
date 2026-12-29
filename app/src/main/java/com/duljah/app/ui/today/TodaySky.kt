// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app.ui.today

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.duljah.app.R
import com.duljah.app.data.PrayerChoices
import com.duljah.app.domain.DayPart
import com.duljah.app.domain.Hijri
import com.duljah.app.domain.Prayer
import com.duljah.app.domain.PrayerState
import com.duljah.app.domain.PrayerTimes
import com.duljah.app.domain.Salah
import com.duljah.app.domain.nextPrayer
import com.duljah.app.ui.components.IconAction
import com.duljah.app.ui.components.SHEET_CORNER
import com.duljah.app.ui.hijriDay
import com.duljah.app.ui.hijriText
import com.duljah.app.ui.localDay
import com.duljah.app.ui.localTime
import com.duljah.app.ui.prayer.clockDiffers
import com.duljah.app.ui.prayer.leftText
import com.duljah.app.ui.prayer.nameOf
import com.duljah.app.ui.prayer.rememberByNow
import com.duljah.app.ui.prayer.rememberNow
import com.duljah.app.ui.shortTime
import com.duljah.app.ui.theme.Palette
import com.duljah.app.ui.theme.Space
import com.duljah.app.ui.theme.skyOf
import com.duljah.app.ui.theme.snug
import java.time.LocalDate
import java.time.ZoneId

/** Quiet words on the sky. Each value is measured where it is used, in ColorContrastTest. */
internal const val DATES_ALPHA = .82f
internal const val NEXT_ALPHA = .94f
internal const val METHOD_ALPHA = .8f

// Places of the drawing, in dp from the top: 360 wide, 438 high.
private const val STATUS = 36f
private const val HEAD = 40f
private const val ARCH_POINT = 92f
private const val WORDS = 157f
private const val WORDS_HIGH = 118f
private const val MARKS = 304f
private const val METHOD_HIGH = 32f

/** How far the field of the method reaches onto the sheet. */
private const val METHOD_OVER = 16f

/** The sheet begins above the end of this part, so that its heading keeps the distance of the drawing. */
internal const val SHEET_SHOWN = 11f

/** On a low screen the arch stands beside the greeting instead of below it. */
private const val LOW_SCREEN = 480

@Composable
fun rememberDayPart(choices: PrayerChoices?): DayPart = rememberByNow(choices) { now ->
    val here = now.atZone(choices?.zone ?: ZoneId.systemDefault())
    val times = choices?.toSettings()?.let { PrayerTimes.on(here.toLocalDate(), it) }
    times?.let { DayPart.at(now, it) } ?: DayPart.at(here.hour)
}

/**
 * The top of Today: the sky of this hour with the next prayer in an arch of light and the five prayers of [day] on the hills below it.
 * [day] is the day whose prayers are prayed now; between midnight and Fajr it is still the one before, and so are the times and the marks.
 * The sheet of the page lies over its end. The sky grows with its words, so nothing overlaps with large letters.
 */
@Composable
internal fun TodaySky(date: LocalDate, hijri: Hijri?, day: LocalDate, choices: PrayerChoices?, marks: DayMarks?, links: TodayLinks) {
    // The light comes once, when the page is first seen; a preview shows it as it is afterwards.
    val still = LocalInspectionMode.current
    var seen by rememberSaveable { mutableStateOf(still) }
    LaunchedEffect(Unit) { seen = true }
    val lit = animateFloatAsState(if (seen) 1f else 0f, tween(900, easing = FastOutSlowInEasing), label = "light")

    val plan = remember { mutableStateOf<SkyPlan?>(null) }
    val placed = choices?.toSettings() != null
    val part = rememberDayPart(choices)
    val status = WindowInsets.statusBars
    val low = LocalConfiguration.current.screenHeightDp < LOW_SCREEN
    Layout(
        contents = listOf(
            { SkyGround(if (placed) part else null, hijri?.day, plan, lit) },
            { SkyHead(date, hijri, links) },
            { if (choices != null) InArch(choices, placed, links.prayer) },
            { if (choices != null && placed) FivePrayers(day, choices, marks, skyOf(part).hillFoot, lit, links.prayer) },
            { if (choices != null && placed) BelowPrayers(day, choices, part == DayPart.DAWN, marks != null, links.prayer) },
        ),
        Modifier.fillMaxWidth(),
    ) { (ground, head, arch, five, below), c ->
        val wide = c.maxWidth
        val content = minOf(wide, Space.maxWidth.roundToPx())
        fun dp(px: Int) = px.toDp().value
        val top = (status.getTop(this) / density - STATUS).coerceAtLeast(0f)
        val h = head.first().measure(Constraints(maxWidth = content))
        // Beside the arch on a low screen, above it on all others; a higher greeting moves the arch down.
        val down = top + if (low) -50f else (HEAD + dp(h.height) - ARCH_POINT + 3f).coerceAtLeast(0f)
        val words = arch.firstOrNull()?.measure(Constraints(maxWidth = 232.dp.roundToPx()))
        val longer = words?.let { (dp(it.height) - WORDS_HIGH).coerceAtLeast(0f) } ?: 0f
        val moved = down + longer
        val prayers = five.firstOrNull()?.measure(Constraints(maxWidth = content))
        val method = below.firstOrNull()?.measure(Constraints(maxWidth = content))
        val belowAt = MARKS + moved + (prayers?.let { dp(it.height) } ?: if (choices == null) 78f else 16f)
        val sheet = belowAt + (method?.let { dp(it.height) - METHOD_OVER } ?: METHOD_HIGH)
        val newPlan = SkyPlan(down, longer, sheet)
        if (plan.value != newPlan) plan.value = newPlan
        val high = (sheet + SHEET_SHOWN).dp.roundToPx()
        val g = ground.first().measure(Constraints.fixed(wide, (sheet + SHEET_CORNER).dp.roundToPx()))
        layout(wide, high) {
            fun middle(width: Int) = (wide - width) / 2
            g.place(0, 0)
            h.place(middle(h.width), (HEAD + top).dp.roundToPx())
            words?.let { it.place(middle(it.width), (WORDS + down).dp.roundToPx()) }
            method?.let { it.place(middle(it.width), belowAt.dp.roundToPx()) }
            prayers?.let { it.place(middle(it.width), (MARKS + moved).dp.roundToPx()) }
        }
    }
}

/** The drawing, in a layer of its own: neither a new minute nor scrolling draws it again. */
@Composable
private fun SkyGround(part: DayPart?, hijriDay: Int?, plan: State<SkyPlan?>, lit: State<Float>) {
    val page = MaterialTheme.colorScheme.background
    Spacer(
        Modifier.graphicsLayer().drawWithCache {
            val art = plan.value?.let { SkyArt(size, density, part, hijriDay, it, page) }
            onDrawBehind { art?.draw(this, lit.value) }
        },
    )
}

/**
 * What lies behind the phone's clock while the sky moves up under it: the colour the sky has there, fading out just below.
 * At rest it is not there. It is only painted again while scrolling; neither the sky nor the page is built again.
 */
@Composable
internal fun ClockGround(list: LazyListState, choices: PrayerChoices?) {
    val part = rememberDayPart(choices)
    val color = skyOf(if (choices?.toSettings() != null) part else null).sky[0]
    val status = WindowInsets.statusBars
    val fade = remember(color) { Brush.verticalGradient(listOf(color, color.copy(alpha = 0f)), 0f, 1f) }
    Spacer(
        Modifier.fillMaxWidth().height(with(LocalDensity.current) { status.getTop(this).toDp() } + CLOCK_FADE.dp).graphicsLayer().drawBehind {
            val sky = list.layoutInfo.visibleItemsInfo.firstOrNull()?.takeIf { it.index == 0 } ?: return@drawBehind
            val there = clockGround(-sky.offset / density)
            if (there == 0f) return@drawBehind
            val clock = size.height - CLOCK_FADE.dp.toPx()
            // The sheet is never darkened.
            val sheet = sky.offset + sky.size - SHEET_SHOWN.dp.toPx()
            drawRect(color, size = Size(size.width, minOf(clock, sheet).coerceAtLeast(0f)), alpha = there)
            clipRect(bottom = sheet.coerceAtLeast(0f)) {
                translate(top = clock) { scale(1f, CLOCK_FADE.dp.toPx(), Offset.Zero) { drawRect(fade, size = Size(size.width, 1f), alpha = there) } }
            }
        },
    )
}

/** How high the colour behind the clock fades out, in dp. */
internal const val CLOCK_FADE = 18f

/** How much of it is there when the page has moved by [dp]: all of it before the first word comes near the clock. */
internal fun clockGround(dp: Float): Float = (dp / 4f).coerceIn(0f, 1f)

/** The greeting with both dates, and the ways to the Qibla and to the settings. The year of the Hijri date is only said, not shown. */
@Composable
private fun SkyHead(date: LocalDate, hijri: Hijri?, links: TodayLinks) = Row(Modifier.fillMaxWidth().padding(start = Space.edge - 8.dp, end = 8.dp)) {
    val greeting = stringResource(R.string.greeting)
    val said = listOfNotNull(greeting, localDay(date), hijri?.let { hijriText(it) }).joinToString(", ")
    Column(
        Modifier.weight(1f).clip(MaterialTheme.shapes.small).clickable(onClickLabel = stringResource(R.string.calendar_title), role = Role.Button, onClick = links.calendar)
            .semantics { contentDescription = said }.heightIn(min = 48.dp).padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        Text(greeting, style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp).snug(22.5.sp), fontWeight = FontWeight.SemiBold, color = Color.White)
        Text(listOfNotNull(localDay(date), hijri?.let { hijriDay(it) }).joinToString(", "), style = MaterialTheme.typography.bodySmall.snug(), color = Color.White.copy(alpha = DATES_ALPHA))
    }
    IconAction(R.drawable.ic_qibla, stringResource(R.string.qibla_title), links.qibla, tint = Color.White)
    IconAction(R.drawable.ic_settings, stringResource(R.string.settings), links.settings, tint = Color.White)
}

/** The words in the arch: the next prayer, its time and the time left; without a place the one step that is missing. */
@Composable
private fun InArch(choices: PrayerChoices, placed: Boolean, onPrayer: () -> Unit) {
    val now = rememberNow()
    val zone = choices.zone
    val settings = remember(choices) { choices.toSettings() }
    val next = settings?.let { nextPrayer(now, zone, it) }
    val t = MaterialTheme.typography
    if (next != null) Column(
        Modifier.clip(MaterialTheme.shapes.large).clickable(role = Role.Button, onClickLabel = stringResource(R.string.today_timetable), onClick = onPrayer).padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val at = next.second.atZone(zone)
        val tomorrow = at.toLocalDate() != now.atZone(zone).toLocalDate()
        // Near the point the arch is narrow.
        Text(
            stringResource(if (tomorrow) R.string.today_next_tomorrow else R.string.today_next_prayer), Modifier.widthIn(max = 180.dp),
            style = t.bodySmall.snug(), color = Color.White.copy(alpha = NEXT_ALPHA), textAlign = TextAlign.Center,
        )
        // A long name never breaks: it becomes a little smaller instead.
        val name = t.displaySmall.copy(fontSize = 46.sp).snug(52.5.sp)
        Text(stringResource(nameOf(next.first)), style = name, color = Color.White, maxLines = 1, softWrap = false, autoSize = TextAutoSize.StepBased(20.sp, name.fontSize, 1.sp))
        Text(localTime(at.toLocalTime()), style = t.titleMedium.snug(21.5.sp), color = Color.White, textAlign = TextAlign.Center)
        Text(leftText(now, next.second), Modifier.padding(top = 3.dp), style = t.titleMedium.copy(fontSize = 16.sp).snug(), fontWeight = FontWeight.SemiBold, color = Palette.Glow, textAlign = TextAlign.Center)
    } else Column(horizontalAlignment = Alignment.CenterHorizontally) {
        // It stands where sun and moon do, and takes no room below.
        if (!placed) Icon(
            painterResource(R.drawable.ic_place), null, Modifier.layout { m, _ -> m.measure(Constraints.fixed(30.dp.roundToPx(), 30.dp.roundToPx())).let { layout(it.width, 0) { it.place(0, -43.dp.roundToPx()) } } },
            tint = Palette.Glow,
        )
        Text(stringResource(R.string.prayer_title), Modifier.padding(top = 4.dp), style = t.headlineSmall.copy(fontSize = 24.sp).snug(), color = Color.White, textAlign = TextAlign.Center)
        Button(
            onPrayer, Modifier.padding(top = 12.dp).heightIn(min = 48.dp), shape = RoundedCornerShape(24.dp), contentPadding = PaddingValues(horizontal = 24.dp),
            colors = ButtonDefaults.buttonColors(Color.White, Palette.Emerald),
        ) { Text(stringResource(if (placed) R.string.today_timetable else R.string.prayer_set_place), style = t.labelLarge, textAlign = TextAlign.Center) }
    }
}

/** The five prayers of [day] with their marks and times. */
@Composable
private fun FivePrayers(day: LocalDate, choices: PrayerChoices, marks: DayMarks?, ground: Color, lit: State<Float>, onPrayer: () -> Unit) {
    val now = rememberNow()
    val settings = remember(choices) { choices.toSettings() }
    val times = remember(settings, day) { settings?.let { PrayerTimes.on(day, it) } }
    val before = now.atZone(choices.zone).toLocalDate() != day
    val states = remember(times, now) { times?.let { PrayerState.of(now, it) }.orEmpty() }
    val stations = Salah.PRAYERS.map { p ->
        val clock = times?.get(p)?.atZone(choices.zone)?.toLocalTime()
        val name = stringResource(nameOf(p))
        // Between midnight and Fajr every mark is one of yesterday, and is called so.
        val whose = if (before && marks != null) stringResource(R.string.day_yesterday) else null
        val state = when (states[p]) {
            PrayerState.PASSED -> stringResource(R.string.prayer_passed)
            PrayerState.NOW -> stringResource(R.string.prayer_now)
            PrayerState.NEXT -> stringResource(R.string.prayer_next_state)
            else -> null
        }
        Station(p, name, clock?.let { shortTime(it) }, listOfNotNull(listOfNotNull(name, clock?.let { localTime(it) }).joinToString(" "), whose, state).joinToString(", "), states[p])
    }
    val way = times?.let { t -> DayPart.wayOf(now, Salah.PRAYERS.map { t.getValue(it) }) }
    PrayerRow(stations, marks, way, ground, lit, onPrayer)
}

/** The place, and that the times are calculated; how, stands on the page it opens. While the time of Fajr lasts it begins with the sunrise, which ends it. */
@Composable
private fun BelowPrayers(day: LocalDate, c: PrayerChoices, dawn: Boolean, marked: Boolean, onPrayer: () -> Unit) = Column(horizontalAlignment = Alignment.CenterHorizontally) {
    val quiet = Color.White.copy(alpha = METHOD_ALPHA)
    val style = MaterialTheme.typography.bodySmall.snug(17.sp)
    val sunrise = remember(c, day, dawn) { if (dawn) c.toSettings()?.let { PrayerTimes.on(day, it) }?.get(Prayer.SUNRISE)?.atZone(c.zone)?.toLocalTime() else null }
    val method = c.placeName?.let { stringResource(R.string.today_place_calculated, it) } ?: stringResource(R.string.today_calculated, stringResource(nameOf(c.method)))
    // Between midnight and Fajr the marks are still those of yesterday. The whole sentence stands on the page of the prayers.
    val before = rememberByNow(c, day) { it.atZone(c.zone).toLocalDate() != day }
    Column(
        // Its field reaches a little onto the sheet, so that it is high enough for a finger.
        Modifier.clip(MaterialTheme.shapes.small).clickable(role = Role.Button, onClickLabel = stringResource(R.string.today_timetable), onClick = onPrayer)
            .heightIn(min = 48.dp).padding(horizontal = 12.dp).padding(top = 3.dp, bottom = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                when {
                    sunrise != null -> stringResource(R.string.today_sunrise_first, shortTime(sunrise), method)
                    marked && before -> stringResource(R.string.today_yesterday_first, method)
                    else -> method
                },
                Modifier.weight(1f, fill = false), style = style, color = quiet, textAlign = TextAlign.Center,
            )
            Icon(painterResource(R.drawable.ic_forward), null, Modifier.padding(start = 2.dp).size(16.dp), tint = CHEVRON)
        }
        if (clockDiffers(c)) Text(stringResource(R.string.prayer_there), Modifier.padding(top = 6.dp), style = style, color = quiet, textAlign = TextAlign.Center)
    }
}

private val CHEVRON = Color(0xFFC9DED5)
