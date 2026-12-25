// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.screens

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.deenfirst.DeenFirstApp
import app.deenfirst.R
import app.deenfirst.data.Change
import app.deenfirst.data.ChangeKind
import app.deenfirst.data.InvalidBackupException
import app.deenfirst.domain.Day
import app.deenfirst.ui.PendingCard
import app.deenfirst.ui.components.Group
import app.deenfirst.ui.components.LineItem
import app.deenfirst.ui.components.Note
import app.deenfirst.ui.components.RowLine
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Far above any real backup; stops a wrongly chosen video from filling the memory. */
private const val MAX_BACKUP_BYTES = 30 * 1024 * 1024

/** Backup, restore and delete. Work runs in the app's scope, so leaving the screen cannot cut it short. */
@Composable
fun DataSection(app: DeenFirstApp, onPrivacy: () -> Unit) {
    val context = LocalContext.current
    var message by remember { mutableStateOf<Int?>(null) }
    var restoreFrom by remember { mutableStateOf<Uri?>(null) }
    var withSalah by rememberSaveable { mutableStateOf(true) }
    var askSalah by remember { mutableStateOf(false) }
    val noSalah by app.salah.isEmpty.collectAsStateWithLifecycle(true)
    var confirmDelete by remember { mutableStateOf(false) }

    /** [work] returns false when the change has to wait first. */
    fun run(@StringRes success: Int, @StringRes failure: Int, work: suspend () -> Boolean) {
        app.scope.launch {
            val result = try {
                if (work()) success else R.string.pending_toast
            } catch (_: InvalidBackupException) {
                failure
            } catch (_: IOException) {
                failure
            } catch (_: SecurityException) {
                failure
            }
            withContext(Dispatchers.Main) { message = result }
        }
    }
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) run(R.string.backup_saved, R.string.backup_save_failed) { write(context, uri, app.backup.export(withSalah)); true }
    }
    fun chooseFile(salah: Boolean) { withSalah = salah; save.launch("deen-first-${Day.key()}.json") }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { restoreFrom = it }

    Group(stringResource(R.string.backup_title)) {
        LineItem(stringResource(R.string.privacy_title), text = stringResource(R.string.about_privacy), icon = R.drawable.ic_shield, onClick = onPrivacy)
        RowLine()
        LineItem(stringResource(R.string.backup_save), icon = R.drawable.ic_save, onClick = { if (noSalah) chooseFile(true) else askSalah = true })
        // Many file apps do not recognise .json, so every file is shown; the content is checked instead.
        LineItem(stringResource(R.string.backup_restore), icon = R.drawable.ic_restore, onClick = { pick.launch(arrayOf("*/*")) })
        // What is in the file, and that it can be read, stands where the file is made.
        Note(stringResource(R.string.backup_text))
        Note(stringResource(R.string.backup_open), color = MaterialTheme.colorScheme.onSurface)
        RowLine()
        LineItem(stringResource(R.string.delete_all), icon = R.drawable.ic_delete, onClick = { confirmDelete = true })
        message?.let { Note(stringResource(it), color = MaterialTheme.colorScheme.primary) }
    }
    PendingCard(app, setOf(ChangeKind.RESTORE, ChangeKind.DELETE_ALL))

    // The record is only written into a file when the user says so.
    if (askSalah) {
        AlertDialog(
            onDismissRequest = { askSalah = false },
            title = { Text(stringResource(R.string.backup_salah_title)) },
            text = { Text(stringResource(R.string.backup_salah_text)) },
            confirmButton = { TextButton(onClick = { askSalah = false; chooseFile(true) }) { Text(stringResource(R.string.backup_salah_yes)) } },
            dismissButton = { TextButton(onClick = { askSalah = false; chooseFile(false) }) { Text(stringResource(R.string.backup_salah_no)) } },
        )
    }
    restoreFrom?.let { uri ->
        Confirm(R.string.backup_restore, R.string.backup_restore_confirm, onDismiss = { restoreFrom = null }) {
            restoreFrom = null
            run(R.string.backup_restored, R.string.backup_invalid) {
                app.backup.keepForLater(read(context, uri))
                app.rules.request(Change.restore) == null
            }
        }
    }
    if (confirmDelete) {
        Confirm(R.string.delete_all, R.string.delete_all_confirm, onDismiss = { confirmDelete = false }) {
            confirmDelete = false
            run(R.string.delete_all_done, R.string.delete_all_done) {
                app.rules.request(Change.deleteAll) == null
            }
        }
    }
}

@Composable
private fun Confirm(@StringRes action: Int, @StringRes text: Int, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(action)) },
        text = { Text(stringResource(text)) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(action)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

private suspend fun write(context: Context, uri: Uri, text: String) = withContext(Dispatchers.IO) {
    // "wt" also shortens an older, longer file that is being replaced.
    (context.contentResolver.openOutputStream(uri, "wt") ?: throw IOException("no stream")).use { it.write(text.toByteArray()) }
}

private suspend fun read(context: Context, uri: Uri): String = withContext(Dispatchers.IO) {
    (context.contentResolver.openInputStream(uri) ?: throw IOException("no stream")).use { input ->
        val out = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(64 * 1024)
        while (true) {
            val n = input.read(buffer)
            if (n < 0) break
            out.write(buffer, 0, n)
            if (out.size() > MAX_BACKUP_BYTES) throw InvalidBackupException("File is too large")
        }
        out.toString("UTF-8")
    }
}
