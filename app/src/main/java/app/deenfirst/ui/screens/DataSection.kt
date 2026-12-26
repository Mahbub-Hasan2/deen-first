// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.screens

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.deenfirst.DeenFirstApp
import app.deenfirst.R
import app.deenfirst.data.BackupCrypto
import app.deenfirst.data.Change
import app.deenfirst.data.ChangeKind
import app.deenfirst.data.InvalidBackupException
import app.deenfirst.data.Record
import app.deenfirst.data.WrongPasswordException
import app.deenfirst.domain.Day
import app.deenfirst.ui.PendingCard
import app.deenfirst.ui.SwitchRow
import app.deenfirst.ui.components.DetailSheet
import app.deenfirst.ui.components.FormSheet
import app.deenfirst.ui.components.Group
import app.deenfirst.ui.components.LineItem
import app.deenfirst.ui.components.Note
import app.deenfirst.ui.components.RowLine
import app.deenfirst.ui.components.SheetTitle
import app.deenfirst.ui.quran.localNumber
import app.deenfirst.ui.theme.Space
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Far above any real backup; stops a wrongly chosen video from filling the memory. */
private const val MAX_BACKUP_BYTES = 30 * 1024 * 1024

/** What the user decided about the next file. The password stays in memory only and is never written to a saved state. */
private class SaveChoice(val records: Set<Record>, val password: String?)

/** Backup, restore and delete. Work runs in the app's scope, so leaving the screen cannot cut it short. */
@Composable
fun DataSection(app: DeenFirstApp, onPrivacy: () -> Unit, onAbout: () -> Unit) {
    var opened by remember { mutableStateOf(false) }
    val context = LocalContext.current
    var message by remember { mutableStateOf<Int?>(null) }
    var choice by remember { mutableStateOf<SaveChoice?>(null) }
    var choosing by remember { mutableStateOf(false) }
    /** The locked file that waits for its password, and what a readable or opened file holds. */
    var locked by remember { mutableStateOf<String?>(null) }
    var restore by remember { mutableStateOf<String?>(null) }
    var wrong by remember { mutableStateOf(false) }
    var opening by remember { mutableStateOf(false) }
    val noSalah by app.salah.isEmpty.collectAsStateWithLifecycle(true)
    val noFasting by app.fasting.isEmpty.collectAsStateWithLifecycle(true)
    var confirmDelete by remember { mutableStateOf(false) }

    /** [work] returns what to tell, or null when the page itself shows what comes next. */
    fun run(@StringRes failure: Int, work: suspend () -> Int?) {
        message = R.string.backup_working
        app.scope.launch {
            val result = try {
                work()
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
        val c = choice
        choice = null
        if (uri != null) run(R.string.backup_save_failed) {
            // Android may have closed the app behind the file picker. Then the choice is gone, and nothing is written unprotected by mistake.
            if (c == null) throw IOException("choice lost")
            val plain = app.backup.export(c.records)
            val text = c.password?.let { BackupCrypto.encrypt(plain, it.toCharArray()) } ?: plain
            write(context, uri, text)
            if (c.password != null) R.string.backup_saved_locked else R.string.backup_saved
        }
    }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) run(R.string.backup_invalid) {
            val text = read(context, uri)
            if (BackupCrypto.isEncrypted(text)) withContext(Dispatchers.Main) { wrong = false; locked = text }
            else { app.backup.check(text); withContext(Dispatchers.Main) { restore = text } }
            null
        }
    }

    Group(stringResource(R.string.settings_data)) {
        LineItem(stringResource(R.string.backup_entry), text = stringResource(R.string.backup_entry_text), icon = R.drawable.ic_save, onClick = { opened = true })
        message?.let { Note(stringResource(it), Modifier.semantics { liveRegion = LiveRegionMode.Polite }, color = MaterialTheme.colorScheme.primary) }
        RowLine()
        LineItem(stringResource(R.string.delete_all), icon = R.drawable.ic_delete, onClick = { confirmDelete = true })
        RowLine()
        LineItem(stringResource(R.string.settings_about), text = stringResource(R.string.about_entry), icon = R.drawable.ic_info, onClick = onAbout)
    }
    if (opened) DetailSheet({ opened = false }) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 20.dp)) {
            SheetTitle(stringResource(R.string.backup_entry), stringResource(R.string.backup_text))
            LineItem(stringResource(R.string.backup_save), icon = R.drawable.ic_save, onClick = { opened = false; choosing = true })
            RowLine()
            // Many file apps do not recognise .json, so every file is shown; the content is checked instead.
            LineItem(stringResource(R.string.backup_restore), icon = R.drawable.ic_restore, onClick = { opened = false; pick.launch(arrayOf("*/*")) })
            RowLine()
            LineItem(stringResource(R.string.privacy_title), text = stringResource(R.string.about_privacy), icon = R.drawable.ic_shield, onClick = { opened = false; onPrivacy() })
        }
    }
    PendingCard(app, setOf(ChangeKind.RESTORE, ChangeKind.DELETE_ALL))

    if (choosing) {
        SaveSheet(hasSalah = !noSalah, hasFasting = !noFasting, onDismiss = { choosing = false }) {
            choosing = false
            choice = it
            save.launch(if (it.password != null) "deen-first-${Day.key()}-locked.json" else "deen-first-${Day.key()}.json")
        }
    }
    locked?.let { text ->
        PasswordDialog(wrong, opening, onDismiss = { if (!opening) locked = null }) { password ->
            opening = true
            wrong = false
            run(R.string.backup_invalid) {
                try {
                    val plain = BackupCrypto.decrypt(text, password.toCharArray())
                    app.backup.check(plain)
                    withContext(Dispatchers.Main) { locked = null; restore = plain }
                } catch (_: WrongPasswordException) {
                    withContext(Dispatchers.Main) { wrong = true }
                } catch (e: InvalidBackupException) {
                    withContext(Dispatchers.Main) { locked = null }
                    throw e
                } finally {
                    withContext(Dispatchers.Main) { opening = false }
                }
                null
            }
        }
    }
    restore?.let { text ->
        Confirm(R.string.backup_restore, R.string.backup_restore_confirm, onDismiss = { restore = null }) {
            restore = null
            run(R.string.backup_invalid) {
                app.backup.keepForLater(text)
                if (app.rules.request(Change.restore) == null) R.string.backup_restored else R.string.pending_toast
            }
        }
    }
    if (confirmDelete) {
        Confirm(R.string.delete_all, R.string.delete_all_confirm, onDismiss = { confirmDelete = false }) {
            confirmDelete = false
            run(R.string.delete_all_done) {
                if (app.rules.request(Change.deleteAll) == null) R.string.delete_all_done else R.string.pending_toast
            }
        }
    }
}

/** What goes into the file and who can open it, before the file is made. */
@Composable
private fun SaveSheet(hasSalah: Boolean, hasFasting: Boolean, onDismiss: () -> Unit, onSave: (SaveChoice) -> Unit) {
    var protect by remember { mutableStateOf(true) }
    var salah by remember { mutableStateOf(true) }
    var fasting by remember { mutableStateOf(true) }
    // Not the saveable kind: a password must not end up in the state Android keeps for the app.
    val one = remember { TextFieldState() }
    val two = remember { TextFieldState() }
    val first = one.text.toString()
    val second = two.text.toString()
    val long = first.length >= BackupCrypto.MIN_PASSWORD
    FormSheet(
        stringResource(R.string.backup_save), onDismiss, canSave = !protect || (long && first == second),
        onSave = {
            onSave(SaveChoice(setOfNotNull(Record.SALAH.takeIf { salah && hasSalah }, Record.FASTING.takeIf { fasting && hasFasting }), first.takeIf { protect }))
        },
    ) {
        SwitchRow(stringResource(R.string.backup_protect), protect, stringResource(R.string.backup_protect_text)) {
            protect = it
            // Personal records go into a file that anyone can read only when the user turns them on again.
            salah = it
            fasting = it
        }
        if (protect) {
            PasswordField(R.string.backup_password, one, long || first.isEmpty(), stringResource(R.string.backup_password_length, localNumber(BackupCrypto.MIN_PASSWORD)))
            val same = second.isEmpty() || first == second
            PasswordField(R.string.backup_password_again, two, same, if (same) null else stringResource(R.string.backup_password_differs))
            Note(stringResource(R.string.backup_password_warning), color = MaterialTheme.colorScheme.onSurface)
        } else {
            Note(stringResource(R.string.backup_open), color = MaterialTheme.colorScheme.onSurface)
        }
        if (hasSalah || hasFasting) RowLine()
        if (hasSalah) SwitchRow(stringResource(R.string.backup_with_salah), salah) { salah = it }
        if (hasFasting) SwitchRow(stringResource(R.string.backup_with_fasting), fasting) { fasting = it }
        RowLine()
        Note(stringResource(R.string.backup_holds))
    }
}

@Composable
private fun PasswordField(@StringRes label: Int, state: TextFieldState, fine: Boolean, hint: String?) {
    var shown by remember { mutableStateOf(false) }
    OutlinedSecureTextField(
        state, Modifier.fillMaxWidth().padding(horizontal = Space.inside, vertical = 4.dp), isError = !fine,
        label = { Text(stringResource(label)) },
        supportingText = hint?.let { { Text(it) } },
        textObfuscationMode = if (shown) TextObfuscationMode.Visible else TextObfuscationMode.RevealLastTyped,
        trailingIcon = { TextButton({ shown = !shown }) { Text(stringResource(if (shown) R.string.backup_password_hide else R.string.backup_password_show)) } },
    )
}

@Composable
private fun PasswordDialog(wrong: Boolean, busy: Boolean, onDismiss: () -> Unit, onOpen: (String) -> Unit) {
    val state = remember { TextFieldState() }
    val password = state.text.toString()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.backup_locked_title)) },
        text = {
            Column {
                Text(stringResource(R.string.backup_locked_text))
                PasswordField(R.string.backup_password, state, !wrong, if (wrong) stringResource(R.string.backup_wrong_password) else null)
            }
        },
        confirmButton = {
            TextButton(onClick = { onOpen(password) }, enabled = password.isNotEmpty() && !busy) { Text(stringResource(if (busy) R.string.backup_working else R.string.backup_unlock)) }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !busy) { Text(stringResource(R.string.cancel)) } },
    )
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
