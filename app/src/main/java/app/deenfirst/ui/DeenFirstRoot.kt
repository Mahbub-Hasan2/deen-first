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
import app.deenfirst.R
import app.deenfirst.ui.quran.QuranHomeScreen
import app.deenfirst.ui.quran.ReaderScreen
import app.deenfirst.ui.today.TodayScreen
import app.deenfirst.ui.amal.AmalScreen
import androidx.navigation.NavType
import androidx.navigation.navArgument
import app.deenfirst.data.ThemeMode
import app.deenfirst.ui.screens.AboutScreen
import app.deenfirst.ui.screens.PlaceholderScreen
import app.deenfirst.ui.screens.SettingsScreen

private enum class Tab(val route: String, @StringRes val label: Int, @DrawableRes val icon: Int, @StringRes val placeholder: Int) {
    TODAY("today", R.string.tab_today, R.drawable.ic_today, R.string.today_placeholder),
    QURAN("quran", R.string.tab_quran, R.drawable.ic_quran, R.string.quran_placeholder),
    AMAL("amal", R.string.tab_amal, R.drawable.ic_amal, R.string.amal_placeholder),
    PROGRESS("progress", R.string.tab_progress, R.drawable.ic_progress, R.string.progress_placeholder),
}

private const val ROUTE_SETTINGS = "settings"
private const val ROUTE_ABOUT = "about"
private const val ROUTE_READER = "reader"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeenFirstRoot(app: DeenFirstApp, themeMode: ThemeMode) {
    val settings = app.settings
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val current = backStack?.destination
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
                )
            }
            composable(Tab.AMAL.route) { AmalScreen(app.goals) }
            composable(Tab.PROGRESS.route) { PlaceholderScreen(stringResource(Tab.PROGRESS.placeholder)) }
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
                    settings = settings,
                    themeMode = themeMode,
                    onBack = { nav.popBackStack() },
                    onAbout = { nav.navigate(ROUTE_ABOUT) },
                )
            }
            composable(ROUTE_ABOUT) { AboutScreen(onBack = { nav.popBackStack() }) }
        }
    }
}
