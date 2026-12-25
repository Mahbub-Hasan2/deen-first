// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.adhan

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** A recording the user added. [id] is its file name here; [name] is what the file was called. */
data class AdhanRecording(val id: String, val name: String)

class NotARecordingException : IOException("Not a usable audio file")

/**
 * The adhan recordings the user added from the phone. They are copied into the app's own storage, so that they still
 * work when the original is moved, and they are never sent anywhere.
 *
 * The app brings no recording of its own: none with a documented licence has been found yet.
 * See docs/REMAINING_EXTERNAL_REQUIREMENTS.md for what is needed to add one.
 */
class AdhanLibrary(private val context: Context) {
    private val dir get() = folder(context)

    fun all(): List<AdhanRecording> = dir.listFiles().orEmpty().filter { !it.name.endsWith(PART) }.sortedBy { it.name }.map { AdhanRecording(it.name, it.name.substringAfter('-')) }

    fun file(id: String?): File? = id?.let { n -> dir.listFiles().orEmpty().find { it.name == n } }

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

    fun remove(id: String) { file(id)?.delete() }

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
        private const val PART = ".part"
        private const val MAX_BYTES = 30L * 1024 * 1024
        private const val MAX_MILLIS = 15L * 60 * 1000

        fun folder(context: Context) = File(context.filesDir, "adhan")
    }
}
