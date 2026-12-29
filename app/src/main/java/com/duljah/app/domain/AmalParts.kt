// SPDX-License-Identifier: GPL-3.0-or-later
// An Amal shared out over the five prayers (pure Kotlin, unit-tested). A personal plan of the user, not a ruling.
package com.duljah.app.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

object AmalParts {
    /** The parts are named after these; sunrise is not a prayer. */
    val PRAYERS = Prayer.entries - Prayer.SUNRISE
    val COUNT = PRAYERS.size

    /** Fewer cannot be shared out: a part would be empty. */
    val LEAST = COUNT

    /** Where part [k] of 1..5 ends in a goal of [target]; 0 for k = 0. */
    fun end(target: Int, k: Int): Int = ((target.toLong() * k + COUNT - 1) / COUNT).toInt()

    fun sizes(target: Int): List<Int> = (1..COUNT).map { end(target, it) - end(target, it - 1) }
}

/** When each of the five parts begins on one day of the phone, in order. */
data class PartTimes(val begins: List<Instant>) {
    /** How many parts have begun. */
    fun begun(now: Instant): Int = begins.count { it <= now }

    companion object {
        fun of(day: LocalDate, phone: ZoneId, place: PrayerSettings): PartTimes = of(day, phone, PrayerTimes.on(day, place))

        /**
         * [times] are the prayer times of [day]. A part whose time is unknown or after midnight begins with the one before it,
         * the first with the day. No part begins after a later one.
         */
        fun of(day: LocalDate, phone: ZoneId, times: Map<Prayer, Instant>?): PartTimes {
            val from = day.atStartOfDay(phone).toInstant()
            val to = day.plusDays(1).atStartOfDay(phone).toInstant()
            val begins = AmalParts.PRAYERS.runningFold(from) { before, p -> times?.get(p)?.takeIf { it < to }?.coerceAtLeast(from) ?: before }.drop(1)
            return PartTimes(begins.indices.map { i -> begins.drop(i).min() })
        }
    }
}

/** A shared Amal on one day: [done] of [target], and when its parts begin. Only the one count is stored; everything else follows from it. */
data class SharedAmal(val target: Int, val done: Int, val times: PartTimes) {
    /** The end of the last part whose prayer time has begun: so much must be done for the lock to be satisfied. */
    fun due(now: Instant): Int = AmalParts.end(target, times.begun(now))

    fun isOpen(now: Instant): Boolean = done < due(now)

    /** The first part that is not finished, counted from 0; null when the whole goal is reached. */
    val part: Int? get() = partOf(done)

    private fun partOf(count: Int) = (0 until AmalParts.COUNT).firstOrNull { count < AmalParts.end(target, it + 1) }

    /** Whether the time of the first unfinished part is still to come. */
    fun isAhead(now: Instant): Boolean = part?.let { times.begins[it] > now } == true

    /** How many parts are due and not finished. */
    fun open(now: Instant): Int = part?.let { (times.begun(now) - it).coerceAtLeast(0) } ?: 0

    /** What is due now, counted from the beginning of the first unfinished part. */
    fun progress(now: Instant): GoalProgress {
        val due = due(now)
        val from = if (done < due) AmalParts.end(target, part!!) else 0
        return GoalProgress(done - from, due - from)
    }

    /** The same Amal with the part of [now] still to be done, to show how the lock looks. Before the first part it is that one. */
    fun opened(now: Instant): SharedAmal = times.begun(now).let { begun ->
        if (begun > 0) copy(done = AmalParts.end(target, begun - 1)) else copy(done = 0, times = PartTimes(listOf(now) + times.begins.drop(1)))
    }

    /** The part with which something becomes due again once all that is due now is done; null when nothing more comes today. */
    fun next(now: Instant): Pair<Prayer, Instant>? = partOf(maxOf(done, due(now)))?.let { first ->
        (first until AmalParts.COUNT).firstOrNull { times.begins[it] > now }?.let { AmalParts.PRAYERS[it] to times.begins[it] }
    }
}
