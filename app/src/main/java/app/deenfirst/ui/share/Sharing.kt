// SPDX-License-Identifier: GPL-3.0-or-later
// Telling others about the app, through the phone's own share window. Only on a touch; nothing is counted and nothing about the user is in it.
package app.deenfirst.ui.share

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.core.content.FileProvider
import app.deenfirst.AppInfo
import app.deenfirst.R
import java.io.File

/** What is said about the app, with its address in a line of its own. */
internal fun Context.shareText(): String = getString(R.string.share_text) + "\n" + AppInfo.site(resources.configuration.locales[0].language)

/** The picture in the language of the app, unchanged, at the one place that other apps can be let into. */
@SuppressLint("ResourceType") // Android reads drawables this way too; so the picture stays the one that is also shown.
internal fun Context.sharePicture(): Uri {
    val file = File(File(cacheDir, "share").apply { mkdirs() }, "deen-first.jpg")
    resources.openRawResource(R.drawable.share_poster).use { from -> file.outputStream().use(from::copyTo) }
    return FileProvider.getUriForFile(this, "$packageName.share", file)
}

/** The text alone, or with a [picture] that the chosen app may read. */
internal fun Context.shareIntent(picture: Uri? = null): Intent {
    val send = Intent(Intent.ACTION_SEND).setType(if (picture == null) "text/plain" else "image/jpeg").putExtra(Intent.EXTRA_TEXT, shareText())
    if (picture != null) {
        send.putExtra(Intent.EXTRA_STREAM, picture).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        send.clipData = ClipData.newRawUri(null, picture)
    }
    return Intent.createChooser(send, null)
}

/** Puts [text] on the clipboard. From Android 13 the system says so itself. */
internal fun Context.copy(label: String, text: String) {
    getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText(label, text))
    if (Build.VERSION.SDK_INT < 33) Toast.makeText(this, getString(R.string.library_copied), Toast.LENGTH_SHORT).show()
}
