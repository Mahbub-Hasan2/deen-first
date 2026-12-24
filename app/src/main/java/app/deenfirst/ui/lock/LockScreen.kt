// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.lock

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.deenfirst.DeenFirstApp
import app.deenfirst.R
import app.deenfirst.lock.LockController
import app.deenfirst.lock.SafeApps
import app.deenfirst.ui.rememberOnResume
import app.deenfirst.ui.screens.SectionTitle
import app.deenfirst.ui.screens.SubScreen
import app.deenfirst.ui.screens.openSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private class AppRow(val packageName: String, val label: String, val icon: ImageBitmap)

@Composable
fun LockScreen(app: DeenFirstApp, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings by app.lockPrefs.settings.collectAsStateWithLifecycle(null)
    val status by app.lockStatus.today.collectAsStateWithLifecycle(null)
    val access = rememberOnResume { LockController.access(context) }
    val hasReliable = remember { LockController.reliableModeExists(context) }
    val apps by produceState<List<AppRow>?>(null) {
        value = withContext(Dispatchers.IO) {
            SafeApps.choosable(context).map { AppRow(it.packageName, it.label, it.icon.toBitmap(96, 96).asImageBitmap()) }
        }
    }
    LaunchedEffect(access, settings) { LockController.sync(app) }

    SubScreen(stringResource(R.string.lock_title), onBack) {
        val s = settings ?: return@SubScreen
        Text(stringResource(R.string.lock_text), style = MaterialTheme.typography.bodyMedium)
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.lock_enable), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            Switch(checked = s.enabled, onCheckedChange = { scope.launch { app.lockPrefs.setEnabled(it) } })
        }
        if (s.enabled && status?.items?.isEmpty() == true) {
            Text(stringResource(R.string.lock_no_goals), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
        }
        if (s.enabled) {
            SectionTitle(stringResource(R.string.lock_access))
            if (access.works) {
                Text(stringResource(R.string.lock_ready), color = MaterialTheme.colorScheme.primary)
            } else {
                Text(stringResource(R.string.lock_access_text), style = MaterialTheme.typography.bodyMedium)
            }
            if (!access.reliable) {
                AccessCard(stringResource(R.string.lock_usage), stringResource(R.string.lock_usage_text), access.usage) {
                    context.openSettings(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
                }
                AccessCard(stringResource(R.string.lock_overlay), stringResource(R.string.lock_overlay_text), access.overlay) {
                    context.openSettings(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}")))
                }
            }
            if (hasReliable) {
                AccessCard(stringResource(R.string.lock_reliable), stringResource(R.string.lock_reliable_text), access.reliable) {
                    context.openSettings(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                }
            }
        }
        SectionTitle(stringResource(R.string.lock_apps))
        Text(stringResource(R.string.lock_apps_text), style = MaterialTheme.typography.bodyMedium)
        val list = apps
        if (list == null) CircularProgressIndicator(Modifier.padding(16.dp))
        list?.forEach { a ->
            val chosen = a.packageName in s.packages
            Row(
                Modifier
                    .fillMaxWidth()
                    .toggleable(chosen, role = Role.Checkbox) { scope.launch { app.lockPrefs.setChosen(a.packageName, it) } }
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(a.icon, contentDescription = null, modifier = Modifier.size(36.dp))
                Text(a.label, Modifier.weight(1f).padding(horizontal = 12.dp), style = MaterialTheme.typography.bodyLarge)
                Checkbox(checked = chosen, onCheckedChange = null)
            }
            HorizontalDivider()
        }
    }
}

@Composable
private fun AccessCard(title: String, text: String, granted: Boolean, onOpen: () -> Unit) {
    Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Column(Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(text, style = MaterialTheme.typography.bodyMedium)
            if (granted) Text(stringResource(R.string.lock_allowed), Modifier.padding(top = 8.dp), color = MaterialTheme.colorScheme.primary)
            else OutlinedButton(onClick = onOpen, Modifier.padding(top = 8.dp)) { Text(stringResource(R.string.open_settings)) }
        }
    }
}
