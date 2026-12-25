// SPDX-License-Identifier: GPL-3.0-or-later
// What may truthfully be said about the lock on Today and on its own page (pure Kotlin, unit-tested).
package app.deenfirst.domain

enum class FocusState {
    OFF, NO_APPS, NO_ACCESS, NO_GOALS, OPEN, DONE;

    companion object {
        /**
         * It is never called active while nothing could be held back: first the apps, then Android's permissions, then the goals.
         * Null while today's goals are not known.
         */
        fun of(s: LockSettings, works: Boolean, status: LockStatus?): FocusState? = when {
            !s.enabled -> OFF
            s.packages.isEmpty() -> NO_APPS
            !works -> NO_ACCESS
            status == null -> null
            status.items.isEmpty() -> NO_GOALS
            status.complete -> DONE
            else -> OPEN
        }
    }
}

/** Rules beside the goals, which may hold an app back also after the goals are done. */
val LockSettings.hasOtherRules: Boolean get() = focus.isNotEmpty() || limits.isNotEmpty() || prayerFocus > 0 || pauseFirst
