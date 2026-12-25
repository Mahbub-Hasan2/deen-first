// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.today

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import app.deenfirst.R
import app.deenfirst.data.PrayerChoices
import app.deenfirst.domain.DayPart
import app.deenfirst.domain.Prayer
import app.deenfirst.domain.PrayerState
import app.deenfirst.domain.PrayerTimes
import app.deenfirst.domain.nextPrayer
import app.deenfirst.ui.components.IconAction
import app.deenfirst.ui.localDay
import app.deenfirst.ui.localTime
import app.deenfirst.ui.prayer.OtherClockNote
import app.deenfirst.ui.prayer.leftText
import app.deenfirst.ui.prayer.nameOf
import app.deenfirst.ui.prayer.rememberNow
import app.deenfirst.ui.shortTime
import app.deenfirst.ui.theme.Palette
import app.deenfirst.ui.theme.Space
import app.deenfirst.ui.theme.skyOf
import app.deenfirst.ui.theme.tight
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToInt

/**
 * The top of Today: the date, the next prayer and the way through the day, under a colour that follows the hour.
 * Nothing in it asks for anything; what the user wants to do comes below.
 */
@Composable
fun Sky(part: DayPart, date: LocalDate, hijri: String?, choices: PrayerChoices?, onPrayer: () -> Unit, onQibla: () -> Unit, onCalendar: () -> Unit, onSettings: () -> Unit) {
    val now = rememberNow()
    val zone = choices?.zone ?: ZoneId.systemDefault()
    val settings = remember(choices) { choices?.toSettings() }
    val next = settings?.let { nextPrayer(now, zone, it) }
    val today = now.atZone(zone).toLocalDate()
    val times = remember(settings, today) { settings?.let { PrayerTimes.on(today, it) } }
    val (top, horizon) = skyOf(part)
    // On a low screen or with very large letters the goals need the room; the prayer page has all times.
    val roomy = LocalConfiguration.current.screenHeightDp >= 700 && LocalDensity.current.fontScale <= 1.3f

    CompositionLocalProvider(LocalContentColor provides Color.White) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                .background(Brush.verticalGradient(listOf(top, horizon))).statusBarsPadding().padding(bottom = if (next != null) 8.dp else 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(Modifier.widthIn(max = Space.maxWidth).fillMaxWidth().padding(start = Space.inside, end = 8.dp, top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(
                    Modifier.weight(1f).clip(MaterialTheme.shapes.small).clickable(onClickLabel = stringResource(R.string.calendar_title), role = Role.Button, onClick = onCalendar)
                        .heightIn(min = 48.dp).wrapContentHeight(),
                    tight(),
                ) {
                    Text(stringResource(R.string.greeting), style = MaterialTheme.typography.titleMedium)
                    Text(listOfNotNull(localDay(date), hijri).joinToString(", "), style = MaterialTheme.typography.bodySmall)
                }
                IconAction(R.drawable.ic_qibla, stringResource(R.string.qibla_title), onQibla)
                IconAction(R.drawable.ic_settings, stringResource(R.string.settings), onSettings)
            }
            Column(
                Modifier.widthIn(max = Space.maxWidth).fillMaxWidth().padding(horizontal = 8.dp).clip(MaterialTheme.shapes.large)
                    .clickable(role = Role.Button, onClick = onPrayer).padding(horizontal = 12.dp, vertical = 4.dp),
                verticalArrangement = tight(),
            ) {
                if (next != null) {
                    val left = leftText(now, next.second)
                    Text(listOfNotNull(stringResource(R.string.today_next_prayer), choices?.placeName).joinToString(", "), style = MaterialTheme.typography.bodyMedium)
                    // Name and time on one line, the time left under the time; with large letters they stand below each other.
                    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, itemVerticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(nameOf(next.first)), Modifier.padding(end = 16.dp), style = MaterialTheme.typography.displaySmall)
                        Column(verticalArrangement = tight(), horizontalAlignment = Alignment.End) {
                            Text(localTime(next.second.atZone(zone).toLocalTime()), style = MaterialTheme.typography.titleLarge)
                            Text(left, style = MaterialTheme.typography.titleMedium, color = Palette.Glow)
                        }
                    }
                    choices?.let { OtherClockNote(it, short = true) }
                } else if (choices != null) {
                    Text(stringResource(R.string.prayer_title), style = MaterialTheme.typography.headlineSmall)
                    Text(stringResource(R.string.prayer_set_place), style = MaterialTheme.typography.bodyLarge, textDecoration = TextDecoration.Underline)
                }
            }
            if (roomy && next != null && times != null) DayWay(times, now, zone, lerp(top, horizon, 0.7f))
            // What the times rest on, and the way to all of them.
            // With large letters the two stand below each other.
            val large = LocalDensity.current.fontScale > 1.3f
            val method = choices?.let { stringResource(R.string.today_calculated, stringResource(nameOf(it.method))) }
            if (next != null && method != null && large) Text(method, Modifier.widthIn(max = Space.maxWidth).fillMaxWidth().padding(horizontal = Space.inside).padding(top = 8.dp), style = MaterialTheme.typography.bodySmall)
            if (next != null && method != null) Row(
                Modifier.padding(top = 4.dp).widthIn(max = Space.maxWidth).fillMaxWidth().clickable(role = Role.Button, onClick = onPrayer).heightIn(min = 48.dp).padding(horizontal = Space.inside),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (!large) Text(method, Modifier.weight(1f).padding(end = 12.dp), style = MaterialTheme.typography.bodySmall)
                Text(stringResource(R.string.today_timetable), style = MaterialTheme.typography.labelLarge)
                Icon(painterResource(R.drawable.ic_forward), null, Modifier.padding(start = 2.dp).size(20.dp))
            }
        }
    }
}

/** Still readable on every sky; checked in ColorContrastTest. */
internal const val PASSED_ALPHA = 0.85f

private val PRAYERS = Prayer.entries - Prayer.SUNRISE

/** The five prayers on the way of the sun, and where the day stands between them. */
@Composable
private fun DayWay(times: Map<Prayer, Instant>, now: Instant, zone: ZoneId, ground: Color) {
    val at = PRAYERS.map { times[it] ?: return }
    val place = DayPart.wayOf(now, at)
    val sunrise = times[Prayer.SUNRISE]
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    // The way is walked once, when the screen is first seen.
    var seen by rememberSaveable { mutableStateOf(false) }
    val walked by animateFloatAsState(if (seen) place else 0f, tween(900, delayMillis = 250, easing = FastOutSlowInEasing), label = "way")
    LaunchedEffect(Unit) { seen = true }
    val over = place >= 1f
    val night = place <= 0f || over
    val sun = if (over) Color.White.copy(alpha = PASSED_ALPHA) else Palette.Glow
    // The name of the sunrise stands above its place on the way.
    val sign = 24.dp * LocalDensity.current.fontScale.coerceAtLeast(1f)

    val names = PRAYERS.map { stringResource(nameOf(it)) }
    val clocks = at.map { it.atZone(zone).toLocalTime() }
    val states = remember(times, now) { PrayerState.of(now, times) }
    val said = PRAYERS.indices.map { n ->
        val state = when (states[PRAYERS[n]]) {
            PrayerState.PASSED -> stringResource(R.string.prayer_passed)
            PrayerState.NOW -> stringResource(R.string.prayer_now)
            PrayerState.NEXT -> stringResource(R.string.prayer_next_state)
            else -> null
        }
        listOfNotNull(names[n] + " " + localTime(clocks[n]), state).joinToString(", ")
    }.toMutableList().apply { sunrise?.let { add(1, stringResource(R.string.prayer_sunrise) + " " + localTime(it.atZone(zone).toLocalTime())) } }.joinToString("; ")
    Column(Modifier.widthIn(max = Space.maxWidth).padding(horizontal = 16.dp).padding(top = 2.dp).clearAndSetSemantics { contentDescription = said }) {
        Box(Modifier.fillMaxWidth()) {
            if (sunrise != null) SunriseSign(shortTime(sunrise.atZone(zone).toLocalTime()), DayPart.wayOf(sunrise, at), sun)
            Canvas(Modifier.fillMaxWidth().height(36.dp + if (sunrise != null) sign else 0.dp)) {
                val edge = size.width / PRAYERS.size / 2
                val rise = 18.dp.toPx()
                // From 0 (Fajr) to 1 (Isha), highest in the middle.
                fun spot(f: Float): Offset {
                    val x = edge + (size.width - 2 * edge) * f
                    return Offset(if (rtl) size.width - x else x, size.height - 8.dp.toPx() - rise * 4 * f * (1 - f))
                }
                fun way(from: Float, to: Float) = Path().apply {
                    for (n in 0..40) spot(from + (to - from) * n / 40).let { if (n == 0) moveTo(it.x, it.y) else lineTo(it.x, it.y) }
                }
                drawPath(way(0f, 1f), Color.White.copy(alpha = 0.28f), style = Stroke(1.5.dp.toPx(), cap = StrokeCap.Round))
                // After Isha the way is behind us: it stays as a quiet line, and the light is on the next Fajr above.
                if (walked > 0f && !over) drawPath(way(0f, walked), Palette.Glow, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
                // Filled: its time has come. A ring: still to come; the next one is lit.
                PRAYERS.forEachIndexed { n, p ->
                    val at = spot(n / (PRAYERS.size - 1f))
                    when (states[p]) {
                        PrayerState.PASSED, PrayerState.NOW -> drawCircle(if (over) lerp(ground, Color.White, 0.6f) else Palette.Glow, 3.5.dp.toPx(), at)
                        else -> {
                            drawCircle(ground, 4.5.dp.toPx(), at)
                            drawCircle(if (states[p] == PrayerState.NEXT) Palette.Glow else Color.White, 4.dp.toPx(), at, style = Stroke(1.75.dp.toPx()))
                        }
                    }
                }
                // Sunrise is no prayer: only a short stroke across the way, where the time of Fajr ends.
                if (sunrise != null) spot(DayPart.wayOf(sunrise, at)).let { drawLine(sun, Offset(it.x, sign.toPx() + 1.dp.toPx()), it + Offset(0f, 4.dp.toPx()), 1.5.dp.toPx(), StrokeCap.Round) }
                if (!night) {
                    drawCircle(Palette.Glow.copy(alpha = 0.25f), 11.dp.toPx(), spot(walked))
                    drawCircle(Palette.Glow, 6.dp.toPx(), spot(walked))
                }
            }
        }
        Row(Modifier.fillMaxWidth()) {
            PRAYERS.forEachIndexed { n, p ->
                val state = states[p]
                // The next prayer stands in the light, as on the prayer page; the present time has a line around it; what has passed steps back.
                val color = when (state) {
                    PrayerState.NEXT -> Palette.Deep
                    PrayerState.PASSED -> Color.White.copy(alpha = PASSED_ALPHA)
                    else -> Color.White
                }
                val weight = if (state == PrayerState.NOW || state == PrayerState.NEXT) FontWeight.Bold else null
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Column(
                        when (state) {
                            PrayerState.NEXT -> Modifier.background(Palette.Glow, MaterialTheme.shapes.small)
                            PrayerState.NOW -> Modifier.border(1.dp, Color.White, MaterialTheme.shapes.small)
                            else -> Modifier
                        }.padding(horizontal = 8.dp),
                        tight(), Alignment.CenterHorizontally,
                    ) {
                        Text(names[n], style = MaterialTheme.typography.labelMedium, fontWeight = weight, color = color, maxLines = 1)
                        Text(shortTime(clocks[n]), style = MaterialTheme.typography.labelMedium, fontWeight = weight, color = color, maxLines = 1)
                    }
                }
            }
        }
    }
}

/** "Sunrise 6:17" above its place on the way, but never past the edge. */
@Composable
private fun SunriseSign(time: String, place: Float, color: Color) = Row(
    Modifier.layout { sign, room ->
        val p = sign.measure(room.copy(minWidth = 0))
        val edge = room.maxWidth / PRAYERS.size / 2f
        val x = edge + (room.maxWidth - 2 * edge) * place - p.width / 2f
        layout(room.maxWidth, p.height) { p.placeRelative(x.roundToInt().coerceIn(0, (room.maxWidth - p.width).coerceAtLeast(0)), 0) }
    },
    verticalAlignment = Alignment.CenterVertically,
) {
    Icon(painterResource(R.drawable.ic_today), null, Modifier.size(14.dp), tint = color)
    Text(stringResource(R.string.prayer_sunrise) + " " + time, Modifier.padding(start = 4.dp), style = MaterialTheme.typography.labelMedium, color = color, maxLines = 1)
}

@Composable
fun rememberDayPart(choices: PrayerChoices?): DayPart {
    val here = rememberNow().atZone(choices?.zone ?: ZoneId.systemDefault())
    val times = remember(choices, here.toLocalDate()) { choices?.toSettings()?.let { PrayerTimes.on(here.toLocalDate(), it) } }
    return times?.let { DayPart.at(here.toInstant(), it) } ?: DayPart.at(here.hour)
}
