// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.today

import android.content.Context
import android.content.res.Configuration
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.deenfirst.R
import app.deenfirst.content.QuranIndex
import app.deenfirst.data.db.AmalEntity
import app.deenfirst.domain.GoalProgress
import app.deenfirst.domain.QuranGoal
import app.deenfirst.i18n.SupportedLanguages
import app.deenfirst.ui.components.Bar
import app.deenfirst.ui.components.Group
import app.deenfirst.ui.components.IconAction
import app.deenfirst.ui.components.NameWithLock
import app.deenfirst.ui.quran.QuranFont
import app.deenfirst.ui.quran.isArabicUi
import app.deenfirst.ui.quran.localNumber
import app.deenfirst.ui.quran.suraName
import app.deenfirst.ui.theme.Space
import app.deenfirst.ui.theme.tight
import java.util.Locale

/**
 * The Quran on Today: where the reading stopped, how much of today's goal is read, and the one filled button of the page.
 * [last] is below zero for someone who has not read here yet; nothing is made up for them.
 */
@Composable
internal fun QuranCompanion(
    index: QuranIndex?, last: Int, goal: QuranGoal, progress: GoalProgress?, isLock: Boolean, paused: Boolean, confirmed: Boolean,
    modifier: Modifier, onRead: () -> Unit, onEdit: () -> Unit, onConfirm: (Boolean) -> Unit,
) {
    val c = MaterialTheme.colorScheme
    val done = progress?.complete == true && !paused
    Surface(modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, color = c.surfaceContainerLow) {
        Column(Modifier.padding(bottom = if (done) 4.dp else 18.dp)) {
            Row(Modifier.padding(start = Space.inside, end = 8.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { NameWithLock(stringResource(R.string.today_quran_title), isLock) }
                IconAction(R.drawable.ic_edit, stringResource(R.string.today_edit_goal), onEdit, tint = c.onSurfaceVariant)
            }
            val sura = if (last >= 0) index?.suraOf(last) else null
            if (sura != null && index != null) {
                Row(Modifier.fillMaxWidth().clickable(role = Role.Button, onClickLabel = stringResource(R.string.quran_continue), onClick = onRead).padding(horizontal = Space.inside), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), tight()) {
                        Text(suraName(sura), style = MaterialTheme.typography.headlineSmall)
                        Text(
                            stringResource(R.string.quran_ayah_n, localNumber(index.ayaOf(last))) + ", " + stringResource(R.string.quran_page_n, localNumber(index.pageOf(last))),
                            style = MaterialTheme.typography.bodyMedium, color = c.onSurfaceVariant,
                        )
                    }
                    // The name as the Mushaf writes it; in Arabic it already stands beside it.
                    if (!isArabicUi()) Text(sura.name, Modifier.padding(start = 12.dp), fontFamily = QuranFont, fontSize = 32.sp, color = c.primary, maxLines = 1)
                }
            } else if (last < 0) {
                Text(stringResource(R.string.today_quran_first), Modifier.padding(horizontal = Space.inside), style = MaterialTheme.typography.bodyLarge, color = c.onSurfaceVariant)
            }
            Column(Modifier.padding(horizontal = Space.inside).padding(top = 12.dp), Arrangement.spacedBy(6.dp)) {
                if (paused) Text(stringResource(R.string.paused), style = MaterialTheme.typography.bodyMedium, color = c.onSurfaceVariant)
                else if (progress != null) {
                    if (progress.done > 0) Bar(progress.fraction, height = 6.dp)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (done) Icon(painterResource(R.drawable.ic_check), null, Modifier.padding(end = 6.dp).size(20.dp), tint = c.primary)
                        Text(
                            progressText(progress, unitText(goal.unit)), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium,
                            color = if (done) c.primary else c.onSurfaceVariant,
                        )
                        if (done) TextButton(onRead, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.today_read_more)) }
                    }
                }
                if (!done) Button(onRead, Modifier.fillMaxWidth().padding(top = 4.dp).heightIn(min = 52.dp)) {
                    Text(stringResource(if (last >= 0) R.string.quran_continue else R.string.quran_start))
                }
            }
            if (done) Row(
                Modifier.fillMaxWidth().toggleable(confirmed, role = Role.Checkbox, onValueChange = onConfirm).heightIn(min = 48.dp).padding(horizontal = Space.inside),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.today_confirm), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = c.onSurfaceVariant)
                Checkbox(checked = confirmed, onCheckedChange = null, Modifier.padding(start = 12.dp))
            }
        }
    }
}

/** A suggested Amal keeps the name of the language in which it was added, so every language of the app is looked at. */
internal fun namesOf(context: Context, @StringRes name: Int): Set<String> = SupportedLanguages.all.map { l ->
    context.createConfigurationContext(Configuration(context.resources.configuration).apply { setLocale(Locale.forLanguageTag(l.tag)) }).getString(name)
}.toSet()

/** Morning and evening: what the user noted today, and the way to the passages. It says nothing about who has not added them. */
@Composable
internal fun AdhkarPreview(amal: List<AmalEntity>, logs: Map<Long, Int>, modifier: Modifier, onOpen: () -> Unit) {
    val context = LocalContext.current
    val c = MaterialTheme.colorScheme
    val language = LocalConfiguration.current.locales[0]
    val parts = remember(language) { listOf(R.string.today_adhkar_morning to namesOf(context, R.string.sugg_morning), R.string.today_adhkar_evening to namesOf(context, R.string.sugg_evening)) }
    Column(modifier.fillMaxWidth()) {
        Surface(shape = MaterialTheme.shapes.large, color = c.surfaceContainerLow) {
            Column(Modifier.clickable(role = Role.Button, onClick = onOpen).semantics(mergeDescendants = true) {}.padding(horizontal = Space.inside, vertical = 14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), tight()) {
                        Text(stringResource(R.string.today_adhkar), style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(R.string.today_adhkar_text), style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant)
                    }
                    Icon(painterResource(R.drawable.ic_forward), null, Modifier.size(20.dp), tint = c.onSurfaceVariant)
                }
                Row(Modifier.padding(top = 12.dp).height(IntrinsicSize.Min)) {
                    parts.forEachIndexed { i, (title, names) ->
                        if (i > 0) VerticalDivider(Modifier.padding(horizontal = 16.dp), color = c.outlineVariant)
                        val mine = amal.find { it.name in names }
                        val done = mine != null && (logs[mine.id] ?: 0) >= mine.dailyTarget
                        Column(Modifier.weight(1f), tight()) {
                            Text(stringResource(title), style = MaterialTheme.typography.bodyLarge)
                            Text(
                                stringResource(if (mine == null) R.string.today_adhkar_none else if (done) R.string.today_adhkar_done else R.string.today_adhkar_open),
                                style = MaterialTheme.typography.bodyMedium, color = if (done) c.primary else c.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** One part of the app that is not on Today itself. */
internal class More(@param:DrawableRes val icon: Int, @param:StringRes val title: Int, @param:StringRes val text: Int, val open: () -> Unit)

/** What else the app can do: a few at first, all of it on request. Two beside each other, on one surface, with lines and no boxes. */
@Composable
internal fun MoreToFind(all: List<More>, modifier: Modifier) {
    var open by rememberSaveable { mutableStateOf(false) }
    val c = MaterialTheme.colorScheme
    val columns = if (LocalDensity.current.fontScale > 1.3f || LocalConfiguration.current.screenWidthDp < 340) 1 else 2
    Group(stringResource(R.string.more_title), modifier) {
        (if (open) all else all.take(4)).chunked(columns).forEachIndexed { i, row ->
            if (i > 0) HorizontalDivider(Modifier.padding(horizontal = Space.inside), color = c.outlineVariant)
            Row(Modifier.height(IntrinsicSize.Min)) {
                row.forEachIndexed { n, m ->
                    if (n > 0) VerticalDivider(Modifier.padding(vertical = 14.dp), color = c.outlineVariant)
                    Column(
                        Modifier.weight(1f).fillMaxHeight().clickable(role = Role.Button, onClick = m.open).semantics(mergeDescendants = true) {}
                            .heightIn(min = 56.dp).padding(horizontal = Space.inside, vertical = 14.dp),
                        tight(),
                    ) {
                        Icon(painterResource(m.icon), null, Modifier.padding(bottom = 10.dp).size(24.dp), tint = c.primary)
                        Text(stringResource(m.title), style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(m.text), style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant)
                    }
                }
                if (row.size < columns) Spacer(Modifier.weight(1f).width(1.dp))
            }
        }
        TextButton({ open = !open }, Modifier.padding(horizontal = 8.dp).heightIn(min = 48.dp)) { Text(stringResource(if (open) R.string.more_less else R.string.more_all)) }
    }
}
