// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app.data

import com.duljah.app.content.QuranRepository
import com.duljah.app.data.db.AmalEntity
import com.duljah.app.data.db.AmalKind
import com.duljah.app.data.db.AmalLabel
import com.duljah.app.domain.Day
import com.duljah.app.domain.FocusTime
import com.duljah.app.domain.GoalUnit
import com.duljah.app.domain.KhatmPlan
import com.duljah.app.domain.KhatmPlanMath
import com.duljah.app.domain.LockMode
import com.duljah.app.domain.LockRules
import com.duljah.app.domain.LockSettings
import com.duljah.app.domain.LoosenDelay
import com.duljah.app.domain.QuranGoal
import java.time.LocalDate
import java.time.ZonedDateTime
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONObject

enum class ChangeKind { LOCK, MODE, APP, LIMIT, FOCUS, PRAYER_FOCUS, PAUSE_FIRST, EMERGENCY_COUNT, EMERGENCY_MINUTES, DELAY, QURAN_GOAL, AMAL, PAUSE, KHATM, RESTORE, DELETE_ALL }

/** Where a planned Khatm begins (PRD 3.2). */
enum class KhatmStart { CONTINUE, BEGINNING, POSITION }

/** One rule change, written as text so that it can wait. [kind] and [key] say which rule, [value] what it becomes. */
data class Change(val kind: ChangeKind, val key: String = "", val value: String = "") {
    companion object {
        fun lock(on: Boolean) = Change(ChangeKind.LOCK, value = on.toString())
        fun mode(m: LockMode) = Change(ChangeKind.MODE, value = m.name)
        fun app(name: String, chosen: Boolean) = Change(ChangeKind.APP, name, chosen.toString())
        fun limit(app: String, minutes: Int?) = Change(ChangeKind.LIMIT, app, minutes?.toString().orEmpty())
        fun focus(all: List<FocusTime>) = Change(ChangeKind.FOCUS, value = all.joinToString(";", transform = LockPrefs::focusText))
        fun prayerFocus(minutes: Int) = Change(ChangeKind.PRAYER_FOCUS, value = minutes.toString())
        fun pauseFirst(on: Boolean) = Change(ChangeKind.PAUSE_FIRST, value = on.toString())
        fun emergencyCount(n: Int) = Change(ChangeKind.EMERGENCY_COUNT, value = n.toString())
        fun emergencyMinutes(n: Int) = Change(ChangeKind.EMERGENCY_MINUTES, value = n.toString())
        fun delay(d: LoosenDelay) = Change(ChangeKind.DELAY, value = d.name)
        fun quranGoal(g: QuranGoal, lock: Boolean) = Change(ChangeKind.QURAN_GOAL, value = "${g.unit.name}|${g.amount}|$lock")
        fun deleteAmal(id: Long) = Change(ChangeKind.AMAL, id.toString())
        fun amal(a: AmalEntity) = Change(
            ChangeKind.AMAL, a.id.toString(),
            JSONObject().put("name", a.name).put("kind", a.kind.name).put("target", a.dailyTarget).put("label", a.label.name)
                .put("lock", a.lockTarget).put("order", a.sortOrder).put("reminder", a.reminderMinute ?: -1)
                .put("shared", a.shared).toString(),
        )

        /** [until] null ends the pause. */
        fun pause(goalId: Long, until: LocalDate?) = Change(ChangeKind.PAUSE, goalId.toString(), until?.toString().orEmpty())

        /** [plan] null removes the plan. Its start day and remaining amount are measured when the change applies. */
        fun khatm(plan: KhatmPlan?, start: KhatmStart = KhatmStart.CONTINUE, position: Int = 0) = Change(
            ChangeKind.KHATM,
            value = JSONObject().put("start", start.name).put("position", position).put("plan", plan?.let(PlanText::encode) ?: "").toString(),
        )
        val restore = Change(ChangeKind.RESTORE)
        val deleteAll = Change(ChangeKind.DELETE_ALL)

        fun goalOf(value: String): Pair<QuranGoal, Boolean> =
            value.split('|').let { (u, n, l) -> QuranGoal(GoalUnit.valueOf(u), n.toInt()) to l.toBoolean() }

        fun amalOf(id: String, value: String): AmalEntity? = if (value.isEmpty()) null else JSONObject(value).let { o ->
            AmalEntity(
                id = id.toLong(), name = o.getString("name"), kind = AmalKind.valueOf(o.getString("kind")), dailyTarget = o.getInt("target"),
                label = AmalLabel.valueOf(o.getString("label")), lockTarget = o.getBoolean("lock"), sortOrder = o.getInt("order"),
                reminderMinute = o.getInt("reminder").takeIf { it >= 0 },
                // A change that waits since an older version does not say it: any time.
                shared = o.optBoolean("shared", false),
            )
        }

        fun planOf(value: String): KhatmPlan? = JSONObject(value).getString("plan").takeIf { it.isNotEmpty() }?.let(PlanText::decode)
        fun startOf(value: String): KhatmStart = KhatmStart.valueOf(JSONObject(value).getString("start"))
        fun focusOf(value: String): List<FocusTime> = value.split(';').mapNotNull(LockPrefs::focusOf)
    }
}

/**
 * Every rule that touches the lock is changed here. Stricter rules apply at once; in Balanced and Strict,
 * softer ones wait for the time the user chose and can be cancelled (C40, C41, C44, C45).
 */
class RuleChanges(
    private val lock: LockPrefs,
    private val goals: GoalRepository,
    private val quran: QuranRepository,
    private val backup: BackupRepository,
    /** Alarms and the lock monitor follow the new rules. */
    private val afterChange: suspend () -> Unit,
) {
    private val mutex = Mutex()
    val pending: Flow<List<PendingChange>> = lock.pending

    /** Returns the time at which the change will apply (epoch milliseconds), or null when it applied now. */
    suspend fun request(c: Change, now: ZonedDateTime = ZonedDateTime.now()): Long? {
        val at = mutex.withLock {
            val s = lock.settings.first()
            val others = lock.pending.first().filterNot { it.change.kind == c.kind && it.change.key == c.key }
            if (s.loosensLater && softer(c, s)) {
                val at = s.delay.applyAt(now).toEpochMilli()
                lock.setPending(others + PendingChange(c, at))
                at
            } else {
                lock.setPending(others)
                apply(c, now.toLocalDate())
                null
            }
        }
        afterChange()
        return at
    }

    suspend fun cancel(c: Change) {
        mutex.withLock {
            lock.setPending(lock.pending.first().filterNot { it.change == c })
            if (c.kind == ChangeKind.RESTORE) backup.forgetKept()
        }
        afterChange()
    }

    /** Applies the changes whose time has come. */
    suspend fun applyDue(now: ZonedDateTime = ZonedDateTime.now()) {
        val due = mutex.withLock {
            val (due, later) = lock.pending.first().partition { it.at <= now.toInstant().toEpochMilli() }
            if (due.isEmpty()) return
            lock.setPending(later)
            // One broken entry must not keep the others from applying.
            due.forEach { runCatching { apply(it.change, now.toLocalDate()) } }
            due
        }
        if (due.isNotEmpty()) afterChange()
    }

    private suspend fun softer(c: Change, s: LockSettings): Boolean = when (c.kind) {
        ChangeKind.LOCK -> c.value == "false"
        ChangeKind.MODE -> LockMode.valueOf(c.value) < s.mode
        ChangeKind.APP -> c.key in s.packages && c.value == "false"
        ChangeKind.LIMIT -> LockRules.softerLimit(s.limits[c.key], c.value.toIntOrNull())
        ChangeKind.FOCUS -> LockRules.softerFocus(s.focus, Change.focusOf(c.value))
        ChangeKind.PRAYER_FOCUS -> c.value.toInt() < s.prayerFocus
        ChangeKind.PAUSE_FIRST -> s.pauseFirst && c.value == "false"
        ChangeKind.EMERGENCY_COUNT -> c.value.toInt() > s.emergencyCount
        ChangeKind.EMERGENCY_MINUTES -> c.value.toInt() > s.emergencyMinutes
        ChangeKind.DELAY -> LoosenDelay.valueOf(c.value) < s.delay
        ChangeKind.QURAN_GOAL -> Change.goalOf(c.value).let { (g, l) ->
            LockRules.softerGoal(goals.quranGoal.first(), goals.quranGoalIsLockTarget.first(), g, l)
        }
        ChangeKind.AMAL -> {
            val old = goals.amal(c.key.toLong())
            val new = Change.amalOf(c.key, c.value)
            old != null && old.active && old.lockTarget &&
                // Shared over the prayers, less is due early in the day.
                (new == null || !new.lockTarget || new.kind != old.kind || new.dailyTarget < old.dailyTarget || new.inParts && !old.inParts)
        }
        ChangeKind.PAUSE -> c.value.isNotEmpty() && holdsLock(c.key.toLong())
        // A finished Khatm holds nobody to its old plan.
        ChangeKind.KHATM -> goals.khatm.first()?.completedDay == null && KhatmPlanMath.softer(
            goals.khatmPlan.first(), Change.planOf(c.value), startsElsewhere = Change.startOf(c.value) == KhatmStart.POSITION,
        )
        ChangeKind.RESTORE, ChangeKind.DELETE_ALL -> true
    }

    private suspend fun holdsLock(goalId: Long): Boolean =
        if (goalId == GoalRepository.QURAN) goals.quranGoalIsLockTarget.first() || goals.khatmPlan.first()?.serious == true
        else goals.amal(goalId)?.lockTarget == true

    private suspend fun apply(c: Change, today: LocalDate) {
        when (c.kind) {
            ChangeKind.LOCK -> lock.setEnabled(c.value.toBoolean())
            ChangeKind.MODE -> lock.setMode(LockMode.valueOf(c.value))
            ChangeKind.APP -> lock.setChosen(c.key, c.value.toBoolean())
            ChangeKind.LIMIT -> lock.setLimit(c.key, c.value.toIntOrNull())
            ChangeKind.FOCUS -> lock.setFocus(Change.focusOf(c.value))
            ChangeKind.PRAYER_FOCUS -> lock.setPrayerFocus(c.value.toInt())
            ChangeKind.PAUSE_FIRST -> lock.setPauseFirst(c.value.toBoolean())
            ChangeKind.EMERGENCY_COUNT -> lock.setEmergencyCount(c.value.toInt())
            ChangeKind.EMERGENCY_MINUTES -> lock.setEmergencyMinutes(c.value.toInt())
            ChangeKind.DELAY -> lock.setDelay(LoosenDelay.valueOf(c.value))
            ChangeKind.QURAN_GOAL -> Change.goalOf(c.value).let { (g, l) -> goals.setQuranGoal(g); goals.setQuranGoalLockTarget(l) }
            ChangeKind.AMAL -> Change.amalOf(c.key, c.value)?.let { goals.saveAmal(it) } ?: goals.archiveAmal(c.key.toLong())
            ChangeKind.PAUSE -> {
                goals.unpause(c.key.toLong(), Day.key(today))
                if (c.value.isNotEmpty()) goals.pause(c.key.toLong(), today, LocalDate.parse(c.value))
            }
            ChangeKind.KHATM -> applyPlan(c, today)
            ChangeKind.RESTORE -> backup.restoreKept()
            ChangeKind.DELETE_ALL -> backup.deleteEverything()
        }
    }

    private suspend fun applyPlan(c: Change, today: LocalDate) {
        val day = Day.key(today)
        when (Change.startOf(c.value)) {
            KhatmStart.CONTINUE -> if (goals.khatm.first()?.completedDay != null) goals.startKhatm(day)
            KhatmStart.BEGINNING -> goals.startKhatm(day)
            KhatmStart.POSITION -> goals.startKhatm(day, JSONObject(c.value).getInt("position"))
        }
        val plan = Change.planOf(c.value)
        val before = goals.khatm.first()?.days.orEmpty().filterValues { it != day }.keys
        goals.setKhatmPlan(
            plan?.copy(
                startDay = today,
                startRemaining = KhatmPlanMath.total(plan.unit) - KhatmPlanMath.measure(plan.unit, quran.load().index, before),
            ),
        )
    }
}
