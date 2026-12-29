// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app.content

import android.content.Context
import com.duljah.app.data.Place
import java.text.Normalizer
import java.util.Locale
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** [names]: the usual name first, then other spellings. [country] is an ISO code, [zone] an IANA time zone. */
data class City(val names: List<String>, val country: String, val latitude: Double, val longitude: Double, val zone: String) {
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

    /** The closest listed place and its distance in kilometres. */
    fun nearest(latitude: Double, longitude: Double): Pair<City, Double> =
        list.map { it to distance(latitude, longitude, it.latitude, it.longitude) }.minBy { it.second }

    /** Country and time zone for coordinates, taken from the closest listed place unless it is far away. */
    fun placeAt(latitude: Double, longitude: Double): Place {
        val city = nearest(latitude, longitude).takeIf { it.second < 500 }?.first
        return Place(latitude, longitude, null, city?.country, city?.zone)
    }

    companion object {
        private const val EARTH_KM = 6371.0

        private fun distance(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
            val a = sin(Math.toRadians(lat2 - lat1) / 2).pow(2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(Math.toRadians(lon2 - lon1) / 2).pow(2)
            return 2 * EARTH_KM * asin(sqrt(a.coerceIn(0.0, 1.0)))
        }

        const val ASSET = "cities/cities.tsv"

        suspend fun load(context: Context): Cities = withContext(Dispatchers.IO) {
            context.assets.open(ASSET).bufferedReader().useLines { parse(it) }
        }

        fun parse(lines: Sequence<String>): Cities = Cities(
            lines.filter { it.isNotBlank() }.map { line ->
                val (names, country, lat, lon, zone) = line.split('\t')
                City(names.split('|'), country, lat.toDouble(), lon.toDouble(), zone)
            }.toList(),
        )

        private val marks = Regex("[\\u0300-\\u036f]")

        /** Without accents, apostrophes and case, so "Rajshahi" finds "Rājshāhi". */
        internal fun plain(s: String): String = Normalizer.normalize(s.trim(), Normalizer.Form.NFD)
            .replace(marks, "").replace(Regex("['’‘`ʿʾ]"), "").lowercase(Locale.ROOT)
    }
}
