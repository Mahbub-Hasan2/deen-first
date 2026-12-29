// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app.content

/** The names of the suras in one more language, from a list whose source and licence are written in the file itself. */
data class SuraNames(val source: String, val licence: String, val checkedBy: String, val names: List<String>) {
    companion object {
        /** Where it comes from: content/names/README.md. Without the file the app shows the transliteration. */
        const val BENGALI = "names/suras.bn.tsv"

        /** Refuses a list that is incomplete, in another order, or of unknown origin. */
        fun parse(lines: Sequence<String>, suras: List<SuraInfo>): SuraNames {
            val all = lines.map { it.trimEnd('\r') }.filter { it.isNotBlank() }.toList()
            fun head(key: String) = all.firstOrNull { it.startsWith("# $key:") }?.substringAfter(':')?.trim().orEmpty()
                .also { require(it.isNotEmpty()) { "The list does not name its $key" } }
            val rows = all.filter { !it.startsWith("#") }.map { it.split('|') }
            require(rows.size == suras.size) { "${rows.size} names instead of ${suras.size}" }
            rows.zip(suras) { r, s ->
                require(r.size == 4 && r[0] == s.index.toString() && r[1] == s.name && r[2] == s.transliteratedName) { "Row ${s.index} does not belong to sura ${s.index}" }
                require(r[3].isNotBlank() && r[3] == r[3].trim()) { "Sura ${s.index} has no name" }
            }
            val names = rows.map { it[3] }
            require(names.toSet().size == names.size) { "Two suras have the same name" }
            return SuraNames(head("source"), head("licence"), head("checked by"), names)
        }
    }
}
