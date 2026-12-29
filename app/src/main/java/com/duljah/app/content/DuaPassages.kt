// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app.content

/** How far a piece of religious content has been checked. Each step needs the ones before it. */
enum class Verification { PENDING_SOURCE, SOURCE_VERIFIED, LICENSE_VERIFIED, PENDING_SCHOLAR, SCHOLAR_VERIFIED }

enum class DuaSection(val id: String) {
    MORNING_EVENING("morning_evening"), NIGHT("night"), PRAYER("prayer"), DAILY("daily"), NEED("need"), ALWAYS("always"), QURAN("quran")
}

/** A hadith by its collection and number; no wording is kept. */
data class HadithRef(val collection: Collection, val number: Int) {
    enum class Collection(val id: String) { BUKHARI("bukhari"), MUSLIM("muslim"), ABU_DAWUD("abudawud"), TIRMIDHI("tirmidhi") }
}

/** Who reviewed it and when, as in the written review. */
data class ScholarReview(val name: String, val date: String) {
    companion object {
        /** "-" for none yet, else "name; yyyy-mm-dd". */
        fun parse(s: String): ScholarReview? {
            if (s == "-") return null
            val parts = s.split(';').map { it.trim() }
            require(parts.size == 2 && parts[0].isNotEmpty() && Regex("""\d{4}-\d{2}-\d{2}""").matches(parts[1])) { "A review needs a name and a date: $s" }
            return ScholarReview(parts[0], parts[1])
        }
    }
}

/** A passage of the Quran, named only by its place. What is shown is always the bundled text of the Quran itself. */
data class DuaPassage(
    val id: String,
    val section: DuaSection,
    val sura: Int,
    val first: Int,
    val last: Int,
    /** Where the time of reciting it comes from. */
    val refs: List<HadithRef>,
    val sourceChecked: Boolean,
    val licenceChecked: Boolean,
    val review: ScholarReview?,
) {
    /** The step reached. A review counts only when source and licence are clear too. */
    val status: Verification
        get() = when {
            !sourceChecked -> Verification.PENDING_SOURCE
            !licenceChecked -> Verification.SOURCE_VERIFIED
            review == null -> Verification.PENDING_SCHOLAR
            else -> Verification.SCHOLAR_VERIFIED
        }

    /** Content of unknown origin or without permission is never shown, whatever else is said about it. */
    val mayBeShown: Boolean get() = sourceChecked && licenceChecked

    companion object {
        const val ASSET = "dua/passages.tsv"

        fun parse(lines: Sequence<String>): List<DuaPassage> = lines.map { it.trimEnd('\r') }.filter { it.isNotBlank() && !it.startsWith("#") }.map { line ->
            val p = line.split('|')
            require(p.size == 9) { "Bad line: $line" }
            fun yes(s: String) = when (s) { "yes" -> true; "no" -> false; else -> throw IllegalArgumentException("Neither yes nor no: $line") }
            DuaPassage(
                id = p[0], section = DuaSection.entries.first { it.id == p[1] }, sura = p[2].toInt(), first = p[3].toInt(), last = p[4].toInt(),
                refs = p[5].split(';').filter { it.isNotEmpty() }.map { r ->
                    HadithRef(HadithRef.Collection.entries.first { it.id == r.substringBefore(':') }, r.substringAfter(':').toInt())
                },
                sourceChecked = yes(p[6]), licenceChecked = yes(p[7]),
                review = ScholarReview.parse(p[8]),
            )
        }.toList()
    }
}
