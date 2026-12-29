// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app.ui.prayer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.duljah.app.DuljahApp
import com.duljah.app.R
import com.duljah.app.data.PrayerChoices
import com.duljah.app.domain.AsrRule
import com.duljah.app.domain.CalculationMethod
import com.duljah.app.domain.Prayer
import com.duljah.app.domain.PrayerTimes
import com.duljah.app.domain.RegionalProfile
import com.duljah.app.ui.components.Group
import com.duljah.app.ui.components.Notice
import com.duljah.app.ui.components.SideButton
import com.duljah.app.ui.localDate
import com.duljah.app.ui.localTime
import com.duljah.app.ui.quran.localNumber
import com.duljah.app.ui.theme.Space
import com.duljah.app.ui.theme.snug
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import kotlinx.coroutines.launch

/** Below the times: what they rest on, in a few words, and a way to change it. */
@Composable
internal fun BasedOn(c: PrayerChoices, now: Instant, onChange: () -> Unit) = Group(stringResource(R.string.based_title), action = stringResource(R.string.based_change) to onChange) {
    var why by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.padding(horizontal = Space.inside).padding(top = 2.dp), Arrangement.spacedBy(10.dp)) {
        Fact(R.string.based_method, stringResource(nameOf(c.method)))
        Fact(R.string.based_kind, stringResource(R.string.based_calculated))
        Fact(R.string.prayer_asr, stringResource(nameOf(c.asr)))
        Fact(R.string.prayer_place, placeText(c))
        Fact(R.string.based_zone, zoneText(c.zone, now))
        Fact(R.string.based_day, localDate(now.atZone(c.zone).toLocalDate()))
        if (c.adjustments.any { it.value != 0 }) {
            val parts = c.adjustments.filterValues { it != 0 }.map { (p, m) -> stringResource(nameOf(p)) + " " + signed(m) }
            Fact(R.string.based_own, parts.joinToString())
        }
        c.toSettings()?.correction(now.atZone(c.zone).toLocalDate())?.let { p ->
            Fact(R.string.based_published, p.minutes.map { (prayer, m) -> stringResource(nameOf(prayer)) + " " + signed(m) }.joinToString() + "\n" + p.source + ", " + localDate(p.checked))
        }
        if (why) Column(Modifier.padding(top = 6.dp), Arrangement.spacedBy(10.dp)) { Why(c) }
    }
    TextButton({ why = !why }, Modifier.padding(start = 8.dp).heightIn(min = 48.dp)) { Text(stringResource(if (why) R.string.based_why_close else R.string.based_why), style = MaterialTheme.typography.titleSmall) }
}

@Composable
private fun Fact(name: Int, value: String) = Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}, Arrangement.spacedBy(12.dp)) {
    val key = 104.dp * LocalDensity.current.fontScale.coerceIn(1f, 1.3f)
    Text(stringResource(name), Modifier.width(key), style = MaterialTheme.typography.bodyMedium.snug(), color = MaterialTheme.colorScheme.onSurfaceVariant)
    Text(value, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium.snug())
}

/** The whole reason, in plain sentences. */
@Composable
private fun Why(c: PrayerChoices) {
    val profile = RegionalProfile.of(c.country)
    val usual = RegionalProfile.methodIn(c.country)
    val country = countryName(c.country)
    val check = profile?.check
    val region = when {
        country == null || profile == null -> stringResource(R.string.why_no_profile, stringResource(nameOf(usual)))
        check == null -> stringResource(R.string.why_usual, country, stringResource(nameOf(usual)))
        else -> stringResource(R.string.why_usual, country, stringResource(nameOf(usual))) + " " +
            stringResource(R.string.why_checked, check.source, plainNumber(check.year), localNumber(check.days), localNumber(check.minutes), localDate(RegionalProfile.CHECKED))
    }
    listOfNotNull(
        stringResource(R.string.why_calculated),
        methodText(c.method),
        region,
        check?.published?.takeIf { it.isNotEmpty() }?.let { all ->
            stringResource(R.string.why_published, all.map { (p, m) -> stringResource(nameOf(p)) + " " + signed(m) }.joinToString())
        },
        if (c.method != usual) stringResource(R.string.why_other, stringResource(nameOf(c.method))) else null,
        stringResource(R.string.why_elsewhere),
        stringResource(R.string.prayer_note),
    ).forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
}

/** The rule of a method: its angles or minutes, and what its authority adds. */
@Composable
internal fun methodText(m: CalculationMethod): String {
    if (m == CalculationMethod.MOONSIGHTING) return stringResource(R.string.method_rule_season)
    val fajr = degrees(m.fajrAngle)
    val sunset = m.maghribAngle
    val rule = when {
        sunset != null -> stringResource(R.string.method_rule_maghrib, fajr, degrees(sunset), degrees(m.ishaAngle))
        m == CalculationMethod.MAKKAH -> stringResource(R.string.method_rule_makkah, fajr, localNumber(m.ishaMinutes), localNumber(m.ishaMinutes + 30))
        m.ishaMinutes > 0 -> stringResource(R.string.method_rule_minutes, fajr, localNumber(m.ishaMinutes))
        else -> stringResource(R.string.method_rule_angles, fajr, degrees(m.ishaAngle))
    }
    val fixed = m.fixedMinutes.map { (p, minutes) -> stringResource(nameOf(p)) + " " + signed(minutes) }
    return if (fixed.isEmpty()) rule else rule + " " + stringResource(R.string.method_rule_fixed, fixed.joinToString())
}

@Composable
private fun placeText(c: PrayerChoices): String {
    val point = degrees(c.latitude ?: 0.0) + ", " + degrees(c.longitude ?: 0.0)
    return listOfNotNull(c.placeName, countryName(c.country)).joinToString() + "\n" + point
}

@Composable
private fun countryName(code: String?): String? {
    val locale = LocalConfiguration.current.locales[0]
    return code?.let { Locale.Builder().setRegion(it).build().getDisplayCountry(locale) }?.takeIf { it.isNotEmpty() }
}

@Composable
private fun degrees(v: Double): String = java.text.NumberFormat.getInstance(LocalConfiguration.current.locales[0]).apply { maximumFractionDigits = 2 }.format(v) + "°"

/** A year has no separator between its digits. */
@Composable
internal fun plainNumber(v: Int): String = java.text.NumberFormat.getInstance(LocalConfiguration.current.locales[0]).apply { isGroupingUsed = false }.format(v)

@Composable
internal fun signed(minutes: Int): String = (if (minutes > 0) "+" else "") + localNumber(minutes)

/** The place's own clock, with its distance from UTC at this moment, summer time included. */
internal fun zoneText(zone: ZoneId, now: Instant): String {
    val offset = zone.rules.getOffset(now).id.let { if (it == "Z") "+00:00" else it }
    return "${zone.id}\n\u2066UTC$offset\u2069"
}

/** When Asr begins today by [rule], without the user's own minutes. */
@Composable
internal fun asrToday(c: PrayerChoices, rule: AsrRule, today: LocalDate): String? {
    val at = remember(c, rule, today) { c.toSettings()?.let { PrayerTimes.on(today, it.calculated.copy(asr = rule)) }?.get(Prayer.ASR) } ?: return null
    return stringResource(R.string.asr_today, localTime(at.atZone(c.zone).toLocalTime()))
}

/**
 * Said once for a country: method or Asr rule are not the usual ones there. Often they were chosen in another country.
 * The user decides; nothing changes by itself.
 */
@Composable
fun UnusualChoice(app: DuljahApp, c: PrayerChoices, today: LocalDate, modifier: Modifier = Modifier) {
    val usual = c.worthAsking ?: return
    val country = countryName(c.country) ?: return
    val asr = if (usual.asr == c.asr) null else stringResource(
        R.string.unusual_line, stringResource(R.string.prayer_asr), listOfNotNull(stringResource(nameOf(c.asr)), asrToday(c, c.asr, today)).joinToString(),
        country, listOfNotNull(stringResource(nameOf(usual.asr)), asrToday(c, usual.asr, today)).joinToString(),
    )
    val method = if (usual.method == c.method) null else stringResource(
        R.string.unusual_line, stringResource(R.string.based_method), stringResource(nameOf(c.method)), country, stringResource(nameOf(usual.method)),
    )
    Notice(stringResource(R.string.unusual_title), listOfNotNull(asr, method).joinToString("\n"), modifier, R.drawable.ic_info) {
        Column(Modifier.padding(top = 8.dp), Arrangement.spacedBy(4.dp)) {
            SideButton(stringResource(R.string.unusual_use, country), { app.scope.launch { app.prayerPrefs.followCountry(); app.reminders.reschedule() } }, Modifier.fillMaxWidth())
            TextButton({ app.scope.launch { app.prayerPrefs.keepChoice(c) } }, Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(stringResource(R.string.unusual_keep)) }
        }
    }
}
