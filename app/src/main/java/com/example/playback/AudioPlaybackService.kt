package com.example.playback

import android.app.PendingIntent
import android.content.Intent
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.example.MainActivity

@OptIn(UnstableApi::class)
class AudioPlaybackService : MediaSessionService() {

    private var mediaSession: MediaSession? = null
    private var exoPlayer: ExoPlayer? = null

    override fun onCreate() {
        super.onCreate()

        val audioAttributes = AudioAttributes.Builder()
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .setUsage(C.USAGE_MEDIA)
            .build()

        val player = ExoPlayer.Builder(this)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .build()

        player.addListener(object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                if (audioSessionId != C.AUDIO_SESSION_ID_UNSET) {
                    AudioEffectsHolder.bindSession(audioSessionId)
                }
            }
        })

        if (player.audioSessionId != C.AUDIO_SESSION_ID_UNSET) {
            AudioEffectsHolder.bindSession(player.audioSessionId)
        }

        val sessionActivityIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        exoPlayer = player
        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(sessionActivityIntent)
            .build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        AudioEffectsHolder.release()
        mediaSession?.run {
            player.release()
            release()
            mediaSession = null
        }
        exoPlayer = null
        super.onDestroy()
    }
}

object AudioEffectsHolder {
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var currentSessionId: Int = -1

    private var desiredEnabled: Boolean = true
    private var desiredBandsMb: List<Int> = listOf(0, 0, 0, 0, 0)
    private var desiredBassStrength: Short = 0

    fun bindSession(audioSessionId: Int) {
        if (audioSessionId <= 0 || audioSessionId == currentSessionId) return
        release()
        currentSessionId = audioSessionId
        runCatching {
            equalizer = Equalizer(0, audioSessionId).apply {
                enabled = desiredEnabled
            }
            applyBandLevels()
        }
        runCatching {
            bassBoost = BassBoost(0, audioSessionId).apply {
                enabled = desiredEnabled
                if (strengthSupported) {
                    setStrength(desiredBassStrength)
                }
            }
        }
    }

    fun updateEqualizer(enabled: Boolean, bandsMb: List<Int>, bassStrength: Int) {
        desiredEnabled = enabled
        desiredBandsMb = bandsMb
        desiredBassStrength = bassStrength.coerceIn(0, 1000).toShort()
        runCatching {
            equalizer?.enabled = desiredEnabled
            applyBandLevels()
        }
        runCatching {
            bassBoost?.enabled = desiredEnabled
            if (bassBoost?.strengthSupported == true) {
                bassBoost?.setStrength(desiredBassStrength)
            }
        }
    }

    private fun applyBandLevels() {
        val eq = equalizer ?: return
        val numBands = eq.numberOfBands.toInt()
        val range = eq.bandLevelRange
        val minLv = range[0].toInt()
        val maxLv = range[1].toInt()
        for (i in 0 until minOf(numBands, desiredBandsMb.size)) {
            val clamped = desiredBandsMb[i].coerceIn(minLv, maxLv).toShort()
            runCatching { eq.setBandLevel(i.toShort(), clamped) }
        }
    }

    fun release() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        equalizer = null
        bassBoost = null
        currentSessionId = -1
    }
}
