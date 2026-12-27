// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst

import android.content.ClipboardManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.core.content.FileProvider
import app.deenfirst.ui.screens.openSite
import app.deenfirst.ui.share.copy
import app.deenfirst.ui.share.shareIntent
import app.deenfirst.ui.share.sharePicture
import app.deenfirst.ui.share.shareText
import java.io.File
import org.junit.Assert.assertArrayEquals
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
import org.robolectric.shadows.ShadowToast

/** The website and telling friends (design/settings-share/SPEC.md, sections 2, 3 and 5). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SharingTest {
    private val app = RuntimeEnvironment.getApplication()
    /** The provider remembers its folder for the whole process, but every test has folders of its own. */
    @Before fun forget() { (FileProvider::class.java.getDeclaredField("sCache").apply { isAccessible = true }.get(null) as MutableMap<*, *>).clear() }

    private fun sent(i: Intent) = i.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)!!
    private fun poster(name: String) = File("../design/settings-share/pictures/$name").readBytes()

    @Test fun theAddressGoesWithTheLanguage() {
        assertEquals("https://deen-first.vercel.app/", AppInfo.site("en"))
        assertEquals("https://deen-first.vercel.app/", AppInfo.site("ar"))
        assertEquals("https://deen-first.vercel.app/bn", AppInfo.site("bn"))
        assertEquals("https://deen-first.vercel.app/share", AppInfo.site("en", "share"))
        assertEquals("https://deen-first.vercel.app/bn/share", AppInfo.site("bn", "share"))
        assertFalse("not the page of the creator", AppInfo.SITE in AppInfo.CREATOR_URL)
    }

    @Test fun inEnglish() = says("Quran first, then everything else. Deen First, a free Islamic app without ads. No account needed.\nhttps://deen-first.vercel.app/", "share.jpg")
    @Test @Config(qualifiers = "bn") fun inBengali() = says("আগে কুরআন, তারপর বাকি সব। Deen First, বিজ্ঞাপন ছাড়া ফ্রি ইসলামিক অ্যাপ। অ্যাকাউন্ট লাগে না।\nhttps://deen-first.vercel.app/bn", "share-bn.jpg")
    @Test @Config(qualifiers = "ar") fun inArabic() = says("القرآن أولًا، ثم كل شيء آخر. Deen First تطبيق إسلامي مجاني بلا إعلانات، ولا يحتاج إلى حساب.\nhttps://deen-first.vercel.app/", "share.jpg")

    private fun says(text: String, picture: String) {
        assertEquals(text, app.shareText())
        assertArrayEquals("the picture is unchanged", poster(picture), app.contentResolver.openInputStream(app.sharePicture())!!.use { it.readBytes() })
    }

    @Test fun thePhonesOwnWindowGetsThePictureToReadAndTheWords() {
        val uri = app.sharePicture()
        val chooser = app.shareIntent(uri)
        assertEquals(Intent.ACTION_CHOOSER, chooser.action)
        val i = sent(chooser)
        assertEquals(Intent.ACTION_SEND, i.action)
        assertEquals("image/jpeg", i.type)
        assertEquals(app.shareText(), i.getStringExtra(Intent.EXTRA_TEXT))
        assertEquals(uri, i.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java))
        assertEquals("content", uri.scheme)
        assertEquals("only to read", Intent.FLAG_GRANT_READ_URI_PERMISSION, i.flags and (Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION or Intent.FLAG_GRANT_PREFIX_URI_PERMISSION))
        assertNull("no app is named", i.`package` ?: i.component)
    }

    @Test fun onlyTheLinkIsOnlyText() {
        val i = sent(app.shareIntent())
        assertEquals("text/plain", i.type)
        assertEquals(app.shareText(), i.getStringExtra(Intent.EXTRA_TEXT))
        assertFalse(i.hasExtra(Intent.EXTRA_STREAM))
        assertEquals(0, i.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }

    @Test fun theProviderHandsOutNothingElse() {
        val authority = "${app.packageName}.share"
        val provider = app.packageManager.resolveContentProvider(authority, PackageManager.GET_META_DATA)!!
        assertFalse(provider.exported)
        assertTrue(provider.grantUriPermissions)
        val private = listOf(File(app.filesDir, "a").apply { writeText("a") }, app.getDatabasePath("deen.db"), File(app.cacheDir, "a").apply { writeText("a") }, File(app.noBackupFilesDir, "a"), File(app.cacheDir, "share/../a"))
        private.forEach { f ->
            try { FileProvider.getUriForFile(app, authority, f); fail("$f can be handed out") } catch (_: IllegalArgumentException) {}
        }
        listOf("share/../a", "share/..%2Fa", "files/a", "a").forEach { path ->
            try { app.contentResolver.openInputStream(Uri.parse("content://$authority/$path"))!!.close(); fail("$path can be read") } catch (_: Exception) {}
        }
        assertEquals("one folder, one picture", listOf("deen-first.jpg"), app.sharePicture().let { File(app.cacheDir, "share").list()!!.toList() })
    }

    @Test fun copyingPutsWordsAndAddressOnTheClipboard() {
        app.copy(AppInfo.SITE, app.shareText())
        assertEquals(app.shareText(), app.getSystemService(ClipboardManager::class.java).primaryClip!!.getItemAt(0).text)
        assertNull("from Android 13 the phone says so itself", ShadowToast.getTextOfLatestToast())
    }

    @Test @Config(sdk = [31]) fun beforeAndroid13TheAppSaysThatItIsCopied() {
        app.copy(AppInfo.SITE, app.shareText())
        assertEquals("Copied", ShadowToast.getTextOfLatestToast())
    }

    @Test @Config(qualifiers = "bn") fun theBrowserOpensTheWebsite() {
        val activity = Robolectric.buildActivity(android.app.Activity::class.java).setup().get()
        activity.openSite()
        val i = shadowOf(activity).nextStartedActivity
        assertEquals(Intent.ACTION_VIEW, i.action)
        assertEquals("https://deen-first.vercel.app/bn", i.dataString)
        activity.openSite("share")
        assertEquals("https://deen-first.vercel.app/bn/share", shadowOf(activity).nextStartedActivity.dataString)
    }
}
