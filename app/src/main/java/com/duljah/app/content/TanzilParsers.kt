// SPDX-License-Identifier: GPL-3.0-or-later
// Pure-Kotlin parsers for the bundled Tanzil files (no Android dependency, so they are unit-tested on the JVM).
// The files themselves are never modified: we only read them.
package com.duljah.app.content

import com.duljah.app.adhan.AdhanLibrary
import java.security.MessageDigest

/** One line of a Tanzil "sura|aya|text" file: the Quran text or a translation. */
data class AyahText(val sura: Int, val aya: Int, val text: String)

data class SuraInfo(
    val index: Int,
    val ayas: Int,
    /** Number of ayahs before this sura (0-based global position of its first ayah). */
    val start: Int,
    val name: String,
    val transliteratedName: String,
    val englishName: String,
    val type: String,
    val revelationOrder: Int,
    val rukus: Int,
    /** From a list with a known source and licence; see [SuraNames]. */
    val bengaliName: String? = null,
)

/** A position in the Quran where a page, juz, quarter etc. begins. */
data class AyahRef(val index: Int, val sura: Int, val aya: Int)

data class Sajda(val index: Int, val sura: Int, val aya: Int, val type: String)

data class QuranMetadata(
    val suras: List<SuraInfo>,
    val juz: List<AyahRef>,
    val hizbQuarters: List<AyahRef>,
    val manzils: List<AyahRef>,
    val rukus: List<AyahRef>,
    val pages: List<AyahRef>,
    val sajdas: List<Sajda>,
)

object TanzilParsers {

    /** Parses "sura|aya|text" lines; skips the comment block (lines starting with '#') and blank lines. */
    fun parseAyahLines(lines: Sequence<String>): List<AyahText> =
        lines.map { it.trimEnd('\r') }
            .filter { it.isNotBlank() && !it.startsWith("#") }
            .map { line ->
                val first = line.indexOf('|')
                val second = line.indexOf('|', first + 1)
                require(first > 0 && second > first) { "Bad line: ${line.take(40)}" }
                AyahText(
                    sura = line.substring(0, first).toInt(),
                    aya = line.substring(first + 1, second).toInt(),
                    text = line.substring(second + 1),
                )
            }.toList()

    private val tag = Regex("""<(\w+)\s+([^>]*?)/?>""")
    private val attr = Regex("""(\w+)="([^"]*)"""")

    private fun attrs(s: String) = attr.findAll(s).associate { it.groupValues[1] to it.groupValues[2] }

    /** Parses Tanzil quran-data.xml (simple, flat, attribute-only elements). */
    fun parseMetadata(xml: String): QuranMetadata {
        val suras = mutableListOf<SuraInfo>()
        val juz = mutableListOf<AyahRef>()
        val quarters = mutableListOf<AyahRef>()
        val manzils = mutableListOf<AyahRef>()
        val rukus = mutableListOf<AyahRef>()
        val pages = mutableListOf<AyahRef>()
        val sajdas = mutableListOf<Sajda>()
        for (m in tag.findAll(xml)) {
            val a = attrs(m.groupValues[2])
            fun ref() = AyahRef(a.getValue("index").toInt(), a.getValue("sura").toInt(), a.getValue("aya").toInt())
            when (m.groupValues[1]) {
                "sura" -> suras += SuraInfo(
                    index = a.getValue("index").toInt(),
                    ayas = a.getValue("ayas").toInt(),
                    start = a.getValue("start").toInt(),
                    name = a.getValue("name"),
                    transliteratedName = a.getValue("tname"),
                    englishName = a.getValue("ename"),
                    type = a.getValue("type"),
                    revelationOrder = a.getValue("order").toInt(),
                    rukus = a.getValue("rukus").toInt(),
                )
                "juz" -> juz += ref()
                "quarter" -> quarters += ref()
                "manzil" -> manzils += ref()
                "ruku" -> rukus += ref()
                "page" -> pages += ref()
                "sajda" -> sajdas += Sajda(
                    a.getValue("index").toInt(), a.getValue("sura").toInt(),
                    a.getValue("aya").toInt(), a.getValue("type"),
                )
            }
        }
        return QuranMetadata(suras, juz, quarters, manzils, rukus, pages, sajdas)
    }

    fun sha256Hex(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
}

/**
 * Expected SHA-256 of every bundled content file (must match content/SHA256SUMS).
 * The app can verify these before importing, so a damaged or altered file is never shown.
 */
object ContentChecksums {
    const val QURAN_TEXT = "tanzil/quran-uthmani.txt"
    const val TRANSLATION_EN_SAHIH = "tanzil/en.sahih.txt"
    const val TRANSLATION_BN_BENGALI = "tanzil/bn.bengali.txt"
    const val METADATA = "tanzil/quran-data.xml"

    val expected: Map<String, String> = mapOf(
        QURAN_TEXT to "7f30c647331a61100ebf24a80507dc0fcdd9f2df97f1312b5b2dfcb982a7f326",
        TRANSLATION_EN_SAHIH to "a1778a1a56695d9b59ae910809ec46d9f4a55f05961de51cd56e6ebcf9040883",
        TRANSLATION_BN_BENGALI to "175697eaa9b0106bb96ecb388ff145f02a9bceb82e70e2ec879cc227b8bc0a1a",
        METADATA to "8867c1d88191472adec9db694b3cd9f135b1a2ef580574d32cf888dcb22c5c7a",
        Cities.ASSET to "53e64df46329f86f258957ef74ac7c38839d66e7968c5e7885339146b5c09c48",
        MushafLines.ASSET to "660aae4aa79829c509e1c62379b598d51d885d8ff005bde034289c1ad572430f",
        DuaPassage.ASSET to "bdac5204bc822556d3405bf46013adde9d237011fa69b866121054bc618a9075",
        HadithDuas.ASSET to "95a8d60f6428e7abedfdbf99c6e04a031a0f056312a4c88108079b3b99a7726e",
        HadithDuas.PARTS to "0f3d43ead21bd1f4ab1130933f7c81931feeb9cda3491ee68ab940892170f291",
        SuraNames.BENGALI to "e3e615087c287bd803b24ebdad97ae0564702f7bce7d9653bccb3e28ac94785d",
        AdhanLibrary.OWN_ASSET to "0faa59e2028bbb2f60a670b53ec89ffcf628f3c195b43fb41d9bdbc99000c1b3",
        Land.ASSET to "e2e756d0ff2df343d61f6f361bab31e5ccbee3e849b6c4095e0f5b1ae18284f0",
    )

    fun isIntact(path: String, bytes: ByteArray): Boolean =
        expected[path] == TanzilParsers.sha256Hex(bytes)
}
