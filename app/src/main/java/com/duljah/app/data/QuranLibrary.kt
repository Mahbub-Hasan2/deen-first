// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.room.withTransaction
import com.duljah.app.content.QuranIndex
import com.duljah.app.data.db.OpenedEntity
import com.duljah.app.data.db.UserDatabase
import com.duljah.app.domain.OpenHistory
import com.duljah.app.domain.Opened
import com.duljah.app.domain.Passage
import com.duljah.app.domain.SuraList
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

data class Shelf(
    /** Suras close at hand, in the user's order. */
    val shortcuts: List<Int> = SuraList.SUGGESTED,
    val favoriteSuras: List<Int> = emptyList(),
    /** The user's own daily recitation. It sets no target. */
    val daily: List<Passage> = emptyList(),
    /** Where each longer sura was left, by sura number. */
    val places: Map<Int, Int> = emptyMap(),
    /** The last ayah of a visit beside the main reading, if that was the latest one. */
    val sidePlace: Int? = null,
    val suggestAyahs: Boolean = true,
    val keepHistory: Boolean = true,
)

/** The personal part of the Quran tab. Single ayahs are the bookmarks of [ReaderPrefs]. Stored only on the device. */
class QuranLibrary(private val context: Context, private val db: UserDatabase) {
    private val shortcutsKey = stringPreferencesKey("sura_shortcuts")
    private val favoritesKey = stringPreferencesKey("favorite_suras")
    private val dailyKey = stringPreferencesKey("daily_passages")
    private val placesKey = stringPreferencesKey("sura_places")
    private val sideKey = intPreferencesKey("side_index")
    private val suggestKey = booleanPreferencesKey("suggest_ayahs")
    private val historyKey = booleanPreferencesKey("keep_history")
    private val lastKey = intPreferencesKey("last_index")
    private val bookmarksKey = stringSetPreferencesKey("bookmarks")

    val shelf: Flow<Shelf> = context.readerStore.data.map(::read)

    private fun read(p: Preferences) = Shelf(
        shortcuts = p[shortcutsKey]?.let(SuraList::decode) ?: SuraList.SUGGESTED,
        favoriteSuras = SuraList.decode(p[favoritesKey].orEmpty()),
        daily = Passage.decode(p[dailyKey].orEmpty()),
        places = places(p),
        sidePlace = p[sideKey],
        suggestAyahs = p[suggestKey] ?: true,
        keepHistory = p[historyKey] ?: true,
    )

    private fun places(p: Preferences): Map<Int, Int> = p[placesKey].orEmpty().split(',').mapNotNull { t ->
        val sura = t.substringBefore(':').toIntOrNull()?.takeIf { it in 1..114 }
        val ayah = t.substringAfter(':', "").toIntOrNull()
        if (sura != null && ayah != null) sura to ayah else null
    }.toMap()

    suspend fun setShortcuts(suras: List<Int>) = context.readerStore.edit { it[shortcutsKey] = SuraList.encode(suras) }

    suspend fun toggleFavorite(sura: Int) = context.readerStore.edit {
        val now = SuraList.decode(it[favoritesKey].orEmpty())
        it[favoritesKey] = SuraList.encode(if (sura in now) now - sura else now + sura)
    }

    suspend fun setFavorites(suras: List<Int>) = context.readerStore.edit { it[favoritesKey] = SuraList.encode(suras) }

    suspend fun setDaily(list: List<Passage>) = context.readerStore.edit { it[dailyKey] = Passage.encode(list.distinct()) }

    suspend fun addDaily(passage: Passage) = context.readerStore.edit {
        it[dailyKey] = Passage.encode((Passage.decode(it[dailyKey].orEmpty()) + passage).distinct())
    }

    /** All ayahs of [passage] become bookmarks, or none of them stays one. */
    suspend fun setBookmarked(passage: Passage, on: Boolean) = context.readerStore.edit {
        val ayahs = (passage.first..passage.last).map(Int::toString).toSet()
        val now = it[bookmarksKey].orEmpty()
        it[bookmarksKey] = if (on) now + ayahs else now - ayahs
    }

    suspend fun setSuggestAyahs(on: Boolean) = context.readerStore.edit { it[suggestKey] = on }

    /**
     * Keeps where the reader is. A visit from the shelf ([side]) leaves the place of the main reading alone,
     * so that Al-Mulk in the evening does not lose the place in a Khatm.
     */
    suspend fun setPosition(index: QuranIndex, ayah: Int, side: Boolean) = context.readerStore.edit {
        if (side) it[sideKey] = ayah
        else { it[lastKey] = ayah; it.remove(sideKey) }
        val sura = index.suraOf(ayah).index
        val now = places(it)
        val next = if (isMidway(index, ayah)) now + (sura to ayah) else now - sura
        if (next != now) it[placesKey] = next.entries.joinToString(",") { (s, a) -> "$s:$a" }
    }

    val history: Flow<List<Opened>> = db.opened().all().map { rows -> rows.map { Opened(it.at, it.sura, it.ayah) } }

    /** Writes down that a sura stayed open, unless the user turned that off or it is still the same visit. */
    suspend fun addOpened(sura: Int, ayah: Int?, now: Long = System.currentTimeMillis()) {
        if (!shelf.first().keepHistory) return
        db.withTransaction {
            db.opened().forgetBefore(now - OpenHistory.KEEP_MILLIS)
            val last = if (ayah == null) db.opened().lastOfSura(sura) else db.opened().lastOfAyah(ayah)
            if (last == null || now - last !in 0 until OpenHistory.SAME_VISIT_MILLIS) db.opened().add(OpenedEntity(at = now, sura = sura, ayah = ayah))
        }
    }

    suspend fun setKeepHistory(on: Boolean) = context.readerStore.edit { it[historyKey] = on }

    suspend fun clearHistory() = db.opened().clear()

    companion object {
        /** True where it is worth asking whether to go on: past the first page of a sura and before its last. */
        fun isMidway(index: QuranIndex, ayah: Int): Boolean {
            val sura = index.suraOf(ayah)
            return index.pageOf(ayah) > index.pageOf(sura.start) && index.pageOf(ayah) < index.pageOf(sura.start + sura.ayas - 1)
        }
    }
}
