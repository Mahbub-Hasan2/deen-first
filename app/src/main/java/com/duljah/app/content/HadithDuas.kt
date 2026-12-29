// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app.content

/** One text in the three languages of the app. */
data class Trio(val bn: String, val en: String, val ar: String) {
    fun of(language: String) = when (language) { "bn" -> bn; "ar" -> ar; else -> en }
}

/** Words of HadeethEnc.com, and the number of the hadith they were taken from when it is another one than that beside them. */
data class Quoted(val text: String, val from: String?)

/** When a part is said, where the hadith tells it. */
enum class DuaMoment(val id: String) { MORNING("morning"), EVENING("evening"), MORNING_BEGINS("morning_begins"), ENTER("enter"), LEAVE("leave") }

/** A passage of the Quran by its place. */
data class QuranPlace(val sura: Int, val first: Int, val last: Int)

/**
 * What is said, for reading it directly: either [arabic] with its translation, all of it exact words of the publisher, or a
 * passage of the [quran]. [times] is 0 where the hadith names no number. A translation without these words is null.
 */
data class DuaPart(val times: Int, val moment: DuaMoment?, val arabic: Quoted?, val bn: Quoted?, val en: Quoted?, val quran: QuranPlace?)

/**
 * A whole hadith as HadeethEnc.com publishes it: words, grade and collection are theirs and stay unchanged.
 * [label] and [note] are the app's own words. [recite] are the places in the Arabic that are said as a supplication or dhikr.
 */
data class HadithDua(
    val id: String,
    val section: DuaSection,
    val review: ScholarReview?,
    val label: Trio,
    val recite: List<IntRange>,
    val text: Trio,
    val grade: Trio,
    val collected: Trio,
    val note: Trio?,
    val parts: List<DuaPart>,
) {
    fun link(language: String) = "https://hadeethenc.com/$language/browse/hadith/$id"
}

/** The hadiths and the version of each language they were taken from, which the publisher asks to name. */
data class HadithDuas(val version: Trio, val all: List<HadithDua>) {
    companion object {
        const val ASSET = "dua/hadith.tsv"
        const val PARTS = "dua/parts.tsv"
        private val place = Regex("""(\d+)-(\d+)""")
        private val quoted = Regex("""(\d+):(.+)""")
        private val passage = Regex("""(\d+):(\d+)-(\d+)""")

        private fun part(p: List<String>, text: Trio): DuaPart {
            fun words(i: Int, whole: String): Quoted? {
                if (p[i].isEmpty()) return null
                place.matchEntire(p[i])?.let { m -> return Quoted(whole.substring(m.groupValues[1].toInt(), m.groupValues[2].toInt()), null) }
                val m = requireNotNull(quoted.matchEntire(p[i])) { "Bad words: ${p[0]}" }
                return Quoted(m.groupValues[2], m.groupValues[1])
            }
            val quran = if (p[6].isEmpty()) null else requireNotNull(passage.matchEntire(p[6])) { "Bad passage: ${p[0]}" }.groupValues.let { QuranPlace(it[1].toInt(), it[2].toInt(), it[3].toInt()) }
            return DuaPart(
                times = p[1].toInt(), moment = if (p[2] == "-") null else DuaMoment.entries.first { it.id == p[2] },
                arabic = words(3, text.ar), bn = words(4, text.bn), en = words(5, text.en), quran = quran,
            ).also { require((it.arabic == null) != (it.quran == null)) { "Neither or both: ${p[0]}" } }
        }

        fun parse(lines: Sequence<String>, partLines: Sequence<String>): HadithDuas {
            val parts = partLines.filter { it.isNotBlank() && !it.startsWith("#") }.map { l -> l.trimEnd('\r').split('\t').also { require(it.size == 7) { "Bad part: $l" } } }.groupBy { it[0] }
            val (head, rows) = lines.filter { it.isNotBlank() }.partition { it.startsWith("#") }
            fun said(what: String) = requireNotNull(head.firstOrNull { it.startsWith("# $what:") }?.substringAfter(':')?.trim()?.ifEmpty { null }) { "No $what" }
            said("source"); said("licence")
            val versions = said("version").split(';').associate { v -> v.trim().split(' ').let { it[0] to it[1] } }
            return HadithDuas(
                Trio(versions.getValue("bn"), versions.getValue("en"), versions.getValue("ar")),
                rows.map { line ->
                    val p = line.trimEnd('\r').split('\t')
                    require(p.size == 19) { "Bad line: ${line.take(60)}" }
                    fun whole(i: Int) = p[i].replace("\\n", "\n").also { require(it.isNotBlank()) { "Column $i is empty: ${p[0]}" } }
                    val text = Trio(ar = whole(7), en = whole(8), bn = whole(9))
                    HadithDua(
                        id = p[0], section = DuaSection.entries.first { it.id == p[1] }, review = ScholarReview.parse(p[2]),
                        label = Trio(whole(3), whole(4), whole(5)),
                        recite = p[6].split(';').filter { it.isNotEmpty() }.map { it.substringBefore('-').toInt() until it.substringAfter('-').toInt() },
                        text = text,
                        grade = Trio(ar = whole(10), en = whole(11), bn = whole(12)),
                        collected = Trio(ar = whole(13), en = whole(14), bn = whole(15)),
                        note = if (p[16].isEmpty()) null else Trio(whole(16), whole(17), whole(18)),
                        parts = requireNotNull(parts[p[0]]) { "Nothing to say: ${p[0]}" }.map { part(it, text) },
                    )
                },
            )
        }
    }
}
