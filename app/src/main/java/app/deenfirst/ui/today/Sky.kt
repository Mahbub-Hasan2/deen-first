// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.today

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import app.deenfirst.R
import app.deenfirst.data.PrayerChoices
import app.deenfirst.domain.DayPart
import app.deenfirst.domain.PrayerTimes
import app.deenfirst.ui.components.IconAction
import app.deenfirst.ui.localDay
import app.deenfirst.ui.localTime
import app.deenfirst.ui.prayer.OtherClockNote
import app.deenfirst.ui.prayer.nameOf
import app.deenfirst.ui.prayer.nextPrayer
import app.deenfirst.ui.prayer.rememberNow
import app.deenfirst.ui.quran.localNumber
import app.deenfirst.ui.theme.DarkTop
import app.deenfirst.ui.theme.Palette
import app.deenfirst.ui.theme.skyOf
import app.deenfirst.ui.theme.tight
import java.time.Duration
import java.time.LocalDate
import java.time.ZoneId

/**
 * The top of Today: the date and the next prayer under a sky that follows the day.
 * Nothing in it asks for anything; what the user wants to do comes below.
 */
@Composable
fun Sky(part: DayPart, date: LocalDate, hijri: String?, choices: PrayerChoices?, onPrayer: () -> Unit, onSettings: () -> Unit) {
    DarkTop()
    val now = rememberNow()
    val zone = choices?.zone ?: ZoneId.systemDefault()
    val settings = remember(choices) { choices?.toSettings() }
    val next = settings?.let { nextPrayer(now, zone, it) }
    val (top, horizon) = skyOf(part)
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl

    // The sun or the moon rises once, when the screen is first seen.
    var risen by rememberSaveable { mutableStateOf(false) }
    val rise by animateFloatAsState(if (risen) 1f else 0f, tween(1_100, delayMillis = 350, easing = FastOutSlowInEasing), label = "rise")
    LaunchedEffect(Unit) { risen = true }

    CompositionLocalProvider(LocalContentColor provides Color.White) {
        Column(
            Modifier.fillMaxWidth().clipToBounds().drawBehind {
                drawRect(Brush.verticalGradient(listOf(top, horizon)))
                val x = size.width * (if (rtl) 0.17f else 0.83f)
                val y = size.height * (1.25f - (1.25f - heightOf(part)) * rise)
                val r = 22.dp.toPx()
                val light = if (part == DayPart.NIGHT) Color(0xFFDDE9F2) else Palette.Glow
                drawCircle(Brush.radialGradient(listOf(light.copy(alpha = 0.28f), Color.Transparent), Offset(x, y), r * 3.2f), r * 3.2f, Offset(x, y))
                drawCircle(light, r, Offset(x, y))
            }.statusBarsPadding().padding(bottom = 12.dp),
        ) {
            Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 8.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), tight()) {
                    Text(stringResource(R.string.greeting), style = MaterialTheme.typography.titleLarge)
                    Text(listOfNotNull(localDay(date), hijri).joinToString(", "), style = MaterialTheme.typography.bodyMedium)
                }
                IconAction(R.drawable.ic_settings, stringResource(R.string.settings), onSettings)
            }
            // The space at the end belongs to the sun and the moon.
            Column(
                Modifier.fillMaxWidth(0.70f).padding(top = 4.dp).clip(MaterialTheme.shapes.medium)
                    .clickable(role = Role.Button, onClick = onPrayer).padding(horizontal = 24.dp, vertical = 8.dp),
                verticalArrangement = tight(),
            ) {
                if (next != null) {
                    Text(stringResource(R.string.prayer_next, stringResource(nameOf(next.first))), style = MaterialTheme.typography.titleMedium)
                    Text(localTime(next.second.atZone(zone).toLocalTime()), style = MaterialTheme.typography.headlineLarge)
                    val minutes = (Duration.between(now, next.second).seconds + 59) / 60
                    val left = if (minutes >= 60) stringResource(R.string.prayer_in, localNumber((minutes / 60).toInt()), localNumber((minutes % 60).toInt()))
                    else stringResource(R.string.prayer_in_minutes, localNumber(minutes.toInt()))
                    Text(listOfNotNull(left, choices?.placeName).joinToString(", "), style = MaterialTheme.typography.bodyMedium)
                    choices?.let { OtherClockNote(it, short = true) }
                } else if (choices != null) {
                    Text(stringResource(R.string.prayer_title), style = MaterialTheme.typography.headlineSmall)
                    Text(stringResource(R.string.prayer_set_place), style = MaterialTheme.typography.bodyLarge, textDecoration = TextDecoration.Underline)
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

/** Where the sun or the moon stands, from the top of the sky. */
private fun heightOf(part: DayPart): Float = when (part) {
    DayPart.DAWN, DayPart.DUSK -> 0.80f
    DayPart.DAY -> 0.54f
    DayPart.AFTERNOON -> 0.68f
    DayPart.NIGHT -> 0.58f
}
