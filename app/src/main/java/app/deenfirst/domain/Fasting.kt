// SPDX-License-Identifier: GPL-3.0-or-later
// The user's own record of fasting. Only the user writes in it: no day is ever filled in, assumed or called missed.
// It gives no rulings; who has to fast or to make up a day is not for an app to say.
package app.deenfirst.domain

import java.time.LocalDate

enum class FastMark {
    RAMADAN, MAKE_UP, VOLUNTARY,
    /** Any other fast, such as a vow. */
    OTHER,
    /** Not fasted, and the user wants to make it up. */
    LATER;

    val fasted: Boolean get() = this != LATER
}

/** The marks of each day. Days without a mark are absent. */
typealias FastMarks = Map<LocalDate, FastMark>

object Fasting {
    /** Past days can always be corrected; a day that has not come cannot be marked. */
    fun canMark(day: LocalDate, today: LocalDate): Boolean = day <= today

    /** What is left of the days the user wants to make up: [older] ones and noted ones, less the make-up fasts. */
    fun left(marks: FastMarks, older: Int): Int =
        (older + marks.values.count { it == FastMark.LATER } - marks.values.count { it == FastMark.MAKE_UP }).coerceAtLeast(0)

    /** Ramadans with any mark, newest first. The year comes from the calculated calendar with the user's own shift. */
    fun ramadans(marks: FastMarks, offsetDays: Int): List<RamadanSummary> = marks.entries
        .mapNotNull { (day, mark) -> Hijri.of(day, offsetDays)?.let { it to mark } }
        // A day marked as Ramadan counts for its year even where the calculated month begins or ends a day apart.
        .filter { (h, mark) -> mark == FastMark.RAMADAN || (mark == FastMark.LATER && h.month == Hijri.RAMADAN) }
        .groupBy { it.first.year }
        .map { (year, l) -> RamadanSummary(year, l.count { it.second == FastMark.RAMADAN }, l.count { it.second == FastMark.LATER }) }
        .sortedByDescending { it.year }
}

data class RamadanSummary(val year: Int, val fasted: Int, val later: Int)

/** What was recorded in some days. It counts marks only. */
data class FastSummary(val counts: Map<FastMark, Int>) {
    val fasted: Int get() = counts.filterKeys { it.fasted }.values.sum()

    companion object {
        fun of(marks: FastMarks, days: ClosedRange<LocalDate>) = FastSummary(marks.filterKeys { it in days }.values.groupingBy { it }.eachCount())
    }
}
