// SPDX-License-Identifier: GPL-3.0-or-later
// Search in the bundled text and translations. Letters are simplified for comparing only; what is shown is always the original.
package com.duljah.app.content

/** [exact] is false when only the bare consonants matched, as with a spelling that differs from the Mushaf. */
data class FoundAyah(val index: Int, val translation: Translation? = null, val exact: Boolean = true)

/** [place]: the question named these very ayahs, as in "Al-Kahf 10"; otherwise their words were found. */
data class SearchResult(val suras: List<SuraInfo> = emptyList(), val ayahs: List<FoundAyah> = emptyList(), val place: Boolean = false)

enum class SearchIn { ALL, SURAS, ARABIC, BENGALI, ENGLISH }

/** Where to look: a kind of text, and only one sura if [sura] is set. */
data class SearchScope(val place: SearchIn = SearchIn.ALL, val sura: Int? = null) {
    val isEverything get() = this == SearchScope()
}

class QuranSearch(private val data: QuranData) {
    private val arabic by lazy { data.arabic.map(::plainArabic) }
    private val bones by lazy { arabic.map(::bones) }
    private val translations by lazy { data.translations.mapValues { (_, t) -> t.map(::plain) } }
    private val names by lazy { data.index.suras.map { Name(latin(it.transliteratedName), it.englishName.lowercase(), plainArabic(it.name), it.bengaliName?.let(::bareBengali)) } }

    private class Name(val latin: String, val english: String, val arabic: String, val bengali: String?)

    fun find(query: String, scope: SearchScope = SearchScope()): SearchResult {
        val q = query.trim()
        if (q.isEmpty()) return SearchResult()
        val within = scope.sura?.let { data.index.suras[it - 1] }?.let { it.start until it.start + it.ayas } ?: data.arabic.indices
        val withNames = scope.sura == null && (scope.place == SearchIn.ALL || scope.place == SearchIn.SURAS)
        // A number inside one sura is one of its ayahs.
        if (scope.sura != null) numbers(q)?.singleOrNull()?.let { n -> return SearchResult(ayahs = listOfNotNull(within.elementAtOrNull(n - 1)?.let { FoundAyah(it) }), place = true) }
        (reference(q) ?: namedPlace(q))?.let { r -> return r.copy(ayahs = r.ayahs.filter { it.index in within }, suras = r.suras.filter { scope.sura == null || it.index == scope.sura }) }
        val ayahs = when {
            scope.place == SearchIn.SURAS -> emptyList()
            isArabic(q) -> if (scope.place == SearchIn.ALL || scope.place == SearchIn.ARABIC) inArabic(plainArabic(q), within) else emptyList()
            else -> inTranslations(plain(q), within, scope.place)
        }
        return SearchResult(if (withNames) byName(q) else emptyList(), ayahs)
    }

    /** The words as they were typed come first, then ayahs with all of them in any order. */
    private fun inArabic(q: String, within: IntRange): List<FoundAyah> {
        if (q.length < 2) return emptyList()
        val words = q.split(' ')
        val found = within.filter { q in arabic[it] }
        val apart = if (words.size < 2) emptyList() else (within - found.toSet()).filter { i -> words.all { it in arabic[i] } }
        return (found + apart).map { FoundAyah(it) }.ifEmpty {
            val b = bones(q)
            if (b.length < 3) emptyList() else within.filter { b in bones[it] }.map { FoundAyah(it, exact = false) }
        }
    }

    private fun inTranslations(q: String, within: IntRange, place: SearchIn): List<FoundAyah> {
        if (q.length < 2) return emptyList()
        val texts = translations.entries.filter { (t, _) ->
            when (place) { SearchIn.ALL -> true; SearchIn.BENGALI -> t == Translation.BN_BENGALI; SearchIn.ENGLISH -> t == Translation.EN_SAHIH; else -> false }
        }
        val words = q.split(' ').filter { it.isNotEmpty() }
        val found = within.mapNotNull { i -> texts.firstOrNull { q in it.value[i] }?.let { FoundAyah(i, it.key) } }
        if (words.size < 2) return found
        val known = found.mapTo(HashSet()) { it.index }
        return found + within.mapNotNull { i -> if (i in known) null else texts.firstOrNull { t -> words.all { it in t.value[i] } }?.let { FoundAyah(i, it.key) } }
    }

    /** Suras by name or number only. */
    fun suras(query: String): List<SuraInfo> = query.trim().let { q -> reference(q)?.suras ?: byName(q) }

    private fun isArabic(q: String) = q.any { it in '\u0600'..'\u06FF' }

    private fun byName(query: String): List<SuraInfo> {
        val q = query.replaceFirst(SURA_WORD, "").ifBlank { return emptyList() }
        val arabic = isArabic(q)
        val plainAr = if (arabic) plainArabic(q) else ""
        val asName = latin(q)
        val lower = plain(q)
        return data.index.suras.filterIndexed { i, _ ->
            val n = names[i]
            if (arabic) plainAr.isNotEmpty() && plainAr in n.arabic else (asName.length > 1 && asName in n.latin) || (lower.length > 2 && lower in n.english) ||
                (lower.length > 1 && n.bengali?.contains(bareBengali(lower)) == true)
        }
    }

    /** The numbers of a query without anything else, in the digits of any language. */
    private fun numbers(q: String): List<Int>? = q.split(':', ' ', '.', '/').filter { it.isNotEmpty() }.map { part ->
        val digits = part.map { Character.digit(it, 10).also { d -> if (d < 0) return null } }
        if (digits.size > 3) Int.MAX_VALUE else digits.fold(0) { a, d -> a * 10 + d }
    }

    /** "18", "2:255" or "2 255". */
    private fun reference(q: String): SearchResult? {
        val numbers = numbers(q) ?: return null
        val sura = data.index.suras.getOrNull((numbers.firstOrNull() ?: return SearchResult()) - 1) ?: return SearchResult()
        return when {
            numbers.size == 1 -> SearchResult(listOf(sura))
            numbers.size == 2 && numbers[1] in 1..sura.ayas -> SearchResult(ayahs = listOf(FoundAyah(data.index.globalIndex(sura.index, numbers[1]))), place = true)
            else -> SearchResult()
        }
    }

    /** "Al-Kahf 10": the ayah in every sura of that name which has one. Null when it is no such place, so that the words are looked for. */
    private fun namedPlace(q: String): SearchResult? {
        val name = q.trimEnd { it.isDigit() }
        val aya = numbers(q.substring(name.length))?.singleOrNull() ?: return null
        val suras = byName(name.trimEnd(' ', ':', ',', '.')).filter { aya in 1..it.ayas }
        return if (suras.isEmpty()) null else SearchResult(ayahs = suras.map { FoundAyah(data.index.globalIndex(it.index, aya)) }, place = true)
    }

    companion object {
        private val SURA_WORD = Regex("^(surah|surat|sura|সূরা|সুরা|سورة|سوره)\\s+", RegexOption.IGNORE_CASE)

        private val TWO_SIGNS = mapOf('\u09DF' to "\u09AF\u09BC", '\u09DC' to "\u09A1\u09BC", '\u09DD' to "\u09A2\u09BC")

        /** Small letters, and one form of the Bengali letters that keyboards write as one sign or as two. */
        fun plain(text: String): String = TWO_SIGNS.entries.fold(text.lowercase()) { t, (one, two) -> t.replace(two, one.toString()) }

        /** Without the unseen sign that keeps two letters apart, which nobody types. */
        private fun bareBengali(name: String) = plain(name).replace("\u200c", "")

        /**
         * The whole words of a translation in which [query] was found, for marking them. The text itself is not touched.
         * Never a part of a word: letters that are drawn as one sign would fall apart.
         */
        fun marks(text: String, query: String): List<IntRange> {
            fun places(word: String): List<IntRange> = if (word.length < 2) emptyList() else
                Regex(plain(word).map { TWO_SIGNS[it]?.let { two -> "(?:$it|$two)" } ?: Regex.escape(it.toString()) }.joinToString(""), RegexOption.IGNORE_CASE).findAll(text).map { it.range }.toList()
            val q = query.trim()
            fun part(i: Int) = i in text.indices && (text[i].isLetterOrDigit() || Character.getType(text[i]).let { it == Character.NON_SPACING_MARK.toInt() || it == Character.COMBINING_SPACING_MARK.toInt() } || text[i] in '\u200C'..'\u200D')
            return places(q).ifEmpty { q.split(' ').flatMap(::places) }.map { r ->
                var from = r.first
                var to = r.last
                if (part(from)) while (part(from - 1)) from--
                if (part(to)) while (part(to + 1)) to++
                from..to
            }.distinct().sortedBy { it.first }
        }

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
