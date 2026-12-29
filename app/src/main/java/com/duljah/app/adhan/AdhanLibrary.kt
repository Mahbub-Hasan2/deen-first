// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app.adhan

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import com.duljah.app.content.ContentChecksums
import com.duljah.app.content.TanzilParsers
import com.duljah.app.domain.Prayer
import com.duljah.app.domain.ReminderSettings
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** [id] is the file name of a recording here; [name] is what the user's file was called, empty for the [own] one of the app. */
data class AdhanRecording(val id: String, val name: String, val own: Boolean = false)

class NotARecordingException : IOException("Not a usable audio file")

/**
 * The adhan that comes with the app, and the recordings the user added from the phone. Those are copied into the app's
 * own storage, so that they still work when the original is moved, and they are never sent anywhere.
 *
 * The app's own adhan was given under CC0 by the one who called it; see CONTENT_LICENSES.md.
 */
class AdhanLibrary(private val context: Context) {
    private val dir get() = folder(context)

    fun all(): List<AdhanRecording> = listOf(AdhanRecording(OWN, "", own = true)) + dir.listFiles().orEmpty().filter { !it.name.endsWith(PART) }.sortedBy { it.name }.map { AdhanRecording(it.name, it.name.substringAfter('-')) }

    /**
     * The recording for [prayer]. The app's own adhan lacks the words that belong to Fajr ("prayer is better than sleep"),
     * so it sounds at Fajr only when the user chose it for Fajr; else the ordinary notification comes.
     * Without a recording for every prayer nothing sounds: every switch then shows that the adhan is off.
     */
    fun file(prayer: Prayer, s: ReminderSettings): File? = if (!has(s.adhanFile)) null else file(if (prayer == Prayer.FAJR) forFajr(s) else s.adhanFile)

    /** The recording that sounds at Fajr, or null when only the notification comes. */
    fun forFajr(s: ReminderSettings): String? = listOf(s.adhanFajr, s.adhanFile.takeIf { it != OWN }).firstOrNull(::has)

    /** [id] while there is such a recording, else the app's own. */
    fun usable(id: String?): String = id?.takeIf(::has) ?: OWN

    fun file(id: String?): File? = if (id == OWN) own() else id?.let { n -> dir.listFiles().orEmpty().find { it.name == n } }

    /** Whether there is such a recording, without opening it. */
    fun has(id: String?): Boolean = id == OWN || id != null && File(dir, id).let { it.parentFile == dir && it.isFile }

    /** The app's own adhan as a file, taken out of the package when it is first needed. Outside [folder], which is the user's. */
    private fun own(): File? {
        val file = File(context.noBackupFilesDir, OWN)
        val sum = ContentChecksums.expected.getValue(OWN_ASSET)
        fun intact() = file.exists() && TanzilParsers.sha256Hex(file.readBytes()) == sum
        return try {
            if (!intact()) context.assets.open(OWN_ASSET).use { input -> file.outputStream().use { input.copyTo(it) } }
            file.takeIf { intact() }
        } catch (_: IOException) {
            null
        }
    }

    /** Copies the chosen file, and keeps it only when it really is sound of a sensible length. */
    suspend fun add(uri: Uri): AdhanRecording = withContext(Dispatchers.IO) {
        dir.mkdirs()
        val name = displayName(uri).map { if (it.isLetterOrDigit() || it in " ._()") it else ' ' }.joinToString("").trim().takeLast(60).ifEmpty { "adhan" }
        val part = File(dir, "$name$PART")
        try {
            (context.contentResolver.openInputStream(uri) ?: throw IOException("no stream")).use { input ->
                part.outputStream().use { out ->
                    val buffer = ByteArray(64 * 1024)
                    var size = 0L
                    while (true) {
                        val n = input.read(buffer)
                        if (n < 0) break
                        size += n
                        if (size > MAX_BYTES) throw NotARecordingException()
                        out.write(buffer, 0, n)
                    }
                }
            }
            if (length(part) !in 1..MAX_MILLIS) throw NotARecordingException()
            val file = File(dir, "${System.currentTimeMillis()}-$name")
            if (!part.renameTo(file)) throw IOException("could not keep the file")
            AdhanRecording(file.name, name)
        } finally {
            part.delete()
        }
    }

    /** The app's own one stays. */
    fun remove(id: String) { if (id != OWN) file(id)?.delete() }

    private fun displayName(uri: Uri): String = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { if (it.moveToFirst()) it.getString(0) else null }
    }.getOrNull().orEmpty()

    /** Milliseconds of sound, or 0 when Android cannot read it as sound. */
    private fun length(file: File): Long {
        val r = MediaMetadataRetriever()
        return try {
            r.setDataSource(file.path)
            if (r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO) == null) 0
            else r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0
        } catch (_: RuntimeException) { // how the retriever says that it cannot read a file
            0
        } finally {
            r.release()
        }
    }

    companion object {
        const val OWN = "duljah-adhan.mp3"
        const val OWN_ASSET = "adhan/aaqib-azeez.mp3"
        private const val PART = ".part"
        private const val MAX_BYTES = 30L * 1024 * 1024
        private const val MAX_MILLIS = 15L * 60 * 1000

        fun folder(context: Context) = File(context.filesDir, "adhan")
    }
}
