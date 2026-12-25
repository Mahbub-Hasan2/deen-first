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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.KeyboardType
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
import app.deenfirst.data.PrayerPrefs
import app.deenfirst.domain.AsrRule
import app.deenfirst.domain.CalculationMethod
import app.deenfirst.domain.HighLatitude
import app.deenfirst.domain.Prayer
import app.deenfirst.domain.PrayerState
import app.deenfirst.domain.PrayerTimes
import app.deenfirst.domain.nextPrayer
import app.deenfirst.ui.AdjustRow
import app.deenfirst.ui.ChoiceRow
import app.deenfirst.ui.SwitchRow
import app.deenfirst.ui.components.Group
import app.deenfirst.ui.components.LineItem
import app.deenfirst.ui.components.Note
import app.deenfirst.ui.components.Notice
import app.deenfirst.ui.components.RowLine
import app.deenfirst.ui.components.SideButton
import app.deenfirst.ui.localDate
import app.deenfirst.ui.localTime
import app.deenfirst.ui.quran.localNumber
import app.deenfirst.ui.screens.SubScreen
import app.deenfirst.ui.theme.Palette
import app.deenfirst.ui.theme.Space
import app.deenfirst.ui.theme.tight
import app.deenfirst.ui.today.PASSED_ALPHA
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

@Composable
internal fun rememberNow(): Instant {
    var now by remember { mutableStateOf(Instant.now()) }
    // Prayer times are whole minutes, so the countdown changes with the clock. After the phone has slept it is read again at once.
    LaunchedEffect(Unit) { while (true) { delay(60_000 - System.currentTimeMillis() % 60_000); now = Instant.now() } }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { now = Instant.now() }
    return now
}

/** Shown when the phone's clock and the place's clock differ, e.g. on a journey. */
@Composable
internal fun OtherClockNote(c: PrayerChoices, short: Boolean = false) {
    val now = Instant.now()
    if (c.zone.rules.getOffset(now) == ZoneId.systemDefault().rules.getOffset(now)) return
    Text(stringResource(if (short) R.string.prayer_there else R.string.prayer_other_clock), Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodySmall)
}

@Composable
fun PrayerScreen(app: DeenFirstApp, onBack: () -> Unit, onQibla: () -> Unit, onSalah: () -> Unit, onRamadan: () -> Unit) {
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
                else TimesPanel(now, times, nextPrayer(now, zone, settings), zone, c.placeName, localDate(today), c.adjustments)
                Column(Modifier.padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(stringResource(R.string.prayer_offline), style = MaterialTheme.typography.bodyMedium)
                    OtherClockNote(c)
                    Text(stringResource(R.string.prayer_used, stringResource(nameOf(c.method)), stringResource(nameOf(c.asr))), style = MaterialTheme.typography.bodyMedium)
                    Text(stringResource(R.string.prayer_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        Group {
            LineItem(stringResource(R.string.salah_title), text = stringResource(R.string.salah_entry), icon = R.drawable.ic_salah, onClick = onSalah)
            RowLine()
            LineItem(stringResource(R.string.ramadan_title), text = stringResource(R.string.ramadan_entry), icon = R.drawable.ic_calendar, onClick = onRamadan)
            RowLine()
            LineItem(stringResource(R.string.qibla_title), text = stringResource(R.string.qibla_entry), icon = R.drawable.ic_qibla, onClick = onQibla)
        }

        Group(stringResource(R.string.prayer_place)) {
            PlaceEditor(c) { change { app.prayerPrefs.setPlace(it) } }
            RowLine()
            FollowRow(app, c)
        }

        Group(stringResource(R.string.prayer_method)) {
            val usual = CalculationMethod.usualIn(c.country)
            ChoiceRow(stringResource(R.string.prayer_method_usual, stringResource(nameOf(usual))), c.methodIsUsual) { change { app.prayerPrefs.setMethod(null) } }
            CalculationMethod.entries.filter { allMethods || (it == c.method && !c.methodIsUsual) }.forEach { m ->
                ChoiceRow(stringResource(nameOf(m)), c.method == m && !c.methodIsUsual) { change { app.prayerPrefs.setMethod(m) } }
            }
            // A method chosen in one country stays after a journey. The app says so and changes nothing by itself.
            if (!c.methodIsUsual && c.method != usual && settings != null) Note(stringResource(R.string.prayer_method_other), color = MaterialTheme.colorScheme.primary)
            TextButton(onClick = { allMethods = !allMethods }, Modifier.padding(horizontal = 8.dp).heightIn(min = 48.dp)) {
                Text(stringResource(if (allMethods) R.string.prayer_methods_less else R.string.prayer_methods_all))
            }
        }
        Group(stringResource(R.string.prayer_asr_rule)) {
            ChoiceRow(stringResource(R.string.asr_standard), c.asr == AsrRule.STANDARD) { change { app.prayerPrefs.setAsr(AsrRule.STANDARD) } }
            ChoiceRow(stringResource(R.string.asr_hanafi), c.asr == AsrRule.HANAFI) { change { app.prayerPrefs.setAsr(AsrRule.HANAFI) } }
        }
        if (HighLatitude.matters(c.latitude, c.method)) Group(stringResource(R.string.prayer_high)) {
            Note(stringResource(R.string.prayer_high_text))
            HighLatitude.entries.forEach { h ->
                ChoiceRow(
                    stringResource(when (h) { HighLatitude.ANGLE -> R.string.prayer_high_angle; HighLatitude.MIDDLE -> R.string.prayer_high_middle; HighLatitude.SEVENTH -> R.string.prayer_high_seventh }),
                    c.highLatitude == h,
                ) { change { app.prayerPrefs.setHighLatitude(h) } }
            }
        }

        Group(stringResource(R.string.prayer_adjust)) {
            Note(stringResource(R.string.prayer_adjust_text))
            val today = now.atZone(zone).toLocalDate()
            val plain = remember(today, settings) { settings?.let { PrayerTimes.on(today, it.calculated) } }
            Prayer.entries.forEach { p ->
                val minutes = c.adjustments[p] ?: 0
                val before = plain?.get(p)?.atZone(zone)
                val text = before?.let {
                    val calculated = localTime(it.toLocalTime())
                    if (minutes == 0) stringResource(R.string.prayer_calculated, calculated)
                    else stringResource(R.string.prayer_calculated_shown, calculated, localTime(it.plusMinutes(minutes.toLong()).toLocalTime()))
                }
                AdjustRow(stringResource(nameOf(p)), minutes, PrayerPrefs.ADJUST, text) { change { app.prayerPrefs.setAdjustments(c.adjustments + (p to it)) } }
            }
        }
    }
}

/**
 * The day's times. The next prayer stands in the light with the time left, the present one has a line around it, and
 * what has passed steps back. Sunrise is no prayer: a smaller line between them says that the time of Fajr ends there.
 */
@Composable
internal fun TimesPanel(now: Instant, times: Map<Prayer, Instant>, next: Pair<Prayer, Instant>?, zone: ZoneId, place: String?, date: String, adjusted: Map<Prayer, Int> = emptyMap()) {
    val c = MaterialTheme.colorScheme
    val states = remember(now, times) { PrayerState.of(now, times) }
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
                    Text(leftText(now, next.second), style = MaterialTheme.typography.titleMedium, color = Palette.Glow)
                }
            }
            times.forEach { (p, at) ->
                val time = localTime(at.atZone(zone).toLocalTime())
                if (p == Prayer.SUNRISE) SunriseRow(time, adjusted[p] ?: 0)
                else TimeRow(p, time, states[p] ?: PrayerState.LATER, if (next?.second == at) leftText(now, at) else null, adjusted[p] ?: 0)
            }
        }
    }
}

@Composable
private fun TimeRow(prayer: Prayer, time: String, state: PrayerState, left: String?, adjusted: Int) {
    val c = MaterialTheme.colorScheme
    val next = state == PrayerState.NEXT
    val style = if (next) MaterialTheme.typography.titleLarge else MaterialTheme.typography.bodyLarge
    val passed = stringResource(R.string.prayer_passed)
    Surface(
        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 2.dp).semantics(mergeDescendants = true) { if (state == PrayerState.PASSED) stateDescription = passed },
        shape = MaterialTheme.shapes.medium, color = if (next) Palette.Glow else Color.Transparent,
        contentColor = when (state) { PrayerState.NEXT -> Palette.Deep; PrayerState.PASSED -> c.onPrimaryContainer.copy(alpha = PASSED_ALPHA); else -> c.onPrimaryContainer },
        border = if (state == PrayerState.NOW) BorderStroke(1.dp, c.onPrimaryContainer) else null,
    ) {
        Row(Modifier.heightIn(min = if (next || state == PrayerState.NOW) 56.dp else 44.dp).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(vertical = 4.dp), tight()) {
                Text(if (next) stringResource(R.string.prayer_next, stringResource(nameOf(prayer))) else stringResource(nameOf(prayer)), style = style)
                val note = left ?: if (state != PrayerState.NOW) null else stringResource(if (prayer == Prayer.FAJR) R.string.prayer_now_until else R.string.prayer_now)
                if (note != null) Text(note, style = MaterialTheme.typography.bodyMedium)
                AdjustedText(adjusted)
            }
            Text(time, style = style)
        }
    }
}

/** A time that is not the calculated one always says so. */
@Composable
private fun AdjustedText(minutes: Int) {
    if (minutes != 0) Text(stringResource(R.string.prayer_adjusted, (if (minutes > 0) "+" else "") + localNumber(minutes)), style = MaterialTheme.typography.bodySmall)
}

@Composable
private fun SunriseRow(time: String, adjusted: Int) = Row(
    Modifier.fillMaxWidth().padding(horizontal = Space.inside, vertical = 4.dp).semantics(mergeDescendants = true) {}, verticalAlignment = Alignment.CenterVertically,
) {
    Icon(painterResource(R.drawable.ic_today), null, Modifier.size(20.dp), tint = Palette.Glow)
    Column(Modifier.weight(1f).padding(horizontal = 10.dp), tight()) {
        Text(stringResource(R.string.prayer_sunrise), style = MaterialTheme.typography.bodyMedium, color = Palette.Glow)
        Text(stringResource(R.string.prayer_fajr_ends), style = MaterialTheme.typography.bodySmall)
        AdjustedText(adjusted)
    }
    Text(time, style = MaterialTheme.typography.bodyMedium, color = Palette.Glow)
}

@Composable
fun PlaceEditor(c: PrayerChoices, onReading: (Location) -> Unit = {}, onPlace: (Place) -> Unit) {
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
            if (found != null) onReading(found)
            if (found != null) onPlace(placeNear(context, found.latitude, found.longitude).copy(zone = ZoneId.systemDefault().id, here = true))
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
