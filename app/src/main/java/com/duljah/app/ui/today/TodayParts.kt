// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app.ui.today

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.duljah.app.R
import com.duljah.app.ui.components.Group
import com.duljah.app.ui.screens.SubScreen
import com.duljah.app.ui.theme.Space
import com.duljah.app.ui.theme.rowName
import com.duljah.app.ui.theme.snug

/** One part of the app that is not on Today itself. */
internal class More(@param:DrawableRes val icon: Int, @param:StringRes val title: Int, val open: () -> Unit, @param:StringRes val short: Int = title)

/** Three tools used often, and the way to everything else. */
@Composable
internal fun MoreToFind(all: List<More>, modifier: Modifier) {
    val scale = LocalDensity.current.fontScale
    val columns = if (scale > 1.6f) 2 else if (scale > 1.3f) 3 else 4
    Column(modifier.fillMaxWidth()) {
        all.chunked(columns).forEach { row ->
            Row(Modifier.fillMaxWidth()) {
                row.forEach { m ->
                    val name = stringResource(m.title)
                    Column(
                        Modifier.weight(1f).clip(MaterialTheme.shapes.small).clickable(role = Role.Button, onClick = m.open).semantics { contentDescription = name }.heightIn(min = 64.dp).padding(horizontal = 2.dp, vertical = 6.dp),
                        Arrangement.spacedBy(7.dp), Alignment.CenterHorizontally,
                    ) {
                        Icon(painterResource(m.icon), null, Modifier.size(25.dp), tint = MaterialTheme.colorScheme.primary)
                        Text(stringResource(m.short), Modifier.clearAndSetSemantics {}, style = MaterialTheme.typography.bodySmall.snug(17.5.sp), textAlign = TextAlign.Center)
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
            More(R.drawable.ic_duas, R.string.dua_title, links.duas), More(R.drawable.ic_flag, R.string.plan_title, links.plan),
        ),
        R.string.more_days to listOf(
            More(R.drawable.ic_calendar, R.string.calendar_title, links.calendar), More(R.drawable.ic_moon, R.string.ramadan_title, links.ramadan),
            More(R.drawable.ic_adhkar, R.string.fasting_title, links.fasting),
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
