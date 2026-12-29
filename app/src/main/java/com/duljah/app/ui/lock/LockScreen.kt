// SPDX-License-Identifier: GPL-3.0-or-later
// Deen Focus (PRD 4): which of its pages is on show. The rules are in domain/LockRules, the changes in data/RuleChanges.
package com.duljah.app.ui.lock

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.duljah.app.DuljahApp
import com.duljah.app.R
import com.duljah.app.data.Change
import com.duljah.app.domain.FocusPage
import com.duljah.app.domain.FocusState
import com.duljah.app.domain.FocusStep
import com.duljah.app.domain.FocusSteps
import com.duljah.app.domain.Hold
import com.duljah.app.lock.LockController
import com.duljah.app.ui.PendingCard
import com.duljah.app.ui.rememberOnResume
import com.duljah.app.ui.rememberRuleChange
import com.duljah.app.ui.screens.CardScreen

/** A page opened from the one that belongs to the present state. */
private enum class Sub { GOALS, APPS, ACCESS, READY, RULES }

@Composable
fun LockScreen(app: DuljahApp, onBack: () -> Unit, onPrayer: () -> Unit, onAmal: () -> Unit, onRead: () -> Unit, onToday: () -> Unit, onCounter: (String) -> Unit) {
    val context = LocalContext.current
    val settings by app.lockPrefs.settings.collectAsStateWithLifecycle(null)
    val status by app.lockStatus.today.collectAsStateWithLifecycle(null)
    val access = rememberOnResume { LockController.access(context) }
    val prayer by app.prayerPrefs.choices.collectAsStateWithLifecycle(null)
    val choices = rememberGoalChoices(app)
    val first = rememberFirstGoals(app, status).orEmpty()
    val apps = rememberApps()
    val change = rememberRuleChange(app)
    var sub by rememberSaveable { mutableStateOf<Sub?>(null) }
    // In the three steps "back" goes to the step before; from a page opened to change something it goes to where it was opened.
    var setup by rememberSaveable { mutableStateOf(false) }
    var preview by rememberSaveable { mutableStateOf<Hold?>(null) }
    LaunchedEffect(access, settings) { LockController.sync(app) }

    val s = settings
    if (s == null || choices == null) return CardScreen(stringResource(R.string.focus_name), onBack) {}
    val start = FocusSteps.start(s, choices.any, access.works)
    val chosen = apps.orEmpty().filter { it.packageName in s.packages }
    val pending = @Composable { PendingCard(app) }
    fun step(to: Sub) { setup = true; sub = to }
    fun open(to: Sub?) { setup = false; sub = to }
    fun leaveSetup() { if (start == FocusPage.INTRO) open(null) else onBack() }

    // Begun before and not finished: the first missing step, and from there on as the first time, also when it is done meanwhile.
    LaunchedEffect(start) {
        if (sub == null) when (start) { FocusPage.GOALS -> step(Sub.GOALS); FocusPage.ACCESS -> step(Sub.ACCESS); else -> Unit }
    }

    val goals = @Composable { step: Int?, back: () -> Unit, next: () -> Unit -> GoalsPage(choices, status, step, change, back, onAmal, next) }
    val finish = { change(Change.lock(true)); step(Sub.READY) }
    BackHandler(sub != null) {
        when {
            !setup || sub == Sub.READY -> open(null)
            sub == Sub.ACCESS -> step(Sub.APPS)
            sub == Sub.APPS -> step(Sub.GOALS)
            else -> leaveSetup()
        }
    }
    when (sub) {
        Sub.GOALS -> if (setup) goals(1, ::leaveSetup) { step(Sub.APPS) } else goals(null, { open(null) }) { open(null) }
        Sub.APPS -> if (setup) AppsPage(apps, s, 2, change, { step(Sub.GOALS) }) { step(Sub.ACCESS) } else AppsPage(apps, s, null, change, { open(null) }) { open(null) }
        Sub.ACCESS -> if (setup) AllowPage(access, 3, { step(Sub.APPS) }, finish) else AllowPage(access, null, { open(null) }) { open(null) }
        Sub.READY -> ReadyPage(s, choices, status?.items?.any { it.shared != null } == true, chosen, onTry = { a ->
            open(null)
            context.packageManager.getLaunchIntentForPackage(a.packageName)?.let { runCatching { context.startActivity(it) } }
        }, onClose = { open(null) })
        Sub.RULES -> RulesPage(
            s, chosen, access.usage, needsPlace = prayer != null && prayer?.toSettings() == null, change, { open(null) }, onPrayer, { preview = Hold.PAUSE }, pending,
        )
        null -> when (start) {
            FocusPage.INTRO -> IntroPage(onBack, { step(Sub.GOALS) }, { preview = Hold.GOALS }, pending)
            FocusPage.GOALS, FocusPage.ACCESS -> Unit
            FocusPage.FIX -> FixPage(s, choices, access, chosen, onBack, { missing ->
                open(when (missing) { FocusStep.GOALS -> Sub.GOALS; FocusStep.APPS -> Sub.APPS; FocusStep.ACCESS -> Sub.ACCESS })
            }) {
                Box(Modifier.padding(top = 12.dp)) { pending() }
                MainSwitch(s.enabled) { change(Change.lock(it)) }
            }
            FocusPage.HOME -> HomePage(
                s, FocusState.of(s, access.works, status), status, first, nextPart(app, status), namesOf(choices), chosen, change, onBack,
                HomeLinks({ open(Sub.GOALS) }, { open(Sub.APPS) }, { open(Sub.RULES) }, { open(Sub.ACCESS) }, { place ->
                    when (place.kind) {
                        PlaceKind.READ -> onRead()
                        PlaceKind.COUNT -> place.route?.let(onCounter)
                        PlaceKind.TODAY -> onToday()
                    }
                }, { preview = Hold.GOALS }),
                pending,
            )
        }
    }
    preview?.let { hold -> GatePreview(app, chosen.firstOrNull(), hold) { preview = null } }
}
