package com.example.engine

import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Build
import android.view.SurfaceHolder
import com.example.data.model.DownloadItemEntity
import com.example.data.model.MediaCategory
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
import java.io.File

data class PlaybackState(
    val currentItem: DownloadItemEntity? = null,
    val isPlaying: Boolean = false,
    val isPrepared: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val playbackSpeed: Float = 1.0f,
    val isFullScreenOpen: Boolean = false,
    val error: String? = null
) {
    val isVideo: Boolean get() = currentItem?.mediaCategory == MediaCategory.VIDEOS
    val isAudio: Boolean get() = currentItem?.mediaCategory == MediaCategory.MUSIC
}

class MediaPlaybackController {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaPlayer: MediaPlayer? = null
    private var progressJob: Job? = null
    private var currentSurfaceHolder: SurfaceHolder? = null

    private val _state = MutableStateFlow(PlaybackState())
    val state: StateFlow<PlaybackState> = _state.asStateFlow()

    fun openAndPlay(item: DownloadItemEntity) {
        val file = File(item.filePath)
        if (!file.exists()) {
            _state.value = PlaybackState(
                currentItem = item,
                isFullScreenOpen = true,
                error = "File is no longer available on storage."
            )
            return
        }

        // If already playing this exact file, just re-open fullscreen player
        if (_state.value.currentItem?.id == item.id && mediaPlayer != null) {
            _state.update { it.copy(isFullScreenOpen = true, error = null) }
            return
        }

        releasePlayer()
        _state.value = PlaybackState(
            currentItem = item,
            isPlaying = false,
            isPrepared = false,
            playbackSpeed = 1.0f,
            isFullScreenOpen = true,
            error = null
        )

        try {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                setDataSource(file.absolutePath)
                setOnPreparedListener { prepared ->
                    currentSurfaceHolder?.let { holder ->
                        if (item.mediaCategory == MediaCategory.VIDEOS) {
                            runCatching { prepared.setDisplay(holder) }
                        }
                    }
                    prepared.start()
                    _state.update {
                        it.copy(
                            isPrepared = true,
                            isPlaying = true,
                            durationMs = prepared.duration.toLong().coerceAtLeast(0L)
                        )
                    }
                    startPositionTicker()
                }
                setOnCompletionListener {
                    _state.update { it.copy(isPlaying = false, positionMs = it.durationMs) }
                }
                setOnErrorListener { _, _, _ ->
                    _state.update {
                        it.copy(
                            isPlaying = false,
                            error = "Could not play this media format in the built-in player."
                        )
                    }
                    true
                }
                prepareAsync()
            }
            mediaPlayer = mp
        } catch (_: Exception) {
            _state.update { it.copy(error = "Unable to open media file.") }
        }
    }

    fun attachVideoSurface(holder: SurfaceHolder?) {
        currentSurfaceHolder = holder
        val mp = mediaPlayer ?: return
        if (_state.value.isVideo) {
            runCatching { mp.setDisplay(holder) }
        }
    }

    fun togglePlayPause() {
        val mp = mediaPlayer ?: return
        if (!_state.value.isPrepared) return
        if (mp.isPlaying) {
            mp.pause()
            _state.update { it.copy(isPlaying = false) }
        } else {
            mp.start()
            _state.update { it.copy(isPlaying = true) }
            startPositionTicker()
        }
    }

    fun seekTo(positionMs: Long) {
        val mp = mediaPlayer ?: return
        if (!_state.value.isPrepared) return
        val clamped = positionMs.coerceIn(0L, _state.value.durationMs.coerceAtLeast(1L))
        runCatching { mp.seekTo(clamped.toInt()) }
        _state.update { it.copy(positionMs = clamped) }
    }

    fun seekBy(deltaMs: Long) {
        seekTo(_state.value.positionMs + deltaMs)
    }

    fun setPlaybackSpeed(speed: Float) {
        val mp = mediaPlayer ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && _state.value.isPrepared) {
            runCatching {
                val wasPlaying = mp.isPlaying
                mp.playbackParams = mp.playbackParams.setSpeed(speed)
                if (!wasPlaying && mp.isPlaying) {
                    mp.pause()
                }
            }
        }
        _state.update { it.copy(playbackSpeed = speed) }
    }

    fun minimizePlayer() {
        // Keep playing audio in background; pause video if minimized unless user wants audio
        if (_state.value.isVideo && mediaPlayer?.isPlaying == true) {
            // Keep audio playing in background (supports background audio!)
            currentSurfaceHolder = null
            runCatching { mediaPlayer?.setDisplay(null) }
        }
        _state.update { it.copy(isFullScreenOpen = false) }
    }

    fun expandPlayer() {
        if (_state.value.currentItem != null) {
            _state.update { it.copy(isFullScreenOpen = true) }
        }
    }

    fun stopAndClose() {
        releasePlayer()
        _state.value = PlaybackState()
    }

    private fun startPositionTicker() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive) {
                val mp = mediaPlayer
                if (mp != null && _state.value.isPrepared) {
                    val pos = runCatching { mp.currentPosition.toLong() }.getOrDefault(_state.value.positionMs)
                    val dur = runCatching { mp.duration.toLong() }.getOrDefault(_state.value.durationMs)
                    _state.update { it.copy(positionMs = pos, durationMs = dur.coerceAtLeast(it.durationMs)) }
                }
                delay(250L)
            }
        }
    }

    private fun releasePlayer() {
        progressJob?.cancel()
        progressJob = null
        currentSurfaceHolder = null
        runCatching {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        }
        mediaPlayer = null
    }
}
