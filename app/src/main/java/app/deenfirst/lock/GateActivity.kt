// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.lock

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.addCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import app.deenfirst.DeenFirstApp
import app.deenfirst.MainActivity
import app.deenfirst.data.ThemeMode
import app.deenfirst.ui.lock.GateScreen
import app.deenfirst.ui.theme.DeenFirstTheme
import kotlinx.coroutines.launch

/** The Deen First screen, shown before an app the user chose. */
class GateActivity : AppCompatActivity() {
    private var target by mutableStateOf("")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        target = intent.getStringExtra(EXTRA_APP).orEmpty()
        onBackPressedDispatcher.addCallback(this) { goHome() }
        val app = application as DeenFirstApp
        setContent {
            val theme by app.settings.themeMode.collectAsStateWithLifecycle(ThemeMode.SYSTEM)
            val status by app.lockStatus.today.collectAsStateWithLifecycle(null)
            DeenFirstTheme(theme) {
                GateScreen(
                    appName = nameOf(target),
                    status = status,
                    onRead = { open(MainActivity.OPEN_READER) },
                    onAmal = { open(MainActivity.OPEN_TODAY) },
                    onContinue = ::continueToApp,
                    onHome = ::goHome,
                    onEmergency = { lifecycleScope.launch { app.lockPrefs.startEmergency(); continueToApp() } },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        target = intent.getStringExtra(EXTRA_APP).orEmpty()
    }

    private fun nameOf(app: String): String = runCatching {
        packageManager.getApplicationLabel(packageManager.getApplicationInfo(app, 0)).toString()
    }.getOrDefault("")

    private fun open(place: String) {
        startActivity(MainActivity.intent(this, place))
        finish()
    }

    private fun continueToApp() {
        packageManager.getLaunchIntentForPackage(target)?.let { runCatching { startActivity(it) } }
        finish()
    }

    private fun goHome() {
        startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        finish()
    }

    companion object {
        private const val EXTRA_APP = "app"
        fun intent(context: Context, app: String): Intent = Intent(context, GateActivity::class.java)
            .putExtra(EXTRA_APP, app)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
    }
}
