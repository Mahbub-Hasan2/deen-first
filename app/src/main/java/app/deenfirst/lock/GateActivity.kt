// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.lock

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.addCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import app.deenfirst.DeenFirstApp
import app.deenfirst.MainActivity
import app.deenfirst.data.OpenReason
import app.deenfirst.domain.Hold
import app.deenfirst.ui.lock.GateScreen
import app.deenfirst.ui.theme.GateTheme
import kotlinx.coroutines.launch

/** The Deen First screen, shown before an app the user chose. */
class GateActivity : AppCompatActivity() {
    private var target by mutableStateOf("")
    private var hold by mutableStateOf(Hold.GOALS)
    /** Counts the times the screen came up, so that every wait starts from the beginning. */
    private var shown by mutableIntStateOf(0)
    private var reason by mutableStateOf<OpenReason?>(null)
    private var icon by mutableStateOf<ImageBitmap?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        read(intent)
        onBackPressedDispatcher.addCallback(this) { goHome() }
        val app = application as DeenFirstApp
        setContent {
            GateTheme {
                key(shown) {
                    GateScreen(
                        app = app,
                        appName = nameOf(target),
                        icon = icon,
                        hold = hold,
                        reason = reason,
                        onReason = { reason = if (reason == it) null else it },
                        onRead = { open(MainActivity.OPEN_READER) },
                        onToday = { open(MainActivity.OPEN_TODAY) },
                        onCounter = ::open,
                        onContinue = ::continueToApp,
                        onOpenAnyway = { lifecycleScope.launch { if (app.lockLog.openAnyway(target)) continueToApp() } },
                        onEmergency = { makeUp -> lifecycleScope.launch { if (app.lockLog.emergency(makeUp)) continueToApp() } },
                        onHome = ::goHome,
                    )
                }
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
        icon = runCatching { packageManager.getApplicationIcon(target).toBitmap(ICON, ICON).asImageBitmap() }.getOrNull()
        shown++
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
        // Whoever has just decided here is not asked a second time.
        (application as DeenFirstApp).openPauses.used(target, SystemClock.elapsedRealtime())
        packageManager.getLaunchIntentForPackage(target)?.let { runCatching { startActivity(it) } }
        leave()
    }

    private fun goHome() {
        startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        leave()
    }

    companion object {
        private const val ICON = 200
        private const val EXTRA_APP = "app"
        private const val EXTRA_HOLD = "hold"
        fun intent(context: Context, app: String, hold: Hold): Intent = Intent(context, GateActivity::class.java)
            .putExtra(EXTRA_APP, app)
            .putExtra(EXTRA_HOLD, hold.name)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
    }
}
