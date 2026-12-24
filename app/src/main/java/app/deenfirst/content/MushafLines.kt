// SPDX-License-Identifier: GPL-3.0-or-later
// Line breaks of the printed Madinah Mushaf (pure Kotlin, unit-tested). The Quran text itself is only read.
package app.deenfirst.content

/** One printed line of a Mushaf page. */
sealed interface MushafLine {
    data class SuraName(val sura: Int) : MushafLine

    /** [parts] in reading order: words with their pause marks, and ayah-end markers. */
    data class Words(val parts: List<String>, val centred: Boolean) : MushafLine
}

/** Rows of [ASSET]: how many words stand on each line of each of the 604 pages. */
class MushafLines(private val rows: List<List<String>>) {
    val pageCount: Int get() = rows.size

    /** The lines of a page, cut from the verbatim text in [arabic] (one entry per ayah). */
    fun page(index: QuranIndex, arabic: Array<String>, page: Int): List<MushafLine> {
        val ayahs = index.pageRange(page)
        val words = ArrayDeque<String>()
        /** Parts that follow the word with the same position: only ayah-end markers. */
        val ends = HashMap<Int, String>()
        val basmala = HashMap<Int, List<String>>()
        var count = 0
        for (i in ayahs) {
            var w = words(arabic[i])
            val sura = index.suraOf(i).index
            if (index.ayaOf(i) == 1 && hasOwnBasmala(sura)) {
                basmala[count] = w.take(BASMALA_WORDS)
                w = w.drop(BASMALA_WORDS)
            }
            words += w
            count += w.size
            ends[count] = ayahMarker(index.ayaOf(i))
        }
        var used = 0
        return rows[page - 1].map { item ->
            when (item) {
                // The heading can stand at the foot of the page before its sura.
                "S" -> MushafLine.SuraName(if (used < count) index.suraOf(ayahAt(index, ayahs, ends, used)).index else index.suraOf(ayahs.last + 1).index)
                "B" -> MushafLine.Words(basmala[used] ?: words(arabic[ayahs.last + 1]).take(BASMALA_WORDS), centred = true)
                else -> {
                    val n = item.removeSuffix("c").toInt()
                    val parts = ArrayList<String>(n + 2)
                    repeat(n) {
                        parts += words.removeFirst()
                        used++
                        ends[used]?.let(parts::add)
                    }
                    MushafLine.Words(parts, centred = item.endsWith("c"))
                }
            }
        }
    }

    private fun ayahAt(index: QuranIndex, ayahs: IntRange, ends: Map<Int, String>, word: Int): Int =
        ayahs.first + ends.keys.count { it <= word }

    companion object {
        const val ASSET = "mushaf/madina-lines.txt"
        private const val BASMALA_WORDS = 4

        fun parse(lines: Sequence<String>): MushafLines =
            MushafLines(lines.filter { it.isNotBlank() && !it.startsWith("#") }.map { it.trim().split(' ') }.toList())

        /** In Al-Fatihah the basmala is an ayah of its own, and At-Tawbah has none. */
        private fun hasOwnBasmala(sura: Int) = sura != 1 && sura != 9

        /** Words as printed: a pause or sajdah sign stays with the word before it, a rub-el-hizb sign with the word after it. */
        internal fun words(ayah: String): List<String> {
            val out = ArrayList<String>()
            var before = ""
            for (t in ayah.split(' ')) when {
                t.any { it in '\u0621'..'\u064A' || it == '\u0671' } -> { out += before + t; before = "" }
                out.isEmpty() || t == "\u06DE" -> before += "$t "
                else -> out[out.lastIndex] += " $t"
            }
            return out
        }
    }
}
