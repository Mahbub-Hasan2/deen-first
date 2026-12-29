// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app.adhan

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.PowerManager
import com.duljah.app.domain.AdhanMoment
import java.io.File
import java.io.IOException

/**
 * Plays one recording with the phone's alarm volume. It gives way at once to a call or another app that needs the sound.
 * Use it from the main thread. [onEnd] comes once, however the playing ended, except through [stop].
 */
class AdhanPlayer(private val context: Context, private val onEnd: () -> Unit) {
    private val audio = context.getSystemService(AudioManager::class.java)
    private val sound = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build()
    private val focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT).setAudioAttributes(sound)
        .setOnAudioFocusChangeListener { change -> if (change < 0) finish() }.build()
    private var player: MediaPlayer? = null

    val isPlaying: Boolean get() = player?.isPlaying == true

    /** False when the sound is needed elsewhere or the file cannot be played. */
    fun start(file: File, volume: Int): Boolean {
        stop()
        if (audio.requestAudioFocus(focus) != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) return false
        val p = MediaPlayer()
        player = p
        return try {
            p.setAudioAttributes(sound)
            p.setWakeMode(context, PowerManager.PARTIAL_WAKE_LOCK)
            p.setDataSource(file.path)
            p.setOnCompletionListener { finish() }
            p.setOnErrorListener { _, _, _ -> finish(); true }
            p.prepare()
            setVolume(volume)
            p.start()
            true
        } catch (_: IOException) {
            stop()
            false
        } catch (_: RuntimeException) { // an unreadable file ends as an illegal state or argument
            stop()
            false
        }
    }

    fun pause() { player?.takeIf { it.isPlaying }?.pause() }
    fun resume() { player?.start() }
    fun setVolume(percent: Int) { AdhanMoment.gain(percent).let { player?.setVolume(it, it) } }

    fun stop() {
        val p = player ?: return
        player = null
        p.release()
        audio.abandonAudioFocusRequest(focus)
    }

    private fun finish() {
        if (player == null) return
        stop()
        onEnd()
    }
}
