// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.adhan

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import app.deenfirst.content.ContentChecksums
import app.deenfirst.content.TanzilParsers
import app.deenfirst.domain.Prayer
import app.deenfirst.domain.ReminderSettings
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** [id] is the file name of a recording here; [name] is what the user's file was called, empty for the [own] ones of the app. [fajr] has the words of Fajr and is only for it. */
data class AdhanRecording(val id: String, val name: String, val own: Boolean = false, val fajr: Boolean = false)

class NotARecordingException : IOException("Not a usable audio file")

/**
 * The two adhans that come with the app, one of them for Fajr, and the recordings the user added from the phone. Those are copied into the app's
 * own storage, so that they still work when the original is moved, and they are never sent anywhere.
 *
 * Who called the app's own ones, and under which licence, stands in CONTENT_LICENSES.md.
 */
class AdhanLibrary(private val context: Context) {
    private val dir get() = folder(context)

    fun all(): List<AdhanRecording> = listOf(AdhanRecording(OWN, "", own = true), AdhanRecording(FAJR, "", own = true, fajr = true)) + dir.listFiles().orEmpty().filter { !it.name.endsWith(PART) }.sortedBy { it.name }.map { AdhanRecording(it.name, it.name.substringAfter('-')) }

    /** What sounds at [prayer]. Nothing without a recording for every prayer: every switch then shows that the adhan is off. */
    fun file(prayer: Prayer, s: ReminderSettings): File? = forAll(s)?.let { all -> file(if (prayer == Prayer.FAJR) forFajr(s) else all) }

    /** The recording for every prayer without one of its own, or null when it is gone. The adhan of Fajr belongs to no other prayer. */
    fun forAll(s: ReminderSettings): String? = s.adhanFile?.takeIf { it != FAJR && has(it) }

    /**
     * The recording that sounds at Fajr, or null when only the notification comes. Without a choice it is the app's adhan of
     * Fajr, because the other one lacks its words ("prayer is better than sleep"); a recording of the user's own for all prayers stays.
     */
    fun forFajr(s: ReminderSettings): String? = when {
        s.adhanFajr == QUIET -> null
        has(s.adhanFajr) -> s.adhanFajr
        s.adhanFile == null || s.adhanFile == OWN -> FAJR
        else -> forAll(s)
    }

    /** [id] while it can be used for every prayer, else the app's own. */
    fun usable(id: String?): String = id?.takeIf { it != FAJR && has(it) } ?: OWN

    fun file(id: String?): File? = if (id in ASSETS) own(id!!) else id?.let { n -> dir.listFiles().orEmpty().find { it.name == n } }

    /** Whether there is such a recording, without opening it. */
    fun has(id: String?): Boolean = id in ASSETS || id != null && File(dir, id).let { it.parentFile == dir && it.isFile }

    /** One of the app's own adhans as a file, taken out of the package when it is first needed. Outside [folder], which is the user's. */
    private fun own(id: String): File? {
        val asset = ASSETS.getValue(id)
        val file = File(context.noBackupFilesDir, id)
        val sum = ContentChecksums.expected.getValue(asset)
        fun intact() = file.exists() && TanzilParsers.sha256Hex(file.readBytes()) == sum
        return try {
            if (!intact()) context.assets.open(asset).use { input -> file.outputStream().use { input.copyTo(it) } }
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

    /** The app's own ones stay. */
    fun remove(id: String) { if (id !in ASSETS) file(id)?.delete() }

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
        const val OWN = "deen-first-adhan.mp3"
        const val OWN_ASSET = "adhan/aaqib-azeez.mp3"
        const val FAJR = "deen-first-adhan-fajr.mp3"
        const val FAJR_ASSET = "adhan/besim-azemi-fajr.mp3"
        /** Kept instead of a recording: the user wants only the notification at Fajr. */
        const val QUIET = "none"
        private val ASSETS = mapOf(OWN to OWN_ASSET, FAJR to FAJR_ASSET)
        private const val PART = ".part"
        private const val MAX_BYTES = 30L * 1024 * 1024
        private const val MAX_MILLIS = 15L * 60 * 1000

        fun folder(context: Context) = File(context.filesDir, "adhan")
    }
}
