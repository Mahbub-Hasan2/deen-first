// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app.data

import android.content.Context
import android.database.Cursor
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.room.withTransaction
import com.duljah.app.adhan.AdhanLibrary
import com.duljah.app.data.db.AmalKind
import com.duljah.app.data.db.AmalLabel
import com.duljah.app.data.db.LockEventType
import com.duljah.app.data.db.UserDatabase
import com.duljah.app.domain.FastMark
import com.duljah.app.domain.KhatmMath
import com.duljah.app.domain.Salah
import com.duljah.app.domain.SalahCompany
import com.duljah.app.domain.SalahState
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject

/** The chosen file is not a Duljah backup, is damaged, or comes from a newer app version. */
class InvalidBackupException(message: String, cause: Throwable? = null) : Exception(message, cause)

/** A record that the user adds to a backup or leaves out. */
enum class Record { SALAH, FASTING }

/**
 * Exports everything the user saved into one JSON text, restores it, and deletes it.
 * The user picks where the file goes; the app never sends it anywhere (PRD P-3).
 */
class BackupRepository(private val context: Context, private val db: UserDatabase) {
    /** Tables and their columns. Values are checked on restore, so a damaged file cannot break the app. */
    private val tables: Map<String, Map<String, (Any?) -> Boolean>> = mapOf(
        "amal" to mapOf(
            "id" to ::positive, "name" to ::text,
            "kind" to { v -> AmalKind.entries.any { it.name == v } },
            "dailyTarget" to { v -> positive(v) && count(v) },
            "label" to { v -> AmalLabel.entries.any { it.name == v } },
            "lockTarget" to ::flag, "active" to ::flag, "sortOrder" to ::count,
            "reminderMinute" to { v -> v == null || (number(v) ?: -1) in 0..1439 },
            "shared" to ::flag,
        ),
        "amal_log" to mapOf("amalId" to ::positive, "day" to ::day, "count" to ::count, "aside" to ::count),
        "read_ayah" to mapOf("day" to ::day, "ayah" to ::ayah),
        "reading_time" to mapOf("day" to ::day, "seconds" to ::count),
        "khatm" to mapOf("id" to ::positive, "startedDay" to ::day, "completedDay" to { v -> v == null || day(v) }),
        "khatm_ayah" to mapOf("khatmId" to ::positive, "ayah" to ::ayah, "day" to { v -> v == "" || day(v) }),
        "make_up" to mapOf(
            "id" to ::positive, "name" to ::text, "kind" to { v -> AmalKind.entries.any { it.name == v } },
            "target" to { v -> positive(v) && count(v) }, "done" to ::count, "createdDay" to ::day,
        ),
        "lock_event" to mapOf(
            "id" to ::positive, "day" to ::day, "type" to { v -> LockEventType.entries.any { it.name == v } },
            "reason" to { v -> v == null || v is String },
        ),
        "pause_day" to mapOf("goalId" to ::count, "day" to ::day),
        "day_result" to mapOf("day" to ::day, "done" to ::count, "total" to ::count),
        "opened" to mapOf(
            "id" to ::positive, "at" to ::positive, "sura" to { v -> number(v) in 1L..114L }, "ayah" to { v -> v == null || ayah(v) },
        ),
        SALAH to mapOf(
            "day" to ::day, "prayer" to { v -> Salah.PRAYERS.any { it.name == v } }, "state" to { v -> SalahState.entries.any { it.name == v } },
            "company" to { v -> v == null || SalahCompany.entries.any { it.name == v } },
        ),
        FAST to mapOf("day" to ::day, "mark" to { v -> FastMark.entries.any { it.name == v } }),
        FAST_OLDER to mapOf("id" to { v -> number(v) == 1L }, "count" to ::count),
    )

    /** Columns that older backups do not have. They get their default. */
    private val addedLater = setOf("amal.reminderMinute", "khatm_ayah.day", "amal.shared", "amal_log.aside")

    /** Belongs to the moment, not to the user's data: an old unlock or waiting change must not come back. */
    private val momentary = setOf("emergency_until", "pass_app", "pass_until", "pending", "updates_file", "updates_holidays", "updates_country", "updates_checked", "updates_tried", "hand_reading")

    /** Settings and their types. A wrong type would crash the app whenever it is read. */
    private val settingTypes: Map<String, String> = mapOf(
        "quran_goal_unit" to "string", "quran_goal_amount" to "int", "quran_goal_lock_target" to "bool",
        "last_index" to "int", "bookmarks" to "set", "arabic_size_sp" to "float", "show_en" to "bool", "show_bn" to "bool",
        "sura_shortcuts" to "string", "favorite_suras" to "string", "daily_passages" to "string", "sura_places" to "string",
        "side_index" to "int", "suggest_ayahs" to "bool", "keep_history" to "bool",
        "khatm_plan" to "string", "confirmed_days" to "set", "hand_reading" to "string",
        "page_view" to "bool", "page_large" to "bool", "reader_theme" to "string", "line_spacing" to "string", "translation_size_sp" to "float", "page_turn" to "string",
        "theme_mode" to "string", "onboarded" to "bool", "count_vibrate" to "bool", "hijri_offset" to "int", "hijri_method" to "string", "hijri_starts" to "set", "welcomed_day" to "string", "counter_pull_shown" to "bool", "focus_hint_closed" to "bool",
        "place_name" to "string", "place_country" to "string", "place_zone" to "string", "adjustments" to "string", "high_latitude" to "string", "suhoor_before" to "int", "iftar_after" to "int",
        "khatm_on" to "bool", "khatm_minute" to "int", "prayers_muted" to "set",
        "lock_mode" to "string", "loosen_delay" to "string", "emergency_count" to "int", "emergency_minutes" to "int",
        "pass_app" to "string", "pass_until" to "long", "limits" to "set", "focus" to "set", "pause_first" to "bool", "prayer_focus" to "int", "pending" to "string",
        "latitude" to "float", "longitude" to "float", "method" to "string", "asr" to "string", "kept_choice" to "string", "use_published" to "bool", "updates_on" to "bool", "updates_file" to "string", "updates_holidays" to "string", "updates_country" to "string", "updates_checked" to "long", "updates_tried" to "long",
        "quran_on" to "bool", "quran_minute" to "int", "amal_on" to "bool", "amal_minute" to "int", "prayers_on" to "bool", "prayers_before" to "int",
        "quiet_on" to "bool", "quiet_from" to "int", "quiet_to" to "int", "follow_place" to "bool", "followed_at" to "long", "salah_on_today" to "bool",
        "sunrise_on" to "bool", "suhoor_on" to "bool", "suhoor_lead" to "int", "iftar_on" to "bool", "ramadan_on" to "bool",
        "adhan_on" to "bool", "adhan_file" to "string", "adhan_fajr" to "string", "adhan_volume" to "int", "adhan_fajr_silent" to "bool",
        "enabled" to "bool", "packages" to "set", "emergency_until" to "long",
    )

    private val stores: Map<String, DataStore<Preferences>> get() = allStores(context)

    /** Personal records of worship. They are only in a file when the user says so. */
    private val personal = mapOf(SALAH to Record.SALAH, FAST to Record.FASTING, FAST_OLDER to Record.FASTING)

    /** The personal records that are not among [with] are left out of the file. */
    suspend fun export(with: Set<Record> = Record.entries.toSet()): String {
        val out = JSONObject().put("app", APP).put("format", FORMAT)
        val data = JSONObject()
        db.withTransaction {
            tables.filterKeys { personal[it] == null || personal[it] in with }.forEach { (table, columns) ->
                val names = columns.keys.toList()
                val rows = JSONArray()
                db.openHelper.writableDatabase.query("SELECT ${names.joinToString()} FROM $table").use { c ->
                    while (c.moveToNext()) rows.put(JSONArray().apply { names.indices.forEach { put(c.value(it)) } })
                }
                data.put(table, JSONObject().put("columns", JSONArray(names)).put("rows", rows))
            }
        }
        val prefs = JSONObject()
        stores.forEach { (name, store) ->
            prefs.put(name, JSONObject().apply {
                store.data.first().asMap().filterKeys { it.name !in momentary }.forEach { (key, value) -> encode(value)?.let { put(key.name, it) } }
            })
        }
        return out.put("tables", data).put("settings", prefs).toString()
    }

    /**
     * Replaces the current data with the backup. The whole file is checked before anything changes.
     * A file without the prayer or fasting record leaves the one on this phone as it is.
     */
    suspend fun restore(json: String) {
        val (rows, prefs) = try {
            parse(json)
        } catch (e: InvalidBackupException) {
            throw e
        } catch (e: Exception) {
            throw InvalidBackupException("Unreadable backup", e)
        }
        db.withTransaction {
            val sql = db.openHelper.writableDatabase
            tables.keys.filter { it !in personal || it in rows }.forEach { sql.execSQL("DELETE FROM $it") }
            rows.forEach { (table, parsed) ->
                val marks = parsed.columns.joinToString { "?" }
                parsed.rows.forEach {
                    sql.execSQL("INSERT OR REPLACE INTO $table(${parsed.columns.joinToString()}) VALUES($marks)", it.toTypedArray())
                }
            }
        }
        stores.forEach { (name, store) ->
            store.edit { p ->
                p.clear()
                prefs[name].orEmpty().forEach { it(p) }
            }
        }
    }

    /** Throws [InvalidBackupException] when [json] cannot be restored. Changes nothing. */
    fun check(json: String) {
        try { parse(json) } catch (e: InvalidBackupException) { throw e } catch (e: Exception) { throw InvalidBackupException("Unreadable backup", e) }
    }

    // In Balanced and Strict a restore waits like any other softer rule; its file is kept here until then.
    private val waiting get() = java.io.File(context.filesDir, "waiting-restore.json")
    fun keepForLater(json: String) { check(json); waiting.writeText(json) }
    fun forgetKept() { waiting.delete() }
    suspend fun restoreKept() {
        val json = waiting.takeIf { it.exists() }?.readText() ?: return
        waiting.delete()
        restore(json)
    }

    suspend fun deleteEverything() {
        db.withTransaction { tables.keys.forEach { db.openHelper.writableDatabase.execSQL("DELETE FROM $it") } }
        stores.values.forEach { store -> store.edit { it.clear() } }
        waiting.delete()
        AdhanLibrary.folder(context).deleteRecursively()
    }

    private class Rows(val columns: List<String>, val rows: List<List<Any?>>)

    private fun parse(json: String): Pair<Map<String, Rows>, Map<String, List<(androidx.datastore.preferences.core.MutablePreferences) -> Unit>>> {
        val root = JSONObject(json)
        if (root.optString("app") != APP) throw InvalidBackupException("Not a Duljah backup")
        if (root.getInt("format") > FORMAT) throw InvalidBackupException("Backup from a newer version")
        val data = root.getJSONObject("tables")
        val rows = tables.filterKeys(data::has).mapValues { (table, checks) ->
            val columns = data.getJSONObject(table).getJSONArray("columns").let { a -> List(a.length()) { a.getString(it) } }
            val missing = checks.keys - columns.toSet()
            if (!checks.keys.containsAll(columns) || columns.toSet().size != columns.size || missing.any { "$table.$it" !in addedLater }) throw InvalidBackupException("Unexpected columns in $table")
            val list = data.getJSONObject(table).getJSONArray("rows")
            Rows(columns, List(list.length()) { r ->
                val row = list.getJSONArray(r)
                columns.mapIndexed { i, column ->
                    val v = row.get(i).let { if (it == JSONObject.NULL) null else it }
                    if (!checks.getValue(column)(v)) throw InvalidBackupException("Bad value in $table.$column")
                    v
                }.also {
                    if ("aside" in columns && number(it[columns.indexOf("aside")])!! > number(it[columns.indexOf("count")])!!) throw InvalidBackupException("Bad value in $table.aside")
                }
            })
        }
        val saved = root.getJSONObject("settings")
        val prefs = stores.keys.filter(saved::has).associateWith { name ->
            val o = saved.getJSONObject(name)
            o.keys().asSequence().map { key ->
                if (o.getJSONArray(key).getString(0) != settingTypes[key]) throw InvalidBackupException("Bad setting $name.$key")
                key to decode(key, o.getJSONArray(key))
            }.filter { it.first !in momentary }.map { it.second }.toList()
        }
        return rows to prefs
    }

    private companion object {
        const val SALAH = "salah"
        const val FAST = "fast"
        const val FAST_OLDER = "fast_older"
        const val APP = "duljah"
        const val FORMAT = 2

        fun number(v: Any?): Long? = (v as? Int)?.toLong() ?: v as? Long
        fun positive(v: Any?) = (number(v) ?: 0) > 0
        fun count(v: Any?) = (number(v) ?: -1) in 0..Int.MAX_VALUE
        fun flag(v: Any?) = number(v) in 0L..1L
        fun text(v: Any?) = v is String
        fun ayah(v: Any?) = (number(v) ?: -1) in 0 until KhatmMath.TOTAL_AYAHS
        fun day(v: Any?) = v is String && runCatching { LocalDate.parse(v).toString() == v }.getOrDefault(false)

        private operator fun LongRange.contains(v: Long?): Boolean = v != null && v >= first && v <= last

        fun Cursor.value(i: Int): Any = when (getType(i)) {
            Cursor.FIELD_TYPE_NULL -> JSONObject.NULL
            Cursor.FIELD_TYPE_INTEGER -> getLong(i)
            else -> getString(i)
        }

        /** Preferences are stored with their type: ["int", 5]. */
        fun encode(value: Any): JSONArray? = when (value) {
            is Boolean -> JSONArray().put("bool").put(value)
            is Int -> JSONArray().put("int").put(value)
            is Long -> JSONArray().put("long").put(value)
            is Float -> JSONArray().put("float").put(value.toDouble())
            is String -> JSONArray().put("string").put(value)
            is Set<*> -> JSONArray().put("set").put(JSONArray(value.toList()))
            else -> null
        }

        fun decode(key: String, v: JSONArray): (androidx.datastore.preferences.core.MutablePreferences) -> Unit =
            when (v.getString(0)) {
                "bool" -> v.getBoolean(1).let { x -> { it[booleanPreferencesKey(key)] = x } }
                "int" -> v.getInt(1).let { x -> { it[intPreferencesKey(key)] = x } }
                "long" -> v.getLong(1).let { x -> { it[longPreferencesKey(key)] = x } }
                "float" -> v.getDouble(1).toFloat().let { x -> { it[floatPreferencesKey(key)] = x } }
                "string" -> v.getString(1).let { x -> { it[stringPreferencesKey(key)] = x } }
                "set" -> v.getJSONArray(1).let { a -> List(a.length()) { a.getString(it) }.toSet() }
                    .let { x -> { it[stringSetPreferencesKey(key)] = x } }
                else -> throw InvalidBackupException("Unknown setting type")
            }
    }
}

/** Every settings file of the app. A new one must be added here, so backup and delete cover it. */
internal fun allStores(context: Context): Map<String, DataStore<Preferences>> = mapOf(
    "goals" to context.goalStore,
    "reader" to context.readerStore,
    "settings" to context.settingsStore,
    "prayer" to context.prayerStore,
    "reminders" to context.reminderStore,
    "lock" to context.lockStore,
    "updates" to context.updateStore,
)
