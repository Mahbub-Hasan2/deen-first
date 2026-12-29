// SPDX-License-Identifier: GPL-3.0-or-later
// The only file of the app that uses the internet; GuardrailTests holds it to that.
package com.duljah.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.duljah.app.AppInfo
import com.duljah.app.domain.Announcement
import com.duljah.app.domain.CalculationMethod
import com.duljah.app.domain.HijriMonth
import com.duljah.app.domain.HolidayCalendar
import com.duljah.app.domain.Prayer
import com.duljah.app.domain.TimeCorrection
import com.duljah.app.domain.Updates
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

internal val Context.updateStore: DataStore<Preferences> by settingsFile("updates")

/** [checkedAt]: when everything was last read from the internet; null if never. [failed]: the last try did not work. */
data class UpdateState(val on: Boolean = true, val checkedAt: Long? = null, val failed: Boolean = false)

/**
 * Two public files are read about once a day: the project's own, the same for everybody, and Google's holiday calendar of the
 * country where the user lives, which is kept up to date by others. Google can see which country was asked for; nothing else
 * is sent. The last good files are kept and one comes with the app, so everything works without internet.
 */
class UpdateSource(
    private val context: Context,
    private val country: suspend () -> String? = { null },
    private val load: suspend (address: String) -> String = { download(it) },
) {
    private val onKey = booleanPreferencesKey("updates_on")
    private val fileKey = stringPreferencesKey("updates_file")
    private val holidaysKey = stringPreferencesKey("updates_holidays")
    private val countryKey = stringPreferencesKey("updates_country")
    private val checkedKey = longPreferencesKey("updates_checked")
    private val triedKey = longPreferencesKey("updates_tried")

    val state: Flow<UpdateState> = context.updateStore.data.map { p ->
        UpdateState(p[onKey] ?: true, p[checkedKey], (p[triedKey] ?: 0) > (p[checkedKey] ?: 0))
    }.distinctUntilChanged()

    suspend fun setOn(on: Boolean) = context.updateStore.edit { it[onKey] = on }

    private val bundled: Updates by lazy {
        runCatching { parse(context.assets.open(FILE).use { it.readBytes().decodeToString() }) }.getOrDefault(Updates.NONE)
    }

    /** The newer one of the kept file and the one that came with the app. */
    private fun newer(text: String?): Updates {
        val kept = text?.let { runCatching { parse(it) }.getOrNull() }
        return if (kept != null && kept.updated >= bundled.updated) kept else bundled
    }

    /** With the months of the holiday calendar. The project's own file comes last and so counts first: its rows name an authority. */
    val current: Flow<Updates> = context.updateStore.data.map { it[fileKey] to it[holidaysKey] }.distinctUntilChanged().map { (text, holidays) ->
        withContext(Dispatchers.IO) {
            val own = newer(text)
            val months = holidays?.let { runCatching { months(JSONArray(it)) }.getOrNull() }.orEmpty()
            Updates(own.updated, months + own.months, own.times)
        }
    }

    /**
     * Reads the files again if it is time, if the country is another one, or if the user [asked]. True if something changed.
     * A file that cannot be read, or is older than the kept one, changes nothing, and does not keep the other from being read.
     */
    suspend fun refresh(now: Long, asked: Boolean = false): Boolean {
        var may = false
        val here = country()?.takeIf { HolidayCalendar.nameFor(it) != null }
        context.updateStore.edit { p ->
            fun long(key: Preferences.Key<Long>, ago: Long) = p[key].let { it == null || now < it || now - it >= ago }
            val moved = here != null && p[countryKey] != here
            may = asked || ((p[onKey] ?: true) && (moved || (long(checkedKey, DAY) && long(triedKey, HOUR))))
            if (may) {
                p[triedKey] = now
                here?.let { p[countryKey] = it }
            }
        }
        if (!may) return false
        val before = context.updateStore.data.first()
        val file = read(AppInfo.UPDATES_URL) { text -> text.takeIf { parse(it).updated >= newer(before[fileKey]).updated } ?: before[fileKey].orEmpty() }
        val holidays = here?.let {
            val today = Instant.ofEpochMilli(now).atZone(ZoneOffset.UTC).toLocalDate()
            read(AppInfo.HOLIDAYS_URL.replace("NAME", HolidayCalendar.nameFor(it)!!)) { text -> write(HolidayCalendar.read(text, it, today)) }
        }
        context.updateStore.edit { p ->
            if (!file.isNullOrEmpty()) p[fileKey] = file
            holidays?.let { p[holidaysKey] = it }
            if (file != null && (here == null || holidays != null)) p[checkedKey] = now
        }
        fun days(u: Preferences) = u[fileKey] to u[holidaysKey]?.let { runCatching { months(JSONArray(it)) }.getOrNull() }?.map { Triple(it.country, it.month, it.first) }
        return days(before) != days(context.updateStore.data.first())
    }

    /** What [take] makes of the file at [address]; null if it could not be read or is not what it should be. */
    private suspend fun read(address: String, take: (String) -> String): String? = try {
        take(load(address))
    } catch (_: IOException) {
        null
    } catch (_: JSONException) {
        null
    } catch (e: RuntimeException) { // A date or number that is none.
        if (e is CancellationException) throw e
        null
    }

    companion object {
        private const val FILE = "updates/v1.json"
        private const val HOUR = 60 * 60_000L

        /** A little less than a day, so that a daily visit is always a new one. */
        private const val DAY = 20 * HOUR
        private const val LARGEST = 1024 * 1024

        /** Throws for a file that is not one of ours. Single rows that a later version may have added are skipped. */
        internal fun parse(text: String): Updates {
            val root = JSONObject(text)
            if (root.getInt("format") != 1) throw JSONException("format")
            return Updates(
                LocalDate.parse(root.getString("updated")),
                months(root.getJSONArray("months")),
                root.getJSONArray("times").rows { r ->
                    val minutes = r.getJSONObject("minutes")
                    TimeCorrection(
                        r.getString("country"), CalculationMethod.valueOf(r.getString("method")), r.date("from"), r.date("to"),
                        minutes.keys().asSequence().associate { Prayer.valueOf(it) to minutes.getInt(it) }, r.getString("source"), r.date("checked"),
                    )
                },
            )
        }

        private fun months(rows: JSONArray): List<Announcement> = rows.rows { r ->
            val (year, month) = r.getString("month").split('-').map(String::toInt)
            require(month in 1..12)
            Announcement(r.getString("country"), HijriMonth(year, month), r.date("first"), r.getString("source"), r.date("checked"))
        }

        /** Only the months are kept, in the form of the project's own file. */
        private fun write(months: List<Announcement>): String = JSONArray(
            months.map { a ->
                JSONObject().put("country", a.country).put("month", "${a.month.year}-${a.month.month}").put("first", a.first.toString())
                    .put("source", a.source).put("checked", a.checked.toString())
            },
        ).toString()

        private fun JSONObject.date(name: String): LocalDate = LocalDate.parse(getString(name))
        private fun <T> JSONArray.rows(read: (JSONObject) -> T): List<T> = (0 until length()).mapNotNull { runCatching { read(getJSONObject(it)) }.getOrNull() }

        /** A plain request without cookies, identifiers or the phone's model. */
        private suspend fun download(address: String): String = withContext(Dispatchers.IO) {
            val c = URL(address).openConnection() as HttpURLConnection
            try {
                c.connectTimeout = 15_000
                c.readTimeout = 15_000
                c.instanceFollowRedirects = false
                c.useCaches = false
                c.setRequestProperty("User-Agent", "Duljah")
                if (c.responseCode != HttpURLConnection.HTTP_OK) throw IOException("Answer ${c.responseCode}")
                val out = java.io.ByteArrayOutputStream()
                c.inputStream.use { input ->
                    val part = ByteArray(8 * 1024)
                    while (true) {
                        val n = input.read(part)
                        if (n < 0) break
                        out.write(part, 0, n)
                        if (out.size() > LARGEST) throw IOException("Too large")
                    }
                }
                out.toByteArray().decodeToString()
            } finally {
                c.disconnect()
            }
        }
    }
}
