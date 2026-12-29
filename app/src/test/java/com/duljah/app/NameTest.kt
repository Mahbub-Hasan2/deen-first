// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app

import android.content.pm.PackageManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File

/** The name of the app and its id, in every place where Android looks for them. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class NameTest {
    private val app = RuntimeEnvironment.getApplication()

    private fun names(inside: String) {
        assertEquals("Duljah", app.getString(R.string.app_name))
        assertEquals(inside, app.getString(R.string.brand_name))
        assertTrue(app.getString(R.string.settings_about), inside in app.getString(R.string.settings_about))
        assertTrue(app.getString(R.string.share_text), inside in app.getString(R.string.share_text))
    }

    @Test fun inEnglish() = names("Duljah")
    @Test @Config(qualifiers = "bn") fun inBengali() = names("দুলজাহ")
    @Test @Config(qualifiers = "ar") fun inArabic() = names("الدُّلجة")

    @Test fun everyPartBelongsToTheNewId() {
        assertEquals("com.duljah.app", app.packageName)
        val all = PackageManager.GET_ACTIVITIES or PackageManager.GET_SERVICES or PackageManager.GET_RECEIVERS or PackageManager.GET_PROVIDERS
        val info = app.packageManager.getPackageInfo(app.packageName, all)
        val own = (info.activities.orEmpty().toList() + info.services.orEmpty() + info.receivers.orEmpty() + info.providers.orEmpty()).map { it.name }
        own.forEach { Class.forName(it) }
        for (part in listOf("lock.GateActivity", "lock.LockMonitorService", "adhan.AdhanService", "reminders.ReminderReceiver", "widget.TodayWidget", "data.UpdateJob"))
            assertTrue(part, "com.duljah.app.$part" in own)
        assertEquals(listOf("com.duljah.app.share"), info.providers!!.map { it.authority }.filter { "share" in it })
    }

    @Test fun theOldNameIsNowhereInTheApp() {
        val old = Regex("(?i)deen[ _.-]?first")
        // The website keeps its address until there is a new one; the project on GitHub too. "Deen first, then the phone" is no name.
        val allowed = Regex("\"deen-first\\.vercel\\.app\"|Mahbub-Hasan2/deen-first|Deen first, then the phone")
        val left = listOf("src/main", "src/fdroid").flatMap { File(it).walkTopDown().toList() }.filter { it.isFile && it.extension in listOf("kt", "xml") }
            .filter { old.containsMatchIn(it.path) || old.containsMatchIn(it.readText().replace(allowed, "")) }
        assertEquals(emptyList<File>(), left)
    }
}
