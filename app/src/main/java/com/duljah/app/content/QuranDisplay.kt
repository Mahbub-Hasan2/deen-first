// SPDX-License-Identifier: GPL-3.0-or-later
// How the verbatim text is handed to the font (pure Kotlin, unit-tested). No letter or sign is added, changed or left out.
package com.duljah.app.content

/** The sign that ends an ayah. The font draws it as a rosette around the digits that follow. */
const val AYAH_END = '\u06DD'

/** Ayah-end marker with Arabic-Indic digits. Display only; the text itself is never changed. */
fun ayahMarker(aya: Int): String = AYAH_END + aya.toString().map { ('٠' + (it - '0')) }.joinToString("")

/** The high pause signs, among them the three dots and the small seen. */
private val PAUSE_SIGNS = '\u06D6'..'\u06DC'

/**
 * Tanzil writes a space between a word and its pause sign. In print the sign stands above the end of the word,
 * and the font sets it there only when nothing is between them. So that one space is not drawn.
 */
fun drawn(text: String): String {
    if (text.none { it in PAUSE_SIGNS }) return text
    return buildString(text.length) {
        text.forEachIndexed { i, c -> if (c != ' ' || i + 1 >= text.length || text[i + 1] !in PAUSE_SIGNS) append(c) }
    }
}

private const val BASMALA_WORDS = 4

/** In Al-Fatihah the basmala is an ayah of its own, and At-Tawbah has none. */
private fun opensWithBasmala(sura: Int) = sura != 1 && sura != 9

/**
 * The text of an ayah in two parts: the basmala before the first ayah of a sura (null where there is none), and the ayah.
 * Tanzil keeps both in one line; print sets the basmala on a line of its own.
 */
fun splitBasmala(sura: Int, aya: Int, text: String): Pair<String?, String> {
    if (aya != 1 || !opensWithBasmala(sura)) return null to text
    var end = -1
    repeat(BASMALA_WORDS) { end = text.indexOf(' ', end + 1) }
    return text.substring(0, end) to text.substring(end + 1)
}
