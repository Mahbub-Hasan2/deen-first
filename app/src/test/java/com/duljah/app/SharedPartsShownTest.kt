// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app

import android.content.Context
import android.content.res.Configuration
import androidx.room.Room
import com.duljah.app.content.QuranRepository
import com.duljah.app.data.GoalRepository
import com.duljah.app.data.LockLog
import com.duljah.app.data.LockPrefs
import com.duljah.app.data.LockStatusSource
import com.duljah.app.data.NextGoal
import com.duljah.app.data.db.AmalEntity
import com.duljah.app.data.db.AmalKind
import com.duljah.app.data.db.UserDatabase
import com.duljah.app.domain.AmalParts
import com.duljah.app.domain.Day
import com.duljah.app.domain.GoalProgress
import com.duljah.app.domain.GoalUnit
import com.duljah.app.domain.LockGoal
import com.duljah.app.domain.LockItem
import com.duljah.app.domain.LockStatus
import com.duljah.app.domain.PartTimes
import com.duljah.app.domain.Prayer
import com.duljah.app.domain.PrayerSettings
import com.duljah.app.domain.QuranGoal
import com.duljah.app.domain.CalculationMethod
import com.duljah.app.domain.AsrRule
import com.duljah.app.domain.SharedAmal
import com.duljah.app.ui.lock.GoalPlace
import com.duljah.app.ui.lock.PlaceKind
import com.duljah.app.ui.lock.placeOf
import com.duljah.app.ui.lock.sampleOf
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.TimeZone
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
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

/** What Today, the lock page, the lock screen and the widget are told about the parts of a shared Amal. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class SharedPartsShownTest {
    private val context: Context = RuntimeEnvironment.getApplication()
    private val db = Room.inMemoryDatabaseBuilder(context, UserDatabase::class.java).build()
    private val goals = GoalRepository(context, db)
    private val dhaka = ZoneId.of("Asia/Dhaka")
    private val capital = PrayerSettings(23.81, 90.41, CalculationMethod.KARACHI, AsrRule.HANAFI, zone = dhaka)
    private val day = LocalDate.of(2026, 12, 27)
    private val key = Day.key(day)
    private val parts = PartTimes.of(day, dhaka, capital)
    private var ahead = Duration.ZERO
    private val source = LockStatusSource(goals, QuranRepository(context), LockLog(db, LockPrefs(context)), MutableStateFlow(capital)) { Instant.now().plus(ahead) }
    private val zone = TimeZone.getDefault()
    private val durood = AmalEntity(id = 3, name = "Durood", kind = AmalKind.COUNTER, dailyTarget = 5000, lockTarget = true, shared = true)
    private val quran = QuranGoal(GoalUnit.PAGES, 2)

    @Before fun begin() = TimeZone.setDefault(TimeZone.getTimeZone(dhaka))
    @After fun tidy() { TimeZone.setDefault(zone); db.close() }

    private fun item(done: Int, now: Instant) = LockItem(LockGoal.AMAL, "Durood", GoalProgress(done, 5000), SharedAmal(5000, done, parts)).at(now)

    @Test fun theCounterOfASharedAmalIsFound() {
        val noon = parts.begins[1]
        val page = GoalPlace(PlaceKind.COUNT, MainActivity.counterOf(3))
        assertEquals(page, placeOf(item(420, noon), listOf(durood), mapOf(3L to 420), emptyList()))
        assertEquals("also while the count is just being written", page, placeOf(item(420, noon), listOf(durood), mapOf(3L to 421), emptyList()))
        val twin = durood.copy(id = 4)
        assertEquals(MainActivity.counterOf(4), placeOf(item(9, noon), listOf(durood, twin), mapOf(3L to 420, 4L to 9), emptyList()).route)
        assertEquals("another Amal is never opened", PlaceKind.TODAY, placeOf(item(420, noon), listOf(durood.copy(name = "Istighfar")), emptyMap(), emptyList()).kind)
    }

    @Test fun thePreviewShowsAPartThatIsOpen() {
        for ((at, name) in listOf(parts.begins[0].minusSeconds(60) to 0, parts.begins[0] to 0, parts.begins[2] to 2, parts.begins[4] to 4)) {
            val now = LockStatus(listOf(item(5000, at)))
            assertTrue(now.complete)
            val shown = sampleOf(now, quran, at)
            val one = shown.items.single()
            assertFalse("$name", shown.complete)
            assertEquals(GoalProgress(0, 1000), one.progress)
            assertEquals(name, one.shared!!.part)
            assertEquals(1, one.shared.open(at))
            assertEquals(AmalParts.PRAYERS.getOrNull(name + 1), shown.next(at)?.first)
        }
    }

    @Test fun theNextGoalNamesThePartThatIsDue(): Unit = runBlocking {
        goals.saveAmal(durood)
        goals.saveAmal(AmalEntity(id = 5, name = "Kahf", kind = AmalKind.CHECK, dailyTarget = 1))
        goals.pause(GoalRepository.QURAN, day, day)
        fun at(i: Instant) { ahead = Duration.between(Instant.now(), i) }
        at(parts.begins[1])
        goals.addToAmal(durood, 1420, key)
        val due = source.nextGoal(key).first()!!
        assertEquals("Durood", due.name)
        assertEquals(1, due.shared!!.part)
        goals.addToAmal(durood, 580, key)
        assertEquals("nothing of it is due, so another goal is next", NextGoal("Kahf"), source.nextGoal(key).first())
        goals.addToAmal(AmalEntity(id = 5, name = "Kahf", kind = AmalKind.CHECK, dailyTarget = 1), 1, key)
        assertNull(source.nextGoal(key).first())
        at(parts.begins[2])
        assertEquals(2, source.nextGoal(key).first()!!.shared!!.part)
        goals.saveAmal(durood.copy(shared = false))
        assertEquals("as before for an Amal at any time", NextGoal("Durood"), source.nextGoal(key).first())
    }

    @Test fun noTextPromisesMidnightWhilePartsAreToCome() {
        for (tag in listOf("en", "bn", "ar")) {
            val c = context.createConfigurationContext(Configuration(context.resources.configuration).apply { setLocale(java.util.Locale.forLanguageTag(tag)) })
            val asr = c.getString(R.string.prayer_asr)
            val texts = listOf(R.string.gate_until, R.string.gate_done_part_text, R.string.focus_open_part, R.string.part_next).map { c.getString(it, asr, "2:33") } +
                c.getString(R.string.today_lock_until, asr)
            texts.forEach { t ->
                assertTrue(t, asr in t)
                listOf("midnight", "মধ্যরাত", "منتصف الليل").forEach { assertFalse(t, it in t) }
            }
            // Nothing blames.
            (texts + c.getString(R.string.gate_done_part) + c.getString(R.string.part_together, "3")).forEach { t ->
                listOf("missed", "late", "fail", "ছুটে", "দেরি", "فات", "تأخر").forEach { assertFalse(t, it in t) }
            }
        }
    }

    @Test fun afterTheLastPartNothingMoreComes() {
        val night = parts.begins[4]
        assertNull(LockStatus(listOf(item(5000, night))).next(night))
        assertNull("what is due now is the last", LockStatus(listOf(item(4200, night))).next(night))
        assertEquals("far ahead: the later time is named", Prayer.ISHA to parts.begins[4], LockStatus(listOf(item(4100, parts.begins[1]))).next(parts.begins[1]))
    }
}
