// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.lock

import android.app.AppOpsManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Process
import android.os.SystemClock
import android.provider.Settings
import androidx.core.content.ContextCompat
import app.deenfirst.DeenFirstApp
import app.deenfirst.domain.LockRules
import app.deenfirst.domain.LockSettings
import app.deenfirst.domain.LockStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** What the user has allowed. The lock needs either [reliable], or both [usage] and [overlay]. */
data class LockAccess(val usage: Boolean, val overlay: Boolean, val reliable: Boolean) {
    val works: Boolean get() = reliable || (usage && overlay)
}

object LockController {
    /** Only in the fdroid build (see src/fdroid); absent from the Google Play build. */
    private const val RELIABLE_SERVICE = "app.deenfirst.lock.LockAccessibilityService"

    fun reliableModeExists(context: Context): Boolean = runCatching {
        context.packageManager.getServiceInfo(ComponentName(context.packageName, RELIABLE_SERVICE), 0)
    }.isSuccess

    fun access(context: Context): LockAccess {
        val ops = context.getSystemService(AppOpsManager::class.java)
        @Suppress("DEPRECATION") // the replacement needs Android 10
        val usage = ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        val services = Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES).orEmpty()
        val mine = ComponentName(context.packageName, RELIABLE_SERVICE)
        return LockAccess(
            usage = usage == AppOpsManager.MODE_ALLOWED,
            overlay = Settings.canDrawOverlays(context),
            reliable = services.split(':').any { ComponentName.unflattenFromString(it) == mine },
        )
    }

    /** Starts or stops the monitor to match the user's settings and permissions. Safe to call at any time. */
    suspend fun sync(app: DeenFirstApp) {
        val s = app.lockPrefs.settings.first()
        val access = access(app)
        val intent = Intent(app, LockMonitorService::class.java)
        if (s.enabled && s.packages.isNotEmpty() && access.works && !access.reliable) {
            // Android may refuse a start from the background; opening the app starts it again.
            runCatching { ContextCompat.startForegroundService(app, intent) }
        } else {
            app.stopService(intent)
        }
    }
}

/** Shared by both ways of noticing the app in front. Looks only at its package name. */
class LockGuard(private val app: DeenFirstApp, scope: CoroutineScope) {
    @Volatile private var settings = LockSettings()
    @Volatile private var status: LockStatus? = null
    private var never = SafeApps.of(app)
    private var shownFor: String? = null
    private var shownAt = 0L

    init {
        scope.launch { app.lockPrefs.settings.collect { settings = it; never = SafeApps.of(app) } }
        scope.launch { app.lockStatus.today.collect { status = it } }
    }

    fun check(packageName: String) {
        if (!LockRules.waits(packageName, settings, status, System.currentTimeMillis(), never)) return
        val now = SystemClock.elapsedRealtime()
        if (shownFor == packageName && now - shownAt < 2_000) return // the screen is already on its way
        shownFor = packageName
        shownAt = now
        app.startActivity(GateActivity.intent(app, packageName))
    }
}
