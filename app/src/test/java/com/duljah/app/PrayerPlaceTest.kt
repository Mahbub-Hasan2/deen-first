// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app

import com.duljah.app.content.Cities
import com.duljah.app.data.Place
import com.duljah.app.data.PrayerPrefs
import com.duljah.app.domain.AsrRule
import com.duljah.app.domain.CalculationMethod
import com.duljah.app.ui.today.isMilestone
import java.time.ZoneId
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class PrayerPlaceTest {
    private val context = RuntimeEnvironment.getApplication()
    private val prefs = PrayerPrefs(context)

    @Test fun methodAndClockFollowThePlaceUntilTheUserChooses() = runBlocking {
        val cities = Cities.load(context)
        val makkah = cities.search("Mecca").first()
        prefs.setPlace(Place(makkah.latitude, makkah.longitude, "Mecca", makkah.country, makkah.zone))
        var c = prefs.choices.first()
        assertEquals(CalculationMethod.MAKKAH, c.method)
        assertEquals(AsrRule.STANDARD, c.asr)
        assertEquals(ZoneId.of("Asia/Riyadh"), c.zone)

        prefs.setMethod(CalculationMethod.ISNA)
        prefs.setPlace(cities.placeAt(23.81, 90.41))
        c = prefs.choices.first()
        assertEquals("the user's own choice stays", CalculationMethod.ISNA, c.method)
        assertEquals(AsrRule.HANAFI, c.asr)
        assertEquals(ZoneId.of("Asia/Dhaka"), c.zone)
        prefs.setMethod(null)
        assertEquals(CalculationMethod.KARACHI, prefs.choices.first().method)
    }

    @Test fun farFromEveryCityThePhonesClockIsUsed() = runBlocking {
        val ocean = Cities.load(context).placeAt(-48.0, -120.0)
        assertEquals(null, ocean.zone)
        prefs.setPlace(ocean)
        assertEquals(ZoneId.systemDefault(), prefs.choices.first().zone)
    }

    @Test fun milestonesAreFeltMoreStrongly() {
        assertEquals(listOf(33, 66, 70, 99, 100, 133), (0..133).filter { isMilestone(it, 70) })
        assertFalse(isMilestone(0, 0))
        assertTrue(isMilestone(200, 500))
    }
}
