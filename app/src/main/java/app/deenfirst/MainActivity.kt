// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.deenfirst.data.ThemeMode
import app.deenfirst.lock.LockController
import app.deenfirst.ui.DeenFirstRoot
import app.deenfirst.ui.theme.DeenFirstTheme
import kotlinx.coroutines.launch

// AppCompatActivity (not ComponentActivity) so per-app language works on Android 8–12.
class MainActivity : AppCompatActivity() {
    /** Where a notification or the lock screen asked to go; cleared once shown. */
    private var open by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) open = intent.getStringExtra(EXTRA_OPEN)
        val settings = (application as DeenFirstApp).settings
        setContent {
            val themeMode by settings.themeMode.collectAsStateWithLifecycle(initialValue = ThemeMode.SYSTEM)
            DeenFirstTheme(themeMode = themeMode) {
                DeenFirstRoot(app = application as DeenFirstApp, themeMode = themeMode, open = open, onOpened = { open = null })
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        open = intent.getStringExtra(EXTRA_OPEN)
    }

    override fun onResume() {
        super.onResume()
        // Alarms and the lock monitor can be lost, for example after "Force stop".
        val app = application as DeenFirstApp
        app.scope.launch { app.reminders.reschedule(); LockController.sync(app) }
    }

    companion object {
        const val OPEN_TODAY = "today"
        const val OPEN_READER = "reader"
        const val OPEN_PRAYER = "prayer"
        const val OPEN_LOCK = "lock"
        private const val EXTRA_OPEN = "open"

        fun intent(context: Context, open: String): Intent = Intent(context, MainActivity::class.java)
            .putExtra(EXTRA_OPEN, open)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
    }
}
