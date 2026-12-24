// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.today

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import app.deenfirst.ui.theme.Space
import app.deenfirst.ui.theme.skyOf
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

    CompositionLocalProvider(LocalContentColor provides Color.White) {
        Column(
            Modifier.fillMaxWidth().drawBehind {
                drawRect(Brush.verticalGradient(listOf(top, horizon)))
                val x = size.width * (if (rtl) 0.17f else 0.83f)
                val y = size.height * heightOf(part)
                val r = 26.dp.toPx()
                val light = if (part == DayPart.NIGHT) Color(0xFFDDE9F2) else Palette.Glow
                drawCircle(Brush.radialGradient(listOf(light.copy(alpha = 0.28f), Color.Transparent), Offset(x, y), r * 3.2f), r * 3.2f, Offset(x, y))
                drawCircle(light, r, Offset(x, y))
            }.statusBarsPadding().padding(bottom = Space.between),
        ) {
            Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 8.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(localDay(date), style = MaterialTheme.typography.titleMedium)
                    if (hijri != null) Text(hijri, style = MaterialTheme.typography.bodyMedium)
                }
                IconAction(R.drawable.ic_settings, stringResource(R.string.settings), onSettings)
            }
            // The space at the end belongs to the sun and the moon.
            Column(
                Modifier.fillMaxWidth(0.70f).padding(top = 20.dp).clip(MaterialTheme.shapes.medium)
                    .clickable(role = Role.Button, onClick = onPrayer).heightIn(min = 104.dp).padding(horizontal = 24.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.Center,
            ) {
                if (next != null) {
                    Text(stringResource(R.string.prayer_next, stringResource(nameOf(next.first))), style = MaterialTheme.typography.titleMedium)
                    Text(localTime(next.second.atZone(zone).toLocalTime()), style = MaterialTheme.typography.displaySmall)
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
