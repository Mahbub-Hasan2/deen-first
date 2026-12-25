// SPDX-License-Identifier: GPL-3.0-or-later
// Search in the bundled text and translations. Letters are simplified for comparing only; what is shown is always the original.
package app.deenfirst.content

/** [exact] is false when only the bare consonants matched, as with a spelling that differs from the Mushaf. */
data class FoundAyah(val index: Int, val translation: Translation? = null, val exact: Boolean = true)

data class SearchResult(val suras: List<SuraInfo> = emptyList(), val ayahs: List<FoundAyah> = emptyList())

class QuranSearch(private val data: QuranData) {
    private val arabic by lazy { data.arabic.map(::plainArabic) }
    private val bones by lazy { arabic.map(::bones) }
    private val translations by lazy { data.translations.mapValues { (_, t) -> t.map { it.lowercase() } } }
    private val names by lazy { data.index.suras.map { Triple(latin(it.transliteratedName), it.englishName.lowercase(), plainArabic(it.name)) } }

    fun find(query: String): SearchResult {
        val q = query.trim()
        if (q.isEmpty()) return SearchResult()
        reference(q)?.let { return it }
        val lower = q.lowercase()
        val isArabic = isArabic(q)
        val plain = if (isArabic) plainArabic(q) else ""
        val ayahs = when {
            isArabic -> when {
                plain.length < 2 -> emptyList()
                else -> arabic.indices.filter { plain in arabic[it] }.map { FoundAyah(it) }.ifEmpty {
                    val b = bones(plain)
                    if (b.length < 3) emptyList() else bones.indices.filter { b in bones[it] }.map { FoundAyah(it, exact = false) }
                }
            }
            lower.length < 2 -> emptyList()
            else -> data.arabic.indices.mapNotNull { i -> translations.entries.firstOrNull { lower in it.value[i] }?.let { FoundAyah(i, it.key) } }
        }
        return SearchResult(byName(q), ayahs)
    }

    /** Suras by name or number only. */
    fun suras(query: String): List<SuraInfo> = query.trim().let { q -> reference(q)?.suras ?: byName(q) }

    private fun isArabic(q: String) = q.any { it in '\u0600'..'\u06FF' }

    private fun byName(q: String): List<SuraInfo> {
        val arabic = isArabic(q)
        val plain = if (arabic) plainArabic(q) else ""
        val asName = latin(q)
        val lower = q.lowercase()
        return data.index.suras.filterIndexed { i, _ ->
            val (name, english, ar) = names[i]
            if (arabic) plain.isNotEmpty() && plain in ar else (asName.length > 1 && asName in name) || (lower.length > 2 && lower in english) ||
                (lower.length > 1 && data.index.suras[i].bengaliName?.contains(q) == true)
        }
    }

    /** "18", "2:255" or "2 255", in the digits of any language. */
    private fun reference(q: String): SearchResult? {
        val numbers = q.split(':', ' ', '.', '/').filter { it.isNotEmpty() }.map { part ->
            part.map { Character.digit(it, 10).also { d -> if (d < 0) return null } }.takeIf { it.size <= 3 }?.fold(0) { a, d -> a * 10 + d } ?: return SearchResult()
        }
        val sura = data.index.suras.getOrNull((numbers.firstOrNull() ?: return SearchResult()) - 1) ?: return SearchResult()
        return when {
            numbers.size == 1 -> SearchResult(listOf(sura))
            numbers.size == 2 && numbers[1] in 1..sura.ayas -> SearchResult(ayahs = listOf(FoundAyah(data.index.globalIndex(sura.index, numbers[1]))))
            else -> SearchResult()
        }
    }

    companion object {
        /** Without vowel signs and pause signs, and with one form of alef, ya and ha. */
        fun plainArabic(text: String): String = buildString(text.length) {
            text.forEach { c ->
                when (c) {
                    in '\u0610'..'\u061A', in '\u064B'..'\u065F', '\u0670', in '\u06D6'..'\u06ED', '\u0640', 'ء' -> Unit
                    'أ', 'إ', 'آ', 'ٱ' -> append('ا')
                    'ى', 'ئ' -> append('ي')
                    'ؤ' -> append('و')
                    'ة' -> append('ه')
                    else -> append(c)
                }
            }
        }.replace(Regex(" +"), " ").trim()

        /** The Mushaf often writes a long a as a small sign or as waw, where today's spelling has an alef. */
        private fun bones(plain: String) = plain.replace("ا", "").replace("لوه", "له").replace("كوه", "كه").replace("يوه", "يه")

        /** One spelling for the many ways to write an Arabic name in Latin letters: Yaseen, Ya-Sin, Yasin. */
        fun latin(name: String): String {
            val letters = name.lowercase().filter { it in 'a'..'z' }.replace("ee", "i").replace("oo", "u")
            return letters.filterIndexed { i, c -> i == 0 || letters[i - 1] != c }.removeSuffix("h")
        }
    }
}
