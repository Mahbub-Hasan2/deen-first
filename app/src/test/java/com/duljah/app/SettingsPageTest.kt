// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app

import com.duljah.app.domain.LockCard
import com.duljah.app.domain.LockSettings
import com.duljah.app.domain.ReminderSettings
import org.junit.Assert.assertEquals
import org.junit.Test

class SettingsPageTest {
    private val chosen = LockSettings(enabled = true, packages = setOf("a.one", "a.two"))

    @Test
    fun theLockIsCalledOnOnlyWhileItCanHoldAnAppBack() {
        assertEquals(LockCard.ON, LockCard.of(chosen, works = true))
        assertEquals(LockCard.NO_ACCESS, LockCard.of(chosen, works = false))
        assertEquals(LockCard.NO_APPS, LockCard.of(chosen.copy(packages = emptySet()), works = true))
    }

    @Test
    fun aLockThatIsOffIsCalledOffWhateverElseIsMissing() {
        for (works in listOf(true, false)) {
            assertEquals(LockCard.OFF, LockCard.of(chosen.copy(enabled = false), works))
            assertEquals(LockCard.OFF, LockCard.of(LockSettings(), works))
        }
    }

    @Test
    fun remindersAreCountedByTheirSwitches() {
        assertEquals(0, ReminderSettings().countOn)
        // The adhan and the quiet hours belong to a reminder; they are none of their own.
        assertEquals(0, ReminderSettings(adhanOn = true, quietOn = true).countOn)
        assertEquals(2, ReminderSettings(quranOn = true, prayersOn = true).countOn)
        assertEquals(8, ReminderSettings(quranOn = true, amalOn = true, khatmOn = true, prayersOn = true, sunriseOn = true, suhoorOn = true, iftarOn = true, ramadanOn = true).countOn)
    }
}
