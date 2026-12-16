package com.asiradnan.tasbihcounter.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager

/**
 * Lifecycle-safe milestone sound player that respects device ringer/silent mode
 * and avoids MediaPlayer illegal-state crashes on rapid re-triggers.
 */
class MilestoneSoundPlayer(context: Context) {
    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private var mediaPlayer: MediaPlayer? = null
    private var released = false

    fun playMilestone() {
        if (released) return

        // Never play audio when the phone is on Silent or Vibrate (e.g. in a mosque)
        if (audioManager != null && audioManager.ringerMode != AudioManager.RINGER_MODE_NORMAL) {
            return
        }

        val notificationUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            ?: return

        try {
            val player = mediaPlayer ?: MediaPlayer().also { mediaPlayer = it }
            player.reset()
            player.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            player.setDataSource(appContext, notificationUri)
            player.setOnPreparedListener { mp ->
                if (!released) {
                    mp.setVolume(0.5f, 0.5f)
                    mp.start()
                }
            }
            player.setOnCompletionListener { mp ->
                if (!released) {
                    safeReset(mp)
                }
            }
            player.setOnErrorListener { mp, _, _ ->
                if (!released) {
                    safeReset(mp)
                }
                true
            }
            player.prepareAsync()
        } catch (_: Exception) {
            mediaPlayer?.let(::safeReset)
        }
    }

    fun release() {
        released = true
        try {
            mediaPlayer?.release()
        } catch (_: Exception) {
            // Ignore release errors during teardown
        }
        mediaPlayer = null
    }

    private fun safeReset(player: MediaPlayer) {
        try {
            player.reset()
        } catch (_: Exception) {
            // Ignore reset errors if already released
        }
    }
}
