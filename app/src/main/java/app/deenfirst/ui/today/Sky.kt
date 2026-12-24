// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.today

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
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
import app.deenfirst.domain.PrayerTimes
import app.deenfirst.ui.components.IconAction
import app.deenfirst.ui.localDay
import app.deenfirst.ui.localTime
import app.deenfirst.ui.prayer.OtherClockNote
import app.deenfirst.ui.prayer.nameOf
import app.deenfirst.ui.prayer.nextPrayer
import app.deenfirst.ui.prayer.rememberNow
import app.deenfirst.ui.quran.localNumber
import app.deenfirst.ui.shortTime
import app.deenfirst.ui.theme.DarkTop
import app.deenfirst.ui.theme.Palette
import app.deenfirst.ui.theme.Space
import app.deenfirst.ui.theme.skyOf
import app.deenfirst.ui.theme.tight
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * The top of Today: the date, the next prayer and the way through the day, under a colour that follows the hour.
 * Nothing in it asks for anything; what the user wants to do comes below.
 */
@Composable
fun Sky(part: DayPart, date: LocalDate, hijri: String?, choices: PrayerChoices?, onPrayer: () -> Unit, onSettings: () -> Unit) {
    DarkTop()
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
                .background(Brush.verticalGradient(listOf(top, horizon))).statusBarsPadding().padding(bottom = if (roomy) 18.dp else 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(Modifier.widthIn(max = Space.maxWidth).fillMaxWidth().padding(start = 24.dp, end = 8.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), tight()) {
                    Text(stringResource(R.string.greeting), style = MaterialTheme.typography.titleMedium)
                    Text(listOfNotNull(localDay(date), hijri).joinToString(", "), style = MaterialTheme.typography.bodySmall)
                }
                IconAction(R.drawable.ic_settings, stringResource(R.string.settings), onSettings)
            }
            Column(
                Modifier.widthIn(max = Space.maxWidth).fillMaxWidth().padding(horizontal = 12.dp).padding(top = if (roomy) 10.dp else 0.dp).clip(MaterialTheme.shapes.large)
                    .clickable(role = Role.Button, onClick = onPrayer).padding(horizontal = 12.dp, vertical = 6.dp),
                verticalArrangement = tight(),
            ) {
                if (next != null) {
                    Text(stringResource(R.string.today_next_prayer), style = MaterialTheme.typography.bodyMedium)
                    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, itemVerticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(nameOf(next.first)), Modifier.padding(end = 16.dp), style = MaterialTheme.typography.displaySmall)
                        Text(localTime(next.second.atZone(zone).toLocalTime()), style = MaterialTheme.typography.headlineSmall)
                    }
                    val minutes = (Duration.between(now, next.second).seconds + 59) / 60
                    val left = if (minutes >= 60) stringResource(R.string.prayer_in, localNumber((minutes / 60).toInt()), localNumber((minutes % 60).toInt()))
                    else stringResource(R.string.prayer_in_minutes, localNumber(minutes.toInt()))
                    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(left, Modifier.padding(end = 16.dp), style = MaterialTheme.typography.titleMedium, color = Palette.Glow)
                        choices?.placeName?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                    }
                    choices?.let { OtherClockNote(it, short = true) }
                } else if (choices != null) {
                    Text(stringResource(R.string.prayer_title), style = MaterialTheme.typography.headlineSmall)
                    Text(stringResource(R.string.prayer_set_place), style = MaterialTheme.typography.bodyLarge, textDecoration = TextDecoration.Underline)
                }
            }
            if (roomy && next != null && times != null) DayWay(times, now, next.first, zone)
        }
    }
}

private val PRAYERS = Prayer.entries - Prayer.SUNRISE

/** The five prayers on the way of the sun, and where the day stands between them. */
@Composable
private fun DayWay(times: Map<Prayer, Instant>, now: Instant, next: Prayer, zone: ZoneId) {
    val at = PRAYERS.map { times[it] ?: return }
    val place = DayPart.wayOf(now, at)
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    // The way is walked once, when the screen is first seen.
    var seen by rememberSaveable { mutableStateOf(false) }
    val walked by animateFloatAsState(if (seen) place else 0f, tween(900, delayMillis = 250, easing = FastOutSlowInEasing), label = "way")
    LaunchedEffect(Unit) { seen = true }
    val night = place <= 0f || place >= 1f

    val names = PRAYERS.map { stringResource(nameOf(it)) }
    val clocks = at.map { it.atZone(zone).toLocalTime() }
    val said = PRAYERS.indices.map { names[it] + " " + localTime(clocks[it]) }.joinToString(", ")
    Column(Modifier.widthIn(max = Space.maxWidth).padding(horizontal = 16.dp).padding(top = 8.dp).clearAndSetSemantics { contentDescription = said }) {
        Canvas(Modifier.fillMaxWidth().height(46.dp)) {
            val edge = size.width / PRAYERS.size / 2
            val rise = size.height - 20.dp.toPx()
            // From 0 (Fajr) to 1 (Isha), highest in the middle.
            fun spot(f: Float): Offset {
                val x = edge + (size.width - 2 * edge) * f
                return Offset(if (rtl) size.width - x else x, size.height - 8.dp.toPx() - rise * 4 * f * (1 - f))
            }
            fun way(from: Float, to: Float) = Path().apply {
                for (n in 0..40) spot(from + (to - from) * n / 40).let { if (n == 0) moveTo(it.x, it.y) else lineTo(it.x, it.y) }
            }
            drawPath(way(0f, 1f), Color.White.copy(alpha = 0.28f), style = Stroke(1.5.dp.toPx(), cap = StrokeCap.Round))
            if (walked > 0f) drawPath(way(0f, walked), Palette.Glow, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
            PRAYERS.indices.forEach { n ->
                val f = n / (PRAYERS.size - 1f)
                drawCircle(if (f <= walked && !night || place >= 1f) Palette.Glow else Color.White, 3.dp.toPx(), spot(f))
            }
            if (!night) {
                drawCircle(Palette.Glow.copy(alpha = 0.25f), 13.dp.toPx(), spot(walked))
                drawCircle(Palette.Glow, 7.dp.toPx(), spot(walked))
            }
        }
        Row(Modifier.fillMaxWidth()) {
            PRAYERS.forEachIndexed { n, p ->
                Column(Modifier.weight(1f), tight(), horizontalAlignment = Alignment.CenterHorizontally) {
                    val color = if (p == next) Palette.Glow else Color.White
                    Text(names[n], style = MaterialTheme.typography.labelMedium, fontWeight = if (p == next) FontWeight.Bold else null, color = color, maxLines = 1)
                    Text(shortTime(clocks[n]), style = MaterialTheme.typography.labelMedium, fontWeight = if (p == next) FontWeight.Bold else null, color = color, maxLines = 1)
                }
            }
        }
    }
}

@Composable
fun rememberDayPart(choices: PrayerChoices?): DayPart {
    val here = rememberNow().atZone(choices?.zone ?: ZoneId.systemDefault())
    val times = remember(choices, here.toLocalDate()) { choices?.toSettings()?.let { PrayerTimes.on(here.toLocalDate(), it) } }
    return times?.let { DayPart.at(here.toInstant(), it) } ?: DayPart.at(here.hour)
}
