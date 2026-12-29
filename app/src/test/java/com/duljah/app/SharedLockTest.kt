// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app

import android.content.Context
import androidx.room.Room
import com.duljah.app.content.QuranRepository
import com.duljah.app.data.GoalRepository
import com.duljah.app.data.LockLog
import com.duljah.app.data.LockPrefs
import com.duljah.app.data.LockStatusSource
import com.duljah.app.data.db.AmalEntity
import com.duljah.app.data.db.AmalKind
import com.duljah.app.data.db.UserDatabase
import com.duljah.app.domain.AsrRule
import com.duljah.app.domain.CalculationMethod
import com.duljah.app.domain.Day
import com.duljah.app.domain.GoalProgress
import com.duljah.app.domain.LockStatus
import com.duljah.app.domain.PartTimes
import com.duljah.app.domain.PrayerSettings
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.TimeZone
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** The state of the lock with an Amal in parts, as it is given to the lock and to every page, without any page being open. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class SharedLockTest {
    private val context: Context = RuntimeEnvironment.getApplication()
    private val db = Room.inMemoryDatabaseBuilder(context, UserDatabase::class.java).build()
    private val goals = GoalRepository(context, db)
    private val dhaka = ZoneId.of("Asia/Dhaka")
    private val capital = PrayerSettings(23.81, 90.41, CalculationMethod.KARACHI, AsrRule.HANAFI, zone = dhaka)
    private val place = MutableStateFlow<PrayerSettings?>(capital)
    private val day = LocalDate.of(2026, 12, 27)
    private val key = Day.key(day)
    private val parts = PartTimes.of(day, dhaka, capital)
    /** What the clock of the phone is ahead of the real one. */
    @Volatile private var ahead = Duration.ZERO
    private fun set(time: Instant) { ahead = Duration.between(Instant.now(), time) }
    private val source = LockStatusSource(goals, QuranRepository(context), LockLog(db, LockPrefs(context)), place) { Instant.now().plus(ahead) }
    private val zone = TimeZone.getDefault()
    private val durood = AmalEntity(id = 3, name = "Durood", kind = AmalKind.COUNTER, dailyTarget = 5000, lockTarget = true, shared = true)

    @Before fun begin(): Unit = runBlocking {
        TimeZone.setDefault(TimeZone.getTimeZone(dhaka))
        goals.setQuranGoalLockTarget(false)
        goals.saveAmal(durood)
    }
    @After fun tidy() { TimeZone.setDefault(zone); db.close() }

    private suspend fun now(): LockStatus = source.today.first()!!

    @Test fun theStateIsAboutWhatIsDueNow(): Unit = runBlocking {
        set(parts.begins[0].minusSeconds(60))
        assertTrue(now().complete)
        set(parts.begins[0])
        assertEquals(GoalProgress(0, 1000), now().items.single().progress)
        goals.addToAmal(durood, 1420, key)
        assertTrue(now().complete)
        set(parts.begins[3])
        assertEquals(GoalProgress(420, 3000), now().items.single().progress)
        goals.addToAmal(durood, 1000, key, aside = 260)
        assertEquals("what is not for the lock does not open it", GoalProgress(160, 2000), now().items.single().progress)
        assertEquals("the day has all of it", listOf(GoalProgress(2420, 5000)), source.allGoals(key).first().filter { it.target == 5000 })
        assertFalse(source.allAmalDone(key).first())
        goals.pause(3, day, day)
        assertTrue("paused", now().items.isEmpty())
    }

    @Test fun anAmalAtAnyTimeIsAsBefore(): Unit = runBlocking {
        goals.saveAmal(durood.copy(shared = false))
        goals.addToAmal(durood, 100, key)
        for (time in listOf(day.atStartOfDay(dhaka).toInstant(), parts.begins[2], parts.begins[4])) {
            set(time)
            now().items.single().let { assertEquals(GoalProgress(100, 5000), it.progress); assertNull(it.shared) }
        }
        goals.addToAmal(durood, 100, key, aside = 70)
        assertEquals(GoalProgress(130, 5000), now().items.single().progress)
    }

    @Test fun aNewStateComesAtThePrayerTimeByItself(): Unit = runBlocking {
        goals.addToAmal(durood, 1000, key)
        set(parts.begins[1].minusMillis(1_500))
        val seen = MutableStateFlow<List<LockStatus?>>(emptyList())
        val scope = CoroutineScope(Dispatchers.Default)
        scope.launch { source.today.collect { seen.value += it } }
        try {
            withTimeout(5_000) { seen.first { it.isNotEmpty() } }
            assertTrue(seen.value.last()!!.complete)
            withTimeout(5_000) { seen.first { it.last()?.complete == false } }
            assertEquals("said once, not every second", 2, seen.value.size)
            assertEquals(GoalProgress(0, 1000), seen.value.last()!!.items.single().progress)
        } finally { scope.cancel() }
    }

    @Test fun withoutAPlaceTheWholeGoalIsDue(): Unit = runBlocking {
        set(parts.begins[0])
        goals.addToAmal(durood, 1000, key)
        assertTrue(now().complete)
        val seen = MutableStateFlow<LockStatus?>(null)
        val scope = CoroutineScope(Dispatchers.Default)
        scope.launch { source.today.collect { seen.value = it } }
        try {
            withTimeout(5_000) { seen.first { it?.complete == true } }
            place.value = null
            val whole = withTimeout(5_000) { seen.first { it?.complete == false } }!!.items.single()
            assertEquals("never softer", GoalProgress(1000, 5000), whole.progress)
            assertNull(whole.shared)
            place.value = capital.copy(adjustments = mapOf(com.duljah.app.domain.Prayer.FAJR to 5))
            val later = withTimeout(5_000) { seen.first { it?.complete == true } }!!.items.single()
            assertEquals("a changed time holds at once", parts.begins[0].plusSeconds(300), later.shared!!.times.begins[0])
        } finally { scope.cancel() }
    }

    @Test fun anotherPlaceAndAnotherTimeZone(): Unit = runBlocking {
        set(parts.begins[1])
        assertEquals(GoalProgress(0, 2000), now().items.single().progress)
        place.value = PrayerSettings(25.29, 51.53, CalculationMethod.QATAR, AsrRule.STANDARD, zone = ZoneId.of("Asia/Qatar"))
        assertEquals("in Doha it is still the morning", GoalProgress(0, 1000), now().items.single().progress)
        place.value = capital
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Qatar"))
        assertEquals("the same moment, whatever the phone's zone", GoalProgress(0, 2000), now().items.single().progress)
    }

    @Test fun theNextDayBeginsWithNothingDue(): Unit = runBlocking {
        set(day.plusDays(1).atStartOfDay(dhaka).toInstant().minusSeconds(5))
        assertEquals(GoalProgress(0, 5000), now().items.single().progress)
        set(day.plusDays(1).atStartOfDay(dhaka).toInstant())
        assertTrue(now().complete)
    }

    @Test fun aGoalTooSmallToShareIsDueAtAnyTime(): Unit = runBlocking {
        goals.saveAmal(durood.copy(dailyTarget = 4))
        set(parts.begins[0])
        assertEquals(GoalProgress(0, 4), now().items.single().progress)
    }
}
