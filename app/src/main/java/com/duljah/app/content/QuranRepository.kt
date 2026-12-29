// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app.content

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Available Quran translations (both from Tanzil, non-commercial terms; see CONTENT_LICENSES.md). */
enum class Translation(val id: String, val asset: String, val translator: String) {
    EN_SAHIH("en.sahih", ContentChecksums.TRANSLATION_EN_SAHIH, "Saheeh International"),
    BN_BENGALI("bn.bengali", ContentChecksums.TRANSLATION_BN_BENGALI, "Muhiuddin Khan"),
}

class QuranData(
    val index: QuranIndex,
    val arabic: Array<String>,
    val translations: Map<Translation, Array<String>>,
    val mushaf: MushafLines,
    val duas: List<DuaPassage> = emptyList(),
    val hadiths: HadithDuas? = null,
)

class ContentCorruptedException(path: String) : Exception("Bundled content failed its integrity check: $path")

/**
 * Loads the bundled Tanzil files once, after verifying their SHA-256 checksums.
 * Kept in memory (≈ a few MB); fast enough on low-end phones and needs no database.
 */
class QuranRepository(private val context: Context) {
    private val mutex = Mutex()
    @Volatile private var cached: QuranData? = null

    suspend fun load(): QuranData = cached ?: mutex.withLock {
        cached ?: withContext(Dispatchers.IO) { readAll() }.also { cached = it }
    }

    private fun bytes(path: String): ByteArray {
        val b = context.assets.open(path).use { it.readBytes() }
        if (!ContentChecksums.isIntact(path, b)) throw ContentCorruptedException(path)
        return b
    }

    private fun ayahs(path: String): Array<String> =
        TanzilParsers.parseAyahLines(bytes(path).toString(Charsets.UTF_8).lineSequence())
            .map { it.text }.toTypedArray()

    private fun readAll(): QuranData {
        val meta = TanzilParsers.parseMetadata(bytes(ContentChecksums.METADATA).toString(Charsets.UTF_8)).let { m ->
            if (SuraNames.BENGALI !in ContentChecksums.expected) return@let m
            val names = SuraNames.parse(bytes(SuraNames.BENGALI).toString(Charsets.UTF_8).lineSequence(), m.suras).names
            m.copy(suras = m.suras.mapIndexed { i, s -> s.copy(bengaliName = names[i]) })
        }
        val index = QuranIndex(meta)
        val arabic = ayahs(ContentChecksums.QURAN_TEXT)
        check(arabic.size == index.total)
        val translations = Translation.entries.associateWith { ayahs(it.asset) }
        val mushaf = MushafLines.parse(bytes(MushafLines.ASSET).toString(Charsets.UTF_8).lineSequence())
        check(mushaf.pageCount == index.pageCount)
        val duas = DuaPassage.parse(bytes(DuaPassage.ASSET).toString(Charsets.UTF_8).lineSequence())
        val hadiths = HadithDuas.parse(bytes(HadithDuas.ASSET).toString(Charsets.UTF_8).lineSequence(), bytes(HadithDuas.PARTS).toString(Charsets.UTF_8).lineSequence())
        return QuranData(index, arabic, translations, mushaf, duas, hadiths)
    }
}
