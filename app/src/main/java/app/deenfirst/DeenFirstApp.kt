// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst

import android.app.Application
import app.deenfirst.data.SettingsRepository

/** Simple manual dependency container (no DI framework needed yet). */
class DeenFirstApp : Application() {
    val settings: SettingsRepository by lazy { SettingsRepository(this) }
}
