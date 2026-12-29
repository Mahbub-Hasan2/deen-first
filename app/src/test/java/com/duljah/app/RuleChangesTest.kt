// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app

import android.content.Context
import androidx.room.Room
import com.duljah.app.content.QuranRepository
import com.duljah.app.data.BackupRepository
import com.duljah.app.data.Change
import com.duljah.app.data.GoalRepository
import com.duljah.app.data.KhatmStart
import com.duljah.app.data.LockLog
import com.duljah.app.data.LockPrefs
import com.duljah.app.data.LockStatusSource
import com.duljah.app.data.MakeUpChoice
import com.duljah.app.data.RuleChanges
import com.duljah.app.data.db.AmalEntity
import com.duljah.app.data.db.AmalKind
import com.duljah.app.data.db.UserDatabase
import com.duljah.app.domain.Day
import com.duljah.app.domain.FocusTime
import com.duljah.app.domain.GoalUnit
import com.duljah.app.domain.KhatmPlan
import com.duljah.app.domain.LockGoal
import com.duljah.app.domain.LockMode
import com.duljah.app.domain.LoosenDelay
import com.duljah.app.domain.QuranGoal
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** The promise behind the lock: stricter at once, softer only after the time the user chose. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class RuleChangesTest {
    private val context: Context = RuntimeEnvironment.getApplication()
    private val db = Room.inMemoryDatabaseBuilder(context, UserDatabase::class.java).build()
    private val goals = GoalRepository(context, db)
    private val lock = LockPrefs(context)
    private val backup = BackupRepository(context, db)
    private val quran = QuranRepository(context)
    private val log = LockLog(db, lock)
    private val status = LockStatusSource(goals, quran, log)
    private val rules = RuleChanges(lock, goals, quran, backup) {}
    private val now = ZonedDateTime.of(2026, 12, 24, 10, 0, 0, 0, ZoneId.of("Asia/Dhaka"))
    private val today = Day.key(now.toLocalDate())

    @After fun tidy() { runBlocking { backup.deleteEverything() }; db.close() }

    private fun strict() = runBlocking {
        lock.setEnabled(true); lock.setMode(LockMode.STRICT); lock.setDelay(LoosenDelay.ONE_HOUR); lock.setChosen("a.video", true)
    }

    @Test fun softerChangesWaitAndThenApply() = runBlocking {
        strict()
        val at = rules.request(Change.app("a.video", false), now)
        assertEquals(now.plusHours(1).toInstant().toEpochMilli(), at)
        assertTrue("a.video" in lock.settings.first().packages)
        rules.applyDue(now.plusMinutes(59))
        assertTrue("a.video" in lock.settings.first().packages)
        rules.applyDue(now.plusMinutes(60))
        assertFalse("a.video" in lock.settings.first().packages)
        assertTrue(rules.pending.first().isEmpty())
    }

    @Test fun stricterChangesApplyAtOnceAndReplaceAWaitingOne() = runBlocking {
        strict()
        assertNull(rules.request(Change.limit("a.video", 30), now))
        assertNotNull(rules.request(Change.limit("a.video", 60), now))
        assertEquals(30, lock.settings.first().limits["a.video"])
        assertNull(rules.request(Change.limit("a.video", 10), now))
        assertEquals(10, lock.settings.first().limits["a.video"])
        assertTrue(rules.pending.first().isEmpty())
    }

    @Test fun theShortPauseComesAtOnceAndLeavesLater() = runBlocking {
        strict()
        assertNull(rules.request(Change.pauseFirst(true), now))
        assertTrue(lock.settings.first().pauseFirst)
        assertNotNull(rules.request(Change.pauseFirst(false), now))
        assertTrue(lock.settings.first().pauseFirst)
        rules.applyDue(now.plusHours(1))
        assertFalse(lock.settings.first().pauseFirst)
    }

    @Test fun theFocusAtPrayerTimesGrowsAtOnceAndShrinksLater() = runBlocking {
        strict()
        assertNull(rules.request(Change.prayerFocus(15), now))
        assertNull(rules.request(Change.prayerFocus(30), now))
        assertNotNull(rules.request(Change.prayerFocus(0), now))
        assertEquals(30, lock.settings.first().prayerFocus)
        rules.applyDue(now.plusHours(1))
        assertEquals(0, lock.settings.first().prayerFocus)
    }

    @Test fun aWaitingChangeCanBeCancelled() = runBlocking {
        strict()
        rules.request(Change.lock(false), now)
        rules.cancel(Change.lock(false))
        rules.applyDue(now.plusDays(2))
        assertTrue(lock.settings.first().enabled)
    }

    @Test fun nothingWaitsInGentleModeOrWithTheLockOff() = runBlocking {
        strict()
        lock.setMode(LockMode.GENTLE)
        assertNull(rules.request(Change.app("a.video", false), now))
        lock.setMode(LockMode.STRICT)
        lock.setEnabled(false)
        assertNull(rules.request(Change.mode(LockMode.GENTLE), now))
    }

    /** Every way around the lock has to wait: goals, Amal, pauses, plans, focus, restore, delete. */
    @Test fun thereIsNoWayAroundTheWait() = runBlocking {
        strict()
        goals.setQuranGoal(QuranGoal(GoalUnit.PAGES, 5))
        goals.saveAmal(AmalEntity(id = 3, name = "Durood", kind = AmalKind.COUNTER, dailyTarget = 100, lockTarget = true))
        val amal = goals.activeAmal.first().single()
        lock.setFocus(listOf(FocusTime(60, 120)))
        val plan = KhatmPlan(now.toLocalDate(), now.toLocalDate().plusDays(29), serious = true, startRemaining = 604)
        assertNull("a new plan is not softer", rules.request(Change.khatm(plan), now))
        listOf(
            Change.lock(false), Change.mode(LockMode.BALANCED), Change.delay(LoosenDelay.TEN_MINUTES), Change.emergencyCount(9),
            Change.emergencyMinutes(30), Change.focus(emptyList()), Change.quranGoal(QuranGoal(GoalUnit.PAGES, 1), true),
            Change.quranGoal(QuranGoal(GoalUnit.PAGES, 5), false), Change.amal(amal.copy(dailyTarget = 1)), Change.amal(amal.copy(lockTarget = false)),
            Change.deleteAmal(3), Change.pause(3, now.toLocalDate()), Change.pause(GoalRepository.QURAN, now.toLocalDate()),
            Change.khatm(null), Change.khatm(plan.copy(deadline = plan.deadline.plusDays(1))),
            Change.khatm(plan, KhatmStart.POSITION, 6000), Change.restore, Change.deleteAll,
        ).forEach { assertNotNull(it.toString(), rules.request(it, now)) }
    }

    @Test fun amalWithoutLockCanChangeFreely() = runBlocking {
        strict()
        val a = AmalEntity(id = 3, name = "Durood", kind = AmalKind.COUNTER, dailyTarget = 100)
        assertNull(rules.request(Change.amal(a.copy(reminderMinute = 540)), now))
        assertEquals(540, goals.activeAmal.first().single().reminderMinute)
        assertNull(rules.request(Change.deleteAmal(3), now))
        assertTrue(goals.activeAmal.first().isEmpty())
    }

    @Test fun aWaitingRestoreBringsTheKeptFile() = runBlocking {
        goals.saveAmal(AmalEntity(name = "Durood", kind = AmalKind.CHECK, dailyTarget = 1))
        val json = backup.export()
        goals.archiveAmal(goals.activeAmal.first().single().id)
        strict()
        backup.keepForLater(json)
        assertNotNull(rules.request(Change.restore, now))
        assertTrue(goals.activeAmal.first().isEmpty())
        rules.applyDue(now.plusHours(1))
        assertEquals("Durood", goals.activeAmal.first().single().name)
    }

    @Test fun emergenciesAreCountedAndBringTheirMakeUpTomorrow() = runBlocking {
        strict()
        goals.setQuranGoalLockTarget(false)
        lock.setEmergencyCount(2)
        val choice = MakeUpChoice("Durood", AmalKind.COUNTER, 50)
        assertFalse("no \"open anyway\" in Strict", log.openAnyway("a.video", today))
        assertTrue(log.emergency(choice, today))
        assertTrue(log.emergency(choice, today))
        assertFalse(log.emergency(choice, today))
        assertTrue("today is not held by it", status.on(today).first()!!.items.isEmpty())

        val tomorrow = Day.key(now.toLocalDate().plusDays(1))
        val items = status.on(tomorrow).first()!!.items
        assertEquals(listOf(LockGoal.MAKE_UP, LockGoal.MAKE_UP), items.map { it.goal })
        assertFalse("the earlier commitment comes first", log.emergency(choice, tomorrow))
        log.makeUps(tomorrow).first().forEach { log.addToMakeUp(it.id, 80) }
        assertTrue(status.on(tomorrow).first()!!.items.isEmpty())
        assertTrue(log.emergency(choice, tomorrow))
    }

    @Test fun openAnywayIsLimitedInBalancedMode() = runBlocking {
        strict()
        lock.setMode(LockMode.BALANCED)
        assertTrue(log.openAnyway("a.video", today))
        assertTrue(log.openAnyway("a.video", today))
        assertFalse(log.openAnyway("a.video", today))
        assertTrue(log.openAnyway("a.video", Day.key(now.toLocalDate().plusDays(1))))
    }

    @Test fun aSeriousPlanBecomesALockGoalAndPausesTakeItAway() = runBlocking {
        goals.setQuranGoal(QuranGoal(GoalUnit.PAGES, 1))
        val date = LocalDate.now()
        rules.request(Change.khatm(KhatmPlan(date, date.plusDays(29), serious = true, startRemaining = 1)))
        val item = status.on(Day.key(date)).first()!!.items.single()
        assertEquals(LockGoal.KHATM, item.goal)
        // 604 pages in 30 days would be 21 a day.
        assertEquals("the daily maximum is respected", 20, item.progress.target)
        rules.request(Change.pause(GoalRepository.QURAN, date))
        assertTrue(status.on(Day.key(date)).first()!!.items.isEmpty())
    }
}
