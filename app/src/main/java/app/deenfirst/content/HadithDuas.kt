// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.content

/** One text in the three languages of the app. */
data class Trio(val bn: String, val en: String, val ar: String) {
    fun of(language: String) = when (language) { "bn" -> bn; "ar" -> ar; else -> en }
}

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
) {
    fun link(language: String) = "https://hadeethenc.com/$language/browse/hadith/$id"
}

/** The hadiths and the version of each language they were taken from, which the publisher asks to name. */
data class HadithDuas(val version: Trio, val all: List<HadithDua>) {
    companion object {
        const val ASSET = "dua/hadith.tsv"

        fun parse(lines: Sequence<String>): HadithDuas {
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
                    HadithDua(
                        id = p[0], section = DuaSection.entries.first { it.id == p[1] }, review = ScholarReview.parse(p[2]),
                        label = Trio(whole(3), whole(4), whole(5)),
                        recite = p[6].split(';').filter { it.isNotEmpty() }.map { it.substringBefore('-').toInt() until it.substringAfter('-').toInt() },
                        text = Trio(ar = whole(7), en = whole(8), bn = whole(9)),
                        grade = Trio(ar = whole(10), en = whole(11), bn = whole(12)),
                        collected = Trio(ar = whole(13), en = whole(14), bn = whole(15)),
                        note = if (p[16].isEmpty()) null else Trio(whole(16), whole(17), whole(18)),
                    )
                },
            )
        }
    }
}
