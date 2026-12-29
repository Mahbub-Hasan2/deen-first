// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst

import android.app.Application
import android.app.NotificationManager
import android.media.AudioManager
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.state.ToggleableState
import app.deenfirst.adhan.AdhanLibrary
import app.deenfirst.data.ThemeMode
import app.deenfirst.data.Place
import app.deenfirst.domain.ReminderSettings
import app.deenfirst.ui.adhan.AdhanScreen
import app.deenfirst.ui.screens.SettingsScreen
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowAlarmManager

/** The switch for the adhan in the settings and on its own page (design/settings-share/SPEC.md, sections 1, 1b and 5). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h1600dp-xhdpi")
class AdhanSwitchTest : TouchedPage() {
    private val notifications = shadowOf(app.getSystemService(NotificationManager::class.java))
    private var opened = 0

    @Before fun allow() {
        shadowOf(app as Application).grantPermissions("android.permission.POST_NOTIFICATIONS")
        notifications.setNotificationsEnabled(true)
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
    }

    private fun place() = runBlocking { app.prayerPrefs.setPlace(Place(25.29, 51.53, "Doha", "QA", "Asia/Qatar")) }
    private fun settings() = show { SettingsScreen(app, app.settings, ThemeMode.LIGHT, {}, {}, {}, {}, {}, {}, {}, { opened++ }) }
    private fun page() = show { AdhanScreen(app) {} }
    private fun saved(): ReminderSettings = runBlocking { app.reminderPrefs.settings.first() }

    private fun under(n: SemanticsNode): List<SemanticsNode> = listOf(n) + n.children.flatMap(::under)
    /** Every word of [n] and of what is in it, one by one. */
    private fun labels(n: SemanticsNode) = under(n).flatMap { it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() + it.config.getOrNull(SemanticsProperties.Text).orEmpty().map { w -> w.text } }
    private fun button(name: String) = nodes().first { n -> n.config.getOrNull(SemanticsActions.OnClick) != null && n.config.getOrNull(SemanticsProperties.ToggleableState) == null && name in labels(n) }
    private fun switch(name: String): SemanticsNode = nodes().first { n -> n.config.getOrNull(SemanticsProperties.ToggleableState) != null && name in labels(n) }
    private fun isOn(name: String) = switch(name).config[SemanticsProperties.ToggleableState] == ToggleableState.On
    private fun press(n: SemanticsNode) { n.config[SemanticsActions.OnClick].action!!.invoke(); settle(60) }

    private fun inSettings() = "Adhan" to ::settings
    private fun onItsPage() = "Play at prayer times" to ::page

    @Test fun bothSwitchesAlwaysSayTheSame() {
        place()
        val states = listOf(
            ReminderSettings() to false,
            ReminderSettings(prayersOn = true, adhanOn = true, adhanFile = AdhanLibrary.OWN) to true,
            ReminderSettings(prayersOn = false, adhanOn = true, adhanFile = AdhanLibrary.OWN) to false,
            ReminderSettings(prayersOn = true, adhanOn = true, adhanFile = "gone.mp3") to false,
        )
        for ((name, open) in listOf(inSettings(), onItsPage())) {
            open()
            for ((s, on) in states) {
                runBlocking { app.reminderPrefs.set(s) }; settle()
                assertEquals("$name with $s", on, isOn(name))
            }
            screen.pause().stop().destroy()
        }
    }

    @Test fun turnedOnInTheSettingsItSaysWhatWillBeHeard() {
        place(); settings()
        press(switch("Adhan"))
        assertTrue(isOn("Adhan"))
        assertTrue("with the prayer reminders", saved().prayersOn)
        assertEquals(AdhanLibrary.OWN, saved().adhanFile)
        listOf("The adhan is on", "Aaqib Azeez", "Only the notification").forEach { assertTrue(it, says(it)) }
        assertFalse("nothing sounds at Fajr, so there is nothing to choose for it", says("Sound at Fajr even when silent"))
        runBlocking { app.reminderPrefs.change { it.copy(adhanFajr = AdhanLibrary.OWN) } }; settle()
        assertFalse("never turned on by the other switch", isOn("Sound at Fajr even when silent"))
        press(switch("Sound at Fajr even when silent"))
        assertTrue(saved().adhanFajrSilent)
        press(button("More options"))
        assertEquals(1, opened)
    }

    @Test fun offIsAtOnceAndLeavesThePrayerReminders() {
        place(); runBlocking { app.reminderPrefs.set(ReminderSettings(prayersOn = true, adhanOn = true, adhanFile = AdhanLibrary.OWN)) }
        settings()
        assertTrue(isOn("Adhan"))
        assertFalse("the sheet comes only after a touch", says("The adhan is on"))
        press(switch("Adhan"))
        assertFalse(saved().adhanOn)
        assertTrue(saved().prayersOn)
        assertFalse(says("The adhan is on"))
    }

    @Test fun withoutAPlaceItIsAskedForAndTheSwitchStaysOff() {
        for ((name, open) in listOf(inSettings(), onItsPage())) {
            open()
            press(switch(name))
            assertTrue("$name asks", says("Set your place"))
            assertFalse(saved().adhanOn)
            screen.pause().stop().destroy()
        }
    }

    @Test fun withoutNotificationsItStaysOffAndSaysWhy() {
        place(); notifications.setNotificationsEnabled(false)
        shadowOf(app as Application).denyPermissions("android.permission.POST_NOTIFICATIONS")
        settings()
        press(switch("Adhan"))
        // The phone asks; the user says no.
        screen.get().onRequestPermissionsResult(shadowOf(screen.get()).lastRequestedPermission.requestCode, arrayOf("android.permission.POST_NOTIFICATIONS"), intArrayOf(-1)); settle(60)
        assertFalse(isOn("Adhan"))
        assertFalse(saved().adhanOn)
        assertTrue(says("Notifications are turned off for Deen First, so the adhan stayed off."))
        notifications.setNotificationsEnabled(true)
        screen.pause().stop(); settle(5); screen.start().resume(); settle(60)
        assertFalse("put right, the line goes", says("Notifications are turned off for Deen First, so the adhan stayed off."))
    }

    @Test fun withoutExactAlarmsItIsOnAndSaysSo() {
        place(); ShadowAlarmManager.setCanScheduleExactAlarms(false)
        settings()
        press(switch("Adhan"))
        assertTrue(isOn("Adhan"))
        assertTrue(says("The adhan is on"))
        assertTrue(says("permission for exact alarms"))
    }

    @Test fun theWordLeadsToThePageAndIsReadApartFromTheSwitch() {
        settings()
        press(button("Adhan"))
        assertEquals(1, opened)
        assertFalse(saved().adhanOn)
    }

    @Test fun fajrHasAChoiceOfItsOwn() {
        place(); page()
        fun choices() = nodes().filter { it.config.getOrNull(SemanticsProperties.Role) == androidx.compose.ui.semantics.Role.RadioButton }.map { n -> labels(n).distinct().joinToString(" ") }
        press(button("Adhan"))
        assertEquals(listOf("Adhan of the app"), choices())
        screen.pause().stop().destroy()
        page()
        press(button("For Fajr"))
        assertEquals(listOf("Only the notification", "Adhan of the app"), choices())
    }

    @Test fun thePageSaysWhenFajrWouldNotBeHeard() {
        place(); runBlocking { app.reminderPrefs.set(ReminderSettings(prayersOn = true, adhanOn = true, adhanFile = AdhanLibrary.OWN, adhanFajr = AdhanLibrary.OWN, quietOn = true, quietFrom = 0, quietTo = 23 * 60 + 59)) }
        val audio = app.getSystemService(AudioManager::class.java)
        audio.setStreamVolume(AudioManager.STREAM_ALARM, 5, 0)
        page()
        assertTrue(says("Your quiet hours cover the next Fajr"))
        assertFalse(says("The alarm volume of your phone is at zero"))
        press(switch("Sound at Fajr even when silent"))
        assertFalse(says("Your quiet hours cover the next Fajr"))
        audio.setStreamVolume(AudioManager.STREAM_ALARM, 0, 0)
        screen.pause().stop(); settle(5); screen.start().resume(); settle(60)
        assertTrue(says("The alarm volume of your phone is at zero"))
        assertEquals("the app does not raise it", 0, audio.getStreamVolume(AudioManager.STREAM_ALARM))
    }
}
