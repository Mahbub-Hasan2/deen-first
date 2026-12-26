// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst

import android.app.AlarmManager
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.Intent
import android.media.AudioManager
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Looper
import app.deenfirst.adhan.AdhanLibrary
import app.deenfirst.adhan.AdhanPlayer
import app.deenfirst.adhan.AdhanRecording
import app.deenfirst.adhan.AdhanService
import app.deenfirst.content.ContentChecksums
import app.deenfirst.content.TanzilParsers
import app.deenfirst.domain.AdhanMoment
import app.deenfirst.domain.NextReminder
import app.deenfirst.domain.ReminderKind
import app.deenfirst.domain.ReminderSettings
import java.io.ByteArrayInputStream
import java.io.File
import java.io.IOException
import java.time.Duration
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlarmManager
import org.robolectric.shadows.ShadowMediaPlayer
import org.robolectric.shadows.util.DataSource

class AdhanMomentTest {
    private val fine = AdhanMoment(
        on = true, hasRecording = true, exact = true, late = Duration.ofSeconds(5), quietHours = false, ringsAloud = true, doNotDisturb = false, inCall = false,
    )

    @Test fun itPlaysOnlyWhenNothingSpeaksAgainstIt() {
        assertTrue(fine.mayPlay)
        listOf(
            fine.copy(on = false), fine.copy(hasRecording = false), fine.copy(exact = false), fine.copy(late = Duration.ofMinutes(4)),
            fine.copy(quietHours = true), fine.copy(ringsAloud = false), fine.copy(doNotDisturb = true), fine.copy(inCall = true),
        ).forEach { assertFalse("$it", it.mayPlay) }
    }

    @Test fun theVolumeStaysInItsBounds() {
        assertEquals(1f, AdhanMoment.gain(100))
        assertEquals(1f, AdhanMoment.gain(300))
        assertEquals(0f, AdhanMoment.gain(-4))
        assertEquals(0.25f, AdhanMoment.gain(50))
    }

    /** The app may only bring recordings whose licence is written down, and only exactly those. */
    @Test fun everyBundledRecordingHasItsLicenceWrittenDown() {
        val sounds = setOf("mp3", "ogg", "opus", "m4a", "aac", "wav", "flac")
        val found = listOf(File("src/main"), File("../content")).flatMap { d -> d.walk().filter { it.extension.lowercase() in sounds }.toList() }
        val licences = File("../CONTENT_LICENSES.md").readText()
        found.forEach { f ->
            assertTrue("${f.name} is not in CONTENT_LICENSES.md", f.name in licences)
            assertEquals(f.name, ContentChecksums.expected[f.relativeTo(File("../content/assets")).path], TanzilParsers.sha256Hex(f.readBytes()))
        }
        assertEquals(listOf("aaqib-azeez.mp3"), found.map { it.name })
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AdhanPartsTest {
    private val app = RuntimeEnvironment.getApplication() as DeenFirstApp
    private val shadow = shadowOf(app as Application)
    private val audio = app.getSystemService(AudioManager::class.java)
    private val shown = shadowOf(app.getSystemService(NotificationManager::class.java))

    @Before fun setUp() {
        shadow.grantPermissions("android.permission.POST_NOTIFICATIONS")
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        audio.ringerMode = AudioManager.RINGER_MODE_NORMAL
    }

    @After fun tidy() = runBlocking { app.backup.deleteEverything(); app.db.close() }

    /** A file in the app's folder that the pretended media player accepts. */
    private fun recording(name: String): String {
        val f = File(AdhanLibrary.folder(app).apply { mkdirs() }, name).apply { writeText("sound") }
        ShadowMediaPlayer.addMediaInfo(DataSource.toDataSource(f.path), ShadowMediaPlayer.MediaInfo(5_000, 0))
        return name
    }

    private fun prayerBegins(kind: ReminderKind = ReminderKind.DHUHR, lateSeconds: Long = 1): Intent? = runBlocking {
        app.reminders.show(listOf(kind), late = Duration.ofSeconds(lateSeconds))
        shadow.nextStartedService
    }

    @Test fun theChosenRecordingSoundsAndFajrMayHaveItsOwn(): Unit = runBlocking {
        app.reminderPrefs.set(ReminderSettings(prayersOn = true, adhanOn = true, adhanFile = recording("1-a.mp3"), adhanFajr = recording("2-f.mp3")))
        assertEquals("1-a.mp3", prayerBegins()?.getStringExtra("file"))
        assertEquals("2-f.mp3", prayerBegins(ReminderKind.FAJR)?.getStringExtra("file"))
        assertEquals("the service brings the notification itself", 0, shown.size())
        app.adhan.remove("2-f.mp3")
        assertEquals("1-a.mp3", prayerBegins(ReminderKind.FAJR)?.getStringExtra("file"))
    }

    private val own = listOf(AdhanRecording(AdhanLibrary.OWN, "", own = true))

    /** Its words are not those of the Fajr adhan, so it is not used there unless the user says so. */
    @Test fun theAppsOwnAdhanSoundsButNotAtFajrByItself(): Unit = runBlocking {
        val s = ReminderSettings(prayersOn = true, adhanOn = true, adhanFile = AdhanLibrary.OWN)
        app.reminderPrefs.set(s)
        assertEquals(AdhanLibrary.OWN, prayerBegins()?.getStringExtra("file"))
        assertNull(prayerBegins(ReminderKind.FAJR))
        assertEquals("the ordinary notification instead", 1, shown.size())
        app.reminderPrefs.set(s.copy(adhanFajr = AdhanLibrary.OWN))
        assertEquals(AdhanLibrary.OWN, prayerBegins(ReminderKind.FAJR)?.getStringExtra("file"))
        val file = app.adhan.file(AdhanLibrary.OWN)!!
        file.writeText("damaged")
        assertEquals("a damaged copy is taken anew", 1_448_294L, app.adhan.file(AdhanLibrary.OWN)!!.length())
        app.adhan.remove(AdhanLibrary.OWN)
        assertEquals(own, app.adhan.all())
    }

    @Test fun otherwiseTheOrdinaryNotificationComes(): Unit = runBlocking {
        val on = ReminderSettings(prayersOn = true, adhanOn = true, adhanFile = recording("1-a.mp3"))
        fun onlyNotified(why: String, late: Long = 1) {
            assertNull(why, prayerBegins(lateSeconds = late))
            assertEquals(why, 1, shown.size())
            app.getSystemService(NotificationManager::class.java).cancelAll()
        }
        app.reminderPrefs.set(on.copy(adhanOn = false)); onlyNotified("turned off")
        app.reminderPrefs.set(on.copy(adhanFile = "gone.mp3")); onlyNotified("no file")
        app.reminderPrefs.set(on); onlyNotified("too late", 600)
        audio.ringerMode = AudioManager.RINGER_MODE_VIBRATE; onlyNotified("on vibrate")
        audio.ringerMode = AudioManager.RINGER_MODE_NORMAL
        ShadowAlarmManager.setCanScheduleExactAlarms(false); onlyNotified("no exact alarm")
        assertFalse(app.getSystemService(AlarmManager::class.java).canScheduleExactAlarms())
    }

    @Test fun theServicePlaysCanBeStoppedAndLeavesTheNotification() {
        recording("1-a.mp3")
        val c = Robolectric.buildService(AdhanService::class.java, Intent().putExtra("prayer", "ASR").putExtra("file", "1-a.mp3").putExtra("volume", 60)).create().startCommand(0, 1)
        val n = shadowOf(c.get()).lastForegroundNotification
        assertEquals(app.getString(R.string.adhan_stop), n.actions.single().title)
        assertTrue("the adhan itself is the sound", n.groupAlertBehavior != Notification.GROUP_ALERT_ALL)
        c.get().onStartCommand(Intent("app.deenfirst.STOP_ADHAN"), 0, 2)
        assertTrue(shadowOf(c.get()).isStoppedBySelf)
        waitFor { shown.size() == 1 }
        assertNull(shown.allNotifications.single().actions)
        c.destroy()
    }

    @Test fun aRecordingThatCannotBePlayedStillLeadsToTheNotification() {
        val c = Robolectric.buildService(AdhanService::class.java, Intent().putExtra("prayer", "ASR").putExtra("file", "gone.mp3")).create().startCommand(0, 1)
        assertTrue(shadowOf(c.get()).isStoppedBySelf)
        waitFor { shown.size() == 1 }
        assertEquals("with its own sound", Notification.GROUP_ALERT_ALL, shown.allNotifications.single().groupAlertBehavior)
        c.destroy()
    }

    @Test fun playingPausesGoesOnAndEndsByItself() {
        recording("1-a.mp3")
        var ended = 0
        val p = AdhanPlayer(app) { ended++ }
        assertTrue(p.start(app.adhan.file("1-a.mp3")!!, 80))
        assertTrue(p.isPlaying)
        p.pause(); assertFalse(p.isPlaying)
        p.resume(); assertTrue(p.isPlaying)
        p.setVolume(20)
        shadowOf(Looper.getMainLooper()).idleFor(6, TimeUnit.SECONDS)
        assertEquals(1, ended)
        assertFalse(p.isPlaying)
        p.stop()
        assertEquals("stopping says nothing again", 1, ended)
    }

    @Test fun onlyRealSoundIsKept(): Unit = runBlocking {
        val uri = Uri.parse("content://files/photo")
        shadowOf(app.contentResolver).registerInputStreamSupplier(uri) { ByteArrayInputStream(ByteArray(2_000)) }
        try { app.adhan.add(uri); fail("a photo was accepted") } catch (_: IOException) {}
        assertEquals(own, app.adhan.all())
        assertEquals("nothing half copied stays", 0, AdhanLibrary.folder(app).listFiles()!!.size)

        // The copy has a name of its own; the pretended reader knows sound by it.
        val part = File(AdhanLibrary.folder(app), "adhan.part").path
        org.robolectric.shadows.ShadowMediaMetadataRetriever.addMetadata(DataSource.toDataSource(part), MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO, "yes")
        org.robolectric.shadows.ShadowMediaMetadataRetriever.addMetadata(DataSource.toDataSource(part), MediaMetadataRetriever.METADATA_KEY_DURATION, "180000")
        val r = app.adhan.add(uri)
        assertEquals("adhan", r.name)
        assertEquals(own + r, app.adhan.all())
        assertEquals(2_000L, app.adhan.file(r.id)!!.length())
        app.backup.deleteEverything()
        assertEquals("deleting everything takes the user's recordings too", own, app.adhan.all())
    }

    @Test fun aLateAlarmTellsWithoutCalling(): Unit = runBlocking {
        app.reminderPrefs.set(ReminderSettings(prayersOn = true, adhanOn = true, adhanFile = recording("1-a.mp3")))
        val now = ZonedDateTime.now()
        app.reminders.showDue(NextReminder(now.minusMinutes(10).toInstant(), listOf(ReminderKind.DHUHR)), now)
        assertNull(shadow.nextStartedService)
        app.reminders.showDue(NextReminder(now.toInstant(), listOf(ReminderKind.DHUHR)), now)
        assertEquals("1-a.mp3", shadow.nextStartedService?.getStringExtra("file"))
        assertEquals("1-a.mp3", app.reminderPrefs.settings.first().adhanFile)
    }

    private fun waitFor(done: () -> Boolean) {
        repeat(100) { if (done()) return; shadowOf(Looper.getMainLooper()).idle(); Thread.sleep(30) }
        assertTrue(done())
    }
}
