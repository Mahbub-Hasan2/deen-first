// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.prayer

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.deenfirst.DeenFirstApp
import app.deenfirst.R
import app.deenfirst.content.Cities
import app.deenfirst.content.City
import app.deenfirst.data.Place
import app.deenfirst.data.PrayerChoices
import app.deenfirst.data.PrayerPrefs
import app.deenfirst.domain.AsrRule
import app.deenfirst.domain.CalculationMethod
import app.deenfirst.domain.Prayer
import app.deenfirst.domain.PrayerSettings
import app.deenfirst.domain.PrayerTimes
import app.deenfirst.ui.AdjustRow
import app.deenfirst.ui.ChoiceRow
import app.deenfirst.ui.components.Group
import app.deenfirst.ui.components.LineItem
import app.deenfirst.ui.components.Note
import app.deenfirst.ui.components.Notice
import app.deenfirst.ui.components.SideButton
import app.deenfirst.ui.localDate
import app.deenfirst.ui.localTime
import app.deenfirst.ui.screens.SubScreen
import app.deenfirst.ui.theme.Palette
import app.deenfirst.ui.theme.Space
import java.time.Instant
import java.time.ZoneId
import java.util.Locale
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

@StringRes
fun nameOf(p: Prayer): Int = when (p) {
    Prayer.FAJR -> R.string.prayer_fajr
    Prayer.SUNRISE -> R.string.prayer_sunrise
    Prayer.DHUHR -> R.string.prayer_dhuhr
    Prayer.ASR -> R.string.prayer_asr
    Prayer.MAGHRIB -> R.string.prayer_maghrib
    Prayer.ISHA -> R.string.prayer_isha
}

@StringRes
private fun nameOf(m: CalculationMethod): Int = when (m) {
    CalculationMethod.KARACHI -> R.string.method_karachi
    CalculationMethod.MWL -> R.string.method_mwl
    CalculationMethod.EGYPT -> R.string.method_egypt
    CalculationMethod.ISNA -> R.string.method_isna
    CalculationMethod.MAKKAH -> R.string.method_makkah
    CalculationMethod.MOONSIGHTING -> R.string.method_moonsighting
    CalculationMethod.DUBAI -> R.string.method_dubai
    CalculationMethod.KUWAIT -> R.string.method_kuwait
    CalculationMethod.QATAR -> R.string.method_qatar
    CalculationMethod.JORDAN -> R.string.method_jordan
    CalculationMethod.TURKEY -> R.string.method_turkey
    CalculationMethod.MOROCCO -> R.string.method_morocco
    CalculationMethod.ALGERIA -> R.string.method_algeria
    CalculationMethod.TUNISIA -> R.string.method_tunisia
    CalculationMethod.SINGAPORE -> R.string.method_singapore
    CalculationMethod.MALAYSIA -> R.string.method_malaysia
    CalculationMethod.INDONESIA -> R.string.method_indonesia
    CalculationMethod.RUSSIA -> R.string.method_russia
    CalculationMethod.FRANCE -> R.string.method_france
}

@StringRes
private fun nameOf(a: AsrRule): Int = if (a == AsrRule.HANAFI) R.string.asr_hanafi else R.string.asr_standard

/** The next prayer (sunrise is not one), looking into tomorrow after Isha. */
fun nextPrayer(now: Instant, zone: ZoneId, s: PrayerSettings): Pair<Prayer, Instant>? {
    val today = now.atZone(zone).toLocalDate()
    return (-1L..1L).flatMap { PrayerTimes.on(today.plusDays(it), s).orEmpty().toList() }
        .filter { it.first != Prayer.SUNRISE && it.second > now }
        .minByOrNull { it.second }
}

@Composable
private fun rememberNow(): Instant {
    var now by remember { mutableStateOf(Instant.now()) }
    LaunchedEffect(Unit) { while (true) { delay(20_000); now = Instant.now() } }
    return now
}

/** One line on the Today screen: the next prayer, or an invitation to set the place. */
@Composable
fun NextPrayerRow(choices: PrayerChoices?, onOpen: () -> Unit) {
    if (choices == null) return // still loading
    val zone = choices.zone
    val next = choices.toSettings()?.let { nextPrayer(rememberNow(), zone, it) }
    Surface(onClick = onOpen, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.08f), contentColor = MaterialTheme.colorScheme.onPrimaryContainer) {
        Row(Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(horizontal = Space.inside, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    if (next == null) stringResource(R.string.prayer_title) else stringResource(R.string.prayer_next, stringResource(nameOf(next.first))),
                    style = MaterialTheme.typography.titleMedium,
                )
                if (next != null) {
                    choices.placeName?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                    OtherClockNote(choices)
                }
            }
            Text(
                if (next == null) stringResource(R.string.prayer_set_place) else localTime(next.second.atZone(zone).toLocalTime()),
                Modifier.padding(start = 12.dp), style = if (next == null) MaterialTheme.typography.labelLarge else MaterialTheme.typography.titleLarge,
            )
        }
    }
}

/** Shown when the phone's clock and the place's clock differ, e.g. on a journey. */
@Composable
private fun OtherClockNote(c: PrayerChoices) {
    val now = Instant.now()
    if (c.zone.rules.getOffset(now) == ZoneId.systemDefault().rules.getOffset(now)) return
    Text(stringResource(R.string.prayer_other_clock), Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodySmall)
}

@Composable
fun PrayerScreen(app: DeenFirstApp, onBack: () -> Unit) {
    val choices by app.prayerPrefs.choices.collectAsStateWithLifecycle(null)
    val scope = rememberCoroutineScope()
    val now = rememberNow()
    var allMethods by remember { mutableStateOf(false) }
    /** Saves a choice, then moves the prayer reminder to the new times. */
    fun change(block: suspend () -> Unit) { scope.launch { block(); app.reminders.reschedule() } }

    SubScreen(stringResource(R.string.prayer_title), onBack) {
        val c = choices ?: return@SubScreen
        val settings = c.toSettings()
        val zone = c.zone
        if (settings == null) {
            Notice(null, stringResource(R.string.prayer_place_needed), icon = R.drawable.ic_place)
        } else {
            val today = now.atZone(zone).toLocalDate()
            val times = remember(today, settings) { PrayerTimes.on(today, settings) }
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (times == null) Notice(null, stringResource(R.string.prayer_unavailable), icon = R.drawable.ic_info)
                else TimesPanel(times, nextPrayer(now, zone, settings), zone, c.placeName, localDate(today))
                Column(Modifier.padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OtherClockNote(c)
                    Text(stringResource(R.string.prayer_used, stringResource(nameOf(c.method)), stringResource(nameOf(c.asr))), style = MaterialTheme.typography.bodyMedium)
                    Text(stringResource(R.string.prayer_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        Group(stringResource(R.string.prayer_place)) { PlaceEditor(c) { change { app.prayerPrefs.setPlace(it) } } }

        Group(stringResource(R.string.prayer_method)) {
            val usual = CalculationMethod.usualIn(c.country)
            ChoiceRow(stringResource(R.string.prayer_method_usual, stringResource(nameOf(usual))), c.methodIsUsual) { change { app.prayerPrefs.setMethod(null) } }
            CalculationMethod.entries.filter { allMethods || (it == c.method && !c.methodIsUsual) }.forEach { m ->
                ChoiceRow(stringResource(nameOf(m)), c.method == m && !c.methodIsUsual) { change { app.prayerPrefs.setMethod(m) } }
            }
            TextButton(onClick = { allMethods = !allMethods }, Modifier.padding(horizontal = 8.dp).heightIn(min = 48.dp)) {
                Text(stringResource(if (allMethods) R.string.prayer_methods_less else R.string.prayer_methods_all))
            }
        }
        Group(stringResource(R.string.prayer_asr_rule)) {
            ChoiceRow(stringResource(R.string.asr_standard), c.asr == AsrRule.STANDARD) { change { app.prayerPrefs.setAsr(AsrRule.STANDARD) } }
            ChoiceRow(stringResource(R.string.asr_hanafi), c.asr == AsrRule.HANAFI) { change { app.prayerPrefs.setAsr(AsrRule.HANAFI) } }
        }

        Group(stringResource(R.string.prayer_adjust)) {
            Note(stringResource(R.string.prayer_adjust_text))
            Prayer.entries.forEach { p ->
                val minutes = c.adjustments[p] ?: 0
                AdjustRow(stringResource(nameOf(p)), minutes, PrayerPrefs.ADJUST) { change { app.prayerPrefs.setAdjustments(c.adjustments + (p to it)) } }
            }
        }
    }
}

/** The day's times. The next prayer is marked by its place, its weight and its colour. */
@Composable
private fun TimesPanel(times: Map<Prayer, Instant>, next: Pair<Prayer, Instant>?, zone: ZoneId, place: String?, date: String) {
    val c = MaterialTheme.colorScheme
    Surface(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, color = c.primaryContainer) {
        Column(Modifier.padding(vertical = 16.dp)) {
            Column(Modifier.padding(horizontal = Space.inside).padding(bottom = 10.dp)) {
                if (place != null) Text(place, style = MaterialTheme.typography.titleLarge)
                Text(date, style = MaterialTheme.typography.bodyMedium)
                // After the last prayer the next one is tomorrow's, which is not in the list below.
                if (next != null && next.second !in times.values) {
                    Text(
                        stringResource(R.string.prayer_next, stringResource(nameOf(next.first))) + ", " + localTime(next.second.atZone(zone).toLocalTime()),
                        Modifier.padding(top = 8.dp), style = MaterialTheme.typography.titleLarge, color = Palette.Glow,
                    )
                }
            }
            times.forEach { (p, at) ->
                val isNext = next?.second == at
                val style = if (isNext) MaterialTheme.typography.titleLarge else MaterialTheme.typography.bodyLarge
                Surface(
                    Modifier.fillMaxWidth().padding(horizontal = 8.dp), shape = MaterialTheme.shapes.medium,
                    color = if (isNext) Palette.Glow else Color.Transparent, contentColor = if (isNext) Palette.Forest else c.onPrimaryContainer,
                ) {
                    Row(Modifier.heightIn(min = if (isNext) 56.dp else 44.dp).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(if (isNext) stringResource(R.string.prayer_next, stringResource(nameOf(p))) else stringResource(nameOf(p)), Modifier.weight(1f), style = style)
                        Text(localTime(at.atZone(zone).toLocalTime()), style = style)
                    }
                }
            }
        }
    }
}

@Composable
fun PlaceEditor(c: PrayerChoices, onPlace: (Place) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var lat by remember(c.latitude) { mutableStateOf(c.latitude?.let(::coordinate).orEmpty()) }
    var lon by remember(c.longitude) { mutableStateOf(c.longitude?.let(::coordinate).orEmpty()) }
    var message by remember { mutableStateOf<Int?>(null) }
    fun find() {
        message = R.string.prayer_finding
        scope.launch {
            val found = currentPlace(context)
            message = if (found == null) R.string.prayer_not_found else null
            // The phone is there now, so its own clock is the right one.
            if (found != null) onPlace(placeNear(context, found.latitude, found.longitude).copy(zone = ZoneId.systemDefault().id))
        }
    }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) find() else message = R.string.prayer_not_found
    }
    c.placeName?.let { LineItem(it, icon = R.drawable.ic_place) }
    CitySearch(onPlace)
    Note(stringResource(R.string.prayer_place_text), Modifier.padding(top = 8.dp))
    SideButton(
        stringResource(R.string.prayer_use_location),
        { if (hasLocation(context)) find() else ask.launch(Manifest.permission.ACCESS_COARSE_LOCATION) },
        Modifier.fillMaxWidth().padding(horizontal = Space.inside, vertical = 4.dp),
    )
    message?.let { Note(stringResource(it), color = MaterialTheme.colorScheme.primary) }
    Row(Modifier.padding(horizontal = Space.inside).padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        val number = KeyboardOptions(keyboardType = KeyboardType.Text)
        OutlinedTextField(lat, { lat = it }, Modifier.weight(1f), label = { Text(stringResource(R.string.prayer_latitude)) }, singleLine = true, keyboardOptions = number)
        OutlinedTextField(lon, { lon = it }, Modifier.weight(1f), label = { Text(stringResource(R.string.prayer_longitude)) }, singleLine = true, keyboardOptions = number)
    }
    val newLat = parseCoordinate(lat, 90.0)
    val newLon = parseCoordinate(lon, 180.0)
    TextButton(
        enabled = newLat != null && newLon != null && (coordinate(newLat) != c.latitude?.let(::coordinate) || coordinate(newLon) != c.longitude?.let(::coordinate)),
        onClick = { scope.launch { onPlace(placeNear(context, newLat!!, newLon!!)) }; message = null },
        modifier = Modifier.padding(horizontal = 8.dp).heightIn(min = 48.dp),
    ) { Text(stringResource(R.string.save)) }
}

/** Coordinates with the country and clock of the closest listed place, and its name when it is really near. */
private suspend fun placeNear(context: Context, latitude: Double, longitude: Double): Place = withContext(Dispatchers.Default) {
    val cities = Cities.load(context)
    val (city, km) = cities.nearest(latitude, longitude)
    val c = ContextCompat.getContextForLanguage(context)
    val name = if (km <= 40) c.getString(R.string.prayer_near, city.name(c.resources.configuration.locales[0].language)) else null
    cities.placeAt(latitude, longitude).copy(name = name)
}

/** Finds a place in the bundled list, without internet or location. */
@Composable
private fun CitySearch(onPlace: (Place) -> Unit) {
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    val cities by produceState<Cities?>(null) { value = Cities.load(context) }
    var text by remember { mutableStateOf("") }
    val found by produceState(emptyList<City>(), text, cities) {
        value = withContext(Dispatchers.Default) { cities?.search(text, limit = 8).orEmpty() }
    }
    OutlinedTextField(text, { text = it }, Modifier.fillMaxWidth().padding(horizontal = Space.inside, vertical = 6.dp), label = { Text(stringResource(R.string.prayer_city)) }, singleLine = true)
    found.forEach { city ->
        val name = city.name(locale.language)
        val country = Locale.Builder().setRegion(city.country).build().getDisplayCountry(locale)
        LineItem(name, text = country, onClick = { onPlace(Place(city.latitude, city.longitude, name, city.country, city.zone)); text = "" })
    }
    if (found.isEmpty() && cities != null && text.trim().length >= 3) Note(stringResource(R.string.prayer_city_none))
}

private fun coordinate(v: Double): String = String.format(java.util.Locale.ROOT, "%.2f", v)

/** Accepts the digits of any language (e.g. ২৩.৮১) and a decimal comma. */
internal fun parseCoordinate(text: String, limit: Double): Double? =
    text.trim().map { ch -> Character.digit(ch, 10).let { if (it >= 0) '0' + it else if (ch == ',' || ch == '٫') '.' else ch } }
        .joinToString("").toDoubleOrNull()?.takeIf { it in -limit..limit }

private fun hasLocation(context: Context) =
    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

/** One approximate reading; the app does not follow the user's location. */
private suspend fun currentPlace(context: Context): Location? {
    if (!hasLocation(context)) return null
    val manager = context.getSystemService(LocationManager::class.java)
    for (provider in listOf("fused", LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER)) {
        val place = try {
            if (!manager.isProviderEnabled(provider)) continue
            withTimeoutOrNull(20_000) {
                suspendCancellableCoroutine<Location?> { cont ->
                    val cancel = android.os.CancellationSignal()
                    cont.invokeOnCancellation { cancel.cancel() }
                    LocationManagerCompat.getCurrentLocation(manager, provider, cancel, ContextCompat.getMainExecutor(context)) {
                        if (cont.isActive) cont.resume(it)
                    }
                }
            }
        } catch (_: SecurityException) { // GPS alone needs a precise permission, which this app does not ask for
            null
        } catch (_: IllegalArgumentException) { // this phone has no such provider
            null
        }
        if (place != null) return place
    }
    return null
}
