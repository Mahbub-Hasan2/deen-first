// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.deenfirst.DeenFirstApp
import app.deenfirst.R
import app.deenfirst.data.Change
import app.deenfirst.data.PrayerChoices
import app.deenfirst.data.db.AmalEntity
import app.deenfirst.data.db.AmalKind
import app.deenfirst.domain.GoalUnit
import app.deenfirst.domain.KhatmPlan
import app.deenfirst.domain.KhatmPlanMath
import app.deenfirst.domain.PlanUnit
import app.deenfirst.domain.Prayer
import app.deenfirst.domain.PrayerTimes
import app.deenfirst.domain.QuranGoal
import app.deenfirst.i18n.SupportedLanguages
import app.deenfirst.ui.amal.suggestions
import app.deenfirst.ui.components.Bar
import app.deenfirst.ui.components.DeepPanel
import app.deenfirst.ui.components.FocusDoor
import app.deenfirst.ui.components.MainButton
import app.deenfirst.ui.components.Note
import app.deenfirst.ui.components.Pills
import app.deenfirst.ui.components.QuietButton
import app.deenfirst.ui.components.TickLine
import app.deenfirst.ui.components.outset
import app.deenfirst.ui.components.starPattern
import app.deenfirst.ui.prayer.PlaceEditor
import app.deenfirst.ui.prayer.nameOf
import app.deenfirst.ui.quran.localNumber
import app.deenfirst.ui.quran.placeName
import app.deenfirst.ui.theme.Palette
import app.deenfirst.ui.theme.Space
import app.deenfirst.ui.theme.snug
import java.time.LocalDate
import kotlinx.coroutines.launch

private const val STEPS = 4

/** What the user picked for the Quran: pages a day, or a Khatm in so many days. */
private data class QuranChoice(val pages: Int = 0, val khatmDays: Int = 0)

private val choices = listOf(QuranChoice(pages = 1), QuranChoice(pages = 2), QuranChoice(pages = 5), QuranChoice(khatmDays = 60), QuranChoice(khatmDays = 30))

/** The first minute: four short steps, every one of them can be skipped (PRD 5). */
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
        Column(Modifier.safeDrawingPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
            val said = stringResource(R.string.onboarding_step, localNumber(step + 1), localNumber(STEPS))
            Row(
                Modifier.widthIn(max = Space.maxWidth).fillMaxWidth().padding(horizontal = 24.dp).padding(top = 16.dp).clearAndSetSemantics { contentDescription = said },
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) { repeat(STEPS) { i -> Bar(if (i <= step) 1f else 0f, Modifier.weight(1f), height = 5.dp) } }
            val scroll = rememberScrollState()
            LaunchedEffect(step) { scroll.scrollTo(0) }
            Column(Modifier.weight(1f).widthIn(max = Space.maxWidth).fillMaxWidth().imePadding().verticalScroll(scroll).padding(horizontal = 24.dp).padding(top = 20.dp, bottom = 12.dp)) {
                when (step) {
                    0 -> Welcome()
                    1 -> {
                        Title(R.string.onboarding_quran, R.string.onboarding_change_later)
                        Column(Modifier.selectableGroup(), Arrangement.spacedBy(10.dp)) {
                            choices.forEachIndexed { i, c ->
                                val label = if (c.pages > 0) stringResource(R.string.onboarding_pages, localNumber(c.pages))
                                else stringResource(R.string.onboarding_khatm, localNumber(c.khatmDays))
                                ChoiceBox(label, null, quran == i, Modifier.selectable(quran == i, role = Role.RadioButton) { quran = i }) { ChoiceMark(quran == i) }
                            }
                        }
                    }
                    2 -> {
                        Title(R.string.onboarding_amal, R.string.onboarding_amal_text)
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            names.forEachIndexed { i, name ->
                                val on = amal shr i and 1 == 1
                                val s = suggestions[i]
                                ChoiceBox(
                                    name, if (s.kind == AmalKind.COUNTER) stringResource(R.string.amal_per_day, localNumber(s.target)) else null, on,
                                    Modifier.toggleable(on, role = Role.Checkbox) { amal = amal xor (1 shl i) },
                                ) { Tick(on) }
                            }
                        }
                    }
                    else -> PrayerStep(app)
                }
            }
            FlowRow(
                Modifier.widthIn(max = Space.maxWidth).fillMaxWidth().padding(start = 16.dp, end = 24.dp, top = 12.dp, bottom = 16.dp), Arrangement.SpaceBetween, itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                if (step > 0) QuietButton(stringResource(R.string.onboarding_previous), { step-- })
                else QuietButton(stringResource(R.string.skip), { app.scope.launch { app.settings.setOnboarded() } })
                MainButton(stringResource(if (step < STEPS - 1) R.string.next else R.string.onboarding_start), { if (step < STEPS - 1) step++ else finish() }, Modifier.widthIn(min = 140.dp))
            }
        }
    }
}

@Composable
private fun Title(text: Int, more: Int) {
    Text(stringResource(text), Modifier.padding(bottom = 6.dp).semantics { heading() }, style = MaterialTheme.typography.headlineLarge.snug(39.sp))
    Text(stringResource(more), Modifier.padding(bottom = 24.dp), style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp).snug(), color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun Welcome() {
    val shown = SupportedLanguages.current() ?: LocalConfiguration.current.locales[0].language
    val names = SupportedLanguages.all.sortedBy { listOf("bn", "en", "ar").indexOf(it.tag) }.map { it.tag to it.nativeName }
    Pills(names, shown, Modifier.outset(Space.inside)) { SupportedLanguages.apply(it) }
    Box(Modifier.fillMaxWidth().padding(top = 28.dp, bottom = 22.dp), Alignment.Center) {
        FocusDoor(0.53f, Modifier.size(150.dp, 196.dp), 4.dp, onDeep = false)
    }
    Text(stringResource(R.string.tagline), Modifier.padding(bottom = 12.dp).semantics { heading() }, style = MaterialTheme.typography.headlineLarge.snug(39.sp))
    listOf(R.string.onboarding_promise_order, R.string.onboarding_promise_free, R.string.onboarding_promise_private, R.string.onboarding_promise_kind).forEach { TickLine(stringResource(it)) }
}

/** One choice in a box of its own; what is chosen stands on the tonal ground. */
@Composable
private fun ChoiceBox(name: String, text: String?, on: Boolean, act: Modifier, mark: @Composable () -> Unit) {
    val c = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(20.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape).then(if (on) Modifier.background(c.surfaceContainerLow) else Modifier).border(2.dp, if (on) c.primary else c.surfaceContainerHighest, shape)
            .then(act).heightIn(min = 62.dp).padding(horizontal = 18.dp, vertical = 10.dp),
        Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium).snug())
            if (text != null) Text(text, style = MaterialTheme.typography.bodySmall.snug(), color = c.onSurfaceVariant)
        }
        mark()
    }
}

@Composable
private fun Tick(on: Boolean) {
    val c = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(7.dp)
    Box(Modifier.size(24.dp).then(if (on) Modifier.background(c.primary, shape) else Modifier.border(2.dp, c.outline, shape)), Alignment.Center) {
        if (on) Icon(painterResource(R.drawable.ic_check), null, Modifier.size(18.dp), tint = c.onPrimary)
    }
}

@Composable
private fun PrayerStep(app: DeenFirstApp) {
    Title(R.string.prayer_title, R.string.prayer_place_needed)
    val saved by app.prayerPrefs.choices.collectAsStateWithLifecycle(null)
    val c = saved ?: return
    // The parts of the editor bring the space of a group with them.
    Column(Modifier.outset(Space.inside)) {
        PlaceEditor(c, found = { PlacePanel(c) }) { app.scope.launch { app.prayerPrefs.setPlace(it) } }
        Note(stringResource(R.string.onboarding_prayer_text))
    }
}

/** The chosen place with the times of today, to be compared with the mosque at once. */
@Composable
private fun PlacePanel(c: PrayerChoices) {
    val times = c.toSettings()?.let { s -> remember(s) { PrayerTimes.on(LocalDate.now(c.zone), s) } } ?: return
    DeepPanel(Modifier.padding(horizontal = Space.inside, vertical = 14.dp)) {
        Column(Modifier.starPattern(Palette.Mint.copy(alpha = 0.22f)).padding(20.dp)) {
            c.placeName?.let { Row(verticalAlignment = Alignment.CenterVertically) {
                Text(it, Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall.copy(fontSize = 24.sp).snug())
                Icon(painterResource(R.drawable.ic_check), null, Modifier.size(26.dp), tint = Palette.Glow)
            } }
            Text(stringResource(R.string.onboarding_times), style = MaterialTheme.typography.bodySmall)
            FlowRow(Modifier.fillMaxWidth().padding(top = 16.dp), Arrangement.SpaceBetween, Arrangement.spacedBy(8.dp)) {
                times.filterKeys { it != Prayer.SUNRISE }.forEach { (p, at) ->
                    Column(Modifier.semantics(mergeDescendants = true) {}.padding(end = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(stringResource(nameOf(p)), style = MaterialTheme.typography.bodySmall.snug(), color = Palette.OnDeep)
                        Text(shortTime(at.atZone(c.zone).toLocalTime()), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold).snug())
                    }
                }
            }
        }
    }
}
