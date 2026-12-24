// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.content

import android.content.Context
import java.text.Normalizer
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** [names]: the usual name first, then other spellings. [country] is an ISO code. */
data class City(val names: List<String>, val country: String, val latitude: Double, val longitude: Double) {
    /** Bangladeshi districts also carry their Bengali name. */
    fun name(language: String): String = if (language == "bn") names.last() else names.first()
}

/** The bundled city list (GeoNames, CC BY 4.0), so that a place can be chosen without internet or location. */
class Cities(private val list: List<City>) {
    private val keys = list.map { c -> c.names.map(::plain) }

    /** Largest cities first; names that begin with the text come before names that contain it. */
    fun search(text: String, limit: Int = 30): List<City> {
        val q = plain(text)
        if (q.length < 2) return emptyList()
        val starts = list.indices.filter { i -> keys[i].any { it.startsWith(q) } }
        val contains = if (starts.size >= limit) emptyList() else list.indices.filter { i -> keys[i].none { it.startsWith(q) } && keys[i].any { q in it } }
        return (starts + contains).take(limit).map(list::get)
    }

    companion object {
        const val ASSET = "cities/cities.tsv"

        suspend fun load(context: Context): Cities = withContext(Dispatchers.IO) {
            context.assets.open(ASSET).bufferedReader().useLines { parse(it) }
        }

        fun parse(lines: Sequence<String>): Cities = Cities(
            lines.filter { it.isNotBlank() }.map { line ->
                val (names, country, lat, lon) = line.split('\t')
                City(names.split('|'), country, lat.toDouble(), lon.toDouble())
            }.toList(),
        )

        private val marks = Regex("[\\u0300-\\u036f]")

        /** Without accents, apostrophes and case, so "Rajshahi" finds "Rājshāhi". */
        internal fun plain(s: String): String = Normalizer.normalize(s.trim(), Normalizer.Form.NFD)
            .replace(marks, "").replace(Regex("['’‘`ʿʾ]"), "").lowercase(Locale.ROOT)
    }
}
