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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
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
import app.deenfirst.ui.localDate
import app.deenfirst.ui.localTime
import app.deenfirst.ui.screens.ChoiceRow
import app.deenfirst.ui.screens.SectionTitle
import app.deenfirst.ui.screens.SubScreen
import java.time.Instant
import java.time.LocalDate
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
fun NextPrayerCard(choices: PrayerChoices?, onOpen: () -> Unit) {
    if (choices == null) return // still loading
    val zone = choices.zone
    val next = choices.toSettings()?.let { nextPrayer(rememberNow(), zone, it) }
    Card(Modifier.fillMaxWidth().clickable(onClick = onOpen)) {
        Row(Modifier.padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = if (next == null) 16.dp else 4.dp)) {
            Text(
                if (next == null) stringResource(R.string.prayer_title) else stringResource(R.string.prayer_next, stringResource(nameOf(next.first))),
                Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                if (next == null) stringResource(R.string.prayer_set_place) else localTime(next.second.atZone(zone).toLocalTime()),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        if (next != null) {
            Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp)) {
                choices.placeName?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                OtherClockNote(choices)
            }
        }
    }
}

/** Shown when the phone's clock and the place's clock differ, e.g. on a journey. */
@Composable
private fun OtherClockNote(c: PrayerChoices) {
    val now = Instant.now()
    if (c.zone.rules.getOffset(now) == ZoneId.systemDefault().rules.getOffset(now)) return
    Text(stringResource(R.string.prayer_other_clock), Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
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
            Text(stringResource(R.string.prayer_place_needed), Modifier.padding(vertical = 8.dp))
        } else {
            val today = now.atZone(zone).toLocalDate()
            val times = remember(today, settings) { PrayerTimes.on(today, settings) }
            if (times == null) Text(stringResource(R.string.prayer_unavailable), Modifier.padding(vertical = 8.dp))
            else TimesCard(times, nextPrayer(now, zone, settings), zone, listOfNotNull(c.placeName, localDate(today)).joinToString(" · "))
            OtherClockNote(c)
            Text(
                stringResource(R.string.prayer_used, stringResource(nameOf(c.method)), stringResource(nameOf(c.asr))),
                Modifier.padding(vertical = 8.dp), style = MaterialTheme.typography.bodyMedium,
            )
            Text(stringResource(R.string.prayer_note), style = MaterialTheme.typography.bodySmall)
        }

        SectionTitle(stringResource(R.string.prayer_place))
        PlaceEditor(c) { change { app.prayerPrefs.setPlace(it) } }

        SectionTitle(stringResource(R.string.prayer_method))
        val usual = CalculationMethod.usualIn(c.country)
        ChoiceRow(stringResource(R.string.prayer_method_usual, stringResource(nameOf(usual))), c.methodIsUsual) { change { app.prayerPrefs.setMethod(null) } }
        CalculationMethod.entries.filter { allMethods || (it == c.method && !c.methodIsUsual) }.forEach { m ->
            ChoiceRow(stringResource(nameOf(m)), c.method == m && !c.methodIsUsual) { change { app.prayerPrefs.setMethod(m) } }
        }
        TextButton(onClick = { allMethods = !allMethods }) {
            Text(stringResource(if (allMethods) R.string.prayer_methods_less else R.string.prayer_methods_all))
        }
        SectionTitle(stringResource(R.string.prayer_asr_rule))
        ChoiceRow(stringResource(R.string.asr_standard), c.asr == AsrRule.STANDARD) { change { app.prayerPrefs.setAsr(AsrRule.STANDARD) } }
        ChoiceRow(stringResource(R.string.asr_hanafi), c.asr == AsrRule.HANAFI) { change { app.prayerPrefs.setAsr(AsrRule.HANAFI) } }

        SectionTitle(stringResource(R.string.prayer_adjust))
        Text(stringResource(R.string.prayer_adjust_text), style = MaterialTheme.typography.bodyMedium)
        Prayer.entries.forEach { p ->
            val minutes = c.adjustments[p] ?: 0
            AdjustRow(stringResource(nameOf(p)), minutes, PrayerPrefs.ADJUST) { change { app.prayerPrefs.setAdjustments(c.adjustments + (p to it)) } }
        }
    }
}

@Composable
private fun TimesCard(times: Map<Prayer, Instant>, next: Pair<Prayer, Instant>?, zone: ZoneId, title: String) {
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            times.forEach { (p, at) ->
                val isNext = next?.second == at
                val weight = if (isNext) FontWeight.Bold else null
                Row {
                    Text(stringResource(nameOf(p)), Modifier.weight(1f), fontWeight = weight, style = MaterialTheme.typography.bodyLarge)
                    Text(localTime(at.atZone(zone).toLocalTime()), fontWeight = weight, style = MaterialTheme.typography.bodyLarge)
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
    c.placeName?.let { Text(it, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary) }
    CitySearch(onPlace)
    Text(stringResource(R.string.prayer_place_text), Modifier.padding(top = 12.dp), style = MaterialTheme.typography.bodyMedium)
    Button(onClick = {
        if (hasLocation(context)) find() else ask.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
    }) { Text(stringResource(R.string.prayer_use_location)) }
    message?.let { Text(stringResource(it), style = MaterialTheme.typography.bodyMedium) }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        val number = KeyboardOptions(keyboardType = KeyboardType.Text)
        OutlinedTextField(lat, { lat = it }, Modifier.weight(1f), label = { Text(stringResource(R.string.prayer_latitude)) }, singleLine = true, keyboardOptions = number)
        OutlinedTextField(lon, { lon = it }, Modifier.weight(1f), label = { Text(stringResource(R.string.prayer_longitude)) }, singleLine = true, keyboardOptions = number)
    }
    val newLat = parseCoordinate(lat, 90.0)
    val newLon = parseCoordinate(lon, 180.0)
    TextButton(
        enabled = newLat != null && newLon != null && (coordinate(newLat) != c.latitude?.let(::coordinate) || coordinate(newLon) != c.longitude?.let(::coordinate)),
        onClick = { scope.launch { onPlace(placeNear(context, newLat!!, newLon!!)) }; message = null },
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
    OutlinedTextField(text, { text = it }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.prayer_city)) }, singleLine = true)
    found.forEach { city ->
        val name = city.name(locale.language)
        val country = Locale.Builder().setRegion(city.country).build().getDisplayCountry(locale)
        TextButton(onClick = { onPlace(Place(city.latitude, city.longitude, name, city.country, city.zone)); text = "" }, Modifier.fillMaxWidth()) {
            Text("$name, $country", Modifier.fillMaxWidth())
        }
    }
    if (found.isEmpty() && cities != null && text.trim().length >= 3) Text(stringResource(R.string.prayer_city_none), style = MaterialTheme.typography.bodyMedium)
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
