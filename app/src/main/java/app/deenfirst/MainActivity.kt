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
import app.deenfirst.ui.DeenFirstRoot
import app.deenfirst.ui.components.Opening
import app.deenfirst.ui.prayer.followPlace
import app.deenfirst.ui.theme.DeenFirstTheme
import kotlinx.coroutines.launch

// AppCompatActivity (not ComponentActivity) so per-app language works on Android 8–12.
class MainActivity : AppCompatActivity() {
    /** The door opens only when the user comes in by the app icon. */
    private var opening by mutableStateOf(false)

    /** Where a notification or the lock screen asked to go; cleared once shown. */
    private var open by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) {
            open = intent.getStringExtra(EXTRA_OPEN)
            opening = open == null
        }
        // The picture of the first moment (Android 8 to 11) has done its work.
        window.setBackgroundDrawableResource(R.color.window)
        val settings = (application as DeenFirstApp).settings
        setContent {
            val themeMode by settings.themeMode.collectAsStateWithLifecycle(initialValue = ThemeMode.SYSTEM)
            DeenFirstTheme(themeMode = themeMode) {
                DeenFirstRoot(app = application as DeenFirstApp, themeMode = themeMode, open = open, onOpened = { open = null })
                if (opening) {
                    val known by settings.onboarded.collectAsStateWithLifecycle(null)
                    Opening(ready = known != null) { opening = false }
                }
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
        app.scope.launch { app.rules.applyDue(); app.dataReplaced() }
        app.scope.launch { followPlace(app) }
        app.scope.launch { app.refreshUpdates() }
    }

    companion object {
        const val OPEN_TODAY = "today"
        const val OPEN_READER = "reader"
        const val OPEN_PRAYER = "prayer"
        const val OPEN_RAMADAN = "ramadan"
        const val OPEN_LOCK = "lock"
        const val OPEN_PROGRESS = "progress"
        private const val COUNTER = "counter/"
        private const val MAKE_UP = "make_up/"
        private const val EXTRA_OPEN = "open"

        /** The counter of an Amal, or of a commitment made for an emergency unlock. */
        fun counterOf(id: Long): String = COUNTER + id
        fun makeUpOf(id: Long): String = MAKE_UP + id
        fun isCounter(open: String): Boolean = listOf(COUNTER, MAKE_UP).any { open.startsWith(it) && open.removePrefix(it).toLongOrNull() != null }

        fun intent(context: Context, open: String): Intent = Intent(context, MainActivity::class.java)
            .putExtra(EXTRA_OPEN, open)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
    }
}
