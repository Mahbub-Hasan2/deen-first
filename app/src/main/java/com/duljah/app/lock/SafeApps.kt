// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app.lock

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.graphics.drawable.Drawable
import android.net.Uri
import android.provider.AlarmClock
import android.provider.MediaStore
import android.provider.Settings
import android.provider.Telephony
import android.telecom.TelecomManager

/** [messaging]: people reach the user through it, so choosing it shows a warning first (PRD 4.6). */
data class InstalledApp(val packageName: String, val label: String, val icon: Drawable, val messaging: Boolean)

/** Phone, SMS, Settings, launcher, camera, clock and emergency apps can never be held back (C10). */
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

    private val messaging = setOf(
        "com.whatsapp", "com.whatsapp.w4b", "com.facebook.orca", "com.facebook.mlite", "org.telegram.messenger", "org.telegram.messenger.web",
        "org.thunderdog.challegram", "org.thoughtcrime.securesms", "com.imo.android.imoim", "com.imo.android.imoimbeta", "com.viber.voip",
        "com.skype.raider", "com.tencent.mm", "jp.naver.line.android", "com.google.android.apps.tachyon", "com.google.android.talk",
        "com.google.android.apps.dynamite", "com.discord", "com.Slack", "com.microsoft.teams", "im.vector.app", "ch.threema.app",
        "com.bsb.hike", "com.kakao.talk", "com.zing.zalo", "com.botim.app", "im.thebot.messenger", "org.briarproject.briar.android",
        "eu.siacs.conversations", "network.loki.messenger", "com.wire",
    )

    fun of(context: Context): Set<String> {
        val pm = context.packageManager
        fun handlers(intent: Intent) = pm.queryIntentActivities(intent, 0).map { it.activityInfo }
        return buildSet {
            addAll(always)
            add(context.packageName)
            handlers(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)).forEach { add(it.packageName) }
            handlers(Intent(Settings.ACTION_SETTINGS)).forEach { add(it.packageName) }
            // The phone's own camera, clock, dialer and SMS apps, plus whichever ones the user chose as default.
            (
                handlers(Intent(Intent.ACTION_DIAL)) + handlers(Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:"))) +
                    handlers(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)) + handlers(Intent(AlarmClock.ACTION_SHOW_ALARMS)) +
                    handlers(Intent(AlarmClock.ACTION_SET_ALARM))
                )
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
            .map { InstalledApp(it.packageName, pm.getApplicationLabel(it).toString(), pm.getApplicationIcon(it), it.packageName in messaging) }
            .sortedWith(compareBy(java.text.Collator.getInstance()) { it.label })
    }
}
