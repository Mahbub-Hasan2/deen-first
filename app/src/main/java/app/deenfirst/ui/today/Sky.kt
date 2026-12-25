// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.today

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import app.deenfirst.R
import app.deenfirst.data.PrayerChoices
import app.deenfirst.domain.DayPart
import app.deenfirst.domain.Prayer
import app.deenfirst.domain.PrayerState
import app.deenfirst.domain.PrayerTimes
import app.deenfirst.domain.Salah
import app.deenfirst.domain.nextPrayer
import app.deenfirst.ui.components.IconAction
import app.deenfirst.ui.localDay
import app.deenfirst.ui.localTime
import app.deenfirst.ui.prayer.OtherClockNote
import app.deenfirst.ui.prayer.leftText
import app.deenfirst.ui.prayer.nameOf
import app.deenfirst.ui.prayer.rememberNow
import app.deenfirst.ui.theme.Palette
import app.deenfirst.ui.theme.Space
import app.deenfirst.ui.theme.tight
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * The top of Today: the date, and the next prayer under the way of the sun. Its colour follows the hour.
 * Nothing in it asks for anything; what the user wants to do comes below. [day] is the day whose prayers stand below it.
 */
@Composable
fun Sky(date: LocalDate, day: LocalDate, hijri: String?, choices: PrayerChoices?, onPrayer: () -> Unit, onQibla: () -> Unit, onCalendar: () -> Unit, onSettings: () -> Unit) {
    val now = rememberNow()
    val zone = choices?.zone ?: ZoneId.systemDefault()
    val settings = remember(choices) { choices?.toSettings() }
    val next = settings?.let { nextPrayer(now, zone, it) }
    val times = remember(settings, day) { settings?.let { PrayerTimes.on(day, it) } }
    val large = LocalDensity.current.fontScale > 1.3f
    // On a low screen or with very large letters the goals need the room.
    val sun = if (LocalConfiguration.current.screenHeightDp >= 640 && !large) times?.let { DayPart.sunAt(now, it) } else null

    CompositionLocalProvider(LocalContentColor provides Color.White) {
        Column(Modifier.fillMaxWidth().statusBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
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
            val room = Modifier.widthIn(max = 480.dp).fillMaxWidth().clip(MaterialTheme.shapes.large).clickable(role = Role.Button, onClick = onPrayer)
            if (next == null || choices == null) {
                if (choices != null) Column(room.padding(horizontal = Space.inside, vertical = 4.dp), tight()) {
                    Text(stringResource(R.string.prayer_title), style = MaterialTheme.typography.headlineSmall)
                    Text(stringResource(R.string.prayer_set_place), style = MaterialTheme.typography.bodyLarge, textDecoration = TextDecoration.Underline)
                }
                return@Column
            }
            val words: @Composable (Modifier) -> Unit = { modifier ->
                Column(modifier, tight(), Alignment.CenterHorizontally) {
                    Text(stringResource(R.string.today_next_prayer), style = MaterialTheme.typography.bodyMedium)
                    Text(stringResource(nameOf(next.first)), textAlign = TextAlign.Center, style = MaterialTheme.typography.displaySmall)
                    Text(localTime(next.second.atZone(zone).toLocalTime()), style = MaterialTheme.typography.titleLarge)
                    Text(leftText(now, next.second), textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium, color = Palette.Glow)
                }
            }
            Column(room.padding(horizontal = Space.inside).padding(bottom = 4.dp)) {
                if (sun != null) Box(Modifier.fillMaxWidth().height(ARCH), contentAlignment = Alignment.BottomCenter) {
                    SunWay(times.orEmpty(), sun, now)
                    words(Modifier.padding(bottom = 12.dp))
                } else if (large) words(Modifier.fillMaxWidth())
                else Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f).padding(end = 16.dp), tight()) {
                        Text(stringResource(R.string.today_next_prayer), style = MaterialTheme.typography.bodyMedium)
                        Text(stringResource(nameOf(next.first)), style = MaterialTheme.typography.displaySmall)
                    }
                    Column(verticalArrangement = tight(), horizontalAlignment = Alignment.End) {
                        Text(localTime(next.second.atZone(zone).toLocalTime()), style = MaterialTheme.typography.titleLarge)
                        Text(leftText(now, next.second), style = MaterialTheme.typography.titleMedium, color = Palette.Glow)
                    }
                }
                FlowRow(Modifier.fillMaxWidth().padding(top = 6.dp), Arrangement.SpaceBetween) {
                    val sunrise = times?.get(Prayer.SUNRISE)?.let { localTime(it.atZone(zone).toLocalTime()) }
                    if (sunrise != null) Text(stringResource(R.string.prayer_sunrise) + " " + sunrise, Modifier.padding(end = 16.dp), style = MaterialTheme.typography.bodySmall)
                    Column(horizontalAlignment = if (large) Alignment.Start else Alignment.End) {
                        choices.placeName?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                        OtherClockNote(choices, short = true)
                    }
                }
            }
        }
    }
}

private val ARCH = 192.dp

/**
 * The way of the sun over the horizon: up at sunrise, down at Maghrib, and between them where the clock has come.
 * Fajr and Isha lie on the horizon outside it, because the sun is not up then. The words for it stand below, on the prayers.
 */
@Composable
private fun SunWay(times: Map<Prayer, Instant>, place: Float, now: Instant) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    // The way is walked once, when the screen is first seen.
    var seen by rememberSaveable { mutableStateOf(false) }
    val walked by animateFloatAsState(if (seen) place else -1f, tween(1100, delayMillis = 250, easing = FastOutSlowInEasing), label = "way")
    LaunchedEffect(Unit) { seen = true }
    val states = remember(times, now) { PrayerState.of(now, times) }
    val spots = remember(times) { Salah.PRAYERS.associateWith { p -> times[p]?.let { DayPart.sunAt(it, times) } ?: 0f } }
    // Before Fajr and after Isha nothing is on its way: the line stays quiet.
    val night = place <= -1f || place >= 2f
    Canvas(Modifier.fillMaxSize()) {
        val ground = size.height - 6.dp.toPx()
        val rise = ground - 12.dp.toPx()
        val outer = 8.dp.toPx()
        val foot = 32.dp.toPx()
        fun spot(f: Float): Offset {
            val x = when {
                f < 0f -> foot + (foot - outer) * f
                f > 1f -> size.width - foot + (foot - outer) * (f - 1f)
                else -> size.width / 2 - (size.width / 2 - foot) * cos(PI.toFloat() * f)
            }
            return Offset(if (rtl) size.width - x else x, if (f in 0f..1f) ground - rise * sin(PI.toFloat() * f) else ground)
        }
        fun way(from: Float, to: Float) = Path().apply {
            for (n in 0..120) spot(from + (to - from) * n / 120).let { if (n == 0) moveTo(it.x, it.y) else lineTo(it.x, it.y) }
        }
        val quiet = Color.White.copy(alpha = 0.32f)
        drawPath(way(0f, 1f), Color.White.copy(alpha = 0.06f))
        drawLine(quiet, Offset(0f, ground), Offset(size.width, ground), 1.dp.toPx(), StrokeCap.Round)
        drawPath(way(0f, 1f), quiet, style = Stroke(1.5.dp.toPx(), cap = StrokeCap.Round))
        if (!night && walked > -1f) drawPath(way(-1f, walked), Palette.Glow, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        // Filled: its time has come. A ring: still to come; the next one is lit.
        spots.forEach { (p, f) ->
            val at = spot(f)
            when (states[p]) {
                PrayerState.PASSED, PrayerState.NOW -> drawCircle(if (night) lerp(Palette.Deep, Color.White, 0.6f) else Palette.Glow, 4.dp.toPx(), at)
                else -> {
                    drawCircle(Palette.Deep, 5.dp.toPx(), at)
                    drawCircle(if (states[p] == PrayerState.NEXT) Palette.Glow else Color.White, 4.5.dp.toPx(), at, style = Stroke(1.75.dp.toPx()))
                }
            }
        }
        if (!night) {
            drawCircle(Palette.Glow.copy(alpha = 0.22f), 15.dp.toPx(), spot(walked))
            drawCircle(Palette.Glow, 8.dp.toPx(), spot(walked))
        }
    }
}

@Composable
fun rememberDayPart(choices: PrayerChoices?): DayPart {
    val here = rememberNow().atZone(choices?.zone ?: ZoneId.systemDefault())
    val times = remember(choices, here.toLocalDate()) { choices?.toSettings()?.let { PrayerTimes.on(here.toLocalDate(), it) } }
    return times?.let { DayPart.at(here.toInstant(), it) } ?: DayPart.at(here.hour)
}
