// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.salah

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.deenfirst.DeenFirstApp
import app.deenfirst.R
import app.deenfirst.data.PrayerChoices
import app.deenfirst.domain.Prayer
import app.deenfirst.domain.Salah
import app.deenfirst.domain.SalahCompany
import app.deenfirst.domain.SalahMark
import app.deenfirst.domain.SalahState
import app.deenfirst.ui.ChoiceRow
import app.deenfirst.ui.components.Chips
import app.deenfirst.ui.components.DetailSheet
import app.deenfirst.ui.components.LineItem
import app.deenfirst.ui.components.RowLine
import app.deenfirst.ui.components.SheetTitle
import app.deenfirst.ui.localDay
import app.deenfirst.ui.prayer.nameOf
import app.deenfirst.ui.prayer.rememberNow
import app.deenfirst.ui.theme.Space
import app.deenfirst.ui.theme.section
import app.deenfirst.ui.today.rememberTap
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.launch

@StringRes
internal fun nameOf(s: SalahState?): Int = when (s) {
    SalahState.DONE -> R.string.salah_done
    SalahState.ON_TIME -> R.string.salah_on_time
    SalahState.LATE -> R.string.salah_late
    null -> R.string.salah_none
}

@StringRes
internal fun nameOf(c: SalahCompany): Int = if (c == SalahCompany.JAMAAH) R.string.salah_jamaah else R.string.salah_alone

@Composable
internal fun markText(mark: SalahMark?): String =
    listOfNotNull(stringResource(nameOf(mark?.state)), mark?.company?.let { stringResource(nameOf(it)) }).joinToString(", ")

/** The day whose prayers are being prayed now, on the clock of the chosen place. */
@Composable
fun rememberSalahDay(choices: PrayerChoices?): LocalDate {
    val now = rememberNow()
    return remember(now, choices) { Salah.day(now, choices?.zone ?: ZoneId.systemDefault(), choices?.toSettings()) }
}

/** [mark] is a touch on a prayer, [open] goes straight to its sheet. */
internal class Marking(val mark: (Prayer) -> Unit, val open: (Prayer) -> Unit)

/**
 * Marks prayers of [day]. The first touch says "prayed" and nothing more. A prayer that is already marked opens its
 * sheet instead, so that a second touch by accident takes nothing away. [onAll] leads from the sheet to the whole record.
 */
@Composable
internal fun rememberMarking(app: DeenFirstApp, day: LocalDate, marks: Map<Prayer, SalahMark>, onAll: (() -> Unit)? = null): Marking {
    val scope = rememberCoroutineScope()
    val tap = rememberTap(app)
    var open by remember(day) { mutableStateOf<Prayer?>(null) }
    open?.let { p ->
        DetailSheet({ open = null }) { MarkChoices(day, p, marks[p], onAll?.let { { open = null; it() } }) { mark -> scope.launch { app.salah.set(day, p, mark) } } }
    }
    return Marking({ p ->
        if (marks[p] != null) open = p
        else { tap(); scope.launch { app.salah.set(day, p, SalahMark(SalahState.DONE)) } }
    }) { open = it }
}

@Composable
internal fun MarkChoices(day: LocalDate, prayer: Prayer, mark: SalahMark?, onAll: (() -> Unit)? = null, onChange: (SalahMark?) -> Unit) {
    Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 20.dp)) {
        SheetTitle(stringResource(nameOf(prayer)), localDay(day))
        Column(Modifier.selectableGroup()) {
            (SalahState.entries + null).forEachIndexed { i, s ->
                if (i > 0) RowLine()
                ChoiceRow(stringResource(nameOf(s)), mark?.state == s) { onChange(s?.let { SalahMark(it, mark?.company) }) }
            }
        }
        if (mark != null) {
            Text(
                stringResource(R.string.salah_company), Modifier.padding(horizontal = Space.inside).padding(top = 8.dp, bottom = 4.dp).semantics { heading() },
                style = MaterialTheme.typography.section,
            )
            // Touching the chosen one again takes it back.
            Chips(SalahCompany.entries.map { it to stringResource(nameOf(it)) }, mark.company) { onChange(mark.copy(company = it.takeIf { c -> c != mark.company })) }
        }
        if (onAll != null) {
            if (mark != null) Spacer(Modifier.height(12.dp))
            RowLine()
            LineItem(stringResource(R.string.salah_whole), icon = R.drawable.ic_salah, onClick = onAll)
        }
    }
}

/** An open ring: nothing is written. Full with a check: prayed. A pale ground with a check: prayed late. */
@Composable
internal fun MarkCircle(state: SalahState?, size: Dp = 36.dp) {
    val c = MaterialTheme.colorScheme
    val look = when (state) {
        null -> Modifier.border(2.dp, c.outline, CircleShape)
        SalahState.LATE -> Modifier.background(c.secondaryContainer, CircleShape).border(2.dp, c.primary, CircleShape)
        else -> Modifier.background(c.primary, CircleShape)
    }
    Box(Modifier.size(size).then(look), contentAlignment = Alignment.Center) {
        if (state != null) Icon(painterResource(R.drawable.ic_check), null, Modifier.size(size * 0.6f), tint = if (state == SalahState.LATE) c.primary else c.onPrimary)
    }
}

/** What TalkBack says about one prayer and what touching it does. */
@Composable
internal fun Modifier.markable(prayer: Prayer, mark: SalahMark?, onMark: (Prayer) -> Unit): Modifier {
    val name = stringResource(nameOf(prayer))
    val state = markText(mark)
    val action = stringResource(if (mark == null) R.string.salah_mark else R.string.salah_change)
    return clickable { onMark(prayer) }.clearAndSetSemantics {
        contentDescription = name
        stateDescription = state
        role = Role.Button
        onClick(action) { onMark(prayer); true }
    }
}
