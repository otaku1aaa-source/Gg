package com.example.playback

import android.content.ComponentName
import android.content.Context
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.data.AudioItem
import com.example.data.EqualizerPreset
import com.example.data.RepeatModeOption
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class AudioPlayerUiState(
    val currentTrack: AudioItem? = null,
    val queue: List<AudioItem> = emptyList(),
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatModeOption = RepeatModeOption.OFF,
    val playbackSpeed: Float = 1f,
    val sleepTimerRemainingSec: Int = 0,
    val eqEnabled: Boolean = true,
    val eqPreset: EqualizerPreset = EqualizerPreset.FLAT,
    val eqBandsMb: List<Int> = listOf(0, 0, 0, 0, 0),
    val bassBoostStrength: Int = 180
)

class AudioPlayerController(
    private val context: Context,
    private val onTrackStarted: (AudioItem, Long) -> Unit = { _, _ -> },
    private val onPositionSnapshot: (AudioItem, Long) -> Unit = { _, _ -> }
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private var tickerJob: Job? = null
    private var sleepJob: Job? = null
    private var tickCount = 0

    private val _state = MutableStateFlow(AudioPlayerUiState())
    val state: StateFlow<AudioPlayerUiState> = _state.asStateFlow()

    fun connect() {
        if (controllerFuture != null) return
        val token = SessionToken(context, ComponentName(context, AudioPlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        controllerFuture = future
        future.addListener({
            val mediaController = runCatching { future.get() }.getOrNull() ?: return@addListener
            controller = mediaController
            mediaController.addListener(playerListener)
            syncStateFromController()
            startPositionTicker()
        }, ContextCompat.getMainExecutor(context))
    }

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { it.copy(isPlaying = isPlaying) }
            if (!isPlaying) {
                val track = _state.value.currentTrack
                val pos = controller?.currentPosition ?: 0L
                if (track != null) onPositionSnapshot(track, pos)
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val idx = controller?.currentMediaItemIndex ?: -1
            val track = _state.value.queue.getOrNull(idx)
            if (track != null) {
                _state.update {
                    it.copy(
                        currentTrack = track,
                        durationMs = controller?.duration?.takeIf { d -> d > 0 } ?: track.durationMs,
                        positionMs = 0L
                    )
                }
                onTrackStarted(track, 0L)
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            syncStateFromController()
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            val mapped = when (repeatMode) {
                Player.REPEAT_MODE_ONE -> RepeatModeOption.ONE
                Player.REPEAT_MODE_ALL -> RepeatModeOption.ALL
                else -> RepeatModeOption.OFF
            }
            _state.update { it.copy(repeatMode = mapped) }
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            _state.update { it.copy(shuffleEnabled = shuffleModeEnabled) }
        }
    }

    private fun syncStateFromController() {
        val c = controller ?: return
        val idx = c.currentMediaItemIndex
        val track = _state.value.queue.getOrNull(idx) ?: _state.value.currentTrack
        _state.update {
            it.copy(
                currentTrack = track,
                isPlaying = c.isPlaying,
                positionMs = c.currentPosition.coerceAtLeast(0L),
                durationMs = c.duration.takeIf { d -> d > 0L } ?: track?.durationMs ?: 0L,
                shuffleEnabled = c.shuffleModeEnabled
            )
        }
    }

    private fun startPositionTicker() {
        tickerJob?.cancel()
        tickerJob = scope.launch {
            while (isActive) {
                val c = controller
                if (c != null && c.isPlaying) {
                    val pos = c.currentPosition.coerceAtLeast(0L)
                    val dur = c.duration.takeIf { it > 0L } ?: _state.value.durationMs
                    _state.update { it.copy(positionMs = pos, durationMs = dur) }
                    tickCount++
                    if (tickCount % 10 == 0) {
                        _state.value.currentTrack?.let { onPositionSnapshot(it, pos) }
                    }
                }
                delay(400L)
            }
        }
    }

    fun playTrack(track: AudioItem, queue: List<AudioItem>, startPositionMs: Long = 0L) {
        val list = if (queue.any { it.uri == track.uri }) queue else listOf(track) + queue
        val startIndex = list.indexOfFirst { it.uri == track.uri }.coerceAtLeast(0)
        _state.update {
            it.copy(
                queue = list,
                currentTrack = track,
                durationMs = track.durationMs,
                positionMs = startPositionMs
            )
        }
        val c = controller ?: run {
            connect()
            scope.launch {
                repeat(20) {
                    delay(120L)
                    if (controller != null) {
                        playInternal(list, startIndex, startPositionMs)
                        return@launch
                    }
                }
            }
            return
        }
        playInternal(list, startIndex, startPositionMs)
    }

    private fun playInternal(list: List<AudioItem>, startIndex: Int, startPositionMs: Long) {
        val c = controller ?: return
        val items = list.map { track ->
            MediaItem.Builder()
                .setMediaId(track.uri.toString())
                .setUri(track.uri)
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(track.title)
                        .setArtist(track.artist)
                        .setAlbumTitle(track.album)
                        .setArtworkUri(track.albumArtUri)
                        .build()
                )
                .build()
        }
        c.setMediaItems(items, startIndex, startPositionMs.coerceAtLeast(0L))
        c.setPlaybackSpeed(_state.value.playbackSpeed)
        c.prepare()
        c.play()
        AudioEffectsHolder.updateEqualizer(
            _state.value.eqEnabled,
            _state.value.eqBandsMb,
            _state.value.bassBoostStrength
        )
        list.getOrNull(startIndex)?.let { onTrackStarted(it, startPositionMs) }
    }

    fun togglePlayPause() {
        val c = controller ?: return
        if (c.isPlaying) c.pause() else c.play()
    }

    fun pause() {
        controller?.pause()
    }

    fun seekTo(positionMs: Long) {
        controller?.seekTo(positionMs.coerceAtLeast(0L))
        _state.update { it.copy(positionMs = positionMs.coerceAtLeast(0L)) }
    }

    fun next() {
        controller?.seekToNextMediaItem()
    }

    fun previous() {
        val c = controller ?: return
        if (c.currentPosition > 3500L) {
            c.seekTo(0L)
        } else {
            c.seekToPreviousMediaItem()
        }
    }

    fun toggleShuffle() {
        val c = controller ?: return
        val enabled = !_state.value.shuffleEnabled
        c.shuffleModeEnabled = enabled
        _state.update { it.copy(shuffleEnabled = enabled) }
    }

    fun cycleRepeatMode() {
        val next = when (_state.value.repeatMode) {
            RepeatModeOption.OFF -> RepeatModeOption.ALL
            RepeatModeOption.ALL -> RepeatModeOption.ONE
            RepeatModeOption.ONE -> RepeatModeOption.OFF
        }
        controller?.repeatMode = when (next) {
            RepeatModeOption.OFF -> Player.REPEAT_MODE_OFF
            RepeatModeOption.ONE -> Player.REPEAT_MODE_ONE
            RepeatModeOption.ALL -> Player.REPEAT_MODE_ALL
        }
        _state.update { it.copy(repeatMode = next) }
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 2.0f)
        controller?.setPlaybackSpeed(clamped)
        _state.update { it.copy(playbackSpeed = clamped) }
    }

    fun setSleepTimerMinutes(minutes: Int) {
        sleepJob?.cancel()
        if (minutes <= 0) {
            _state.update { it.copy(sleepTimerRemainingSec = 0) }
            return
        }
        val totalSeconds = minutes * 60
        _state.update { it.copy(sleepTimerRemainingSec = totalSeconds) }
        sleepJob = scope.launch {
            var remaining = totalSeconds
            while (remaining > 0 && isActive) {
                delay(1000L)
                remaining--
                _state.update { it.copy(sleepTimerRemainingSec = remaining) }
            }
            if (remaining <= 0) {
                controller?.pause()
            }
        }
    }

    fun setEqEnabled(enabled: Boolean) {
        _state.update { it.copy(eqEnabled = enabled) }
        applyEffects()
    }

    fun selectEqPreset(preset: EqualizerPreset) {
        _state.update {
            it.copy(
                eqPreset = preset,
                eqBandsMb = preset.levelsMb,
                eqEnabled = true
            )
        }
        applyEffects()
    }

    fun updateEqBand(index: Int, levelMb: Int) {
        val updated = _state.value.eqBandsMb.toMutableList()
        if (index in updated.indices) {
            updated[index] = levelMb.coerceIn(-1000, 1000)
            _state.update { it.copy(eqBandsMb = updated, eqEnabled = true) }
            applyEffects()
        }
    }

    fun updateBassBoost(strength: Int) {
        _state.update { it.copy(bassBoostStrength = strength.coerceIn(0, 1000), eqEnabled = true) }
        applyEffects()
    }

    private fun applyEffects() {
        val s = _state.value
        AudioEffectsHolder.updateEqualizer(s.eqEnabled, s.eqBandsMb, s.bassBoostStrength)
    }

    fun release() {
        tickerJob?.cancel()
        sleepJob?.cancel()
        controller?.removeListener(playerListener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        controller = null
    }
}
