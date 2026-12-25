// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst

import android.app.Application
import app.deenfirst.adhan.AdhanLibrary
import app.deenfirst.content.Cities
import app.deenfirst.content.QuranRepository
import app.deenfirst.data.BackupRepository
import app.deenfirst.data.FastingRepository
import app.deenfirst.data.GoalRepository
import app.deenfirst.data.LockLog
import app.deenfirst.data.LockPrefs
import app.deenfirst.data.LockStatusSource
import app.deenfirst.data.PrayerPrefs
import app.deenfirst.data.QuranLibrary
import app.deenfirst.data.ReaderPrefs
import app.deenfirst.data.ReminderPrefs
import app.deenfirst.data.RuleChanges
import app.deenfirst.data.SalahRepository
import app.deenfirst.data.SettingsRepository
import app.deenfirst.data.db.UserDatabase
import app.deenfirst.domain.OpenPauses
import app.deenfirst.lock.LockController
import app.deenfirst.reminders.ReminderScheduler
import app.deenfirst.widget.TodayWidgetUpdater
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
    val library: QuranLibrary by lazy { QuranLibrary(this, db) }
    val salah: SalahRepository by lazy { SalahRepository(db) }
    val fasting: FastingRepository by lazy { FastingRepository(db) }
    val backup: BackupRepository by lazy { BackupRepository(this, db) }
    val prayerPrefs: PrayerPrefs by lazy { PrayerPrefs(this) }
    val reminderPrefs: ReminderPrefs by lazy { ReminderPrefs(this) }
    val lockPrefs: LockPrefs by lazy { LockPrefs(this) }
    val lockStatus: LockStatusSource by lazy { LockStatusSource(goals, quran, lockLog) }
    val lockLog: LockLog by lazy { LockLog(db, lockPrefs) }
    val openPauses = OpenPauses()
    val rules: RuleChanges by lazy { RuleChanges(lockPrefs, goals, quran, backup, ::dataReplaced) }
    val adhan: AdhanLibrary by lazy { AdhanLibrary(this) }
    val reminders: ReminderScheduler by lazy { ReminderScheduler(this) }

    val widget: TodayWidgetUpdater by lazy { TodayWidgetUpdater(this) }

    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        // Verify and load the Quran in the background right away, so the Quran tab opens instantly.
        scope.launch { runCatching { quran.load() } }
        scope.launch { runCatching { prayerPrefs.completePlace { lat, lon -> Cities.load(this@DeenFirstApp).placeAt(lat, lon) } } }
        // The calendar is a convenience: a failure here must never stop the app.
        scope.launch { runCatching { lockStatus.recordDays() } }
        scope.launch { runCatching { widget.follow() } }
    }

    /** After a rule change, a restore or "delete everything": alarms and the lock must follow. */
    suspend fun dataReplaced() {
        reminders.reschedule()
        LockController.sync(this)
    }
}
