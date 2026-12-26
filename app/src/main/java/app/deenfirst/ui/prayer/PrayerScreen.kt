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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.deenfirst.DeenFirstApp
import app.deenfirst.R
import app.deenfirst.content.Cities
import app.deenfirst.content.City
import app.deenfirst.data.Place
import app.deenfirst.data.PrayerChoices
import app.deenfirst.domain.AsrRule
import app.deenfirst.domain.CalculationMethod
import app.deenfirst.domain.Prayer
import app.deenfirst.domain.PrayerTimes
import app.deenfirst.domain.nextPrayer
import app.deenfirst.ui.SwitchRow
import app.deenfirst.ui.components.FormField
import app.deenfirst.ui.components.Group
import app.deenfirst.ui.components.LineItem
import app.deenfirst.ui.components.Note
import app.deenfirst.ui.components.Notice
import app.deenfirst.ui.components.QuietButton
import app.deenfirst.ui.components.RowLine
import app.deenfirst.ui.components.SideButton
import app.deenfirst.ui.components.outset
import app.deenfirst.ui.localDay
import app.deenfirst.ui.quran.localNumber
import app.deenfirst.ui.screens.SubScreen
import app.deenfirst.ui.theme.Space
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.util.Locale
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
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
internal fun nameOf(m: CalculationMethod): Int = when (m) {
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
    CalculationMethod.TEHRAN -> R.string.method_tehran
    CalculationMethod.JAFARI -> R.string.method_jafari
}

@StringRes
internal fun nameOf(a: AsrRule): Int = if (a == AsrRule.HANAFI) R.string.asr_hanafi else R.string.asr_standard

@Composable
internal fun rememberNow(): Instant {
    var now by remember { mutableStateOf(Instant.now()) }
    // Prayer times are whole minutes, so the countdown changes with the clock. After the phone has slept it is read again at once.
    LaunchedEffect(Unit) { while (true) { delay(60_000 - System.currentTimeMillis() % 60_000); now = Instant.now() } }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { now = Instant.now() }
    return now
}

/** What follows from the present minute. Only a new value, not every new minute, draws the page again that asks for it. */
@Composable
internal fun <T> rememberByNow(vararg keys: Any?, read: (Instant) -> T): T {
    var value by remember(*keys) { mutableStateOf(read(Instant.now())) }
    LaunchedEffect(*keys) { while (true) { delay(60_000 - System.currentTimeMillis() % 60_000); value = read(Instant.now()) } }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { value = read(Instant.now()) }
    return value
}

/** Whether the place of the prayer times has another time of day than the phone. */
internal fun clockDiffers(c: PrayerChoices): Boolean = Instant.now().let { c.zone.rules.getOffset(it) != ZoneId.systemDefault().rules.getOffset(it) }

/** Shown when the phone's clock and the place's clock differ, e.g. on a journey. */
@Composable
internal fun OtherClockNote(c: PrayerChoices) {
    if (!clockDiffers(c)) return
    Text(stringResource(R.string.prayer_other_clock), Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
fun PrayerScreen(app: DeenFirstApp, onBack: () -> Unit, onSettings: () -> Unit, onQibla: () -> Unit, onSalah: () -> Unit, onRamadan: () -> Unit) {
    val choices by app.prayerPrefs.choices.collectAsStateWithLifecycle(null)
    val now = rememberNow()

    SubScreen(stringResource(R.string.prayer_title), onBack) {
        val c = choices ?: return@SubScreen
        val settings = c.toSettings()
        val zone = c.zone
        if (settings == null) {
            Notice(null, stringResource(R.string.prayer_place_needed), icon = R.drawable.ic_place)
            PlaceGroup(app, c)
        } else {
            val today = now.atZone(zone).toLocalDate()
            val times = remember(today, settings) { PrayerTimes.on(today, settings) }
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (times == null) Notice(null, stringResource(R.string.prayer_unavailable), icon = R.drawable.ic_info)
                else TimesPanel(now, times, nextPrayer(now, zone, settings), zone, c.placeName, localDay(today), c.adjustments)
                OtherClockNote(c)
            }
            UnusualChoice(app, c, today)
            BasedOn(c, now, onSettings)
        }

        Group {
            RowLine()
            LineItem(stringResource(R.string.qibla_title), text = stringResource(R.string.qibla_entry), icon = R.drawable.ic_qibla, onClick = onQibla)
            RowLine()
            LineItem(stringResource(R.string.salah_title), text = stringResource(R.string.salah_entry), icon = R.drawable.ic_salah, onClick = onSalah)
            RowLine()
            LineItem(stringResource(R.string.ramadan_title), text = stringResource(R.string.ramadan_entry), icon = R.drawable.ic_moon, onClick = onRamadan)
        }
    }
}

/** With [found] the place is shown as that panel, and the coordinates are opened by a touch: for the first minute. */
@Composable
fun PlaceEditor(c: PrayerChoices, onReading: (Location) -> Unit = {}, found: (@Composable () -> Unit)? = null, onPlace: (Place) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var lat by remember(c.latitude) { mutableStateOf(c.latitude?.let(::coordinate).orEmpty()) }
    var lon by remember(c.longitude) { mutableStateOf(c.longitude?.let(::coordinate).orEmpty()) }
    var message by remember { mutableStateOf<Int?>(null) }
    fun find() {
        message = R.string.prayer_finding
        scope.launch {
            val at = currentPlace(context)
            message = if (at == null) R.string.prayer_not_found else null
            // The phone is there now, so its own clock is the right one.
            if (at != null) onReading(at)
            if (at != null) onPlace(placeNear(context, at.latitude, at.longitude).copy(zone = ZoneId.systemDefault().id, here = true))
        }
    }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) find() else message = R.string.prayer_not_found
    }
    if (found == null) c.placeName?.let { LineItem(it, icon = R.drawable.ic_place) }
    CitySearch(onPlace)
    if (found != null) found() else Note(stringResource(R.string.prayer_place_text), Modifier.padding(top = 8.dp))
    SideButton(
        stringResource(R.string.prayer_use_location),
        { if (hasLocation(context)) find() else ask.launch(Manifest.permission.ACCESS_COARSE_LOCATION) },
        Modifier.fillMaxWidth().padding(horizontal = Space.inside, vertical = 4.dp), icon = R.drawable.ic_place,
    )
    message?.let { Note(stringResource(it), color = MaterialTheme.colorScheme.primary) }
    if (found != null) Note(stringResource(R.string.prayer_place_text), Modifier.padding(top = 8.dp))
    var write by rememberSaveable { mutableStateOf(found == null) }
    if (!write) {
        QuietButton(stringResource(R.string.prayer_coordinates), { write = true }, Modifier.outset(12.dp).padding(horizontal = Space.inside))
        return
    }
    Row(Modifier.padding(horizontal = Space.inside).padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FormField(lat, { lat = it }, stringResource(R.string.prayer_latitude), Modifier.weight(1f))
        FormField(lon, { lon = it }, stringResource(R.string.prayer_longitude), Modifier.weight(1f))
    }
    val newLat = parseCoordinate(lat, 90.0)
    val newLon = parseCoordinate(lon, 180.0)
    TextButton(
        enabled = newLat != null && newLon != null && (coordinate(newLat) != c.latitude?.let(::coordinate) || coordinate(newLon) != c.longitude?.let(::coordinate)),
        onClick = { scope.launch { onPlace(placeNear(context, newLat!!, newLon!!)) }; message = null },
        modifier = Modifier.padding(horizontal = 8.dp).heightIn(min = 48.dp),
    ) { Text(stringResource(R.string.save)) }
}

/** Where the times are for: by city, by one reading, by coordinates, or following the phone. */
@Composable
internal fun PlaceGroup(app: DeenFirstApp, c: PrayerChoices) = Group(stringResource(R.string.prayer_place)) {
    val scope = rememberCoroutineScope()
    PlaceEditor(c) { scope.launch { app.prayerPrefs.setPlace(it); app.reminders.reschedule() } }
    RowLine()
    FollowRow(app, c)
}

/** Off until the user turns it on. Turning it on reads the place at once. */
@Composable
private fun FollowRow(app: DeenFirstApp, c: PrayerChoices) {
    val context = LocalContext.current
    var refused by remember { mutableStateOf(false) }
    fun follow() { app.scope.launch { app.prayerPrefs.setFollowPlace(true); followPlace(app, now = true) } }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted -> refused = !granted; if (granted) follow() }
    val works = c.followPlace && hasLocation(context)
    SwitchRow(stringResource(R.string.prayer_follow), works, stringResource(R.string.prayer_follow_text)) { on ->
        if (!on) app.scope.launch { app.prayerPrefs.setFollowPlace(false) }
        else if (hasLocation(context)) follow() else ask.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
    }
    if (refused) Note(stringResource(R.string.prayer_not_found), color = MaterialTheme.colorScheme.primary)
}

private const val MOVED_METRES = 10_000f

/**
 * Looks where the phone is, when the user asked for that, and moves the prayer times only after a real change of place.
 * It runs when the app is opened, never in the background.
 */
suspend fun followPlace(app: DeenFirstApp, now: Boolean = false) {
    val c = app.prayerPrefs.choices.first()
    if (!c.followPlace || !hasLocation(app) || !app.prayerPrefs.mayLookForPlace(System.currentTimeMillis(), always = now)) return
    val found = currentPlace(app) ?: return
    val zone = ZoneId.systemDefault()
    if (!isElsewhere(c, found.latitude, found.longitude, zone)) return
    val place = placeNear(app, found.latitude, found.longitude).copy(zone = zone.id, here = true)
    // The user may have chosen a place of their own while the phone was looking.
    if (!app.prayerPrefs.choices.first().followPlace) return
    app.prayerPrefs.setPlace(place)
    app.reminders.reschedule()
}

/** A few kilometres do not change the times; another time zone always does. */
internal fun isElsewhere(c: PrayerChoices, latitude: Double, longitude: Double, zone: ZoneId): Boolean {
    if (c.latitude == null || c.longitude == null || c.zone != zone) return true
    val metres = FloatArray(1)
    Location.distanceBetween(c.latitude, c.longitude, latitude, longitude, metres)
    return metres[0] >= MOVED_METRES
}

/** How long it is until [at], in whole minutes. */
@Composable
internal fun leftText(now: Instant, at: Instant): String {
    val minutes = (Duration.between(now, at).seconds + 59) / 60
    val hours = localNumber((minutes / 60).toInt())
    val rest = localNumber((minutes % 60).toInt())
    return when {
        minutes < 60 -> stringResource(R.string.prayer_in_minutes, rest)
        minutes % 60 == 0L -> stringResource(R.string.prayer_in_hours, hours)
        else -> stringResource(R.string.prayer_in, hours, rest)
    }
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
    OutlinedTextField(text, { text = it }, Modifier.fillMaxWidth().padding(horizontal = Space.inside, vertical = 6.dp), label = { Text(stringResource(R.string.prayer_city)) }, singleLine = true, shape = CircleShape, colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = MaterialTheme.colorScheme.primary), leadingIcon = { Icon(painterResource(R.drawable.ic_search), null, Modifier.padding(start = 8.dp), tint = MaterialTheme.colorScheme.primary) })
    found.forEach { city ->
        val name = city.name(locale.language)
        val country = Locale.Builder().setRegion(city.country).build().getDisplayCountry(locale)
        LineItem(name, text = country, onClick = { onPlace(Place(city.latitude, city.longitude, name, city.country, city.zone)); text = "" })
    }
    if (found.isEmpty() && cities != null && text.trim().length >= 3) Note(stringResource(R.string.prayer_city_none))
}

internal fun coordinate(v: Double): String = String.format(java.util.Locale.ROOT, "%.2f", v)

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
