// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.deenfirst.data.ThemeMode
import app.deenfirst.ui.DeenFirstRoot
import app.deenfirst.ui.theme.DeenFirstTheme

// AppCompatActivity (not ComponentActivity) so per-app language works on Android 8–12.
class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val settings = (application as DeenFirstApp).settings
        setContent {
            val themeMode by settings.themeMode.collectAsStateWithLifecycle(initialValue = ThemeMode.SYSTEM)
            DeenFirstTheme(themeMode = themeMode) {
                DeenFirstRoot(app = application as DeenFirstApp, themeMode = themeMode)
            }
        }
    }
}
