// SPDX-License-Identifier: GPL-3.0-or-later
// Pure logic for the Khatm (reading the whole Quran once), unit-tested, no Android dependency.
package com.duljah.app.domain

import com.duljah.app.content.QuranIndex

/** The current Khatm. [days] maps each global ayah index read in it to the day it was read (empty when unknown). */
data class Khatm(val startedDay: String, val completedDay: String?, val days: Map<Int, String>) {
    val ayahs: Set<Int> get() = days.keys
}

object KhatmMath {
    const val TOTAL_AYAHS = 6236

    /** Rounded down, so 100 appears only when every ayah was read. */
    fun percent(ayahsRead: Int): Int = ayahsRead * 100 / TOTAL_AYAHS

    /** Progress of each juz, in order. */
    fun juzProgress(index: QuranIndex, ayahsRead: Set<Int>): List<GoalProgress> =
        (1..index.juzCount).map { juz ->
            val range = index.juzRange(juz)
            GoalProgress(range.count { it in ayahsRead }, range.count())
        }

    /**
     * Where to continue: the first unread ayah at or after [from] (the reading position),
     * otherwise the first one skipped earlier. Null when everything in [within] was read.
     */
    fun nextUnread(ayahsRead: Set<Int>, from: Int, within: IntRange = 0 until TOTAL_AYAHS): Int? =
        within.firstOrNull { it >= from && it !in ayahsRead } ?: within.firstOrNull { it !in ayahsRead }
}
