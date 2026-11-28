package io.github.fossile.clock.alarm

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import androidx.core.net.toUri

/**
 * Opens alarm sounds for playback. Shared between the ringing service and the sound
 * picker's preview so both use the same audio attributes and failure handling.
 */
internal object AlarmSoundPlayer {

    /**
     * Starts [uri] looped on the alarm stream.
     *
     * @return the playing player, or `null` when the sound cannot be played at all
     *   (missing file, revoked grant, unsupported format).
     */
    fun open(context: Context, uri: String): MediaPlayer? {
        val player = MediaPlayer()
        return runCatching {
            player.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
            player.setDataSource(context, uri.toUri())
            player.isLooping = true
            player.prepare()
            player.start()
            player
        }.getOrElse {
            release(player)
            null
        }
    }

    /** Best-effort release; safe for an already released or partially initialised player. */
    fun release(player: MediaPlayer?) {
        if (player == null) return
        runCatching { player.release() }
    }
}