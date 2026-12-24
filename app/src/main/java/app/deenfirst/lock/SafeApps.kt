// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.lock

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.graphics.drawable.Drawable
import android.net.Uri
import android.provider.Settings
import android.provider.Telephony
import android.telecom.TelecomManager

data class InstalledApp(val packageName: String, val label: String, val icon: Drawable)

/** Phone, SMS, Settings, launcher and emergency apps can never be held back (C10). */
object SafeApps {
    private val always = setOf(
        "android", "com.android.systemui", "com.android.settings",
        "com.android.phone", "com.android.server.telecom", "com.android.emergency",
        "com.google.android.apps.safetyhub", "com.android.stk",
        "com.android.dialer", "com.google.android.dialer", "com.samsung.android.dialer",
        "com.android.incallui", "com.samsung.android.incallui", "com.android.contacts", "com.samsung.android.app.contacts",
        "com.android.mms", "com.android.messaging", "com.google.android.apps.messaging", "com.samsung.android.messaging",
        "com.android.permissioncontroller", "com.google.android.permissioncontroller",
        "com.android.packageinstaller", "com.google.android.packageinstaller",
    )

    fun of(context: Context): Set<String> {
        val pm = context.packageManager
        fun handlers(intent: Intent) = pm.queryIntentActivities(intent, 0).map { it.activityInfo }
        return buildSet {
            addAll(always)
            add(context.packageName)
            handlers(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)).forEach { add(it.packageName) }
            handlers(Intent(Settings.ACTION_SETTINGS)).forEach { add(it.packageName) }
            // The phone's own dialer and SMS apps, plus whichever ones the user chose as default.
            (handlers(Intent(Intent.ACTION_DIAL)) + handlers(Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:"))))
                .filter { it.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM != 0 }
                .forEach { add(it.packageName) }
            context.getSystemService(TelecomManager::class.java)?.defaultDialerPackage?.let(::add)
            Telephony.Sms.getDefaultSmsPackage(context)?.let(::add)
        }
    }

    /** Apps with a launcher icon that the user may choose for the lock, in alphabetical order. */
    fun choosable(context: Context): List<InstalledApp> {
        val pm = context.packageManager
        val safe = of(context)
        return pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
            .map { it.activityInfo.applicationInfo }
            .distinctBy { it.packageName }
            .filter { it.packageName !in safe }
            .map { InstalledApp(it.packageName, pm.getApplicationLabel(it).toString(), pm.getApplicationIcon(it)) }
            .sortedWith(compareBy(java.text.Collator.getInstance()) { it.label })
    }
}
