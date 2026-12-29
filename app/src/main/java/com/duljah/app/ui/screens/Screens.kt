// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app.ui.screens

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.duljah.app.R
import com.duljah.app.i18n.SupportedLanguages
import com.duljah.app.ui.components.BackButton
import com.duljah.app.ui.components.CardPage
import com.duljah.app.ui.theme.Space

/** A heading inside a group or a sheet. */
@Composable
fun SectionTitle(text: String) = Text(
    text, Modifier.padding(horizontal = Space.inside).padding(top = 16.dp, bottom = 4.dp).semantics { heading() },
    style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
)

/** Every page behind the four tabs: a way back, a title, and groups below each other. */
@Composable
fun SubScreen(title: String, onBack: () -> Unit, scroll: ScrollState = rememberScrollState(), actions: @Composable RowScope.() -> Unit = {}, content: @Composable ColumnScope.() -> Unit) =
    SubPage(title, onBack, scroll, actions, 64.dp, Space.edge, Space.between, content)

/** The settings and the pages behind them: the same, as cards on a quiet ground. */
@Composable
fun CardScreen(title: String, onBack: () -> Unit, between: Dp = 14.dp, actions: @Composable RowScope.() -> Unit = {}, content: @Composable ColumnScope.() -> Unit) =
    CardPage { SubPage(title, onBack, rememberScrollState(), actions, 50.dp, 14.dp, between, content) }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SubPage(title: String, onBack: () -> Unit, scroll: ScrollState, actions: @Composable RowScope.() -> Unit, head: Dp, edge: Dp, between: Dp, content: @Composable ColumnScope.() -> Unit) {
    Scaffold(
        topBar = { TopAppBar(title = { Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge) }, navigationIcon = { Box(Modifier.padding(start = Space.edge - edge)) { BackButton(onBack) } }, actions = actions, expandedHeight = head) },
    ) { padding ->
        Box(Modifier.padding(padding).consumeWindowInsets(padding).imePadding().fillMaxWidth().verticalScroll(scroll), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier.widthIn(max = Space.maxWidth).fillMaxWidth().padding(horizontal = edge).padding(top = if (edge == Space.edge) 4.dp else 0.dp, bottom = Space.between),
                verticalArrangement = Arrangement.spacedBy(between), content = content,
            )
        }
    }
}

/** Opens a page of Android's settings, or the general page where a phone lacks it. */
fun Context.openSettings(intent: Intent) {
    try { startActivity(intent) } catch (_: ActivityNotFoundException) {
        runCatching { startActivity(Intent(Settings.ACTION_SETTINGS)) }
    }
}

/** Every language under its own name, after the phone's language. */
@Composable
fun languageChoices(): List<Pair<String?, String>> =
    listOf<Pair<String?, String>>(null to stringResource(R.string.settings_language_system)) + SupportedLanguages.all.map { it.tag to it.nativeName }
