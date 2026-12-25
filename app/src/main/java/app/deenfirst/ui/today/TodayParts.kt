// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.today

import android.content.Context
import android.content.res.Configuration
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.deenfirst.R
import app.deenfirst.content.QuranIndex
import app.deenfirst.domain.GoalProgress
import app.deenfirst.domain.QuranGoal
import app.deenfirst.i18n.SupportedLanguages
import app.deenfirst.ui.components.Bar
import app.deenfirst.ui.components.Group
import app.deenfirst.ui.components.IconAction
import app.deenfirst.ui.components.LineItem
import app.deenfirst.ui.components.NameWithLock
import app.deenfirst.ui.components.RowLine
import app.deenfirst.ui.components.TickMark
import app.deenfirst.ui.quran.QuranFont
import app.deenfirst.ui.quran.isArabicUi
import app.deenfirst.ui.quran.localNumber
import app.deenfirst.ui.quran.suraName
import app.deenfirst.ui.screens.SubScreen
import app.deenfirst.ui.theme.Palette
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
    if (done) return QuranRead(index, last, goal, progress, isLock, confirmed, modifier, onRead, onEdit, onConfirm)
    Surface(modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, color = c.primaryContainer) {
        Column(Modifier.padding(bottom = 18.dp)) {
            Row(Modifier.padding(start = Space.inside, end = 8.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { NameWithLock(stringResource(R.string.today_quran_title), isLock) }
                IconAction(R.drawable.ic_edit, stringResource(R.string.today_edit_goal), onEdit, tint = c.onPrimaryContainer)
            }
            val sura = if (last >= 0) index?.suraOf(last) else null
            if (sura != null && index != null) {
                Row(Modifier.fillMaxWidth().clickable(role = Role.Button, onClickLabel = stringResource(R.string.quran_continue), onClick = onRead).padding(horizontal = Space.inside), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), tight()) {
                        Text(suraName(sura), style = MaterialTheme.typography.headlineMedium)
                        Text(
                            stringResource(R.string.quran_ayah_n, localNumber(index.ayaOf(last))) + ", " + stringResource(R.string.quran_page_n, localNumber(index.pageOf(last))),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    // The name as the Mushaf writes it; in Arabic it already stands beside it.
                    if (!isArabicUi()) Text(sura.name, Modifier.padding(start = 12.dp), fontFamily = QuranFont, fontSize = 36.sp, color = Palette.Mint, maxLines = 1)
                }
            } else if (last < 0) {
                Text(stringResource(R.string.today_quran_first), Modifier.padding(horizontal = Space.inside), style = MaterialTheme.typography.bodyLarge)
            }
            Column(Modifier.padding(horizontal = Space.inside).padding(top = 12.dp), Arrangement.spacedBy(6.dp)) {
                if (paused) Text(stringResource(R.string.paused), style = MaterialTheme.typography.bodyMedium)
                else if (progress != null) {
                    if (progress.done > 0) Bar(progress.fraction, height = 6.dp, track = LocalContentColor.current.copy(alpha = 0.2f), color = Palette.Mint)
                    Text(progressText(progress, unitText(goal.unit)), style = MaterialTheme.typography.bodyMedium)
                }
                Button(onRead, Modifier.fillMaxWidth().padding(top = 6.dp).heightIn(min = 52.dp), colors = ButtonDefaults.buttonColors(Palette.Mint, Palette.Deep)) {
                    Text(stringResource(if (last >= 0) R.string.quran_continue else R.string.quran_start))
                }
            }
        }
    }
}

/** The same place when today's share is read: smaller, with nothing that looks as if something were left. Reading on stays one touch away. */
@Composable
private fun QuranRead(
    index: QuranIndex?, last: Int, goal: QuranGoal, progress: GoalProgress, isLock: Boolean, confirmed: Boolean,
    modifier: Modifier, onRead: () -> Unit, onEdit: () -> Unit, onConfirm: (Boolean) -> Unit,
) {
    val c = MaterialTheme.colorScheme
    Surface(modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, color = c.surfaceContainerLow) {
        Column(Modifier.padding(vertical = 6.dp)) {
            Row(Modifier.heightIn(min = 56.dp).padding(start = Space.inside, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                TickMark()
                Column(Modifier.weight(1f).padding(start = 16.dp), tight()) {
                    NameWithLock(stringResource(R.string.today_quran_title), isLock)
                    Text(progressText(progress, unitText(goal.unit)), style = MaterialTheme.typography.bodySmall, color = c.primary)
                }
                IconAction(R.drawable.ic_edit, stringResource(R.string.today_edit_goal), onEdit, tint = c.onSurfaceVariant)
            }
            RowLine()
            Row(
                Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onRead).heightIn(min = 48.dp).padding(horizontal = Space.inside),
                horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically,
            ) {
                val place = if (last >= 0) index?.let { suraName(it.suraOf(last)) + ", " + stringResource(R.string.quran_ayah_n, localNumber(it.ayaOf(last))) } else null
                Text(place.orEmpty(), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                Text(stringResource(R.string.today_read_more), style = MaterialTheme.typography.labelLarge, color = c.primary)
            }
            Row(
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

/** All names under which the adhkar of the morning and the evening can stand on the user's list. */
@Composable
internal fun rememberAdhkarNames(): Set<String> {
    val context = LocalContext.current
    return remember(LocalConfiguration.current.locales[0]) { namesOf(context, R.string.sugg_morning) + namesOf(context, R.string.sugg_evening) }
}

/** One part of the app that is not on Today itself. */
internal class More(@param:DrawableRes val icon: Int, @param:StringRes val title: Int, @param:StringRes val text: Int, val open: () -> Unit)

/** Everything the app can do beside its four tabs, by subject. */
private fun allParts(links: TodayLinks): List<Pair<Int, List<More>>> = listOf(
    R.string.more_salah_part to listOf(
        More(R.drawable.ic_salah, R.string.prayer_title, R.string.more_prayer, links.prayer),
        More(R.drawable.ic_check, R.string.salah_title, R.string.more_salah, links.salah),
        More(R.drawable.ic_qibla, R.string.qibla_title, R.string.more_qibla, links.qibla),
        More(R.drawable.ic_play, R.string.adhan_title, R.string.more_adhan, links.adhan),
    ),
    R.string.tab_quran to listOf(
        More(R.drawable.ic_bookmark_border, R.string.more_quran_title, R.string.more_quran, links.quran),
        More(R.drawable.ic_search, R.string.more_search_title, R.string.more_search, links.search),
        More(R.drawable.ic_quran, R.string.dua_title, R.string.more_duas, links.duas),
        More(R.drawable.ic_flag, R.string.plan_title, R.string.more_plan, links.plan),
    ),
    R.string.more_days to listOf(
        More(R.drawable.ic_calendar, R.string.calendar_title, R.string.more_calendar, links.calendar),
        More(R.drawable.ic_clock, R.string.ramadan_title, R.string.more_ramadan, links.ramadan),
        More(R.drawable.ic_today, R.string.fasting_title, R.string.more_fasting, links.fasting),
    ),
    R.string.more_habits to listOf(
        More(R.drawable.ic_beads, R.string.more_tasbih_title, R.string.more_tasbih, links.amal),
        More(R.drawable.ic_bell, R.string.reminders_title, R.string.more_reminders, links.reminders),
        More(R.drawable.ic_lock, R.string.focus_name, R.string.focus_more, links.lock),
    ),
)

/** The page behind "Show all" on Today. */
@Composable
fun MoreScreen(links: TodayLinks, onBack: () -> Unit) = SubScreen(stringResource(R.string.more_title), onBack) {
    allParts(links).forEach { (title, parts) ->
        Group(stringResource(title)) { parts.forEach { LineItem(stringResource(it.title), text = stringResource(it.text), icon = it.icon, onClick = it.open) } }
    }
}

/** Four things that are not on Today and not in the bar below; the others have a page of their own. */
@Composable
internal fun MoreToFind(links: TodayLinks, modifier: Modifier) {
    val c = MaterialTheme.colorScheme
    val few = listOf(
        More(R.drawable.ic_beads, R.string.more_tasbih_title, R.string.more_tasbih, links.amal),
        More(R.drawable.ic_quran, R.string.dua_title, R.string.more_duas, links.duas),
        More(R.drawable.ic_calendar, R.string.calendar_title, R.string.more_calendar, links.calendar),
        More(R.drawable.ic_today, R.string.fasting_title, R.string.more_fasting, links.fasting),
    )
    val title = stringResource(R.string.more_title)
    if (LocalDensity.current.fontScale > 1.3f) return Group(title, modifier) {
        few.forEach { LineItem(stringResource(it.title), icon = it.icon, onClick = it.open) }
        RowLine()
        LineItem(stringResource(R.string.more_all), onClick = links.more)
    }
    Column(modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, Modifier.weight(1f).padding(start = 4.dp).semantics { heading() }, style = MaterialTheme.typography.titleSmall, color = c.onSurfaceVariant)
            TextButton(links.more) { Text(stringResource(R.string.more_all)) }
        }
        Row(Modifier.fillMaxWidth()) {
            few.forEach { m ->
                Column(
                    Modifier.weight(1f).clip(MaterialTheme.shapes.medium).clickable(role = Role.Button, onClick = m.open).padding(horizontal = 4.dp, vertical = 8.dp),
                    Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally,
                ) {
                    Box(Modifier.size(56.dp).background(c.surfaceContainerLow, CircleShape), contentAlignment = Alignment.Center) {
                        Icon(painterResource(m.icon), null, Modifier.size(26.dp), tint = c.primary)
                    }
                    Text(stringResource(m.title), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}
