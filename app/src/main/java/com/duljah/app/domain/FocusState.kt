// SPDX-License-Identifier: GPL-3.0-or-later
// What may truthfully be said about the lock on Today and on its own page (pure Kotlin, unit-tested).
package com.duljah.app.domain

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

/** What the card of the app lock on the settings page may say. It is called on only while the lock could really hold an app back. */
enum class LockCard {
    OFF, NO_APPS, NO_ACCESS, ON;

    companion object {
        fun of(s: LockSettings, works: Boolean): LockCard = when (FocusState.of(s, works, null)) {
            FocusState.OFF -> OFF
            FocusState.NO_APPS -> NO_APPS
            FocusState.NO_ACCESS -> NO_ACCESS
            else -> ON
        }
    }
}
