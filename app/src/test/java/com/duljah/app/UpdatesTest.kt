// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app

import android.app.job.JobScheduler
import org.robolectric.RuntimeEnvironment
import com.duljah.app.data.Place
import com.duljah.app.data.UpdateJob
import com.duljah.app.data.UpdateSource
import com.duljah.app.domain.AsrRule
import com.duljah.app.domain.Announcement
import com.duljah.app.domain.CalculationMethod
import com.duljah.app.domain.HijriCalendar
import com.duljah.app.domain.HijriMonth
import com.duljah.app.domain.HijriSource
import com.duljah.app.domain.Prayer
import com.duljah.app.domain.PrayerSettings
import com.duljah.app.domain.PrayerTimes
import com.duljah.app.domain.TimeCorrection
import java.io.File
import java.io.IOException
import java.time.Duration
import java.time.LocalDate
import java.time.ZoneId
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
import org.robolectric.annotation.Config

private fun day(s: String) = LocalDate.parse(s)
private val RAJAB = HijriMonth(1448, 7)

/** Announced months and published differences in the calculation itself. */
class AnnouncedTest {
    private fun announced(vararg days: Pair<HijriMonth, String>) = days.associate { (m, d) -> m to Announcement("BD", m, day(d), "Committee", day("2026-12-25")) }

    @Test fun anAnnouncementSetsItsMonthAndSaysSo() {
        val c = HijriCalendar(announced = announced(RAJAB to "2026-12-11"))
        assertEquals(day("2026-12-11"), c.start(RAJAB))
        assertEquals(HijriSource.ANNOUNCED, c.source(RAJAB))
        assertEquals(15, c.of(day("2026-12-25"))!!.day)
        assertEquals(16, HijriCalendar().of(day("2026-12-25"))!!.day)
        assertEquals(HijriSource.CALCULATED, c.source(RAJAB.plus(5)))
        (-3..3).forEach { assertTrue(c.days(RAJAB.plus(it))!!.size in 29..30) }
    }

    @Test fun whatTheUserEnteredComesFirst() {
        val c = HijriCalendar(starts = mapOf(RAJAB to day("2026-12-10")), announced = announced(RAJAB to "2026-12-11"))
        assertEquals(day("2026-12-10"), c.start(RAJAB))
        assertEquals(HijriSource.SET_BY_USER, c.source(RAJAB))
        // An announcement that cannot be true beside the user's day is left out.
        val d = HijriCalendar(starts = mapOf(RAJAB.plus(1) to day("2027-01-08")), announced = announced(RAJAB to "2026-12-11"))
        assertEquals(day("2027-01-08"), d.start(RAJAB.plus(1)))
        assertTrue(d.start(RAJAB) != day("2026-12-11"))
        assertEquals("the user can still choose freely", HijriCalendar().possibleStarts(RAJAB.plus(1)), c.copy(starts = emptyMap()).possibleStarts(RAJAB.plus(1)))
    }

    @Test fun announcementsAreNeverSavedAsTheUsersOwn() {
        val c = HijriCalendar(announced = announced(RAJAB to "2026-12-11")).with(RAJAB.plus(2), day("2027-02-08"))
        assertEquals(setOf(RAJAB.plus(2)), c.starts.keys)
    }

    @Test fun aMonthMovedByItsNeighbourIsNotCalledTheUsersChange() {
        val c = HijriCalendar(announced = announced(RAJAB to "2026-12-12"))
        (1..3).map(RAJAB::plus).plus((1..3).map { RAJAB.plus(-it) }).forEach { m ->
            assertEquals(if (c.start(m) == HijriCalendar().start(m)) HijriSource.CALCULATED else HijriSource.FOLLOWS, c.source(m))
        }
    }

    @Test fun aPublishedDifferenceHoldsForItsDaysAndMethodOnly() {
        val qatar = ZoneId.of("Asia/Qatar")
        val c = TimeCorrection("QA", CalculationMethod.QATAR, day("2026-12-01"), day("2026-12-31"), mapOf(Prayer.MAGHRIB to 2, Prayer.ISHA to 2), "Ministry", day("2026-12-25"))
        val plain = PrayerSettings(25.29, 51.53, CalculationMethod.QATAR, AsrRule.STANDARD, zone = qatar)
        fun later(date: String, s: PrayerSettings, base: PrayerSettings, p: Prayer) =
            Duration.between(PrayerTimes.on(day(date), base)!![p], PrayerTimes.on(day(date), s)!![p]).toMinutes()
        val with = plain.copy(published = listOf(c))
        assertEquals(2, later("2026-12-25", with, plain, Prayer.MAGHRIB))
        assertEquals(0, later("2026-12-25", with, plain, Prayer.FAJR))
        assertEquals(0, later("2027-01-01", with, plain, Prayer.MAGHRIB))
        assertNull(with.copy(method = CalculationMethod.MAKKAH).correction(day("2026-12-25")))
        val own = with.copy(adjustments = mapOf(Prayer.MAGHRIB to 5))
        assertEquals("own minutes replace, they are not added", 5, later("2026-12-25", own, plain, Prayer.MAGHRIB))
        assertEquals(2, later("2026-12-25", own, plain, Prayer.ISHA))
        assertEquals(PrayerTimes.on(day("2026-12-25"), plain), PrayerTimes.on(day("2026-12-25"), own.calculated))
    }
}

/** The file from the internet: what is kept, what is refused, and when it is read. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class UpdateSourceTest {
    private val app get() = RuntimeEnvironment.getApplication() as DuljahApp
    private val hour = 3_600_000L
    private val start = 1_800_000_000_000L

    @After fun clean() = runBlocking { app.backup.deleteEverything() }

    private fun file(updated: String = "2027-03-01", first: String = "2027-02-09", times: String = "") = """{"format":1,"updated":"$updated",
        "months":[{"country":"BD","month":"1448-09","first":"$first","source":"Committee","checked":"2027-02-08"},{"country":"BD","month":"1448-13","new":true}],"times":[$times]}"""

    @Test fun theFileThatComesWithTheAppIsRight() = runBlocking {
        val u = app.updates.current.first()
        val text = File("../content/assets/updates/v1.json").readText()
        assertEquals("no row is skipped", Regex("\"checked\"").findAll(text).count(), u.months.size + u.times.size)
        assertEquals(day("2026-12-11"), u.monthsIn("BD")[RAJAB]?.first)
        assertEquals(day("2026-12-10"), u.monthsIn("QA")[RAJAB]?.first)
        assertTrue(u.monthsIn(null).isEmpty())
    }

    @Test fun theCalendarFollowsTheCountryOfThePlace() = runBlocking {
        app.prayerPrefs.setPlace(Place(23.81, 90.41, "Dhaka", "BD", "Asia/Dhaka"))
        assertEquals(15, app.settings.hijri.first().of(day("2026-12-25"))!!.day)
        app.prayerPrefs.setPlace(Place(25.29, 51.53, "Doha", "QA", "Asia/Qatar"))
        assertEquals(16, app.settings.hijri.first().of(day("2026-12-25"))!!.day)
        app.settings.setHijriStart(RAJAB.plus(2), day("2027-02-09"))
        assertEquals(setOf(RAJAB.plus(2)), app.settings.hijri.first().starts.keys)
    }

    @Test fun aNewFileIsReadOnceADayAndKept() = runBlocking {
        var calls = 0
        val s = UpdateSource(app) { calls++; file() }
        assertTrue(s.refresh(start))
        assertEquals(day("2027-02-09"), s.current.first().monthsIn("BD")[HijriMonth(1448, 9)]?.first)
        assertEquals("rows that nobody understands are skipped", 1, s.current.first().months.size)
        assertFalse(s.refresh(start + 2 * hour))
        assertEquals(1, calls)
        assertFalse("the same file is no change", s.refresh(start + 21 * hour))
        assertEquals(2, calls)
        assertFalse(s.state.first().failed)
        assertEquals(start + 21 * hour, s.state.first().checkedAt)
        s.refresh(start + 22 * hour, asked = true)
        assertEquals(3, calls)
        s.setOn(false)
        s.refresh(start + 99 * hour)
        assertEquals("off means no connection", 3, calls)
    }

    @Test fun withoutInternetTheLastGoodFileStays() = runBlocking {
        UpdateSource(app) { file() }.refresh(start)
        var calls = 0
        val broken = listOf<() -> String>(
            { throw IOException() }, { "<html>" }, { "{}" }, { file().replace("\"format\":1", "\"format\":2") }, { file(updated = "soon") }, { file(updated = "2026-01-01", first = "2027-02-07") },
        )
        broken.forEachIndexed { i, text ->
            val s = UpdateSource(app) { calls++; text() }
            assertFalse(s.refresh(start + (i + 1) * 24 * hour))
            assertEquals(day("2027-02-09"), s.current.first().monthsIn("BD")[HijriMonth(1448, 9)]?.first)
        }
        assertEquals(broken.size, calls)
        val s = UpdateSource(app) { calls++; throw IOException() }
        val later = start + 400 * hour
        s.refresh(later)
        assertTrue(s.state.first().failed)
        s.refresh(later + hour / 2)
        assertEquals("not more than once an hour", broken.size + 1, calls)
    }

    @Test fun impossibleRowsAreLeftOut() {
        fun row(minutes: String, to: String = "2027-03-01") = """{"country":"QA","method":"QATAR","from":"2027-02-01","to":"$to","minutes":{"MAGHRIB":$minutes},"source":"Ministry","checked":"2027-02-01"}"""
        assertEquals(1, UpdateSource.parse(file(times = row("2"))).times.size)
        assertEquals(0, UpdateSource.parse(file(times = row("60"))).times.size)
        assertEquals(0, UpdateSource.parse(file(times = row("2", "2030-01-01"))).times.size)
        assertEquals(0, UpdateSource.parse(file(times = row("2", "2027-01-01"))).times.size)
        assertEquals(0, UpdateSource.parse(file(first = "2027-02-12")).months.size)
    }

    @Test fun nothingConnectsBeforeTheFirstStepsAreDone() = runBlocking {
        app.refreshUpdates(true)
        assertNull(app.updates.state.first().checkedAt)
        assertFalse("not even tried", app.updates.state.first().failed)
    }

    @Test fun theDailyJobExistsOnlyWhileItIsWanted() {
        val jobs = app.getSystemService(JobScheduler::class.java)
        UpdateJob.sync(app, true)
        assertNotNull(jobs.getPendingJob(1))
        UpdateJob.sync(app, false)
        assertNull(jobs.getPendingJob(1))
    }

    @Test fun theChoiceIsInABackupButTheFileIsNot() = runBlocking {
        UpdateSource(app) { file() }.refresh(start)
        app.updates.setOn(false)
        app.prayerPrefs.setUsePublished(false)
        val backup = app.backup.export()
        assertFalse("Committee" in backup)
        app.backup.deleteEverything()
        assertTrue(app.updates.state.first().on)
        app.backup.restore(backup)
        assertFalse(app.updates.state.first().on)
        assertFalse(app.prayerPrefs.choices.first().usePublished)
    }
}
