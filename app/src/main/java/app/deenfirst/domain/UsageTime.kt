// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.domain

/** One step in an app's use. [screen] names the app's own screen, so moving between its screens is not counted as leaving. */
data class UsageStep(val at: Long, val app: String, val screen: String, val kind: Kind) {
    enum class Kind { OPENED, CLOSED, PHONE_SLEEPS }
}

object UsageTime {
    /** Seconds [app] was in front between the first step and [until]. */
    fun seconds(app: String, steps: List<UsageStep>, until: Long): Int {
        val open = mutableSetOf<String>()
        var since = 0L
        var total = 0L
        fun change(at: Long, block: () -> Unit) {
            val before = open.isNotEmpty()
            block()
            if (!before && open.isNotEmpty()) since = at
            if (before && open.isEmpty()) total += (at - since).coerceAtLeast(0)
        }
        steps.forEach { s ->
            when {
                s.kind == UsageStep.Kind.PHONE_SLEEPS -> change(s.at) { open.clear() }
                s.app == app && s.kind == UsageStep.Kind.OPENED -> change(s.at) { open.add(s.screen) }
                s.app == app -> change(s.at) { open.remove(s.screen) }
                // Another app came to the front: whatever was left open is no longer in use.
                s.kind == UsageStep.Kind.OPENED -> change(s.at) { open.clear() }
            }
        }
        change(until) { open.clear() }
        return (total / 1000).toInt()
    }
}
