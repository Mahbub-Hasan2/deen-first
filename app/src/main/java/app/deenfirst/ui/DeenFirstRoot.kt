// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import app.deenfirst.DeenFirstApp
import app.deenfirst.MainActivity
import app.deenfirst.R
import app.deenfirst.ui.quran.QuranHomeScreen
import app.deenfirst.ui.quran.ReaderScreen
import app.deenfirst.ui.today.TodayScreen
import app.deenfirst.ui.amal.AmalScreen
import androidx.navigation.NavType
import androidx.navigation.navArgument
import app.deenfirst.data.ThemeMode
import app.deenfirst.ui.lock.LockScreen
import app.deenfirst.ui.prayer.PrayerScreen
import app.deenfirst.ui.progress.ProgressScreen
import app.deenfirst.ui.reminders.RemindersScreen
import app.deenfirst.ui.screens.AboutScreen
import app.deenfirst.ui.screens.SettingsScreen
import kotlinx.coroutines.flow.first

private enum class Tab(val route: String, @StringRes val label: Int, @DrawableRes val icon: Int) {
    TODAY("today", R.string.tab_today, R.drawable.ic_today),
    QURAN("quran", R.string.tab_quran, R.drawable.ic_quran),
    AMAL("amal", R.string.tab_amal, R.drawable.ic_amal),
    PROGRESS("progress", R.string.tab_progress, R.drawable.ic_progress),
}

private const val ROUTE_SETTINGS = "settings"
private const val ROUTE_ABOUT = "about"
private const val ROUTE_READER = "reader"
private const val ROUTE_PRAYER = "prayer"
private const val ROUTE_REMINDERS = "reminders"
private const val ROUTE_LOCK = "lock"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeenFirstRoot(app: DeenFirstApp, themeMode: ThemeMode, open: String?, onOpened: () -> Unit) {
    val settings = app.settings
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val current = backStack?.destination
    LaunchedEffect(open) {
        when (open) {
            MainActivity.OPEN_TODAY -> nav.popBackStack(Tab.TODAY.route, inclusive = false)
            MainActivity.OPEN_READER -> {
                val last = app.readerPrefs.settings.first().lastIndex.coerceAtLeast(0)
                nav.navigate("$ROUTE_READER/$last") { popUpTo(Tab.TODAY.route) }
            }
            MainActivity.OPEN_PRAYER -> nav.navigate(ROUTE_PRAYER) { popUpTo(Tab.TODAY.route) }
            MainActivity.OPEN_LOCK -> nav.navigate(ROUTE_LOCK) { popUpTo(Tab.TODAY.route) }
        }
        if (open != null) onOpened()
    }
    val onTab = Tab.entries.any { tab -> current?.hierarchy?.any { it.route == tab.route } == true }

    Scaffold(
        topBar = {
            if (onTab) {
                TopAppBar(
                    title = { Text(stringResource(R.string.tagline)) },
                    actions = {
                        IconButton(onClick = { nav.navigate(ROUTE_SETTINGS) }) {
                            Icon(painterResource(R.drawable.ic_settings), contentDescription = stringResource(R.string.settings))
                        }
                    },
                )
            }
        },
        bottomBar = {
            if (onTab) {
                NavigationBar {
                    Tab.entries.forEach { tab ->
                        val selected = current?.hierarchy?.any { it.route == tab.route } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                nav.navigate(tab.route) {
                                    popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(painterResource(tab.icon), contentDescription = null) },
                            label = { Text(stringResource(tab.label)) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(nav, startDestination = Tab.TODAY.route, modifier = Modifier.padding(padding)) {
            composable(Tab.TODAY.route) {
                TodayScreen(
                    goals = app.goals,
                    quran = app.quran,
                    readerPrefs = app.readerPrefs,
                    onRead = { index -> nav.navigate("$ROUTE_READER/$index") },
                    onOpenAmal = { nav.navigate(Tab.AMAL.route) },
                    prayerPrefs = app.prayerPrefs,
                    onOpenPrayer = { nav.navigate(ROUTE_PRAYER) },
                )
            }
            composable(Tab.AMAL.route) { AmalScreen(app.goals) }
            composable(Tab.PROGRESS.route) {
                ProgressScreen(app.goals, app.quran, app.readerPrefs) { index -> nav.navigate("$ROUTE_READER/$index") }
            }
            composable(Tab.QURAN.route) {
                QuranHomeScreen(app.quran, app.readerPrefs) { index -> nav.navigate("$ROUTE_READER/$index") }
            }
            composable(
                "$ROUTE_READER/{index}",
                arguments = listOf(navArgument("index") { type = NavType.IntType }),
            ) { entry ->
                ReaderScreen(
                    repo = app.quran,
                    prefs = app.readerPrefs,
                    goals = app.goals,
                    startIndex = entry.arguments?.getInt("index") ?: 0,
                    onBack = { nav.popBackStack() },
                )
            }
            composable(ROUTE_SETTINGS) {
                SettingsScreen(
                    app = app,
                    settings = settings,
                    themeMode = themeMode,
                    onBack = { nav.popBackStack() },
                    onAbout = { nav.navigate(ROUTE_ABOUT) },
                    onLock = { nav.navigate(ROUTE_LOCK) },
                    onReminders = { nav.navigate(ROUTE_REMINDERS) },
                    onPrayer = { nav.navigate(ROUTE_PRAYER) },
                )
            }
            composable(ROUTE_PRAYER) { PrayerScreen(app, onBack = { nav.popBackStack() }) }
            composable(ROUTE_REMINDERS) {
                RemindersScreen(app, onBack = { nav.popBackStack() }, onPrayer = { nav.navigate(ROUTE_PRAYER) })
            }
            composable(ROUTE_LOCK) { LockScreen(app, onBack = { nav.popBackStack() }) }
            composable(ROUTE_ABOUT) { AboutScreen(onBack = { nav.popBackStack() }) }
        }
    }
}
