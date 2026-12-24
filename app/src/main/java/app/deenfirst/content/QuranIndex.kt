// SPDX-License-Identifier: GPL-3.0-or-later
// Position arithmetic over the 6236 ayahs (pure Kotlin, unit-tested).
package app.deenfirst.content

/**
 * Every ayah has a "global index" 0..6235 in mushaf order.
 * Pages (604), juz (30) and suras (114) are ranges of global indices.
 */
class QuranIndex(val metadata: QuranMetadata) {
    val suras: List<SuraInfo> = metadata.suras
    val total: Int = suras.sumOf { it.ayas }

    private val suraStarts = IntArray(suras.size) { suras[it].start }
    private val pageStarts = IntArray(metadata.pages.size) { globalIndex(metadata.pages[it].sura, metadata.pages[it].aya) }
    private val juzStarts = IntArray(metadata.juz.size) { globalIndex(metadata.juz[it].sura, metadata.juz[it].aya) }

    val pageCount: Int get() = pageStarts.size
    val juzCount: Int get() = juzStarts.size

    fun globalIndex(sura: Int, aya: Int): Int {
        val s = suras[sura - 1]
        require(aya in 1..s.ayas) { "Sura $sura has no ayah $aya" }
        return s.start + aya - 1
    }

    fun suraOf(index: Int): SuraInfo = suras[floorIndex(suraStarts, index)]
    fun ayaOf(index: Int): Int = index - suraOf(index).start + 1

    /** 1-based page number (Medina Mushaf, 604 pages). */
    fun pageOf(index: Int): Int = floorIndex(pageStarts, index) + 1
    fun juzOf(index: Int): Int = floorIndex(juzStarts, index) + 1

    fun pageStart(page: Int): Int = pageStarts[page - 1]
    fun juzStart(juz: Int): Int = juzStarts[juz - 1]
    fun isPageStart(index: Int): Boolean = pageStarts.binarySearch(index) >= 0

    /** Global indices of a page, e.g. for counting pages read. */
    fun pageRange(page: Int): IntRange =
        pageStart(page) until (if (page < pageCount) pageStart(page + 1) else total)

    /** Global indices of a juz. */
    fun juzRange(juz: Int): IntRange =
        juzStart(juz) until (if (juz < juzCount) juzStart(juz + 1) else total)

    private fun floorIndex(starts: IntArray, index: Int): Int {
        require(index in 0 until total) { "Index $index out of range" }
        val i = starts.binarySearch(index)
        return if (i >= 0) i else -i - 2
    }
}

/** Ornate ayah-end marker with Arabic-Indic digits, e.g. ﴿١٢﴾. Display only; the text itself is never changed. */
fun ayahMarker(aya: Int): String =
    "﴿" + aya.toString().map { ('٠' + (it - '0')) }.joinToString("") + "﴾"
