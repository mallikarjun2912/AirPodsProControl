package com.airpodspro.control.bluetooth

import android.content.Context
import android.media.AudioManager
import android.os.SystemClock
import android.view.KeyEvent
import com.airpodspro.control.protocol.AacpProtocol

/**
 * Replicates iOS automatic ear detection: pauses playback when an AirPod is removed,
 * and resumes automatically if we were the ones who paused it when placed back in ear.
 */
class EarDetectionMediaController(context: Context) {

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var pausedByApp = false
    private var wasInEar = false

    fun onEarStateChanged(
        primary: AacpProtocol.EarState,
        secondary: AacpProtocol.EarState,
        enabled: Boolean
    ) {
        val nowInEar = primary == AacpProtocol.EarState.IN_EAR ||
            secondary == AacpProtocol.EarState.IN_EAR

        if (!enabled) {
            wasInEar = nowInEar
            pausedByApp = false
            return
        }

        if (wasInEar && !nowInEar) {
            if (audioManager.isMusicActive) {
                dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PAUSE)
                pausedByApp = true
            }
        } else if (!wasInEar && nowInEar) {
            if (pausedByApp && !audioManager.isMusicActive) {
                dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY)
                pausedByApp = false
            }
        }

        wasInEar = nowInEar
    }

    private fun dispatchMediaKey(keyCode: Int) {
        val now = SystemClock.uptimeMillis()
        audioManager.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0))
        audioManager.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0))
    }
}
