// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app.domain

/**
 * Remembers which chosen apps were just in use, so that the short pause comes when an app is opened, and never
 * in the middle of using it or after a quick look at something else. Kept in memory only.
 */
class OpenPauses {
    private val lastUsed = mutableMapOf<String, Long>()

    /** [now] counts milliseconds since the phone started, so changing the clock has no effect. */
    fun due(app: String, now: Long): Boolean = lastUsed[app]?.let { now - it > LockRules.PAUSE_REST_MILLIS } ?: true

    fun used(app: String, now: Long) {
        lastUsed[app] = now
    }

    fun clear() = lastUsed.clear()
}
