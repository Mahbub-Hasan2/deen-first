// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst

import android.app.Application
import app.deenfirst.content.QuranRepository
import app.deenfirst.data.GoalRepository
import app.deenfirst.data.ReaderPrefs
import app.deenfirst.data.SettingsRepository
import app.deenfirst.data.db.UserDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Simple manual dependency container (no DI framework needed yet). */
class DeenFirstApp : Application() {
    val settings: SettingsRepository by lazy { SettingsRepository(this) }
    val quran: QuranRepository by lazy { QuranRepository(this) }
    val readerPrefs: ReaderPrefs by lazy { ReaderPrefs(this) }
    val db: UserDatabase by lazy { UserDatabase.create(this) }
    val goals: GoalRepository by lazy { GoalRepository(this, db) }

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        // Verify and load the Quran in the background right away, so the Quran tab opens instantly.
        appScope.launch { runCatching { quran.load() } }
    }
}
