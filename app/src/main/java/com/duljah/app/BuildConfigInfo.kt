// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app

import android.content.Context

/** Reads the version from the installed package (avoids enabling BuildConfig generation). */
object BuildConfigInfo {
    fun versionName(context: Context): String = try {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "?"
    } catch (_: Exception) {
        "?"
    }
}
