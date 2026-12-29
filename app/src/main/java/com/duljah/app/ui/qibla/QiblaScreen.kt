// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app.ui.qibla

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.duljah.app.DuljahApp
import com.duljah.app.R
import com.duljah.app.data.PrayerChoices
import com.duljah.app.domain.CompassTrust
import com.duljah.app.domain.Sun
import com.duljah.app.domain.eighth
import com.duljah.app.domain.turn
import com.duljah.app.ui.components.Group
import com.duljah.app.ui.components.LineItem
import com.duljah.app.ui.components.Note
import com.duljah.app.ui.components.Notice
import com.duljah.app.ui.components.RowLine
import com.duljah.app.ui.prayer.PlaceEditor
import com.duljah.app.ui.prayer.rememberNow
import com.duljah.app.ui.quran.localNumber
import com.duljah.app.ui.screens.SubScreen
import com.duljah.app.ui.theme.Space
import com.duljah.app.ui.theme.snug
import com.duljah.app.ui.today.rememberTap
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/** A city or a typed place is taken as known to within this distance. */
private const val CHOSEN_WITHIN_KM = 10.0

/** The Qibla, worked out on the phone from the place of the prayer times. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QiblaScreen(app: DuljahApp, onBack: () -> Unit) {
    val choices by app.prayerPrefs.choices.collectAsStateWithLifecycle(null)
    val scope = rememberCoroutineScope()
    var editing by remember { mutableStateOf(false) }
    // A fresh reading is more exact than the rounded place that is kept, and is forgotten when the screen is closed.
    var reading by remember { mutableStateOf<QiblaPlace?>(null) }

    @Composable
    fun Editor(c: PrayerChoices) = PlaceEditor(
        c,
        onReading = { reading = QiblaPlace(it.latitude, it.longitude, null, (if (it.hasAccuracy()) it.accuracy / 1000.0 else CHOSEN_WITHIN_KM).coerceAtLeast(0.1), readNow = true) },
        onPlace = { place ->
            // Another place was chosen by hand: the reading no longer counts.
            if (reading?.let { abs(it.latitude - place.latitude) + abs(it.longitude - place.longitude) < 0.02 } != true) reading = null
            editing = false
            scope.launch { app.prayerPrefs.setPlace(place); app.reminders.reschedule() }
        },
    )

    SubScreen(stringResource(R.string.qibla_title), onBack) {
        val c = choices ?: return@SubScreen
        val lat = c.latitude
        val lon = c.longitude
        if (lat == null || lon == null) {
            Notice(null, stringResource(R.string.qibla_place_needed), icon = R.drawable.ic_place)
            Group(stringResource(R.string.prayer_place)) { Editor(c); Note(stringResource(R.string.qibla_place_also)) }
            return@SubScreen
        }
        val place = reading?.copy(name = c.placeName) ?: remember(lat, lon, c.placeName) { QiblaPlace(lat, lon, c.placeName, CHOSEN_WITHIN_KM, readNow = false) }
        val compass = rememberCompass(place)
        val tap = rememberTap(app)
        LaunchedEffect(compass.facing) { if (compass.facing) tap() }
        QiblaView(place, compass) { editing = true }
        if (editing) ModalBottomSheet({ editing = false }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = MaterialTheme.colorScheme.surfaceContainerHigh) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 16.dp)) {
                Text(stringResource(R.string.prayer_place), Modifier.padding(horizontal = Space.inside).padding(bottom = 8.dp).semantics { heading() }, style = MaterialTheme.typography.titleLarge)
                Editor(c)
                Note(stringResource(R.string.qibla_place_also))
            }
        }
    }
}

@Composable
internal fun QiblaView(place: QiblaPlace, compass: CompassState, onPlace: () -> Unit) {
    val now = rememberNow()
    val sun = remember(now, place) { Sun.at(now, place.latitude, place.longitude).takeIf { it.helps } }
    val direction = direction(place.bearing)
    val map = place.distance >= MAP_FROM_KM
    // Without a compass the map and the sun are the only help, so they stand open.
    var check by rememberSaveable(compass.trust == CompassTrust.NONE) { mutableStateOf(compass.trust == CompassTrust.NONE) }

    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Guidance(place, compass)
        // On a wide, low screen the whole circle stays visible.
        val largest = (LocalConfiguration.current.screenHeightDp * 0.62f).coerceIn(220f, 400f)
        val dial = stringResource(R.string.qibla_dial, direction)
        Box(Modifier.widthIn(max = largest.dp).fillMaxWidth().aspectRatio(DIAL_WIDE / DIAL_HIGH).clearAndSetSemantics { contentDescription = dial; role = Role.Image }, contentAlignment = Alignment.Center) {
            QiblaDial(compass, place.bearing, sun?.azimuth, Modifier.fillMaxSize())
            if (compass.trust == CompassTrust.LOW) FigureOfEight(Modifier.padding(largest.dp * 0.27f))
        }
    }

    Group {
        LineItem(stringResource(R.string.qibla_bearing), text = stringResource(R.string.qibla_bearing_text), value = direction)
        if (compass.trust != CompassTrust.NONE) {
            RowLine()
            val heading by remember(compass) { derivedStateOf { compass.heading.roundToInt() % 360 } }
            LineItem(stringResource(R.string.qibla_heading), value = if (compass.trust == CompassTrust.WAITING) "–" else direction(heading.toDouble()))
        }
        RowLine()
        LineItem(stringResource(R.string.qibla_distance), value = stringResource(R.string.qibla_km, distance(place.distance)))
        RowLine()
        LineItem(
            stringResource(R.string.qibla_compass), value = stringResource(nameOf(compass.trust)),
            text = when {
                compass.trust == CompassTrust.NONE || compass.trust == CompassTrust.WAITING -> null
                compass.error != null -> stringResource(R.string.qibla_compass_error, localNumber(compass.error!!))
                else -> stringResource(R.string.qibla_compass_text)
            },
        )
        RowLine()
        LineItem(
            stringResource(R.string.qibla_place), value = place.name ?: stringResource(R.string.edit),
            text = if (place.readNow) stringResource(R.string.qibla_place_now, localNumber(ceil(place.withinKm).toInt())) else stringResource(R.string.qibla_place_text),
            onClick = onPlace,
        )
        if (map || sun != null) {
            RowLine()
            val down = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -90f else 90f
            val state = stringResource(if (check) R.string.dua_open else R.string.dua_closed)
            LineItem(
                stringResource(R.string.qibla_check), Modifier.semantics { stateDescription = state }, text = stringResource(R.string.qibla_check_text), icon = R.drawable.ic_place, onClick = { check = !check },
                trailing = { Icon(painterResource(R.drawable.ic_forward), null, Modifier.padding(start = 8.dp).size(20.dp).rotate(if (check) -down else down), tint = MaterialTheme.colorScheme.onSurfaceVariant) },
            )
        }
    }

    if (check && (map || sun != null)) Group {
        if (map) {
            val spoken = stringResource(R.string.qibla_map_spoken, direction)
            Box(Modifier.fillMaxWidth().padding(horizontal = Space.inside, vertical = 12.dp), contentAlignment = Alignment.Center) {
                QiblaMap(place, Modifier.widthIn(max = 320.dp).fillMaxWidth().aspectRatio(1f).clearAndSetSemantics { contentDescription = spoken; role = Role.Image })
            }
            Note(stringResource(R.string.qibla_map_text))
        }
        if (sun != null) {
            if (map) RowLine()
            val off = turn(sun.azimuth, place.bearing)
            LineItem(
                stringResource(if (off >= 0) R.string.qibla_sun_right else R.string.qibla_sun_left, direction(sun.azimuth), localNumber(abs(off).roundToInt())),
                text = stringResource(R.string.qibla_sun_text), icon = R.drawable.ic_adhkar,
            )
        }
    }
    Text(stringResource(R.string.qibla_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** What to do now, or why the direction cannot be relied on. It never confirms what the sensors do not support. */
@Composable
private fun Guidance(place: QiblaPlace, compass: CompassState) {
    val off by remember(compass, place) { derivedStateOf { turn(compass.heading, place.bearing).roundToInt() } }
    // Spoken in larger steps, so that a screen reader is not talking all the time.
    val step = when { abs(off) < 10 -> off / 5 * 5; else -> off / 20 * 20 }
    @Composable
    fun turning(by: Int) = if (abs(by) <= 4) stringResource(R.string.qibla_ahead) else stringResource(if (by > 0) R.string.qibla_right else R.string.qibla_left, localNumber(abs(by)))
    val problem = when {
        compass.trust == CompassTrust.NONE -> R.string.qibla_none to R.string.qibla_none_text
        compass.trust == CompassTrust.WAITING -> R.string.qibla_waiting to null
        compass.trust == CompassTrust.DISTURBED -> R.string.qibla_disturbed to R.string.qibla_disturbed_text
        compass.trust == CompassTrust.LOW -> R.string.qibla_low to R.string.qibla_low_text
        !compass.flat -> R.string.qibla_flat to R.string.qibla_flat_text
        !place.isEnough -> R.string.qibla_near to R.string.qibla_near_text
        compass.facing -> R.string.qibla_facing to R.string.qibla_facing_text
        else -> null
    }
    val title = problem?.let { stringResource(it.first) } ?: turning(off)
    val text = if (problem != null) problem.second?.let { stringResource(it) } else stringResource(R.string.qibla_turn_text)
    val spoken = problem?.let { title } ?: turning(step)
    Column(
        Modifier.fillMaxWidth().heightIn(min = 62.dp).clearAndSetSemantics {
            liveRegion = LiveRegionMode.Polite
            contentDescription = listOfNotNull(spoken, text.takeIf { problem != null }).joinToString(". ")
        },
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.Bottom), horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(title, style = MaterialTheme.typography.headlineLarge.snug(), textAlign = TextAlign.Center, color = if (compass.facing) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
        if (text != null) Text(text, Modifier.padding(horizontal = 12.dp), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private val Directions = listOf(
    R.string.direction_n, R.string.direction_ne, R.string.direction_e, R.string.direction_se,
    R.string.direction_s, R.string.direction_sw, R.string.direction_w, R.string.direction_nw,
)

/** E.g. "278° west". Whole degrees: no phone's compass shows more. */
@Composable
private fun direction(degrees: Double): String = stringResource(R.string.qibla_degrees, localNumber(degrees.roundToInt() % 360), stringResource(Directions[eighth(degrees)]))

/** With the separators of the language, e.g. 5,172. */
@Composable
private fun distance(km: Double): String {
    val locale = LocalConfiguration.current.locales[0]
    return java.text.NumberFormat.getIntegerInstance(locale).format(km.roundToInt())
}

private fun nameOf(trust: CompassTrust): Int = when (trust) {
    CompassTrust.NONE -> R.string.qibla_compass_none
    CompassTrust.WAITING -> R.string.qibla_compass_waiting
    CompassTrust.DISTURBED -> R.string.qibla_compass_disturbed
    CompassTrust.LOW -> R.string.qibla_compass_low
    CompassTrust.MEDIUM -> R.string.qibla_compass_medium
    CompassTrust.GOOD -> R.string.qibla_compass_good
}
