// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app

import android.Manifest
import android.app.NotificationManager
import com.duljah.app.data.Place
import com.duljah.app.domain.HighLatitude
import com.duljah.app.domain.HijriCalendar
import com.duljah.app.domain.HijriMethod
import com.duljah.app.domain.HijriMonth
import com.duljah.app.domain.Prayer
import com.duljah.app.domain.ReminderKind
import com.duljah.app.domain.ReminderSettings
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.Date
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RamadanAndroidTest {
    private val app get() = RuntimeEnvironment.getApplication() as DuljahApp
    private val shown get() = shadowOf(app.getSystemService(NotificationManager::class.java))
    private val today: LocalDate get() = LocalDate.now(ZoneId.of("Asia/Dhaka"))

    /** The settings files live as long as the process, so each test leaves them empty. */
    @After fun tidy(): Unit = runBlocking { app.backup.deleteEverything() }

    private suspend fun allowedInDhaka() {
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        app.prayerPrefs.setPlace(Place(23.81, 90.41, "Dhaka", "BD", "Asia/Dhaka"))
    }

    @Test fun theArithmeticCalendarIsTheOneOfAndroid() {
        val icu = android.icu.util.IslamicCalendar(android.icu.util.TimeZone.getTimeZone("UTC"), android.icu.util.ULocale.ROOT)
            .apply { calculationType = android.icu.util.IslamicCalendar.CalculationType.ISLAMIC_CIVIL }
        for (year in 1440..1470) for (month in 1..12) {
            icu.clear()
            icu.set(year, month - 1, 1, 12, 0, 0)
            val expected = Date(icu.timeInMillis).toInstant().atOffset(ZoneOffset.UTC).toLocalDate()
            assertEquals("$year-$month", expected, HijriCalendar(HijriMethod.TABULAR).start(HijriMonth(year, month)))
        }
    }

    @Test fun theNewChoicesAreKeptAndComeBackFromABackup() = runBlocking {
        val month = HijriMonth(1448, 9)
        app.settings.setHijriMethod(HijriMethod.TABULAR)
        app.settings.setHijriStart(month, LocalDate.parse("2027-02-09"))
        app.prayerPrefs.setSuhoorBefore(3)
        app.prayerPrefs.setIftarAfter(99)
        app.prayerPrefs.setHighLatitude(HighLatitude.SEVENTH)
        app.reminderPrefs.set(ReminderSettings(suhoorOn = true, suhoorLead = 45, iftarOn = true, ramadanOn = true, sunriseOn = true))
        val hijri = app.settings.hijri.first()
        val choices = app.prayerPrefs.choices.first()
        val reminders = app.reminderPrefs.settings.first()
        assertEquals(LocalDate.parse("2027-02-09"), hijri.start(month))
        assertEquals("no more than the limit", 30, choices.iftarAfter)
        val file = app.backup.export()
        app.backup.deleteEverything()
        assertEquals(0, app.prayerPrefs.choices.first().suhoorBefore)
        assertEquals(emptyMap<HijriMonth, LocalDate>(), app.settings.hijri.first().starts)
        app.backup.restore(file)
        assertEquals(hijri, app.settings.hijri.first())
        assertEquals(choices, app.prayerPrefs.choices.first())
        assertEquals(reminders, app.reminderPrefs.settings.first())
    }

    @Test fun anotherMethodDoesNotLoseWhatTheUserEntered() = runBlocking {
        val month = HijriMonth(1448, 9)
        app.settings.setHijriStart(month, LocalDate.parse("2027-02-09"))
        HijriMethod.entries.forEach { app.settings.setHijriMethod(it); assertEquals(LocalDate.parse("2027-02-09"), app.settings.hijri.first().start(month)) }
        app.settings.setHijriStart(month, null)
        app.settings.setHijriMethod(HijriMethod.UMM_AL_QURA)
        assertEquals(LocalDate.parse("2027-02-08"), app.settings.hijri.first().start(month))
    }

    @Test fun iftarAndMaghribAreOneNotification() = runBlocking {
        allowedInDhaka()
        val calendar = app.settings.hijri.first()
        val inRamadan = calendar.of(today)?.month == 9
        app.reminders.show(listOf(ReminderKind.MAGHRIB, ReminderKind.IFTAR))
        // Outside Ramadan there is no Iftar to tell, and the prayer must not be lost.
        assertEquals(1, shown.size())
        if (!inRamadan) assertEquals(app.getString(R.string.reminder_prayer_title, app.getString(R.string.prayer_maghrib)), shadowOf(shown.allNotifications.single()).contentTitle.toString())
    }

    @Test fun sunriseIsTold() = runBlocking {
        allowedInDhaka()
        app.reminders.show(listOf(ReminderKind.SUNRISE))
        assertEquals(app.getString(R.string.prayer_fajr_ends), shadowOf(shown.allNotifications.single()).contentText.toString())
    }

    /** The times belong to the place, also when the phone's clock is set to another country. */
    @Test fun thePlaceAndNotThePhoneDecidesTheTimes() = runBlocking {
        allowedInDhaka()
        val old = java.util.TimeZone.getDefault()
        try {
            val date = LocalDate.parse("2027-02-10")
            val all = listOf("Asia/Dhaka", "America/New_York", "Pacific/Auckland").map { java.util.TimeZone.setDefault(java.util.TimeZone.getTimeZone(it)); app.prayerPrefs.choices.first().fastOn(date) }
            assertEquals(1, all.distinct().size)
            assertTrue(app.prayerPrefs.choices.first().zone == ZoneId.of("Asia/Dhaka"))
        } finally { java.util.TimeZone.setDefault(old) }
    }

    @Test fun withoutAPlaceNothingIsInvented() = runBlocking {
        assertEquals(null, app.prayerPrefs.choices.first().toSettings())
        assertEquals(null, app.prayerPrefs.choices.first().fastOn(LocalDate.now()))
        assertEquals(6, Prayer.entries.size)
    }
}
