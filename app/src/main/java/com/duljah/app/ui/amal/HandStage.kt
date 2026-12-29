// SPDX-License-Identifier: GPL-3.0-or-later
// The arch while someone reads with beads in the hand (design/amal-split/05-reading.html).
package com.duljah.app.ui.amal

import android.icu.text.MeasureFormat
import android.icu.util.Measure
import android.icu.util.MeasureUnit
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.times
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.duljah.app.DuljahApp
import com.duljah.app.R
import com.duljah.app.domain.HandReading
import com.duljah.app.domain.PhoneClock
import com.duljah.app.ui.theme.Green
import com.duljah.app.ui.theme.Palette
import com.duljah.app.ui.theme.snug
import java.text.NumberFormat
import java.util.Locale
import kotlinx.coroutines.delay

/** The time of one [reading], once in a second while it is looked at. */
@Stable
internal class HandTime(private val reading: HandReading, private val clock: () -> PhoneClock) {
    private var now by mutableStateOf(clock())
    val seconds by derivedStateOf { (reading.shown(now) / 1000).toInt() }
    val still by derivedStateOf { reading.standsStill(now) }
    val sinceMidnight by derivedStateOf { reading.beganBeforeToday(now) }

    suspend fun run() {
        while (true) {
            now = clock()
            // It goes on to the next whole second, so that none is left out.
            delay(1001 - reading.shown(now) % 1000)
        }
    }
}

@Composable
internal fun rememberHandTime(app: DuljahApp, reading: HandReading): HandTime {
    val time = remember(reading) { HandTime(reading, app.hand::now) }
    val lifecycle = LocalLifecycleOwner.current
    LaunchedEffect(time, lifecycle) { lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) { time.run() } }
    return time
}

/** 12:20, or 1:05:09, in the digits of the language. */
internal fun clockText(seconds: Int, locale: Locale): String {
    val two = NumberFormat.getIntegerInstance(locale).apply { minimumIntegerDigits = 2 }
    val one = NumberFormat.getIntegerInstance(locale)
    val rest = two.format(seconds / 60 % 60) + ":" + two.format(seconds % 60)
    return if (seconds < 3600) rest else one.format(seconds / 3600) + ":" + rest
}

/** 12 minutes 20 seconds, in words. */
internal fun timeInWords(seconds: Int, locale: Locale): String {
    val parts = listOf(seconds / 3600 to MeasureUnit.HOUR, seconds / 60 % 60 to MeasureUnit.MINUTE, seconds % 60 to MeasureUnit.SECOND).filter { it.first > 0 }.ifEmpty { listOf(0 to MeasureUnit.SECOND) }
    val format = MeasureFormat.getInstance(locale, MeasureFormat.FormatWidth.WIDE)
    // Bengali is written without a comma here.
    return if (locale.language == "bn") parts.joinToString(" ") { format.format(Measure(it.first, it.second)) }
    else format.formatMeasures(*parts.map { Measure(it.first, it.second) }.toTypedArray())
}

/** The time as large as the arch allows, and that it runs. */
@Composable
internal fun HandWords(time: HandTime, unit: Float) = Column(horizontalAlignment = Alignment.CenterHorizontally) {
    BoxWithConstraints(Modifier.size((216 * unit).dp, (88 * unit * LocalDensity.current.fontScale.coerceIn(1f, 1.15f)).dp).graphicsLayer(), Alignment.Center) { Clock(time, unit, constraints.maxWidth) }
    Text(stringResource(R.string.hand_running), color = Palette.Glow, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp, fontWeight = FontWeight.Medium).snug(21.sp))
}

/** Only this is built again each second. */
@Composable
private fun Clock(time: HandTime, unit: Float, room: Int) {
    val locale = LocalConfiguration.current.locales[0]
    val seconds = time.seconds
    val text = clockText(seconds, locale)
    val wanted = with(LocalDensity.current) { (66 * unit * fontScale.coerceIn(1f, 1.15f)).dp.toSp() }
    val look: TextStyle = MaterialTheme.typography.displayLarge.copy(color = Color.White, fontWeight = FontWeight.SemiBold, letterSpacing = 0.sp, textAlign = TextAlign.Center, fontFeatureSettings = "tnum")
    val measurer = rememberTextMeasurer()
    val size = remember(text.length, wanted, room, look) {
        // With the widest digits, so that the letters keep their size.
        val widest = ('0'..'9').maxOf { d -> measurer.measure(text.map { if (it.isDigit()) (it - it.digitToInt() + (d - '0')) else it }.joinToString(""), look.copy(fontSize = wanted), softWrap = false, maxLines = 1).size.width }
        wanted * (room / widest.toFloat()).coerceAtMost(1f)
    }
    // Whole minutes are said, so that a screen reader is not told something new each second.
    val said = timeInWords(if (seconds < 60) seconds else seconds / 60 * 60, locale)
    Text(text, Modifier.wrapContentSize(unbounded = true).clearAndSetSemantics { contentDescription = said }, maxLines = 1, softWrap = false, style = look.copy(fontSize = size).snug(size * 1.333f))
}

/** What stands below the arch while the reading runs. */
@Composable
internal fun HandActs(time: HandTime, onDone: () -> Unit, onLeave: () -> Unit) = Column(Modifier.widthIn(max = 304.dp).fillMaxWidth(), Arrangement.spacedBy(2.dp), Alignment.CenterHorizontally) {
    val line = when {
        time.still -> R.string.hand_still
        time.sinceMidnight -> R.string.hand_midnight
        else -> R.string.hand_away
    }
    Text(stringResource(line), Modifier.padding(bottom = 13.dp), color = Green.ON_TABS, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp).snug(19.5.sp))
    Button(
        onDone, Modifier.fillMaxWidth().heightIn(min = 58.dp), shape = CircleShape,
        colors = ButtonDefaults.buttonColors(Color.White, Palette.Emerald),
    ) { Text(stringResource(R.string.hand_done), textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp, fontWeight = FontWeight.SemiBold).snug()) }
    TextButton(onLeave, Modifier.heightIn(min = 48.dp), colors = ButtonDefaults.textButtonColors(contentColor = Color.White)) {
        Text(stringResource(R.string.hand_leave), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold).snug())
    }
}
