package io.github.fossile.clock.alarm

import android.content.Context
import android.media.MediaPlayer
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator

/**
 * The mechanics every ring shares: a partial wake lock so playback keeps going while
 * the screen is off, a looping [MediaPlayer] opened through [AlarmSoundPlayer], and
 * waveform vibration.
 *
 * The alarm and the timer ringing services both drive one of these, so a fix or a
 * tweak to how ringing behaves cannot drift between the two features.
 */
internal class Ringer(private val context: Context) {

    private var player: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private var wakeLock: PowerManager.WakeLock? = null

    /**
     * Starts ringing with the first URI in [candidateUris] that can be played.
     *
     * Falling through the list is what makes a deleted or unreadable custom sound
     * degrade to the device default instead of leaving the ring silent.
     */
    fun start(candidateUris: List<String>, vibrate: Boolean) {
        // A second ring can begin while one is still going; drop the previous player
        // instead of leaking it and playing both at once.
        releasePlayer()
        acquireWakeLock()
        player = candidateUris.firstNotNullOfOrNull { AlarmSoundPlayer.open(context, it) }
        startVibration(vibrate)
    }

    /** Best-effort teardown; safe to call more than once or before [start]. */
    fun stop() {
        releasePlayer()
        vibrator?.runCatching { cancel() }
        vibrator = null
        wakeLock?.runCatching { if (isHeld) release() }
        wakeLock = null
    }

    private fun releasePlayer() {
        player?.runCatching {
            if (isPlaying) stop()
            release()
        }
        player = null
    }

    private fun startVibration(vibrate: Boolean) {
        vibrator?.runCatching { cancel() }
        vibrator = null
        if (!vibrate) return
        val manager = context.getSystemService(Vibrator::class.java) ?: return
        vibrator = manager
        runCatching { manager.vibrate(VibrationEffect.createWaveform(VIBRATION_PATTERN, 0)) }
    }

    private fun acquireWakeLock() {
        wakeLock?.runCatching { if (isHeld) release() }
        wakeLock = null
        val manager = context.getSystemService(PowerManager::class.java) ?: return
        wakeLock = manager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, WAKE_LOCK_TAG).apply {
            setReferenceCounted(false)
            acquire(WAKE_LOCK_TIMEOUT_MILLIS)
        }
    }

    private companion object {
        const val WAKE_LOCK_TAG = "FossileClock:ringing"
        const val WAKE_LOCK_TIMEOUT_MILLIS = 10 * 60 * 1000L
        val VIBRATION_PATTERN = longArrayOf(0, 800, 800)
    }
}
