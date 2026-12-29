// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect

/** Reads [value] again each time the screen comes back, e.g. after the user visited Android's settings. */
@Composable
fun <T> rememberOnResume(value: () -> T): T {
    var visit by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { visit++ }
    return remember(visit) { value() }
}
