// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.today

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.deenfirst.R
import app.deenfirst.data.PrayerChoices
import app.deenfirst.domain.DayPart
import app.deenfirst.domain.Prayer
import app.deenfirst.domain.PrayerState
import app.deenfirst.domain.PrayerTimes
import app.deenfirst.domain.Salah
import app.deenfirst.domain.SalahMark
import app.deenfirst.domain.SalahState
import app.deenfirst.domain.nextPrayer
import app.deenfirst.ui.components.DoorWay
import app.deenfirst.ui.components.IconAction
import app.deenfirst.ui.components.SkyDoor
import app.deenfirst.ui.localDay
import app.deenfirst.ui.localTime
import app.deenfirst.ui.prayer.OtherClockNote
import app.deenfirst.ui.prayer.leftText
import app.deenfirst.ui.prayer.nameOf
import app.deenfirst.ui.prayer.rememberNow
import app.deenfirst.ui.salah.markText
import app.deenfirst.ui.shortTime
import app.deenfirst.ui.theme.Palette
import app.deenfirst.ui.theme.Space
import app.deenfirst.ui.theme.snug
import app.deenfirst.ui.theme.tight
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** What has passed steps back on a deep panel, and is still readable there; checked in ColorContrastTest. */
internal const val PASSED_ALPHA = 0.85f

/** How far the words on the light below the door move towards the strong colour of the text when all of the light is there. */
internal const val ON_LIGHT = 0.8f

@Composable
fun rememberDayPart(choices: PrayerChoices?): DayPart {
    val here = rememberNow().atZone(choices?.zone ?: ZoneId.systemDefault())
    val times = remember(choices, here.toLocalDate()) { choices?.toSettings()?.let { PrayerTimes.on(here.toLocalDate(), it) } }
    return times?.let { DayPart.at(here.toInstant(), it) } ?: DayPart.at(here.hour)
}

/** The greeting with both dates, on the page itself, with the ways to the Qibla and to the settings. */
@Composable
internal fun TodayHeader(date: LocalDate, hijri: String?, onCalendar: () -> Unit, onQibla: () -> Unit, onSettings: () -> Unit) = Row(
    Modifier.statusBarsPadding().widthIn(max = Space.maxWidth).fillMaxWidth().padding(start = Space.edge, end = 8.dp, top = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    Column(
        Modifier.weight(1f).clip(MaterialTheme.shapes.small).clickable(onClickLabel = stringResource(R.string.calendar_title), role = Role.Button, onClick = onCalendar)
            .heightIn(min = 48.dp),
    ) {
        Text(stringResource(R.string.greeting), style = MaterialTheme.typography.titleMedium.snug(), fontWeight = FontWeight.SemiBold)
        Text(listOfNotNull(localDay(date), hijri).joinToString(", "), style = MaterialTheme.typography.bodySmall.snug(), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    IconAction(R.drawable.ic_qibla, stringResource(R.string.qibla_title), onQibla)
    IconAction(R.drawable.ic_settings, stringResource(R.string.settings), onSettings)
}

/** The five marks: what the user recorded, and what touching one does. Null where Today shows the times only. */
internal class DoorMarks(val of: Map<Prayer, SalahMark>, val touch: (Prayer) -> Unit, val more: (Prayer) -> Unit)

/** One prayer as it stands at the door. */
private class Station(val prayer: Prayer, val name: String, val clock: String?, val said: String, val now: Boolean, val next: Boolean)

/**
 * The living door on Today: the next prayer inside, the five prayers of [day] around it. [day] is the day whose prayers are prayed now;
 * between midnight and Fajr it is still the one before, and so are the times and the marks.
 * On a low or narrow screen and with large letters the prayers stand below the door, so that nothing overlaps.
 */
@Composable
internal fun TodayDoor(day: LocalDate, choices: PrayerChoices, share: Float, hijriDay: Int?, marks: DoorMarks?, onPrayer: () -> Unit) {
    val now = rememberNow()
    val zone = choices.zone
    val settings = remember(choices) { choices.toSettings() }
    val next = settings?.let { nextPrayer(now, zone, it) }
    val times = remember(settings, day) { settings?.let { PrayerTimes.on(day, it) } }
    val states = remember(times, now) { times?.let { PrayerState.of(now, it) }.orEmpty() }
    val scale = LocalDensity.current.fontScale
    val roomy = LocalConfiguration.current.let { it.screenHeightDp >= 700 && it.screenWidthDp >= 350 } && scale <= 1.3f

    val stations = Salah.PRAYERS.map { p ->
        val clock = times?.get(p)?.atZone(zone)?.toLocalTime()
        val name = stringResource(nameOf(p))
        val state = when (states[p]) {
            PrayerState.PASSED -> stringResource(R.string.prayer_passed)
            PrayerState.NOW -> stringResource(R.string.prayer_now)
            PrayerState.NEXT -> stringResource(R.string.prayer_next_state)
            else -> null
        }
        Station(
            p, name, clock?.let { shortTime(it) }, listOfNotNull(listOfNotNull(name, clock?.let { localTime(it) }).joinToString(" "), state).joinToString(", "),
            states[p] == PrayerState.NOW, states[p] == PrayerState.NEXT,
        )
    }
    val at = times?.let { t -> Salah.PRAYERS.map { t.getValue(it) } }
    val sunrise = times?.get(Prayer.SUNRISE)
    val sunriseAt = if (at != null && sunrise != null) DayPart.onDoor(DayPart.wayOf(sunrise, at)) else null

    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        SkyDoor(if (settings == null) null else rememberDayPart(choices), share, way = at?.let { DayPart.onDoor(DayPart.wayOf(now, it)) }, sunrise = sunriseAt, hijriDay = hijriDay) {
            // The places of the drawing, which is 390 wide on every screen.
            Box(Modifier.requiredWidth(390.dp).fillMaxSize()) {
                InDoor(next, now, zone, settings != null, scale, onPrayer)
                if (roomy) {
                    if (sunrise != null && sunriseAt != null) SunriseMark(sunriseAt, shortTime(sunrise.atZone(zone).toLocalTime()))
                    PLACES.zip(stations).forEach { (place, s) -> DoorMark(place, s, marks, onPrayer) }
                }
            }
        }
        if (next != null) MethodLine(choices, share, onPrayer)
        OtherClockNote(choices, short = true)
        if (!roomy) TimesBelow(stations, marks, sunrise?.let { shortTime(it.atZone(zone).toLocalTime()) }, if (scale > 1.3f) next?.let { leftText(now, it.second) }.orEmpty() else null, onPrayer)
        // Between midnight and Fajr the marks are still those of the evening before.
        if (marks != null && day != now.atZone(zone).toLocalDate()) Text(
            stringResource(R.string.salah_before_fajr), Modifier.widthIn(max = Space.maxWidth).padding(horizontal = Space.edge).padding(bottom = 12.dp),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
        )
    }
}

/** The words in the door: the next prayer, its time and the time left; without a place the one step that is missing. */
@Composable
private fun BoxScope.InDoor(next: Pair<Prayer, Instant>?, now: Instant, zone: ZoneId, placed: Boolean, scale: Float, onPrayer: () -> Unit) {
    // The door does not grow with the letters. Very large ones are found below it, at their full size.
    val density = LocalDensity.current
    val inside = Density(density.density, scale.coerceAtMost(1.15f))
    val t = MaterialTheme.typography
    CompositionLocalProvider(LocalDensity provides inside) {
        val open = Modifier.offset(97.dp, 112.dp).size(196.dp, 198.dp).clip(MaterialTheme.shapes.large)
        if (next != null) Column(
            open.clickable(role = Role.Button, onClick = onPrayer).padding(top = if (scale > 1f) 0.dp else 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Line(stringResource(R.string.today_next_prayer), t.bodyMedium.snug(), Color.White)
            Line(stringResource(nameOf(next.first)), t.displaySmall.snug(52.sp), Color.White)
            Line(localTime(next.second.atZone(zone).toLocalTime()), t.titleLarge.copy(fontSize = 19.sp).snug(), Color.White)
            Line(leftText(now, next.second), t.titleLarge.copy(fontSize = 18.sp).snug(), Palette.Glow, Modifier.padding(top = 8.dp))
        } else Column(open.padding(top = 16.dp), Arrangement.spacedBy(4.dp), Alignment.CenterHorizontally) {
            Icon(painterResource(if (placed) R.drawable.ic_clock else R.drawable.ic_place), null, Modifier.padding(bottom = 6.dp).size(28.dp), tint = Palette.Glow)
            Line(stringResource(R.string.prayer_title), t.headlineSmall.copy(fontSize = 24.sp).snug(), Color.White)
            Button(
                onPrayer, Modifier.padding(top = 6.dp).heightIn(min = 48.dp), contentPadding = PaddingValues(horizontal = 20.dp),
                colors = ButtonDefaults.buttonColors(Color.White, Palette.Emerald),
            ) { Text(stringResource(if (placed) R.string.today_timetable else R.string.prayer_set_place), style = t.labelLarge, textAlign = TextAlign.Center) }
        }
    }
}

/** One line that never breaks: a long name in another language becomes a little smaller instead. */
@Composable
private fun Line(text: String, style: TextStyle, color: Color, modifier: Modifier = Modifier) =
    Text(text, modifier, style = style, color = color, maxLines = 1, softWrap = false, autoSize = TextAutoSize.StepBased(12.sp, style.fontSize, 1.sp))

/** Where a mark stands: its field of 100 x 56 with the ring at the frame of the door, and on which side of the ring the name is. */
private class Place(val x: Dp, val y: Dp, val name: Side)
private enum class Side { BEFORE, ABOVE, AFTER }

private val PLACES = listOf(
    Place((-3).dp, 214.dp, Side.BEFORE), Place(30.4.dp, 62.5.dp, Side.BEFORE), Place(145.dp, 11.dp, Side.ABOVE),
    Place(259.6.dp, 62.5.dp, Side.AFTER), Place(293.dp, 214.dp, Side.AFTER),
)

@Composable
private fun DoorMark(place: Place, s: Station, marks: DoorMarks?, onPrayer: () -> Unit) {
    val field = Modifier.offset(place.x, place.y).size(100.dp, 56.dp).clip(MaterialTheme.shapes.medium).station(s, marks, onPrayer)
    val c = MaterialTheme.colorScheme
    val style = MaterialTheme.typography.bodySmall.snug(17.5.sp)
    val name = @Composable { Text(s.name, style = style, fontWeight = if (s.now) FontWeight.Bold else FontWeight.Medium, color = c.onSurface, maxLines = 1, softWrap = false) }
    val clock = @Composable { if (s.clock != null) Text(s.clock, style = style, color = c.onSurfaceVariant, maxLines = 1, softWrap = false) }
    val ring = @Composable { DoorRing(marks?.of?.get(s.prayer)?.state, marks == null, s.now) }
    when (place.name) {
        Side.ABOVE -> Column(field, Arrangement.spacedBy(2.dp, Alignment.Bottom), Alignment.CenterHorizontally) {
            Row(Modifier.weight(1f).wrapContentHeight(Alignment.Bottom), Arrangement.spacedBy(5.dp)) { name(); clock() }
            ring()
        }
        Side.BEFORE -> Row(field, Arrangement.spacedBy(4.dp, Alignment.End), Alignment.CenterVertically) {
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) { name(); clock() }
            ring()
        }
        Side.AFTER -> Row(field, Arrangement.spacedBy(4.dp), Alignment.CenterVertically) {
            ring()
            Column(Modifier.weight(1f)) { name(); clock() }
        }
    }
}

/** What TalkBack says about one prayer, and what touching it does: mark it, or open the prayer times where nothing is marked here. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Modifier.station(s: Station, marks: DoorMarks?, onPrayer: () -> Unit): Modifier {
    if (marks == null) return clickable(onClick = onPrayer).clearAndSetSemantics { contentDescription = s.said; role = Role.Button; onClick { onPrayer(); true } }
    val mark = marks.of[s.prayer]
    val state = markText(mark)
    val action = stringResource(if (mark == null) R.string.salah_mark else R.string.salah_change)
    val change = stringResource(R.string.salah_change)
    return combinedClickable(onLongClick = { marks.more(s.prayer) }) { marks.touch(s.prayer) }.clearAndSetSemantics {
        contentDescription = s.said
        stateDescription = state
        role = Role.Button
        onClick(action) { marks.touch(s.prayer); true }
        onLongClick(change) { marks.more(s.prayer); true }
    }
}

/**
 * The ring on the frame. Open: nothing is written. Filled with a tick: the user marked it as prayed; pale with a tick: prayed late.
 * The prayer whose time it is has a thicker ring. A [dot] says only where the prayer stands and nothing about it.
 */
@Composable
internal fun DoorRing(state: SalahState?, dot: Boolean, now: Boolean, modifier: Modifier = Modifier) {
    val c = MaterialTheme.colorScheme
    val tick = remember { Path().apply { moveTo(12f, 17.3f); lineTo(15.5f, 20.8f); lineTo(22f, 13.5f) } }
    Canvas(modifier.size(34.dp)) {
        scale(density, density, Offset.Zero) {
            val middle = Offset(17f, 17f)
            if (dot) {
                drawCircle(c.background, 9f, middle)
                drawCircle(if (now) c.primary else c.outline, if (now) 6f else 4.5f, middle)
                return@scale
            }
            drawCircle(c.background, 17f, middle)
            val full = state != null && state != SalahState.LATE
            drawCircle(if (full) c.primary else if (state != null) c.surfaceContainerLow else c.background, 12.5f, middle)
            drawCircle(if (state != null || now) c.primary else c.outline, 12.5f, middle, style = Stroke(if (now && !full) 3f else 1.8f))
            if (state != null) drawPath(tick, if (full) c.onPrimary else c.primary, style = Stroke(2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

/** Sunrise beside its stroke on the frame. It is no prayer, so it has no mark. Close to Fajr it stays above the name of Fajr. */
@Composable
private fun BoxScope.SunriseMark(share: Float, clock: String) {
    val y = remember(share) { DoorWay().at(share).y.coerceAtMost(210f) }
    val said = stringResource(R.string.prayer_sunrise) + " " + clock
    Row(
        Modifier.offset(0.dp, (y - 10).dp).size(68.dp, 20.dp).clearAndSetSemantics { contentDescription = said },
        Arrangement.spacedBy(3.dp, Alignment.End), Alignment.CenterVertically,
    ) {
        Icon(painterResource(R.drawable.ic_today), null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.tertiary)
        Text(clock, style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp).snug(), color = MaterialTheme.colorScheme.tertiary, maxLines = 1, softWrap = false)
    }
}

/** The place, and that the times are calculated and how. It stands on the light, so it grows darker (or lighter) with it. */
@Composable
private fun MethodLine(c: PrayerChoices, share: Float, onPrayer: () -> Unit) {
    val method = stringResource(nameOf(c.method))
    val ink = MaterialTheme.colorScheme.let { lerp(it.onSurfaceVariant, it.onSurface, ON_LIGHT * share) }
    Row(
        // It lies on the light: a little over the edge of the door, and the goals come a little over its own.
        Modifier.layout { m, c ->
            val line = m.measure(c)
            layout(line.width, (line.height - 14.dp.roundToPx()).coerceAtLeast(0)) { line.place(0, -6.dp.roundToPx()) }
        }.widthIn(max = Space.maxWidth).fillMaxWidth().clickable(role = Role.Button, onClickLabel = stringResource(R.string.today_timetable), onClick = onPrayer)
            .heightIn(min = 48.dp).padding(horizontal = Space.edge),
        Arrangement.Center, Alignment.CenterVertically,
    ) {
        Text(
            c.placeName?.let { stringResource(R.string.today_place_calculated, it, method) } ?: stringResource(R.string.today_calculated, method),
            Modifier.weight(1f, fill = false), style = MaterialTheme.typography.bodySmall, color = ink, textAlign = TextAlign.Center,
        )
        Icon(painterResource(R.drawable.ic_forward), null, Modifier.padding(start = 2.dp).size(18.dp), tint = ink)
    }
}

/** The same five prayers where there is no room around the door: beside each other, or as rows with large letters, where [left] says how long it is until the next one. */
@Composable
private fun TimesBelow(stations: List<Station>, marks: DoorMarks?, sunrise: String?, left: String?, onPrayer: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Column(Modifier.widthIn(max = Space.maxWidth).fillMaxWidth().padding(horizontal = 8.dp).padding(bottom = 14.dp)) {
        if (left != null) stations.forEachIndexed { i, s ->
            Row(
                Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).station(s, marks, onPrayer).heightIn(min = 56.dp).padding(horizontal = 12.dp),
                Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
            ) {
                DoorRing(marks?.of?.get(s.prayer)?.state, marks == null, s.now)
                val weight = if (s.now) FontWeight.Bold else FontWeight.Medium
                Column(Modifier.weight(1f), tight()) {
                    Text(s.name, style = MaterialTheme.typography.bodyLarge, fontWeight = weight, color = if (s.next) c.primary else c.onSurface)
                    if (s.next && left.isNotEmpty()) Text(left, style = MaterialTheme.typography.bodySmall, color = c.primary)
                }
                if (s.clock != null) Text(s.clock, style = MaterialTheme.typography.bodyLarge, fontWeight = weight, color = if (s.next) c.primary else c.onSurface)
            }
            if (i == 0 && sunrise != null) Row(Modifier.fillMaxWidth().padding(start = 58.dp, end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.prayer_sunrise), Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, color = c.tertiary)
                Text(sunrise, style = MaterialTheme.typography.bodySmall, color = c.tertiary)
            }
        } else {
            Row(Modifier.fillMaxWidth()) {
                stations.forEach { s ->
                    Column(
                        Modifier.weight(1f).clip(MaterialTheme.shapes.medium).station(s, marks, onPrayer).padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        val style = MaterialTheme.typography.bodySmall.snug()
                        DoorRing(marks?.of?.get(s.prayer)?.state, marks == null, s.now)
                        Text(s.name, style = style, fontWeight = if (s.now) FontWeight.Bold else FontWeight.Medium, maxLines = 1, softWrap = false)
                        if (s.clock != null) Text(s.clock, style = style, color = c.onSurfaceVariant, maxLines = 1, softWrap = false)
                    }
                }
            }
            if (sunrise != null) Row(Modifier.align(Alignment.CenterHorizontally).semantics(mergeDescendants = true) {}, Arrangement.spacedBy(4.dp), Alignment.CenterVertically) {
                Icon(painterResource(R.drawable.ic_today), null, Modifier.size(16.dp), tint = c.tertiary)
                Text(stringResource(R.string.prayer_sunrise) + " " + sunrise, style = MaterialTheme.typography.bodySmall, color = c.tertiary)
            }
        }
    }
}
