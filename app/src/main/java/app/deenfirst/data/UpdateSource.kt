// SPDX-License-Identifier: GPL-3.0-or-later
// The only file of the app that uses the internet; GuardrailTests holds it to that.
package app.deenfirst.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import app.deenfirst.AppInfo
import app.deenfirst.domain.Announcement
import app.deenfirst.domain.CalculationMethod
import app.deenfirst.domain.HijriMonth
import app.deenfirst.domain.Prayer
import app.deenfirst.domain.TimeCorrection
import app.deenfirst.domain.Updates
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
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

/** [checkedAt]: when the file was last read from the internet; null if never. [failed]: the last try did not work. */
data class UpdateState(val on: Boolean = true, val checkedAt: Long? = null, val failed: Boolean = false)

/**
 * One small public file, the same for everybody, is read about once a day. Nothing about the user is sent: the phone picks
 * the rows of its own country. A copy comes with the app, and the last good one is kept, so everything works without internet.
 */
class UpdateSource(private val context: Context, private val load: suspend () -> String = { download() }) {
    private val onKey = booleanPreferencesKey("updates_on")
    private val fileKey = stringPreferencesKey("updates_file")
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
    val current: Flow<Updates> = context.updateStore.data.map { it[fileKey] }.distinctUntilChanged().map { text ->
        withContext(Dispatchers.IO) {
            val kept = text?.let { runCatching { parse(it) }.getOrNull() }
            if (kept != null && kept.updated >= bundled.updated) kept else bundled
        }
    }

    /**
     * Reads the file again if it is time, or if the user [asked]. True if something changed. A file that cannot be read,
     * or is older than the kept one, changes nothing.
     */
    suspend fun refresh(now: Long, asked: Boolean = false): Boolean {
        var may = false
        context.updateStore.edit { p ->
            fun long(key: Preferences.Key<Long>, ago: Long) = p[key].let { it == null || now < it || now - it >= ago }
            may = asked || ((p[onKey] ?: true) && long(checkedKey, DAY) && long(triedKey, HOUR))
            if (may) p[triedKey] = now
        }
        if (!may) return false
        val before = current.first().updated
        val text = try {
            load().also { if (parse(it).updated < before) return done(now) }
        } catch (_: IOException) {
            return false
        } catch (_: JSONException) {
            return false
        } catch (_: RuntimeException) { // A date or number that is none.
            return false
        }
        var changed = false
        context.updateStore.edit { p ->
            changed = p[fileKey] != text
            p[fileKey] = text
        }
        done(now)
        return changed
    }

    private suspend fun done(now: Long): Boolean {
        context.updateStore.edit { it[checkedKey] = now }
        return false
    }

    companion object {
        private const val FILE = "updates/v1.json"
        private const val HOUR = 60 * 60_000L

        /** A little less than a day, so that a daily visit is always a new one. */
        private const val DAY = 20 * HOUR
        private const val LARGEST = 256 * 1024

        /** Throws for a file that is not one of ours. Single rows that a later version may have added are skipped. */
        internal fun parse(text: String): Updates {
            val root = JSONObject(text)
            if (root.getInt("format") != 1) throw JSONException("format")
            return Updates(
                LocalDate.parse(root.getString("updated")),
                root.getJSONArray("months").rows { r ->
                    val (year, month) = r.getString("month").split('-').map(String::toInt)
                    require(month in 1..12)
                    Announcement(r.getString("country"), HijriMonth(year, month), r.date("first"), r.getString("source"), r.date("checked"))
                },
                root.getJSONArray("times").rows { r ->
                    val minutes = r.getJSONObject("minutes")
                    TimeCorrection(
                        r.getString("country"), CalculationMethod.valueOf(r.getString("method")), r.date("from"), r.date("to"),
                        minutes.keys().asSequence().associate { Prayer.valueOf(it) to minutes.getInt(it) }, r.getString("source"), r.date("checked"),
                    )
                },
            )
        }

        private fun JSONObject.date(name: String): LocalDate = LocalDate.parse(getString(name))
        private fun <T> JSONArray.rows(read: (JSONObject) -> T): List<T> = (0 until length()).mapNotNull { runCatching { read(getJSONObject(it)) }.getOrNull() }

        /** A plain request without cookies, identifiers or the phone's model. */
        private suspend fun download(): String = withContext(Dispatchers.IO) {
            val c = URL(AppInfo.UPDATES_URL).openConnection() as HttpURLConnection
            try {
                c.connectTimeout = 15_000
                c.readTimeout = 15_000
                c.instanceFollowRedirects = false
                c.useCaches = false
                c.setRequestProperty("User-Agent", "DeenFirst")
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
