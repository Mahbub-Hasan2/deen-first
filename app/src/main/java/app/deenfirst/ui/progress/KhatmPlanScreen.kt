// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.progress

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import app.deenfirst.DeenFirstApp
import app.deenfirst.R
import app.deenfirst.content.QuranIndex
import app.deenfirst.data.Change
import app.deenfirst.data.ChangeKind
import app.deenfirst.data.KhatmStart
import app.deenfirst.domain.CatchUp
import app.deenfirst.domain.Khatm
import app.deenfirst.domain.KhatmPlan
import app.deenfirst.domain.KhatmPlanMath
import app.deenfirst.domain.PlanUnit
import app.deenfirst.ui.DateDialog
import app.deenfirst.ui.DaysPicker
import app.deenfirst.ui.NumberDialog
import app.deenfirst.ui.PendingCard
import app.deenfirst.ui.ValueRow
import app.deenfirst.ui.digits
import app.deenfirst.ui.localDate
import app.deenfirst.ui.quran.WithQuran
import app.deenfirst.ui.quran.localNumber
import app.deenfirst.ui.quran.rememberQuran
import app.deenfirst.ui.rememberRuleChange
import app.deenfirst.ui.screens.ChoiceRow
import app.deenfirst.ui.screens.SectionTitle
import app.deenfirst.ui.screens.SubScreen
import app.deenfirst.ui.today.planUnitText
import java.time.LocalDate
import kotlinx.coroutines.flow.first

private class Saved(val plan: KhatmPlan?, val khatm: Khatm?)

/** Plans the Khatm towards the user's own date (PRD 3.2). */
@Composable
fun KhatmPlanScreen(app: DeenFirstApp, onBack: () -> Unit) {
    val saved by produceState<Saved?>(null) { value = Saved(app.goals.khatmPlan.first(), app.goals.khatm.first()) }
    val quran = rememberQuran(app.quran)
    SubScreen(stringResource(R.string.plan_title), onBack) {
        val s = saved ?: return@SubScreen
        WithQuran(quran) { data -> androidx.compose.foundation.layout.Column { PlanEditor(app, s, data.index, onBack) } }
    }
}

@Composable
private fun PlanEditor(app: DeenFirstApp, saved: Saved, index: QuranIndex, onBack: () -> Unit) {
    val today = remember { LocalDate.now() }
    val change = rememberRuleChange(app)
    val old = saved.plan
    val running = saved.khatm != null && saved.khatm.completedDay == null && saved.khatm.ayahs.isNotEmpty()
    var plan by remember {
        // A plan whose date has passed keeps its settings; the date is the user's to choose again.
        mutableStateOf(old ?: KhatmPlan(startDay = today, deadline = today.plusDays(29), startRemaining = KhatmPlanMath.total(PlanUnit.PAGES)))
    }
    var start by remember { mutableStateOf(if (running) KhatmStart.CONTINUE else KhatmStart.BEGINNING) }
    var page by remember { mutableStateOf("") }
    var pickDate by remember { mutableStateOf(false) }
    var editMax by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf<Change?>(null) }
    val pageNumber = page.toIntOrNull()?.takeIf { it in 1..index.pageCount }
    val valid = start != KhatmStart.POSITION || pageNumber != null

    val read = when (start) {
        KhatmStart.CONTINUE -> saved.khatm?.ayahs.orEmpty()
        KhatmStart.BEGINNING -> emptySet()
        KhatmStart.POSITION -> (0 until index.pageStart(pageNumber ?: 1)).toSet()
    }
    val remaining = remember(read, plan.unit) { KhatmPlanMath.total(plan.unit) - KhatmPlanMath.measure(plan.unit, index, read) }
    val preview = plan.copy(startDay = today, startRemaining = remaining)

    PendingCard(app, setOf(ChangeKind.KHATM))
    SectionTitle(stringResource(R.string.plan_deadline))
    listOf(30, 60).forEach { n ->
        ChoiceRow(stringResource(R.string.days_n, localNumber(n)), plan.deadline == today.plusDays(n - 1L)) { plan = plan.copy(deadline = today.plusDays(n - 1L)) }
    }
    ValueRow(stringResource(R.string.plan_date), localDate(plan.deadline)) { pickDate = true }

    SectionTitle(stringResource(R.string.plan_start))
    if (running) ChoiceRow(stringResource(R.string.plan_start_continue), start == KhatmStart.CONTINUE) { start = KhatmStart.CONTINUE }
    ChoiceRow(stringResource(R.string.plan_start_beginning), start == KhatmStart.BEGINNING) { start = KhatmStart.BEGINNING }
    ChoiceRow(stringResource(R.string.plan_start_position), start == KhatmStart.POSITION) { start = KhatmStart.POSITION }
    if (start == KhatmStart.POSITION) {
        OutlinedTextField(
            page, { page = digits(it).take(3) }, singleLine = true,
            label = { Text(stringResource(R.string.plan_start_page, localNumber(index.pageCount))) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        )
    }
    if (running && start != KhatmStart.CONTINUE) Text(stringResource(R.string.khatm_restart_text), style = MaterialTheme.typography.bodySmall)

    SectionTitle(stringResource(R.string.plan_unit))
    listOf(PlanUnit.PAGES to R.string.goal_unit_pages, PlanUnit.JUZ to R.string.goal_unit_juz, PlanUnit.AYAHS to R.string.goal_unit_ayahs).forEach { (u, name) ->
        ChoiceRow(stringResource(name), plan.unit == u) {
            val sameMeasure = (u == PlanUnit.AYAHS) == (plan.unit == PlanUnit.AYAHS)
            val max = if (sameMeasure || plan.dailyMax == 0) plan.dailyMax
            else if (u == PlanUnit.AYAHS) KhatmPlanMath.DEFAULT_MAX_AYAHS else KhatmPlanMath.DEFAULT_MAX_PAGES
            plan = plan.copy(unit = u, dailyMax = max)
        }
    }

    SectionTitle(stringResource(R.string.plan_kind))
    ChoiceRow(stringResource(R.string.plan_normal), !plan.serious) { plan = plan.copy(serious = false) }
    Text(stringResource(R.string.plan_normal_text), Modifier.padding(start = 44.dp), style = MaterialTheme.typography.bodySmall)
    ChoiceRow(stringResource(R.string.plan_serious), plan.serious) { plan = plan.copy(serious = true) }
    Text(stringResource(R.string.plan_serious_text), Modifier.padding(start = 44.dp), style = MaterialTheme.typography.bodySmall)

    SectionTitle(stringResource(R.string.plan_rest))
    DaysPicker(plan.restDays) { if (it.size < 7) plan = plan.copy(restDays = it) }

    SectionTitle(stringResource(R.string.plan_missed))
    ChoiceRow(stringResource(R.string.plan_spread), plan.catchUp == CatchUp.SPREAD) { plan = plan.copy(catchUp = CatchUp.SPREAD) }
    ChoiceRow(stringResource(R.string.plan_next_day), plan.catchUp == CatchUp.NEXT_DAY) { plan = plan.copy(catchUp = CatchUp.NEXT_DAY) }
    val unit = planUnitText(plan.unit)
    ValueRow(
        stringResource(R.string.plan_max),
        if (plan.dailyMax == 0) stringResource(R.string.plan_no_max) else localNumber(plan.dailyMax) + " " + unit,
    ) { editMax = true }

    if (valid) PreviewCard(preview, today, remaining, unit)
    Button(enabled = valid && remaining > 0, onClick = {
        val c = Change.khatm(preview, start, if (start == KhatmStart.POSITION) index.pageStart(pageNumber!!) else 0)
        val lighter = saved.khatm?.completedDay == null && KhatmPlanMath.softer(old, preview, start == KhatmStart.POSITION)
        if (lighter) confirm = c else { change(c); onBack() }
    }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.save)) }
    if (old != null) {
        TextButton(onClick = {
            val c = Change.khatm(null)
            if (old.serious) confirm = c else { change(c); onBack() }
        }) { Text(stringResource(R.string.plan_remove)) }
    }

    if (pickDate) DateDialog(plan.deadline, today, onDismiss = { pickDate = false }) { plan = plan.copy(deadline = it); pickDate = false }
    if (editMax) {
        NumberDialog(
            stringResource(R.string.plan_max), unit, plan.dailyMax.takeIf { it > 0 }, 1..999,
            none = stringResource(R.string.plan_no_max), onDismiss = { editMax = false },
        ) { plan = plan.copy(dailyMax = it ?: 0); editMax = false }
    }
    confirm?.let { c ->
        AlertDialog(
            onDismissRequest = { confirm = null },
            title = { Text(stringResource(R.string.plan_lighter_title)) },
            text = { Text(stringResource(R.string.plan_lighter_text)) },
            confirmButton = { TextButton(onClick = { change(c); confirm = null; onBack() }) { Text(stringResource(R.string.save)) } },
            dismissButton = { TextButton(onClick = { confirm = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

@Composable
private fun PreviewCard(plan: KhatmPlan, today: LocalDate, remaining: Int, unit: String) {
    val days = KhatmPlanMath.readingDays(today, plan.deadline, plan.restDays)
    val perDay = if (days == 0) remaining else (remaining + days - 1) / days
    val suggested = KhatmPlanMath.today(plan, today, remaining, 0, 0, 0).suggested
    Card(Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
        androidx.compose.foundation.layout.Column(Modifier.padding(16.dp)) {
            Text(stringResource(R.string.plan_per_day, localNumber(perDay), unit), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.plan_reading_days, localNumber(days)), style = MaterialTheme.typography.bodyMedium)
            if (suggested != null) Text(stringResource(R.string.plan_suggested, localDate(suggested)), style = MaterialTheme.typography.bodyMedium)
        }
    }
}
