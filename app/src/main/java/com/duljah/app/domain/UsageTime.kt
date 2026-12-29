// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app.domain

/** One step in an app's use. [screen] names the app's own screen, so moving between its screens is not counted as leaving. */
data class UsageStep(val at: Long, val app: String, val screen: String, val kind: Kind) {
    enum class Kind { OPENED, CLOSED, PHONE_SLEEPS }
}

object UsageTime {
    /** Seconds [app] was in front between the first step and [until]. */
    fun seconds(app: String, steps: List<UsageStep>, until: Long): Int = (millis(setOf(app), steps, 0..until) / 1000).toInt()

    /** Milliseconds within [span] in which one of [apps] was in front. */
    fun millis(apps: Set<String>, steps: List<UsageStep>, span: LongRange): Long {
        val open = mutableSetOf<Pair<String, String>>()
        var since = 0L
        var total = 0L
        fun change(at: Long, block: () -> Unit) {
            val before = open.isNotEmpty()
            block()
            if (!before && open.isNotEmpty()) since = at
            if (before && open.isEmpty()) total += (at.coerceAtMost(span.last) - since.coerceAtLeast(span.first)).coerceAtLeast(0)
        }
        steps.forEach { s ->
            when {
                s.kind == UsageStep.Kind.PHONE_SLEEPS -> change(s.at) { open.clear() }
                s.app in apps && s.kind == UsageStep.Kind.OPENED -> change(s.at) { open.removeAll { it.first != s.app }; open.add(s.app to s.screen) }
                s.app in apps -> change(s.at) { open.remove(s.app to s.screen) }
                // Another app came to the front: whatever was left open is no longer in use.
                s.kind == UsageStep.Kind.OPENED -> change(s.at) { open.clear() }
            }
        }
        change(span.last) { open.clear() }
        return total
    }
}
