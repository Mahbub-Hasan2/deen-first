// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.today

import android.content.Context
import android.content.res.Configuration
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.deenfirst.R
import app.deenfirst.data.db.AmalEntity
import app.deenfirst.i18n.SupportedLanguages
import app.deenfirst.ui.components.Group
import app.deenfirst.ui.components.LineItem
import app.deenfirst.ui.screens.SubScreen
import app.deenfirst.ui.theme.Space
import app.deenfirst.ui.theme.rowName
import app.deenfirst.ui.theme.snug
import java.util.Locale

/** A suggested Amal keeps the name of the language in which it was added, so every language of the app is looked at. */
internal fun namesOf(context: Context, @StringRes name: Int): Set<String> = SupportedLanguages.all.map { l ->
    context.createConfigurationContext(Configuration(context.resources.configuration).apply { setLocale(Locale.forLanguageTag(l.tag)) }).getString(name)
}.toSet()

/** Morning and evening: what the user noted today, and the way to the passages. It says nothing about who has not added them. */
@Composable
internal fun AdhkarPreview(amal: List<AmalEntity>, logs: Map<Long, Int>, modifier: Modifier, onOpen: () -> Unit) {
    val context = LocalContext.current
    val language = LocalConfiguration.current.locales[0]
    val parts = remember(language) { listOf(R.string.today_adhkar_morning to namesOf(context, R.string.sugg_morning), R.string.today_adhkar_evening to namesOf(context, R.string.sugg_evening)) }
    val mine = parts.mapNotNull { (title, names) ->
        amal.find { it.name in names }?.let { a ->
            stringResource(title) + ": " + stringResource(if ((logs[a.id] ?: 0) >= a.dailyTarget) R.string.today_adhkar_done else R.string.today_adhkar_open)
        }
    }
    Group(modifier = modifier) {
        LineItem(stringResource(R.string.today_adhkar), text = mine.joinToString(", ").ifEmpty { stringResource(R.string.today_adhkar_text) }, icon = R.drawable.ic_quran, onClick = onOpen)
    }
}

/** One part of the app that is not on Today itself. */
internal class More(@param:DrawableRes val icon: Int, @param:StringRes val title: Int, val open: () -> Unit)

/** What else the app can do: four tools at first, all of it on request. */
@Composable
internal fun MoreToFind(all: List<More>, modifier: Modifier, onAll: () -> Unit) {
    val scale = LocalDensity.current.fontScale
    val columns = if (scale > 1.6f) 2 else if (scale > 1.3f) 3 else 4
    Column(modifier.fillMaxWidth()) {
        FlowRow(Modifier.fillMaxWidth().padding(start = 4.dp), Arrangement.SpaceBetween, itemVerticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.more_title), Modifier.semantics { heading() }, style = MaterialTheme.typography.rowName, fontWeight = FontWeight.SemiBold)
            TextButton(onAll, Modifier.heightIn(min = 48.dp), contentPadding = PaddingValues(horizontal = 4.dp)) {
                Text(stringResource(R.string.more_all), style = MaterialTheme.typography.titleSmall)
            }
        }
        all.chunked(columns).forEach { row ->
            Row(Modifier.fillMaxWidth()) {
                row.forEach { m ->
                    Column(
                        Modifier.weight(1f).clip(MaterialTheme.shapes.small).clickable(role = Role.Button, onClick = m.open).heightIn(min = 84.dp).padding(horizontal = 2.dp, vertical = 6.dp),
                        Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally,
                    ) {
                        Icon(painterResource(m.icon), null, Modifier.size(26.dp), tint = MaterialTheme.colorScheme.primary)
                        Text(stringResource(m.title), style = MaterialTheme.typography.bodySmall.snug(17.5.sp), textAlign = TextAlign.Center)
                    }
                }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/** Everything the app can do, in four groups. */
@Composable
fun MoreScreen(links: TodayLinks, onBack: () -> Unit) = SubScreen(stringResource(R.string.more_page), onBack) {
    val groups = listOf(
        R.string.more_prayer to listOf(
            More(R.drawable.ic_clock, R.string.prayer_title, links.prayer), More(R.drawable.ic_salah, R.string.salah_title, links.salah),
            More(R.drawable.ic_qibla, R.string.qibla_title, links.qibla), More(R.drawable.ic_play, R.string.adhan_title, links.adhan),
        ),
        R.string.tab_quran to listOf(
            More(R.drawable.ic_bookmark_border, R.string.more_quran_title, links.quran), More(R.drawable.ic_search, R.string.more_search_title, links.search),
            More(R.drawable.ic_quran, R.string.dua_title, links.duas), More(R.drawable.ic_flag, R.string.plan_title, links.plan),
        ),
        R.string.more_days to listOf(
            More(R.drawable.ic_calendar, R.string.calendar_title, links.calendar), More(R.drawable.ic_clock, R.string.ramadan_title, links.ramadan),
            More(R.drawable.ic_today, R.string.fasting_title, links.fasting),
        ),
        R.string.more_habits to listOf(
            More(R.drawable.ic_beads, R.string.more_tasbih_title, links.amal), More(R.drawable.ic_bell, R.string.reminders_title, links.reminders),
            More(R.drawable.ic_lock, R.string.focus_name, links.lock),
        ),
    )
    // Two tiles beside each other as long as the words have room.
    BoxWithConstraints {
        val wide = maxWidth
        val columns = if (LocalDensity.current.fontScale > 1.3f) 1 else if (wide >= 560.dp) 4 else 2
        Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
            groups.forEach { (name, all) ->
                Group(stringResource(name)) {
                    Column(Modifier.padding(horizontal = Space.inside), Arrangement.spacedBy(8.dp)) {
                        all.chunked(columns).forEach { row ->
                            Row(Modifier.height(IntrinsicSize.Min), Arrangement.spacedBy(8.dp)) {
                                row.forEach { m -> MoreTile(m, Modifier.weight(1f).fillMaxHeight()) }
                                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MoreTile(m: More, modifier: Modifier) = Row(
    modifier.clip(RoundedCornerShape(18.dp)).background(MaterialTheme.colorScheme.surfaceContainerLow).clickable(role = Role.Button, onClick = m.open)
        .heightIn(min = 64.dp).padding(horizontal = 14.dp, vertical = 10.dp),
    Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
) {
    Icon(painterResource(m.icon), null, Modifier.size(24.dp), tint = MaterialTheme.colorScheme.primary)
    Text(stringResource(m.title), style = MaterialTheme.typography.rowName.snug(20.sp))
}
