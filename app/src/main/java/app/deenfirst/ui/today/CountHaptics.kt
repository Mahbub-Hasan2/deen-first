// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.today

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.deenfirst.DeenFirstApp

/** Counts at which Dhikr is usually paused or finished are felt more strongly. */
internal fun isMilestone(count: Int, target: Int): Boolean = count > 0 && (count % 100 == 0 || count % 100 % 33 == 0 || count == target)

/**
 * Lets the finger feel each count, so that one can count without looking. The function takes the new count.
 * The vibrator is used directly: many phones turn off touch feedback, and then the count would not be felt.
 */
@Composable
internal fun rememberCountHaptics(app: DeenFirstApp, target: Int): (Int) -> Unit {
    val on by app.settings.countVibrate.collectAsStateWithLifecycle(true)
    val context = LocalContext.current
    val vibrator = remember { vibratorOf(context) }
    val currentTarget by rememberUpdatedState(target)
    return remember(vibrator) {
        { count -> if (on && vibrator != null) vibrator.vibrate(effect(isMilestone(count, currentTarget))) }
    }
}

/** One light tap, for something reached; it follows the same setting. */
@Composable
internal fun rememberTap(app: DeenFirstApp): () -> Unit {
    val on by app.settings.countVibrate.collectAsStateWithLifecycle(true)
    val context = LocalContext.current
    val vibrator = remember { vibratorOf(context) }
    return { if (on) vibrator?.vibrate(effect(true)) }
}

/** For one that is taken away: short and light, so that it can be told from counting. */
@Composable
internal fun rememberLessHaptics(app: DeenFirstApp): () -> Unit {
    val on by app.settings.countVibrate.collectAsStateWithLifecycle(true)
    val context = LocalContext.current
    val vibrator = remember { vibratorOf(context) }
    return remember(vibrator) {
        { if (on) vibrator?.vibrate(if (Build.VERSION.SDK_INT >= 29) VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK) else VibrationEffect.createOneShot(12, VibrationEffect.DEFAULT_AMPLITUDE)) }
    }
}

private fun vibratorOf(context: Context): Vibrator? {
    val v = if (Build.VERSION.SDK_INT >= 31) context.getSystemService(VibratorManager::class.java)?.defaultVibrator
    else @Suppress("DEPRECATION") context.getSystemService(Vibrator::class.java)
    return v?.takeIf { it.hasVibrator() }
}

private fun effect(strong: Boolean): VibrationEffect = when {
    Build.VERSION.SDK_INT >= 29 -> VibrationEffect.createPredefined(if (strong) VibrationEffect.EFFECT_DOUBLE_CLICK else VibrationEffect.EFFECT_CLICK)
    strong -> VibrationEffect.createWaveform(longArrayOf(0, 40, 80, 40), -1)
    else -> VibrationEffect.createOneShot(25, VibrationEffect.DEFAULT_AMPLITUDE)
}
