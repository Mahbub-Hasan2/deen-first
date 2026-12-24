// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.lock

import android.accessibilityservice.AccessibilityService
import android.os.PowerManager
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import app.deenfirst.DeenFirstApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Optional reliable mode. It is told which app is in front and reads only the package name;
 * its configuration does not allow it to see what is on the screen.
 */
class LockAccessibilityService : AccessibilityService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var guard: LockGuard? = null
    private var front: String? = null

    override fun onServiceConnected() {
        val app = application as DeenFirstApp
        val g = LockGuard(app, scope)
        guard = g
        val power = getSystemService(PowerManager::class.java)
        scope.launch { LockController.sync(app) } // the standard monitor is not needed now
        scope.launch {
            // Notices the end of an emergency unlock, or midnight, while an app stays open.
            while (true) { delay(5_000); if (power.isInteractive) front?.let(g::check) }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val name = event.packageName?.toString() ?: return
        // The keyboard and system panels appear over an app without replacing it.
        val keyboard = Settings.Secure.getString(contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)?.substringBefore('/')
        if (name == keyboard || name == "com.android.systemui" || name == "android") return
        front = name
        guard?.check(name)
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        scope.cancel()
        // Turned off in Android's settings: the standard monitor takes over, or the user is told that the lock is off.
        (application as DeenFirstApp).run { this.scope.launch { delay(1_000); LockController.sync(this@run) } }
        super.onDestroy()
    }
}
