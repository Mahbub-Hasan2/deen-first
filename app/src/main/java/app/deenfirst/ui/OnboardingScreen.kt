// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.deenfirst.DeenFirstApp
import app.deenfirst.R
import app.deenfirst.data.Change
import app.deenfirst.data.db.AmalEntity
import app.deenfirst.domain.GoalUnit
import app.deenfirst.domain.KhatmPlan
import app.deenfirst.domain.KhatmPlanMath
import app.deenfirst.domain.PlanUnit
import app.deenfirst.domain.QuranGoal
import app.deenfirst.i18n.SupportedLanguages
import app.deenfirst.ui.ChoiceRow
import app.deenfirst.ui.amal.suggestions
import app.deenfirst.ui.components.Bar
import app.deenfirst.ui.components.Door
import app.deenfirst.ui.components.Group
import app.deenfirst.ui.components.LineItem
import app.deenfirst.ui.components.MainButton
import app.deenfirst.ui.components.Note
import app.deenfirst.ui.prayer.PlaceEditor
import app.deenfirst.ui.quran.localNumber
import app.deenfirst.ui.theme.Space
import java.time.LocalDate
import kotlinx.coroutines.launch

private const val STEPS = 5

/** What the user picked for the Quran: pages a day, or a Khatm in so many days. */
private data class QuranChoice(val pages: Int = 0, val khatmDays: Int = 0)

private val choices = listOf(QuranChoice(pages = 1), QuranChoice(pages = 2), QuranChoice(pages = 5), QuranChoice(khatmDays = 60), QuranChoice(khatmDays = 30))

/** The first minute: five short steps, every one of them can be skipped (PRD 5). */
@Composable
fun OnboardingScreen(app: DeenFirstApp) {
    var step by rememberSaveable { mutableIntStateOf(0) }
    var quran by rememberSaveable { mutableIntStateOf(1) }
    var amal by rememberSaveable { mutableIntStateOf(0) } // one bit for each suggestion
    val names = suggestions.map { stringResource(it.name) }
    BackHandler(step > 0) { step-- }

    fun finish() {
        app.scope.launch {
            val c = choices[quran]
            if (c.pages > 0) app.rules.request(Change.quranGoal(QuranGoal(GoalUnit.PAGES, c.pages), lock = true))
            else {
                val today = LocalDate.now()
                app.rules.request(
                    Change.khatm(KhatmPlan(today, today.plusDays(c.khatmDays - 1L), startRemaining = KhatmPlanMath.total(PlanUnit.PAGES))),
                )
                // The daily goal follows the chosen pace, so that both cards ask for the same.
                app.rules.request(Change.quranGoal(QuranGoal(GoalUnit.PAGES, (604 + c.khatmDays - 1) / c.khatmDays), lock = true))
            }
            suggestions.forEachIndexed { i, s ->
                if (amal shr i and 1 == 1) app.rules.request(Change.amal(AmalEntity(name = names[i], kind = s.kind, dailyTarget = s.target, sortOrder = i)))
            }
            app.settings.setOnboarded()
        }
    }

    Surface(Modifier.fillMaxSize()) {
        Column(Modifier.safeDrawingPadding().padding(vertical = 16.dp)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(STEPS) { i -> Bar(if (i <= step) 1f else 0f, Modifier.weight(1f).clearAndSetSemantics {}, height = 4.dp) }
            }
            Column(Modifier.weight(1f).widthIn(max = Space.maxWidth).align(Alignment.CenterHorizontally).imePadding().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.onboarding_step, localNumber(step + 1), localNumber(STEPS)), Modifier.padding(horizontal = 24.dp).padding(top = 16.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                when (step) {
                    0 -> LanguageStep()
                    1 -> {
                        Door(0.45f, Modifier.padding(start = 24.dp, top = 8.dp, bottom = 8.dp).size(84.dp, 116.dp))
                        Title(R.string.tagline)
                        listOf(R.string.onboarding_promise_order, R.string.onboarding_promise_free, R.string.onboarding_promise_private, R.string.onboarding_promise_kind)
                            .forEach { LineItem(stringResource(it), Modifier.padding(horizontal = 4.dp), icon = R.drawable.ic_check) }
                    }
                    2 -> {
                        Title(R.string.onboarding_quran)
                        Group(modifier = Modifier.padding(horizontal = Space.edge)) { choices.forEachIndexed { i, c ->
                            val label = if (c.pages > 0) stringResource(R.string.onboarding_pages, localNumber(c.pages))
                            else stringResource(R.string.onboarding_khatm, localNumber(c.khatmDays))
                            ChoiceRow(label, quran == i) { quran = i }
                        } }
                        Note(stringResource(R.string.onboarding_change_later))
                    }
                    3 -> {
                        Title(R.string.onboarding_amal)
                        Group(modifier = Modifier.padding(horizontal = Space.edge)) { names.forEachIndexed { i, name ->
                            val on = amal shr i and 1 == 1
                            Row(
                                Modifier.fillMaxWidth().toggleable(on, role = Role.Checkbox) { amal = amal xor (1 shl i) }.heightIn(min = 52.dp).padding(horizontal = Space.inside),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(checked = on, onCheckedChange = null)
                                Text(name, Modifier.padding(start = 12.dp), style = MaterialTheme.typography.bodyLarge)
                            }
                        } }
                        Note(stringResource(R.string.onboarding_amal_text))
                    }
                    else -> PrayerStep(app)
                }
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { app.scope.launch { app.settings.setOnboarded() } }) { Text(stringResource(R.string.skip)) }
                Column(Modifier.weight(1f)) {}
                if (step > 0) TextButton(onClick = { step-- }) { Text(stringResource(R.string.back)) }
                MainButton(stringResource(if (step < STEPS - 1) R.string.next else R.string.onboarding_start), { if (step < STEPS - 1) step++ else finish() })
            }
        }
    }
}

@Composable
private fun Title(text: Int) =
    Text(stringResource(text), Modifier.padding(horizontal = 24.dp).padding(bottom = 4.dp).semantics { heading() }, style = MaterialTheme.typography.headlineMedium)

@Composable
private fun LanguageStep() {
    Title(R.string.settings_language)
    val current = SupportedLanguages.current()
    Group(modifier = Modifier.padding(horizontal = Space.edge)) {
        ChoiceRow(stringResource(R.string.settings_language_system), current == null) { SupportedLanguages.apply(null) }
        SupportedLanguages.all.forEach { l -> ChoiceRow(l.nativeName, current == l.tag) { SupportedLanguages.apply(l.tag) } }
    }
}

@Composable
private fun PrayerStep(app: DeenFirstApp) {
    Title(R.string.prayer_title)
    val c by app.prayerPrefs.choices.collectAsStateWithLifecycle(null)
    c?.let { choices ->
        Group(modifier = Modifier.padding(horizontal = Space.edge)) { PlaceEditor(choices) { app.scope.launch { app.prayerPrefs.setPlace(it) } } }
        Note(stringResource(R.string.onboarding_prayer_text))
    }
}
