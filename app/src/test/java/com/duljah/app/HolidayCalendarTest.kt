// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app

import com.duljah.app.data.UpdateSource
import com.duljah.app.domain.HijriMonth
import com.duljah.app.domain.HolidayCalendar
import java.io.IOException
import java.time.LocalDate
import java.time.ZoneOffset
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

private fun day(s: String) = LocalDate.parse(s)
private fun event(date: String, name: String, modified: String, text: String = "Public holiday") =
    "BEGIN:VEVENT\r\nDTSTART;VALUE=DATE:$date\r\nDESCRIPTION:$text\r\nLAST-MODIFIED:${modified}T101112Z\r\nSUMMARY:$name\r\nEND:VEVENT\r\n"
private fun calendar(vararg events: String) = "BEGIN:VCALENDAR\r\nVERSION:2.0\r\n${events.joinToString("")}END:VCALENDAR\r\n"
private val RAMADAN = HijriMonth(1448, 9)

class HolidayCalendarTest {
    private fun read(today: String, vararg events: String) = HolidayCalendar.read(calendar(*events), "BD", day(today)).associate { it.month to it.first }

    /** The days of Bangladesh in 2026, as the calendar had them on 25 December 2026. */
    @Test fun theMonthFollowsFromTheDay() = assertEquals(
        mapOf(
            HijriMonth(1447, 7) to day("2025-12-22"), HijriMonth(1447, 8) to day("2026-01-21"), HijriMonth(1447, 9) to day("2026-02-19"),
            HijriMonth(1447, 10) to day("2026-03-21"), HijriMonth(1447, 12) to day("2026-05-19"), HijriMonth(1448, 1) to day("2026-06-17"),
            HijriMonth(1448, 3) to day("2026-08-15"),
        ),
        read(
            "2026-12-25",
            event("20260117", "Shab-e-Meraj", "20260116"), event("20260204", "Shab e-Barat", "20260116"), event("20260219", "Ramadan Start", "20260220"),
            event("20260320", "Eid ul-Fitr Holiday", "20260320"), event("20260321", "Eid ul-Fitr", "20260320"), event("20260528", "Eid al-Adha", "20260520"),
            event("20260617", "Muharram", "20260617"), event("20260626", "Ashura", "20260617"), event("20260826", "Eid e-Milad-un Nabi", "20260815"),
            event("20261216", "Victory Day", "20260101"), event("20210413", "Ramadan Start", "20240517"),
        ),
    )

    @Test fun whatIsNotSureIsNotUsed() {
        assertTrue("marked in the name", read("2027-02-09", event("20270209", "Ramadan Start (tentative)", "20270208")).isEmpty())
        assertTrue("marked in the text", read("2027-02-09", event("20270209", "Ramadan Start", "20270208", "Date is\r\n  tentative and may change.")).isEmpty())
        assertTrue("before the evening of the moon", read("2027-02-07", event("20270209", "Ramadan Start", "20270207")).isEmpty())
        assertTrue("not touched since", read("2027-02-08", event("20270209", "Ramadan Start", "20261126")).isEmpty())
        assertEquals(day("2027-02-09"), read("2027-02-08", event("20270209", "Ramadan Start", "20270208"))[RAMADAN])
        assertTrue("two days that disagree", read("2026-07-01", event("20260617", "Muharram", "20260617"), event("20260625", "Ashura", "20260617")).isEmpty())
        assertTrue("too far from the calculation", read("2027-02-20", event("20270213", "Ramadan Start", "20270213")).isEmpty())
        assertTrue("a day off elsewhere", read("2026-02-01", event("20260118", "Isra and Mi'raj", "20260116")).isEmpty())
    }

    @Test fun onlyAWholeCalendarIsRead() {
        listOf("", "<html>", calendar().dropLast(8)).forEach { assertThrows(IllegalArgumentException::class.java) { HolidayCalendar.read(it, "BD", day("2026-12-25")) } }
        assertEquals("saudiarabian", HolidayCalendar.nameFor("SA"))
        assertNull(HolidayCalendar.nameFor("US"))
        assertNull(HolidayCalendar.nameFor(null))
    }
}

/** Both files together. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class HolidaySourceTest {
    private val app get() = RuntimeEnvironment.getApplication() as DuljahApp
    private val hour = 3_600_000L
    private val now = day("2027-02-09").atTime(6, 0).toInstant(ZoneOffset.UTC).toEpochMilli()
    private val ramadan = calendar(event("20270209", "Ramadan Start", "20270208"))
    private fun own(rows: String = "") = """{"format":1,"updated":"2027-01-01","months":[$rows],"times":[]}"""

    @After fun clean() = runBlocking { app.backup.deleteEverything() }

    @Test fun theCalendarOfTheCountryIsReadAndKept() = runBlocking {
        val asked = mutableListOf<String>()
        var country: String? = "BD"
        val s = UpdateSource(app, { country }) { asked += it; if ("google" in it) ramadan else own() }
        assertTrue(s.refresh(now))
        assertEquals(listOf(AppInfo.UPDATES_URL, "https://calendar.google.com/calendar/ical/en.bd%23holiday%40group.v.calendar.google.com/public/basic.ics"), asked)
        val row = s.current.first().monthsIn("BD")[RAMADAN]!!
        assertEquals(day("2027-02-09"), row.first)
        assertEquals(HolidayCalendar.SOURCE, row.source)
        assertTrue(s.current.first().monthsIn("QA").isEmpty())
        assertFalse("the same days are no change", s.refresh(now + 24 * hour))
        country = "PK"
        assertTrue("another country is read at once", s.refresh(now + 25 * hour))
        assertEquals(day("2027-02-09"), s.current.first().monthsIn("PK")[RAMADAN]!!.first)
        asked.clear()
        country = "US"
        s.refresh(now + 50 * hour)
        assertEquals("no calendar is known: nobody is asked", listOf(AppInfo.UPDATES_URL), asked)
    }

    @Test fun anAnnouncementInTheProjectsFileCountsFirst() = runBlocking {
        val s = UpdateSource(app, { "BD" }) { if ("google" in it) ramadan else own("""{"country":"BD","month":"1448-09","first":"2027-02-08","source":"Committee","checked":"2027-02-08"}""") }
        s.refresh(now)
        assertEquals("Committee", s.current.first().monthsIn("BD")[RAMADAN]!!.source)
    }

    @Test fun oneFileThatFailsDoesNotStopTheOther() = runBlocking {
        val s = UpdateSource(app, { "BD" }) { if ("google" in it) ramadan else throw IOException() }
        assertTrue(s.refresh(now))
        assertEquals(day("2027-02-09"), s.current.first().monthsIn("BD")[RAMADAN]!!.first)
        assertTrue(s.state.first().failed)
        val broken = UpdateSource(app, { "BD" }) { if ("google" in it) "<html>" else own() }
        broken.refresh(now + 24 * hour)
        assertEquals("the last good one stays", day("2027-02-09"), broken.current.first().monthsIn("BD")[RAMADAN]!!.first)
        broken.setOn(false)
        assertFalse(UpdateSource(app, { "PK" }) { error("off means no connection") }.refresh(now + 99 * hour))
    }
}
