// SPDX-License-Identifier: GPL-3.0-or-later
// When the Deen First screen appears (pure Kotlin, unit-tested).
package app.deenfirst.domain

/** One goal the user chose for the lock. [name] is null for the Quran goal. */
data class LockItem(val name: String?, val progress: GoalProgress)

data class LockStatus(val items: List<LockItem>) {
    /** With no lock goals there is nothing to come first, so nothing is held back. */
    val complete: Boolean get() = items.all { it.progress.complete }
}

data class LockSettings(
    val enabled: Boolean = false,
    val packages: Set<String> = emptySet(),
    /** End of a running emergency unlock (epoch milliseconds), 0 when there is none. */
    val emergencyUntil: Long = 0,
)

object LockRules {
    const val EMERGENCY_MILLIS = 10 * 60_000L

    /** An unlock can never last longer than its length, even if the phone's clock is moved back. */
    fun emergencyActive(s: LockSettings, now: Long): Boolean = s.emergencyUntil - now in 1..EMERGENCY_MILLIS

    /**
     * True when [app] should wait for today's lock goals. [status] is null while it is still loading or cannot be
     * read: then nothing is blocked. [never] holds phone, SMS, Settings, launcher and emergency apps (C10).
     */
    fun waits(app: String, s: LockSettings, status: LockStatus?, now: Long, never: Set<String>): Boolean =
        s.enabled && app in s.packages && app !in never &&
            status != null && !status.complete && !emergencyActive(s, now)
}
