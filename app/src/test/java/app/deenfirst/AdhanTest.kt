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
import app.deenfirst.domain.AdhanNeed
import app.deenfirst.domain.DoNotDisturb
import app.deenfirst.domain.Prayer
import app.deenfirst.domain.adhanIsOn
import app.deenfirst.domain.quietCoversFajr
import app.deenfirst.domain.withAdhan
import java.time.LocalTime
import org.json.JSONObject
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
        prayer = Prayer.DHUHR, on = true, hasRecording = true, exact = true, late = Duration.ofSeconds(5), quietHours = false, ringsAloud = true, doNotDisturb = DoNotDisturb.OFF, inCall = false,
    )

    @Test fun itPlaysOnlyWhenNothingSpeaksAgainstIt() {
        assertTrue(fine.mayPlay)
        listOf(
            fine.copy(on = false), fine.copy(hasRecording = false), fine.copy(exact = false), fine.copy(late = Duration.ofMinutes(4)),
            fine.copy(quietHours = true), fine.copy(ringsAloud = false), fine.copy(inCall = true),
            fine.copy(doNotDisturb = DoNotDisturb.LETS_ALARMS_THROUGH), fine.copy(doNotDisturb = DoNotDisturb.SILENCES_ALARMS),
        ).forEach { assertFalse("$it", it.mayPlay) }
    }

    /** The table of design/settings-share/SPEC.md, section 1b, line by line: what "Sound at Fajr even when silent" changes, and what it never does. */
    @Test fun onlyFajrMaySoundWhenThePhoneIsSilentAndOnlyWhenTheUserSaysSo() {
        val opened = mapOf<String, AdhanMoment.() -> AdhanMoment>(
            "silent or on vibrate" to { copy(ringsAloud = false) },
            "quiet hours" to { copy(quietHours = true) },
            "Do Not Disturb that lets alarms through" to { copy(doNotDisturb = DoNotDisturb.LETS_ALARMS_THROUGH) },
            "all of them" to { copy(ringsAloud = false, quietHours = true, doNotDisturb = DoNotDisturb.LETS_ALARMS_THROUGH) },
        )
        val shut = mapOf<String, AdhanMoment.() -> AdhanMoment>(
            "Do Not Disturb without alarms" to { copy(doNotDisturb = DoNotDisturb.SILENCES_ALARMS) },
            "in a call" to { copy(inCall = true) },
            "more than three minutes late" to { copy(late = Duration.ofMinutes(3).plusSeconds(1)) },
            "no exact alarm" to { copy(exact = false) },
            "the adhan is off" to { copy(on = false) },
            "no recording" to { copy(hasRecording = false) },
        )
        for (prayer in Prayer.entries) for (evenSilent in listOf(false, true)) {
            val m = fine.copy(prayer = prayer, evenSilent = evenSilent)
            assertTrue("nothing speaks against it: $prayer", m.mayPlay)
            opened.forEach { (why, change) -> assertEquals("$why, $prayer, switch $evenSilent", prayer == Prayer.FAJR && evenSilent, m.change().mayPlay) }
            shut.forEach { (why, change) -> assertFalse("$why, $prayer, switch $evenSilent", m.change().mayPlay) }
        }
    }

    @Test fun thePageKnowsWhenTheQuietHoursCoverFajr() {
        val fajr = LocalTime.of(5, 12)
        val quiet = ReminderSettings(quietOn = true, quietFrom = 23 * 60, quietTo = 6 * 60)
        assertTrue(quiet.quietCoversFajr(fajr))
        assertFalse("before Fajr it ends", quiet.copy(quietTo = 5 * 60 + 12).quietCoversFajr(fajr))
        assertFalse("not turned on", quiet.copy(quietOn = false).quietCoversFajr(fajr))
        assertFalse("then it sounds", quiet.copy(adhanFajrSilent = true).quietCoversFajr(fajr))
    }

    /** One rule for every switch of the adhan. */
    @Test fun theSwitchSaysOnOnlyWhenTheAdhanCanCome() {
        val on = ReminderSettings().withAdhan(true, "a")
        assertTrue(on.adhanIsOn(hasRecording = true, need = null))
        assertTrue("the prayer reminders come with it", on.prayersOn)
        assertFalse(on.adhanIsOn(hasRecording = false, need = null))
        AdhanNeed.entries.forEach { assertFalse("$it", on.adhanIsOn(true, it)) }
        assertFalse(on.copy(prayersOn = false).adhanIsOn(true, null))
        val off = on.withAdhan(false, "a")
        assertFalse(off.adhanIsOn(true, null))
        assertTrue("the prayer reminders stay", off.prayersOn)
        assertFalse("and are not turned on by turning the adhan off", ReminderSettings().withAdhan(false, "a").prayersOn)
        assertFalse("the switch for the silent phone is another one", on.adhanFajrSilent)
        assertEquals("the place first", AdhanNeed.PLACE, AdhanNeed.first(hasPlace = false, mayNotify = false))
        assertEquals(AdhanNeed.NOTIFICATIONS, AdhanNeed.first(hasPlace = true, mayNotify = false))
        assertNull(AdhanNeed.first(hasPlace = true, mayNotify = true))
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
        assertEquals(listOf("aaqib-azeez.mp3", "besim-azemi-fajr.mp3"), found.map { it.name }.sorted())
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

    private val own = listOf(AdhanRecording(AdhanLibrary.OWN, "", own = true), AdhanRecording(AdhanLibrary.FAJR, "", own = true, fajr = true))

    /** What the user chose for Fajr in any version stays; only where nothing was chosen the adhan with the words of Fajr comes in. */
    @Test fun fajrGetsItsOwnAdhanWhereNothingElseWasChosen() {
        val mine = recording("1-a.mp3"); val other = recording("2-f.mp3")
        fun at(all: String?, fajr: String?) = app.adhan.forFajr(ReminderSettings(adhanFile = all, adhanFajr = fajr))
        assertEquals("no choice, as after an update", AdhanLibrary.FAJR, at(AdhanLibrary.OWN, null))
        assertEquals("nothing chosen at all", AdhanLibrary.FAJR, at(null, null))
        assertEquals("the same own recording at every prayer", mine, at(mine, null))
        assertEquals("one of the user's for Fajr", other, at(AdhanLibrary.OWN, other))
        assertEquals(other, at(mine, other))
        assertEquals("the new one beside an own one", AdhanLibrary.FAJR, at(mine, AdhanLibrary.FAJR))
        assertEquals("the first adhan, chosen for Fajr by the user", AdhanLibrary.OWN, at(AdhanLibrary.OWN, AdhanLibrary.OWN))
        assertNull("only the notification", at(AdhanLibrary.OWN, AdhanLibrary.QUIET))
        assertNull(at(mine, AdhanLibrary.QUIET))
        assertEquals("a recording that is gone is no choice", AdhanLibrary.FAJR, at(AdhanLibrary.OWN, "gone.mp3"))
    }

    @Test fun theAdhanOfFajrBelongsToNoOtherPrayer() {
        val s = ReminderSettings(adhanOn = true, adhanFile = AdhanLibrary.FAJR, adhanFajr = AdhanLibrary.FAJR)
        assertNull(app.adhan.forAll(s))
        Prayer.entries.forEach { assertNull("$it", app.adhan.file(it, s)) }
        assertEquals("turning the adhan on takes the other one", AdhanLibrary.OWN, app.adhan.usable(AdhanLibrary.FAJR))
        val usual = s.copy(adhanFile = AdhanLibrary.OWN)
        Prayer.entries.forEach { assertEquals("$it", if (it == Prayer.FAJR) AdhanLibrary.FAJR else AdhanLibrary.OWN, app.adhan.file(it, usual)?.name) }
    }

    @Test fun onlyTheNotificationCanBeChosenForFajr(): Unit = runBlocking {
        app.reminderPrefs.set(ReminderSettings(prayersOn = true, adhanOn = true, adhanFile = AdhanLibrary.OWN, adhanFajr = AdhanLibrary.QUIET, adhanFajrSilent = true))
        assertNull(prayerBegins(ReminderKind.FAJR))
        assertEquals(1, shown.size())
        assertEquals(AdhanLibrary.OWN, prayerBegins()?.getStringExtra("file"))
    }

    @Test fun onASilentPhoneOnlyFajrSoundsAndOnlyIfTheUserWantsIt(): Unit = runBlocking {
        val s = ReminderSettings(prayersOn = true, adhanOn = true, adhanFile = AdhanLibrary.OWN)
        assertFalse("off after an update", app.reminderPrefs.settings.first().adhanFajrSilent)
        val manager = app.getSystemService(NotificationManager::class.java)
        shown.setNotificationPolicyAccessGranted(true)
        val before = audio.getStreamVolume(AudioManager.STREAM_ALARM)
        suspend fun sounds(kind: ReminderKind, evenSilent: Boolean): Boolean { app.reminderPrefs.set(s.copy(adhanFajrSilent = evenSilent)); return prayerBegins(kind) != null }
        for (mode in listOf(AudioManager.RINGER_MODE_SILENT, AudioManager.RINGER_MODE_VIBRATE)) {
            audio.ringerMode = mode
            assertFalse(sounds(ReminderKind.FAJR, false)); assertTrue(sounds(ReminderKind.FAJR, true)); assertFalse(sounds(ReminderKind.ISHA, true))
            assertEquals("the phone's own setting stays", mode, audio.ringerMode)
        }
        audio.ringerMode = AudioManager.RINGER_MODE_NORMAL
        manager.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALARMS)
        assertFalse(sounds(ReminderKind.FAJR, false)); assertTrue(sounds(ReminderKind.FAJR, true)); assertFalse(sounds(ReminderKind.ISHA, true))
        manager.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_NONE)
        assertFalse("total silence is not gone around", sounds(ReminderKind.FAJR, true))
        assertEquals(NotificationManager.INTERRUPTION_FILTER_NONE, manager.currentInterruptionFilter)
        assertEquals("the volume is the user's", before, audio.getStreamVolume(AudioManager.STREAM_ALARM))
    }

    /** What an older version wrote knows neither the adhan of Fajr nor the switch for the silent phone. */
    @Test fun aBackupKeepsTheNewChoicesAndAnOlderOneStillWorks(): Unit = runBlocking {
        val s = ReminderSettings(prayersOn = true, adhanOn = true, adhanFile = AdhanLibrary.OWN, adhanFajr = AdhanLibrary.QUIET, adhanFajrSilent = true)
        app.reminderPrefs.set(s)
        val json = app.backup.export()
        app.backup.deleteEverything()
        app.backup.restore(json)
        assertEquals(s, app.reminderPrefs.settings.first())

        val older = JSONObject(json).apply { getJSONObject("settings").getJSONObject("reminders").apply { assertTrue(has("adhan_fajr_silent")); remove("adhan_fajr_silent"); remove("adhan_fajr") } }
        app.backup.restore(older.toString())
        val back = app.reminderPrefs.settings.first()
        assertFalse(back.adhanFajrSilent)
        assertTrue(back.adhanOn)
        assertEquals(AdhanLibrary.FAJR, app.adhan.forFajr(back))
    }

    @Test fun theAppsOwnAdhansSoundAndCannotBeLost(): Unit = runBlocking {
        val s = ReminderSettings(prayersOn = true, adhanOn = true, adhanFile = AdhanLibrary.OWN)
        app.reminderPrefs.set(s)
        assertEquals(AdhanLibrary.OWN, prayerBegins()?.getStringExtra("file"))
        assertEquals(AdhanLibrary.FAJR, prayerBegins(ReminderKind.FAJR)?.getStringExtra("file"))
        app.reminderPrefs.set(s.copy(adhanFajr = AdhanLibrary.OWN))
        assertEquals(AdhanLibrary.OWN, prayerBegins(ReminderKind.FAJR)?.getStringExtra("file"))
        val file = app.adhan.file(AdhanLibrary.OWN)!!
        file.writeText("damaged")
        assertEquals("a damaged copy is taken anew", 1_448_294L, app.adhan.file(AdhanLibrary.OWN)!!.length())
        app.adhan.remove(AdhanLibrary.OWN); app.adhan.remove(AdhanLibrary.FAJR)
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
        assertEquals("also on the locked screen", Notification.VISIBILITY_PUBLIC, n.visibility)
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
