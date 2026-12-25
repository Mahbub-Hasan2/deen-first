// SPDX-License-Identifier: GPL-3.0-or-later
// The user's own shelf of the Quran. It holds places only (global ayah indices); the text stays where it is.
package app.deenfirst.domain

/** Ayahs [first] to [last] (global indices, both included), always within one sura. */
data class Passage(val first: Int, val last: Int) {
    val size: Int get() = last - first + 1
    operator fun contains(ayah: Int) = ayah in first..last

    companion object {
        private val ALL = 0 until KhatmMath.TOTAL_AYAHS

        fun encode(list: List<Passage>): String = list.joinToString(",") { "${it.first}-${it.last}" }

        /** Skips what cannot be a passage, so that a damaged setting never stops the app. */
        fun decode(text: String): List<Passage> = text.split(',').mapNotNull { t ->
            val first = t.substringBefore('-').toIntOrNull()
            val last = t.substringAfter('-', "").toIntOrNull()
            if (first != null && last != null && first in ALL && last in first..ALL.last) Passage(first, last) else null
        }.distinct()

        /** Ayahs that follow each other are shown as one passage, but never across the end of a sura. */
        fun group(ayahs: Set<Int>, startsSura: (Int) -> Boolean): List<Passage> {
            val out = ArrayList<Passage>()
            ayahs.sorted().forEach { a ->
                val before = out.lastOrNull()
                if (before != null && before.last == a - 1 && !startsSura(a)) out[out.lastIndex] = Passage(before.first, a) else out += Passage(a, a)
            }
            return out
        }
    }
}

object SuraList {
    /** Where a new user's own row of suras begins. Suggestions only; the user changes them freely. */
    val SUGGESTED = listOf(1, 112, 113, 114, 18, 67, 55, 36)

    fun encode(suras: List<Int>): String = suras.joinToString(",")
    fun decode(text: String): List<Int> = text.split(',').mapNotNull { it.toIntOrNull()?.takeIf { s -> s in 1..114 } }.distinct()
}

/** The item at [index] moved by [by] places, as far as the list allows. */
fun <T> List<T>.moved(index: Int, by: Int): List<T> {
    val to = (index + by).coerceIn(indices)
    return toMutableList().apply { add(to, removeAt(index)) }
}

/**
 * One time a sura was opened and stayed open. It says where the user went, not what they read:
 * reading is counted elsewhere, by what was in view and for how long. A row with [ayah] tells of that ayah only;
 * the sura has a row of its own.
 */
data class Opened(val at: Long, val sura: Int, val ayah: Int? = null)

/** What was opened, newest first and most often first. */
data class OpenedSummary<T>(val recent: List<Pair<T, Long>>, val often: List<Pair<T, Int>>)

object OpenHistory {
    /** A sura must stay open this long; passing by is not opening. */
    const val SECONDS = 10
    /** Coming back within this time is the same visit. */
    const val SAME_VISIT_MILLIS = 30 * 60_000L
    /** Older visits are forgotten. */
    const val KEEP_MILLIS = 90 * 24 * 60 * 60_000L

    fun suras(all: List<Opened>): OpenedSummary<Int> = summary(all) { o -> o.sura.takeIf { o.ayah == null } }
    fun ayahs(all: List<Opened>): OpenedSummary<Int> = summary(all) { it.ayah }

    private fun summary(all: List<Opened>, key: (Opened) -> Int?): OpenedSummary<Int> {
        val groups = all.filter { key(it) != null }.groupBy { key(it)!! }
        val last = groups.mapValues { (_, v) -> v.maxOf { it.at } }
        return OpenedSummary(
            recent = last.toList().sortedByDescending { it.second },
            // Once is not often.
            often = groups.mapValues { it.value.size }.filterValues { it > 1 }.toList().sortedWith(compareByDescending<Pair<Int, Int>> { it.second }.thenByDescending { last.getValue(it.first) }),
        )
    }
}

/** Counts how long each sura is open in one visit to the reader. Tells once per sura when it is long enough. */
class OpenClock {
    private val seconds = HashMap<Int, Int>()
    fun second(sura: Int): Boolean = seconds.merge(sura, 1, Int::plus) == OpenHistory.SECONDS
}
