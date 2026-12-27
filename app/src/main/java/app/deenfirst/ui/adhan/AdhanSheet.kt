// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.adhan

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.deenfirst.DeenFirstApp
import app.deenfirst.R
import app.deenfirst.adhan.AdhanRecording
import app.deenfirst.ui.components.ButtonPair
import app.deenfirst.ui.components.DetailSheet
import app.deenfirst.ui.components.MainButton
import app.deenfirst.ui.components.SideButton
import app.deenfirst.ui.screens.SmallSwitch
import app.deenfirst.ui.theme.pageTones
import app.deenfirst.ui.theme.rowName
import app.deenfirst.ui.theme.sheetButton
import app.deenfirst.ui.theme.snug
import kotlinx.coroutines.launch

/** After the adhan was turned on in the settings: what will be heard, and the way to its page (design/settings-share/03-adhan-on.html). */
@Composable
internal fun AdhanSheet(app: DeenFirstApp, onMore: () -> Unit, onDismiss: () -> Unit) = DetailSheet(onDismiss) {
    val saved by app.reminderPrefs.settings.collectAsStateWithLifecycle(null)
    val trial = rememberAdhanTrial(app)
    var failed by remember { mutableStateOf(false) }
    Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 18.dp)) {
        Text(stringResource(R.string.adhan_now_on), Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge.copy(fontSize = 21.sp, fontWeight = FontWeight.SemiBold).snug())
        Text(stringResource(R.string.adhan_now_on_text), Modifier.padding(top = 2.dp, bottom = 10.dp), style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp).snug(), color = pageTones().value)
        saved?.let { s ->
            val all = remember { app.adhan.all() }
            val chosen = all.find { it.id == app.adhan.forAll(s) }
            val fajr = all.find { it.id == app.adhan.forFajr(s) }
            fun press(r: AdhanRecording) { failed = !trial.press(r.id, s.adhanVolume) }
            SheetLine(R.drawable.ic_line_speaker, stringResource(if (chosen?.own != false) R.string.adhan_own else R.string.adhan_title), chosen?.let { if (it.own) stringResource(R.string.adhan_own_by) else it.name }, first = true) {
                chosen?.let { r -> Hear(trial.plays(r.id), recordingName(r)) { press(r) } }
            }
            SheetLine(R.drawable.ic_moon, stringResource(R.string.adhan_fajr_own), fajr?.let { if (it.fajr) stringResource(R.string.adhan_fajr_by) else recordingName(it) } ?: stringResource(R.string.adhan_fajr_quiet)) {
                fajr?.let { r -> Hear(trial.plays(r.id), stringResource(R.string.adhan_fajr_own)) { press(r) } }
            }
            if (fajr != null) SheetLine(
                R.drawable.ic_line_phone, stringResource(R.string.adhan_fajr_silent), stringResource(R.string.adhan_fajr_silent_text),
                modifier = Modifier.toggleable(s.adhanFajrSilent, role = Role.Switch) { on -> app.scope.launch { app.reminderPrefs.change { it.copy(adhanFajrSilent = on) } } },
            ) { SmallSwitch(s.adhanFajrSilent) }
        }
        if (failed) Text(stringResource(R.string.adhan_not_played), Modifier.padding(top = 6.dp).semantics { liveRegion = LiveRegionMode.Polite }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
        AdhanExact(app, Modifier.padding(top = 8.dp))
        ButtonPair(
            Modifier.padding(top = 12.dp), { SideButton(stringResource(R.string.adhan_more), onMore, it, ground = sheetButton()) }, { MainButton(stringResource(R.string.adhan_ok), onDismiss, it) },
        )
    }
}

/** A line of a sheet: icon, name, what belongs to it, and what can be touched at its end. */
@Composable
private fun SheetLine(@DrawableRes icon: Int, name: String, text: String?, first: Boolean = false, modifier: Modifier = Modifier, end: @Composable () -> Unit) {
    val line = pageTones().line
    Row(
        modifier.fillMaxWidth().drawBehind { if (!first) drawRect(line, size = Size(size.width, 1.dp.toPx())) }.heightIn(min = 62.dp).padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(icon), null, Modifier.padding(end = 14.dp).size(24.dp), tint = MaterialTheme.colorScheme.primary)
        Column(Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.rowName.copy(fontWeight = FontWeight.Medium).snug())
            if (text != null) Text(text, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, letterSpacing = 0.sp).snug(), color = pageTones().value)
        }
        end()
    }
}

/** The round button that lets a recording be heard. */
@Composable
private fun Hear(playing: Boolean, name: String, onClick: () -> Unit) = FilledIconButton(
    onClick, Modifier.padding(start = 12.dp).size(48.dp),
    colors = IconButtonDefaults.filledIconButtonColors(sheetButton(), MaterialTheme.colorScheme.primary),
) { Icon(painterResource(if (playing) R.drawable.ic_line_pause else R.drawable.ic_line_play), stringResource(if (playing) R.string.adhan_pause else R.string.adhan_play) + " " + name, Modifier.size(24.dp)) }
