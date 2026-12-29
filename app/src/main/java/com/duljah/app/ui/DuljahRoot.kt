// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailDefaults
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.util.lerp
import androidx.compose.ui.graphics.Brush
import com.duljah.app.ui.amal.TabBar
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.duljah.app.DuljahApp
import com.duljah.app.MainActivity
import com.duljah.app.R
import com.duljah.app.data.ThemeMode
import com.duljah.app.ui.adhan.AdhanScreen
import com.duljah.app.ui.amal.AmalScreen
import com.duljah.app.ui.calendar.CalendarScreen
import com.duljah.app.ui.dua.DuaScreen
import com.duljah.app.ui.fasting.FastingScreen
import com.duljah.app.ui.lock.LockScreen
import com.duljah.app.ui.prayer.CompareScreen
import com.duljah.app.ui.prayer.PrayerScreen
import com.duljah.app.ui.prayer.PrayerSettingsScreen
import com.duljah.app.ui.progress.KhatmPlanScreen
import com.duljah.app.ui.progress.ProgressLinks
import com.duljah.app.ui.progress.ProgressScreen
import com.duljah.app.ui.qibla.QiblaScreen
import com.duljah.app.ui.quran.Opening
import com.duljah.app.ui.quran.QuranHistoryScreen
import com.duljah.app.ui.quran.QuranHomeScreen
import com.duljah.app.ui.quran.QuranSearchScreen
import com.duljah.app.ui.quran.ReaderScreen
import com.duljah.app.ui.ramadan.RamadanScreen
import com.duljah.app.ui.reminders.RemindersScreen
import com.duljah.app.ui.salah.SalahScreen
import com.duljah.app.ui.screens.AboutScreen
import com.duljah.app.ui.screens.BackupScreen
import com.duljah.app.ui.screens.LicencesScreen
import com.duljah.app.ui.screens.PrivacyScreen
import com.duljah.app.ui.screens.SettingsScreen
import com.duljah.app.ui.theme.Green
import com.duljah.app.ui.theme.snug
import com.duljah.app.ui.today.AmalCounter
import com.duljah.app.ui.today.MakeUpCounter
import com.duljah.app.ui.today.MoreScreen
import com.duljah.app.ui.today.TodayLinks
import com.duljah.app.ui.today.TodayScreen
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private enum class Tab(val route: String, @StringRes val label: Int, @DrawableRes val icon: Int, @DrawableRes val chosen: Int) {
    TODAY("today", R.string.tab_today, R.drawable.ic_today, R.drawable.ic_today_fill),
    QURAN("quran", R.string.tab_quran, R.drawable.ic_quran, R.drawable.ic_quran_fill),
    AMAL("amal", R.string.tab_amal, R.drawable.ic_amal, R.drawable.ic_amal_fill),
    PROGRESS("progress", R.string.tab_progress, R.drawable.ic_progress, R.drawable.ic_progress_fill),
}

private const val ROUTE_SETTINGS = "settings"
private const val ROUTE_ABOUT = "about"
private const val ROUTE_MORE = "more"
private const val ROUTE_READER = "reader"
private const val ROUTE_SEARCH = "quran_search"
private const val ROUTE_HISTORY = "quran_history"
private const val ROUTE_PRAYER = "prayer"
private const val ROUTE_PRAYER_SETTINGS = "prayer/settings"
private const val ROUTE_PRAYER_COMPARE = "prayer/compare"
private const val ROUTE_QIBLA = "qibla"
private const val ROUTE_REMINDERS = "reminders"
private const val ROUTE_LOCK = "lock"
private const val ROUTE_PLAN = "plan"
private const val ROUTE_COUNTER = "counter"
private const val ROUTE_SALAH = "salah"
private const val ROUTE_ADHAN = "adhan"
private const val ROUTE_DUAS = "duas"
private const val ROUTE_CALENDAR = "calendar"
private const val ROUTE_RAMADAN = "ramadan"
private const val ROUTE_FASTING = "fasting"
private const val ROUTE_MAKE_UP = "make_up"
private const val ROUTE_PRIVACY = "privacy"
private const val ROUTE_BACKUP = "backup"
private const val ROUTE_LICENCES = "licences"

@Composable
fun DuljahRoot(app: DuljahApp, themeMode: ThemeMode, open: String?, onOpened: () -> Unit) {
    val onboarded by app.settings.onboarded.collectAsStateWithLifecycle(null)
    // Whoever already used an earlier version does not need the first steps.
    val used by produceState<Boolean?>(null, onboarded) {
        value = onboarded == true || app.goals.activeDays.first().isNotEmpty() || app.goals.activeAmal.first().isNotEmpty()
    }
    when {
        onboarded == null || used == null -> Unit
        onboarded == true || used == true -> Main(app, themeMode, open, onOpened)
        else -> OnboardingScreen(app)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Main(app: DuljahApp, themeMode: ThemeMode, open: String?, onOpened: () -> Unit) {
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
            MainActivity.OPEN_RAMADAN -> nav.navigate(ROUTE_RAMADAN) { popUpTo(Tab.TODAY.route) }
            MainActivity.OPEN_PROGRESS -> nav.navigate(Tab.PROGRESS.route) { popUpTo(Tab.TODAY.route) { saveState = true }; launchSingleTop = true }
            MainActivity.OPEN_LOCK -> nav.navigate(ROUTE_LOCK) { popUpTo(Tab.TODAY.route) }
            else -> if (open != null && MainActivity.isCounter(open)) nav.navigate(open) { popUpTo(Tab.TODAY.route) }
        }
        if (open != null) onOpened()
    }
    fun isOpen(tab: Tab) = current?.hierarchy?.any { it.route == tab.route } == true
    fun go(tab: Tab) = nav.navigate(tab.route) {
        popUpTo(nav.graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
    val onTab = Tab.entries.any(::isOpen)
    val below = remember { mutableStateOf(0.dp) }
    // Tablets have the room beside the page; phones held in landscape lack height.
    val wide = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.width.toDp() } >= 600.dp

    // The large counter of the tab Amal takes the whole screen: the bar gives way to it.
    val bar = remember { TabBar { below.value } }
    val away = { if (isOpen(Tab.AMAL)) bar.away else 0f }

    Row {
        if (onTab && wide) TabRail(::isOpen, ::go, away)
        Scaffold(
            // The rail already keeps clear of a camera or a system bar at its edge.
            if (onTab && wide) Modifier.weight(1f).consumeWindowInsets(NavigationRailDefaults.windowInsets.only(WindowInsetsSides.Start)) else Modifier.weight(1f),
            bottomBar = {
                if (onTab && !wide) {
                    val edge = MaterialTheme.colorScheme.outlineVariant
                    // Lower than Material's bar, with the name close to its icon. Large letters make it higher.
                    Row(
                        Modifier.layout { m, c ->
                            val p = m.measure(c)
                            layout(p.width, p.height) { if (away() < 1f) p.placeWithLayer(0, 0) { translationY = away() * p.height } }
                        }.fillMaxWidth().background(MaterialTheme.colorScheme.background)
                            .drawBehind { drawLine(edge, Offset.Zero, Offset(size.width, 0f), 1.dp.toPx()) }
                            .windowInsetsPadding(NavigationBarDefaults.windowInsets).selectableGroup(),
                    ) {
                        Tab.entries.forEach { tab -> TabButton(tab, isOpen(tab), Modifier.weight(1f)) { go(tab) } }
                    }
                }
            },
        ) { padding ->
            // The tabs stay above the bar, also while they fade out and the bar is already gone. Each has a green top of its own,
            // and every other page looks after the edges of the screen itself.
            if (onTab) below.value = padding.calculateBottomPadding()
            val links = TodayLinks(
                read = { index -> nav.navigate("$ROUTE_READER/$index") },
                amal = { go(Tab.AMAL) },
                prayer = { nav.navigate(ROUTE_PRAYER) },
                salah = { nav.navigate(ROUTE_SALAH) },
                qibla = { nav.navigate(ROUTE_QIBLA) },
                lock = { nav.navigate(ROUTE_LOCK) },
                plan = { nav.navigate(ROUTE_PLAN) },
                counter = { id -> nav.navigate("$ROUTE_COUNTER/$id") },
                makeUp = { id -> nav.navigate("$ROUTE_MAKE_UP/$id") },
                settings = { nav.navigate(ROUTE_SETTINGS) },
                calendar = { nav.navigate(ROUTE_CALENDAR) },
                ramadan = { nav.navigate(ROUTE_RAMADAN) },
                quran = { go(Tab.QURAN) },
                search = { nav.navigate(ROUTE_SEARCH) },
                duas = { nav.navigate(ROUTE_DUAS) },
                fasting = { nav.navigate(ROUTE_FASTING) },
                reminders = { nav.navigate(ROUTE_REMINDERS) },
                adhan = { nav.navigate(ROUTE_ADHAN) },
                more = { nav.navigate(ROUTE_MORE) },
            )
            NavHost(
                nav, startDestination = Tab.TODAY.route,
                enterTransition = { fadeIn(tween(180)) }, exitTransition = { fadeOut(tween(120)) },
            ) {
                composable(Tab.TODAY.route) {
                    Box(Modifier.padding(bottom = below.value)) { TodayScreen(
                        app,
                        links,
                    ) }
                }
                composable(Tab.AMAL.route) {
                    AmalScreen(app, onDuas = { nav.navigate(ROUTE_DUAS) }, onSettings = { nav.navigate(ROUTE_SETTINGS) }, onPlace = { nav.navigate(ROUTE_PRAYER_SETTINGS) }, onCounter = { id -> nav.navigate("$ROUTE_COUNTER/$id") }, bar = bar)
                }
                composable(Tab.PROGRESS.route) {
                    Box(Modifier.padding(bottom = below.value)) {
                        ProgressScreen(
                            app,
                            ProgressLinks(
                                settings = { nav.navigate(ROUTE_SETTINGS) }, plan = { nav.navigate(ROUTE_PLAN) }, salah = { nav.navigate(ROUTE_SALAH) }, fasting = { nav.navigate(ROUTE_FASTING) },
                                calendar = { nav.navigate(ROUTE_CALENDAR) }, lock = { nav.navigate(ROUTE_LOCK) }, read = { index -> nav.navigate("$ROUTE_READER/$index") },
                            ),
                        )
                    }
                }
                val id = listOf(navArgument("id") { type = NavType.LongType })
                composable("$ROUTE_COUNTER/{id}", arguments = id) { AmalCounter(app, it.arguments?.getLong("id") ?: 0) { nav.popBackStack() } }
                composable("$ROUTE_MAKE_UP/{id}", arguments = id) { MakeUpCounter(app, it.arguments?.getLong("id") ?: 0) { nav.popBackStack() } }
                composable(ROUTE_MORE) { MoreScreen(links, onBack = { nav.popBackStack() }) }
                composable(ROUTE_PLAN) { KhatmPlanScreen(app, onBack = { nav.popBackStack() }) }
                val open = { o: Opening -> nav.navigate("$ROUTE_READER/${o.index}?side=${o.side}&ayah=${o.ayah}") }
                composable(ROUTE_DUAS) { DuaScreen(app, onBack = { nav.popBackStack() }, onOpen = open) }
                composable(ROUTE_SEARCH) { QuranSearchScreen(app.quran, app.readerPrefs, onBack = { nav.popBackStack() }, onOpen = open) }
                composable(ROUTE_HISTORY) { QuranHistoryScreen(app.quran, app.library, { nav.popBackStack() }, open) }
                composable(Tab.QURAN.route) {
                    Box(Modifier.padding(bottom = below.value)) {
                        QuranHomeScreen(app, { nav.navigate(ROUTE_SEARCH) }, { nav.navigate(ROUTE_SETTINGS) }, { nav.navigate(ROUTE_HISTORY) }, { go(Tab.PROGRESS) }, open)
                    }
                }
                composable(
                    "$ROUTE_READER/{index}?side={side}&ayah={ayah}",
                    arguments = listOf(navArgument("index") { type = NavType.IntType }) +
                        listOf("side", "ayah").map { navArgument(it) { type = NavType.BoolType; defaultValue = false } },
                ) { entry ->
                    ReaderScreen(
                        repo = app.quran,
                        prefs = app.readerPrefs,
                        library = app.library,
                        goals = app.goals,
                        start = entry.arguments.let { a -> Opening(a?.getInt("index") ?: 0, a?.getBoolean("side") == true, a?.getBoolean("ayah") == true) },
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
                        onBackup = { nav.navigate(ROUTE_BACKUP) },
                        onCalendar = { nav.navigate(ROUTE_CALENDAR) },
                        onAdhan = { nav.navigate(ROUTE_ADHAN) },
                    )
                }
                composable(ROUTE_PRAYER) { PrayerScreen(app, onBack = { nav.popBackStack() }, onSettings = { nav.navigate(ROUTE_PRAYER_SETTINGS) }, onQibla = { nav.navigate(ROUTE_QIBLA) }, onSalah = { nav.navigate(ROUTE_SALAH) }, onRamadan = { nav.navigate(ROUTE_RAMADAN) { popUpTo(ROUTE_RAMADAN) { inclusive = true } } }) }
                composable(ROUTE_SALAH) { SalahScreen(app, onBack = { nav.popBackStack() }) }
                // Each of the two leads to the other; going back and forth must not pile up pages.
                composable(ROUTE_CALENDAR) { CalendarScreen(app, onBack = { nav.popBackStack() }, onFasting = { nav.navigate(ROUTE_FASTING) { popUpTo(ROUTE_FASTING) { inclusive = true } } }) }
                composable(ROUTE_FASTING) { FastingScreen(app, onBack = { nav.popBackStack() }, onCalendar = { nav.navigate(ROUTE_CALENDAR) { popUpTo(ROUTE_CALENDAR) { inclusive = true } } }) }
                composable(ROUTE_PRAYER_SETTINGS) { PrayerSettingsScreen(app, onBack = { nav.popBackStack() }, onCompare = { nav.navigate(ROUTE_PRAYER_COMPARE) }) }
                composable(ROUTE_PRAYER_COMPARE) { CompareScreen(app, onBack = { nav.popBackStack() }) }
                composable(ROUTE_RAMADAN) {
                    RamadanScreen(
                        app, onBack = { nav.popBackStack() }, onPrayer = { nav.navigate(ROUTE_PRAYER) { popUpTo(ROUTE_PRAYER) { inclusive = true } } },
                        onCalendar = { nav.navigate(ROUTE_CALENDAR) { popUpTo(ROUTE_CALENDAR) { inclusive = true } } }, onFasting = { nav.navigate(ROUTE_FASTING) },
                        onReminders = { nav.navigate(ROUTE_REMINDERS) },
                    )
                }
                composable(ROUTE_QIBLA) { QiblaScreen(app, onBack = { nav.popBackStack() }) }
                composable(ROUTE_REMINDERS) {
                    RemindersScreen(app, onBack = { nav.popBackStack() }, onPrayer = { nav.navigate(ROUTE_PRAYER) }, onAdhan = { nav.navigate(ROUTE_ADHAN) })
                }
                composable(ROUTE_ADHAN) { AdhanScreen(app, onBack = { nav.popBackStack() }) }
                composable(ROUTE_LOCK) {
                    val scope = rememberCoroutineScope()
                    LockScreen(
                        app, onBack = { nav.popBackStack() }, onPrayer = { nav.navigate(ROUTE_PRAYER) }, onAmal = { go(Tab.AMAL) },
                        onRead = { scope.launch { nav.navigate("$ROUTE_READER/${app.readerPrefs.settings.first().lastIndex.coerceAtLeast(0)}") } },
                        onToday = { nav.popBackStack(Tab.TODAY.route, inclusive = false) }, onCounter = { nav.navigate(it) },
                    )
                }
                composable(ROUTE_ABOUT) {
                    AboutScreen(onBack = { nav.popBackStack() }, onPrivacy = { nav.navigate(ROUTE_PRIVACY) }, onLicences = { nav.navigate(ROUTE_LICENCES) })
                }
                composable(ROUTE_BACKUP) { BackupScreen(app, onBack = { nav.popBackStack() }, onPrivacy = { nav.navigate(ROUTE_PRIVACY) }) }
                composable(ROUTE_PRIVACY) { PrivacyScreen(onBack = { nav.popBackStack() }) }
                composable(ROUTE_LICENCES) { LicencesScreen(onBack = { nav.popBackStack() }) }
            }
        }
    }
}

@Composable
private fun TabRail(isOpen: (Tab) -> Boolean, go: (Tab) -> Unit, away: () -> Float) {
    val c = MaterialTheme.colorScheme
    val clock = WindowInsets.statusBars
    // Every tab has a dark top, and the phone's clock is white. It must not stand on the light rail.
    val edge = NavigationRailDefaults.windowInsets
    val top = Modifier.layout { m, c ->
        // Out of the way of the large counter, except where a camera or a system bar is.
        val p = m.measure(c)
        val stays = if (layoutDirection == LayoutDirection.Ltr) edge.getLeft(this, layoutDirection) else edge.getRight(this, layoutDirection)
        val w = lerp(p.width, stays.coerceAtMost(p.width), away())
        layout(w, p.height) { if (w > 0) p.placeRelativeWithLayer(w - p.width, 0) }
    }.drawWithContent {
        drawContent()
        drawRect(Green.TOP, size = Size(size.width, clock.getTop(this).toFloat()))
        if (away() > 0f) drawRect(Brush.verticalGradient(0f to Green.TOP, Green.MIDDLE_AT to Green.MIDDLE, 1f to Green.FOOT), alpha = away())
    }
    NavigationRail(top, containerColor = c.background) {
        Column(
            Modifier.fillMaxHeight().verticalScroll(rememberScrollState()), Arrangement.spacedBy(4.dp, Alignment.CenterVertically), Alignment.CenterHorizontally,
        ) {
            Tab.entries.forEach { tab ->
                NavigationRailItem(
                    isOpen(tab), { go(tab) }, icon = { TabIcon(tab, isOpen(tab)) }, label = { TabName(tab, isOpen(tab)) },
                    colors = NavigationRailItemDefaults.colors(selectedIconColor = c.primary, selectedTextColor = c.primary, indicatorColor = Color.Transparent),
                )
            }
        }
    }
}

// Colour, a filled icon and heavier letters: the open page is never shown by colour alone.
@Composable
private fun TabIcon(tab: Tab, selected: Boolean) = Icon(painterResource(if (selected) tab.chosen else tab.icon), contentDescription = null, Modifier.size(26.dp))

@Composable
private fun TabButton(tab: Tab, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val ink = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        modifier.clip(MaterialTheme.shapes.small).selectable(selected, role = Role.Tab, onClick = onClick).heightIn(min = 68.dp).padding(vertical = 4.dp),
        Arrangement.spacedBy(3.dp, Alignment.CenterVertically), Alignment.CenterHorizontally,
    ) {
        CompositionLocalProvider(LocalContentColor provides ink) {
            TabIcon(tab, selected)
            ProvideTextStyle(MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp).snug(16.sp)) { TabName(tab, selected) }
        }
    }
}

/** Grows with Android's letter size as far as four names fit beside each other; beyond that they would be cut. */
@Composable
private fun TabName(tab: Tab, selected: Boolean) {
    val d = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(d.density, d.fontScale.coerceAtMost(1.3f))) {
        Text(stringResource(tab.label), fontWeight = if (selected) FontWeight.SemiBold else null, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
