// SPDX-License-Identifier: GPL-3.0-or-later
// When the Deen First screen appears and what it offers (pure Kotlin, unit-tested).
package app.deenfirst.domain

import java.time.DayOfWeek
import java.time.Instant
import java.time.ZonedDateTime

enum class LockGoal { QURAN, KHATM, AMAL, MAKE_UP }

/**
 * One goal that comes before the chosen apps today. [name] is set for Amal and make-up Amal.
 * For an Amal that is [shared] over the prayers, [progress] is about what is due now.
 */
data class LockItem(val goal: LockGoal, val name: String?, val progress: GoalProgress, val shared: SharedAmal? = null) {
    fun at(now: Instant): LockItem = if (shared == null) this else copy(progress = shared.progress(now))
}

data class LockStatus(val items: List<LockItem>) {
    /** With no lock goals there is nothing to come first, so nothing is held back. */
    val complete: Boolean get() = items.all { it.progress.complete }

    /** The same goals at another moment of the day: a part of a shared Amal may be due by then. */
    fun at(now: Instant): LockStatus = if (items.none { it.shared != null }) this else LockStatus(items.map { it.at(now) })

    /** When a goal comes first again once all that is due now is done; null when nothing more comes today. */
    fun next(now: Instant): Pair<Prayer, Instant>? = items.mapNotNull { it.shared?.next(now) }.minByOrNull { it.second }
}

/** One mode for all chosen apps (C38, C39, C42), from softest to strictest. */
enum class LockMode { GENTLE, BALANCED, STRICT }

/** How long a softer rule waits before it applies (C44), from shortest to longest. */
enum class LoosenDelay(private val minutes: Long?) {
    TEN_MINUTES(10), ONE_HOUR(60), SIX_HOURS(360), MIDNIGHT(null);

    fun applyAt(now: ZonedDateTime): Instant =
        if (minutes != null) now.toInstant().plusSeconds(minutes * 60)
        else now.toLocalDate().plusDays(1).atStartOfDay(now.zone).toInstant()
}

/** A time range in which the chosen apps stay closed (C16). Minutes after midnight; it may run past midnight. */
data class FocusTime(val start: Int, val end: Int, val days: Set<DayOfWeek> = DayOfWeek.entries.toSet()) {
    /** The part after midnight belongs to the day on which the range began. */
    fun active(now: ZonedDateTime): Boolean {
        val minute = now.hour * 60 + now.minute
        val today = now.dayOfWeek
        return if (start <= end) today in days && minute in start until end
        else (today in days && minute >= start) || (today.minus(1) in days && minute < end)
    }

    /** True when every minute of [other] is also covered by this range. */
    fun covers(other: FocusTime): Boolean {
        fun minutes(f: FocusTime) = buildSet {
            f.days.forEach { d ->
                val from = (d.value - 1) * 1440 + f.start
                val length = if (f.start <= f.end) f.end - f.start else 1440 - f.start + f.end
                for (m in from until from + length) add(m % (7 * 1440))
            }
        }
        return minutes(this).containsAll(minutes(other))
    }
}

data class LockSettings(
    val enabled: Boolean = false,
    val packages: Set<String> = emptySet(),
    val mode: LockMode = LockMode.GENTLE,
    val delay: LoosenDelay = LoosenDelay.ONE_HOUR,
    /** Emergency unlocks per day and their length (C33, C34). */
    val emergencyCount: Int = 3,
    val emergencyMinutes: Int = 5,
    /** End of a running emergency unlock (epoch milliseconds), 0 when there is none. */
    val emergencyUntil: Long = 0,
    /** The app opened with "open anyway", and until when. */
    val passApp: String? = null,
    val passUntil: Long = 0,
    /** Optional daily minutes per app (C15). */
    val limits: Map<String, Int> = emptyMap(),
    val focus: List<FocusTime> = emptyList(),
    /** A few quiet seconds whenever a chosen app is opened, also after the goals are done. */
    val pauseFirst: Boolean = false,
    /** Minutes after the beginning of each prayer time in which the chosen apps wait (C20); 0 is off. */
    val prayerFocus: Int = 0,
) {
    /** Softer rules wait first in Balanced and Strict (C40, C45). */
    val loosensLater: Boolean get() = isOn && mode != LockMode.GENTLE

    /** Without chosen apps the lock holds nothing. */
    val isOn: Boolean get() = enabled && packages.isNotEmpty()
}

/** Why a chosen app is held back. */
enum class Hold { GOALS, FOCUS, PRAYER, LIMIT, PAUSE }

/** What was already used today. [overdue]: a make-up Amal of an earlier day is still open (C36). */
data class LockDay(val opens: Int = 0, val emergencies: Int = 0, val overdue: Boolean = false)

enum class Emergency { HIDDEN, READY, USED_UP, MAKE_UP_FIRST }

/** [opensLeft] is null when "open anyway" has no daily limit, 0 when it is not offered. */
data class GateOptions(val opensLeft: Int?, val emergency: Emergency) {
    val openAnyway: Boolean get() = opensLeft != 0
}

object LockRules {
    const val OPEN_ANYWAY_WAIT_SECONDS = 5
    const val EMERGENCY_WAIT_SECONDS = 10
    const val BALANCED_OPENS = 2
    const val WARNING_MILLIS = 30_000L

    /** Long enough to notice the habit, short enough not to annoy. */
    const val PAUSE_SECONDS = 5

    /** Someone who comes back within this time is not asked again. */
    const val PAUSE_REST_MILLIS = 10 * 60_000L

    /** "Open anyway" opens this one app for a while, so the screen does not return at every short switch. */
    const val PASS_MILLIS = 15 * 60_000L

    /** An unlock can never last longer than its length, even if the phone's clock is moved back. */
    fun emergencyActive(s: LockSettings, now: Long): Boolean = s.emergencyUntil - now in 1..s.emergencyMinutes * 60_000L

    private fun passActive(app: String, s: LockSettings, now: Long) = s.passApp == app && s.passUntil - now in 1..PASS_MILLIS

    /**
     * Why [app] is held back now, or null when it may open. [status] is null while it is loading or cannot be read:
     * then no goal blocks anything. [never] holds phone, SMS, Settings, launcher and emergency apps (C10).
     * [prayers]: when the prayer times around now begin; empty without a place.
     */
    fun hold(
        app: String, s: LockSettings, status: LockStatus?, now: ZonedDateTime, usedSeconds: Int, never: Set<String>, prayers: List<Instant> = emptyList(),
    ): Hold? {
        if (!s.enabled || app !in s.packages || app in never) return null
        val millis = now.toInstant().toEpochMilli()
        if (emergencyActive(s, millis) || passActive(app, s, millis)) return null
        return reason(app, s, status, now, usedSeconds, prayers)
    }

    /** Whether opening [app] begins with a short pause, when nothing else holds it back. */
    fun pausesFirst(app: String, s: LockSettings, status: LockStatus?, now: Long, never: Set<String>): Boolean =
        s.enabled && s.pauseFirst && app in s.packages && app !in never && status != null && openUntil(app, s, now) == null

    /** What would hold [app] back if no unlock were running. */
    fun reason(app: String, s: LockSettings, status: LockStatus?, now: ZonedDateTime, usedSeconds: Int, prayers: List<Instant> = emptyList()): Hold? = when {
        status != null && !status.complete -> Hold.GOALS
        s.focus.any { it.active(now) } -> Hold.FOCUS
        prayers.any { now.toInstant() >= it && now.toInstant() < it.plusSeconds(s.prayerFocus * 60L) } -> Hold.PRAYER
        s.limits[app]?.let { usedSeconds >= it * 60 } == true -> Hold.LIMIT
        else -> null
    }

    /**
     * When [app], which is open now, will be held back by the next part of a shared Amal, if that is so soon that the user is told.
     * Null when nothing changes then, for example because an unlock goes on.
     */
    fun partSoon(app: String, s: LockSettings, status: LockStatus?, now: ZonedDateTime, never: Set<String>): Long? {
        if (status == null || !status.at(now.toInstant()).complete) return null
        val begin = status.next(now.toInstant())?.second ?: return null
        if (begin.toEpochMilli() - now.toInstant().toEpochMilli() > WARNING_MILLIS) return null
        return begin.toEpochMilli().takeIf { hold(app, s, status.at(begin), begin.atZone(now.zone), 0, never) == Hold.GOALS }
    }

    /** When a running unlock of [app] ends (epoch milliseconds); null when none is running. */
    fun openUntil(app: String, s: LockSettings, now: Long): Long? =
        listOfNotNull(s.emergencyUntil.takeIf { emergencyActive(s, now) }, s.passUntil.takeIf { passActive(app, s, now) }).maxOrNull()

    fun options(s: LockSettings, day: LockDay): GateOptions {
        val emergency = when {
            day.overdue -> Emergency.MAKE_UP_FIRST
            day.emergencies >= s.emergencyCount -> Emergency.USED_UP
            else -> Emergency.READY
        }
        return when (s.mode) {
            LockMode.GENTLE -> GateOptions(null, Emergency.HIDDEN)
            LockMode.BALANCED -> (BALANCED_OPENS - day.opens).coerceAtLeast(0)
                .let { left -> GateOptions(left, if (left > 0) Emergency.HIDDEN else emergency) }
            LockMode.STRICT -> GateOptions(0, emergency)
        }
    }

    // --- Which changes make the lock softer (C40, PRD 4.5) ---------------------------------------

    /** Pages and juz can be compared; any other change of unit counts as softer because nobody can tell. */
    fun softerGoal(old: QuranGoal, oldLock: Boolean, new: QuranGoal, newLock: Boolean): Boolean {
        if (!oldLock) return false
        fun pages(g: QuranGoal) = when (g.unit) {
            GoalUnit.PAGES -> g.amount
            GoalUnit.JUZ -> g.amount * DailyGoalMath.PAGES_PER_JUZ
            else -> null
        }
        val a = pages(old)
        val b = pages(new)
        return !newLock || if (a != null && b != null) b < a else old.unit != new.unit || new.amount < old.amount
    }

    fun softerFocus(old: List<FocusTime>, new: List<FocusTime>): Boolean = old.any { o -> new.none { it.covers(o) } }

    /** Null means no limit. */
    fun softerLimit(old: Int?, new: Int?): Boolean = old != null && (new == null || new > old)
}
