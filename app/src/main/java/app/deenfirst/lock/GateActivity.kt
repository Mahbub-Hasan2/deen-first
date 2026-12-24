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
import app.deenfirst.data.MakeUpChoice
import app.deenfirst.data.OpenReason
import app.deenfirst.data.ThemeMode
import app.deenfirst.domain.Hold
import app.deenfirst.ui.lock.GateScreen
import app.deenfirst.ui.theme.DeenFirstTheme
import kotlinx.coroutines.launch

/** The Deen First screen, shown before an app the user chose. */
class GateActivity : AppCompatActivity() {
    private var target by mutableStateOf("")
    private var hold by mutableStateOf(Hold.GOALS)
    private var reason by mutableStateOf<OpenReason?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        read(intent)
        onBackPressedDispatcher.addCallback(this) { goHome() }
        val app = application as DeenFirstApp
        setContent {
            val theme by app.settings.themeMode.collectAsStateWithLifecycle(ThemeMode.SYSTEM)
            DeenFirstTheme(theme) {
                GateScreen(
                    app = app,
                    appName = nameOf(target),
                    hold = hold,
                    reason = reason,
                    onReason = { reason = if (reason == it) null else it },
                    onRead = { open(MainActivity.OPEN_READER) },
                    onToday = { open(MainActivity.OPEN_TODAY) },
                    onContinue = ::continueToApp,
                    onOpenAnyway = { lifecycleScope.launch { if (app.lockLog.openAnyway(target)) continueToApp() } },
                    onEmergency = { makeUp -> lifecycleScope.launch { if (app.lockLog.emergency(makeUp)) continueToApp() } },
                    onHome = ::goHome,
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        read(intent)
    }

    private fun read(intent: Intent) {
        target = intent.getStringExtra(EXTRA_APP).orEmpty()
        hold = Hold.entries.find { it.name == intent.getStringExtra(EXTRA_HOLD) } ?: Hold.GOALS
        reason = null
    }

    private fun nameOf(app: String): String = runCatching {
        packageManager.getApplicationLabel(packageManager.getApplicationInfo(app, 0)).toString()
    }.getOrDefault("")

    /** The optional answer is kept once, however the user leaves the screen. */
    private fun leave() {
        val app = application as DeenFirstApp
        reason?.let { app.scope.launch { app.lockLog.saveReason(it) } }
        reason = null
        finish()
    }

    private fun open(place: String) {
        startActivity(MainActivity.intent(this, place))
        leave()
    }

    private fun continueToApp() {
        packageManager.getLaunchIntentForPackage(target)?.let { runCatching { startActivity(it) } }
        leave()
    }

    private fun goHome() {
        startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        leave()
    }

    companion object {
        private const val EXTRA_APP = "app"
        private const val EXTRA_HOLD = "hold"
        fun intent(context: Context, app: String, hold: Hold): Intent = Intent(context, GateActivity::class.java)
            .putExtra(EXTRA_APP, app)
            .putExtra(EXTRA_HOLD, hold.name)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
    }
}
