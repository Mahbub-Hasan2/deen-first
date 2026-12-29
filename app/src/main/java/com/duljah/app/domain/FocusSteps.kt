// SPDX-License-Identifier: GPL-3.0-or-later
// Which page of Deen Focus comes first, and how its goals are drawn on one line (pure Kotlin, unit-tested).
package com.duljah.app.domain

/** What has to be there before the lock can hold an app back. */
enum class FocusStep { GOALS, APPS, ACCESS }

enum class FocusPage { INTRO, GOALS, ACCESS, FIX, HOME }

object FocusSteps {
    fun missing(hasGoals: Boolean, s: LockSettings, works: Boolean): List<FocusStep> = buildList {
        if (!hasGoals) add(FocusStep.GOALS)
        if (s.packages.isEmpty()) add(FocusStep.APPS)
        if (!works) add(FocusStep.ACCESS)
    }

    /**
     * Where the page opens. Someone who has chosen apps has begun, and goes on at the first step that is missing.
     * Whoever has finished and switched it off finds their rules, not the introduction. A lock that is on but cannot work says so.
     */
    fun start(s: LockSettings, hasGoals: Boolean, works: Boolean): FocusPage = when {
        s.enabled -> if (s.packages.isNotEmpty() && works) FocusPage.HOME else FocusPage.FIX
        s.packages.isEmpty() -> FocusPage.INTRO
        works -> FocusPage.HOME
        !hasGoals -> FocusPage.GOALS
        else -> FocusPage.ACCESS
    }

    /** A focus time on one day from midnight to midnight, in minutes: one over midnight is drawn in two parts. */
    fun parts(f: FocusTime): List<Pair<Int, Int>> =
        if (f.start < f.end) listOf(f.start to f.end) else listOf(0 to f.end, f.start to 24 * 60).filter { (a, b) -> a < b }
}

/** One place on the line of goals: a goal by itself, or how many stand there together. */
sealed interface LineStop {
    data class One(val item: LockItem) : LineStop
    data class Done(val count: Int) : LineStop
    data class More(val count: Int) : LineStop
}

/** Up to three goals are drawn as they are. Of more, the next open one stands between those that are done and those that follow. */
fun LockStatus.line(): List<LineStop> {
    if (items.size <= 3) return items.map { LineStop.One(it) }
    val open = items.filter { !it.progress.complete }
    val done = items.size - open.size
    return listOfNotNull(
        LineStop.Done(done).takeIf { done > 0 }, open.firstOrNull()?.let { LineStop.One(it) }, LineStop.More(open.size - 1).takeIf { open.size > 1 },
    )
}

/** How much of all goals together is done, for the light in the door. */
val LockStatus.share: Float get() = if (items.isEmpty()) 0f else items.sumOf { it.progress.fraction.toDouble() }.toFloat() / items.size

/** Rules that may still hold an app back when the goals are done. The short pause is not one of them: after it the app opens. */
val LockSettings.mayHoldLater: Boolean get() = focus.isNotEmpty() || limits.any { it.key in packages } || prayerFocus > 0
