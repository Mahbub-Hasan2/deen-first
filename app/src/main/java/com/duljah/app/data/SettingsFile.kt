// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app.data

import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStore

/** One file of settings. If a full disk or an empty battery left it unreadable, it starts empty; otherwise the app could never be opened again. */
internal fun settingsFile(name: String) = preferencesDataStore(name, ReplaceFileCorruptionHandler { emptyPreferences() })
