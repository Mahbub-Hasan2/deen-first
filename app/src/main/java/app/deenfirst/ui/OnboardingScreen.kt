// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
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
import app.deenfirst.ui.amal.suggestions
import app.deenfirst.ui.prayer.PlaceEditor
import app.deenfirst.ui.quran.localNumber
import app.deenfirst.ui.screens.ChoiceRow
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
        Column(Modifier.safeDrawingPadding().padding(24.dp)) {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.onboarding_step, localNumber(step + 1), localNumber(STEPS)), style = MaterialTheme.typography.labelLarge)
                when (step) {
                    0 -> LanguageStep()
                    1 -> {
                        Title(R.string.tagline)
                        listOf(R.string.onboarding_promise_order, R.string.onboarding_promise_free, R.string.onboarding_promise_private, R.string.onboarding_promise_kind)
                            .forEach { Text(stringResource(it), style = MaterialTheme.typography.bodyLarge) }
                    }
                    2 -> {
                        Title(R.string.onboarding_quran)
                        choices.forEachIndexed { i, c ->
                            val label = if (c.pages > 0) stringResource(R.string.onboarding_pages, localNumber(c.pages))
                            else stringResource(R.string.onboarding_khatm, localNumber(c.khatmDays))
                            ChoiceRow(label, quran == i) { quran = i }
                        }
                        Text(stringResource(R.string.onboarding_change_later), style = MaterialTheme.typography.bodyMedium)
                    }
                    3 -> {
                        Title(R.string.onboarding_amal)
                        names.forEachIndexed { i, name ->
                            val on = amal shr i and 1 == 1
                            Row(
                                Modifier.fillMaxWidth().toggleable(on, role = Role.Checkbox) { amal = amal xor (1 shl i) }.padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(checked = on, onCheckedChange = null)
                                Text(name, Modifier.padding(start = 12.dp), style = MaterialTheme.typography.bodyLarge)
                            }
                        }
                        Text(stringResource(R.string.onboarding_amal_text), style = MaterialTheme.typography.bodyMedium)
                    }
                    else -> PrayerStep(app)
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { app.scope.launch { app.settings.setOnboarded() } }) { Text(stringResource(R.string.skip)) }
                Column(Modifier.weight(1f)) {}
                if (step > 0) TextButton(onClick = { step-- }) { Text(stringResource(R.string.back)) }
                Button(onClick = { if (step < STEPS - 1) step++ else finish() }) {
                    Text(stringResource(if (step < STEPS - 1) R.string.next else R.string.onboarding_start))
                }
            }
        }
    }
}

@Composable
private fun Title(text: Int) = Text(stringResource(text), style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)

@Composable
private fun LanguageStep() {
    Title(R.string.settings_language)
    val current = SupportedLanguages.current()
    ChoiceRow(stringResource(R.string.settings_language_system), current == null) { SupportedLanguages.apply(null) }
    SupportedLanguages.all.forEach { l -> ChoiceRow(l.nativeName, current == l.tag) { SupportedLanguages.apply(l.tag) } }
}

@Composable
private fun PrayerStep(app: DeenFirstApp) {
    Title(R.string.prayer_title)
    val c by app.prayerPrefs.choices.collectAsStateWithLifecycle(null)
    c?.let { choices ->
        PlaceEditor(choices) { lat, lon, name -> app.scope.launch { app.prayerPrefs.setPlace(lat, lon, name) } }
        Text(stringResource(R.string.onboarding_prayer_text), style = MaterialTheme.typography.bodyMedium)
    }
}
