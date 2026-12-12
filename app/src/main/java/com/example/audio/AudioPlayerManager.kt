package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.net.Uri
import android.os.Build
import android.util.Log
import com.example.data.settings.SettingsManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileInputStream
import java.util.concurrent.atomic.AtomicLong

data class PlayerState(
    val currentRecordingId: Long? = null,
    val isPlaying: Boolean = false,
    val currentPositionMs: Long = 0L,
    val totalDurationMs: Long = 0L,
    val speed: Float = 1.0f
)

class AudioPlayerManager(
    private val context: Context,
    val settingsManager: SettingsManager = SettingsManager(context)
) {

    private val tag = "AudioPlayerManager"
    private val playerLock = Any()
    private val loadGeneration = AtomicLong(0L)

    private var mediaPlayer: MediaPlayer? = null
    private var isPrepared: Boolean = false
    private var loadedRecordingId: Long? = null
    private var loadedFilePath: String? = null
    private var pendingFilePath: String? = null

    private var progressJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.Default)

    private val audioManager: AudioManager? =
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private var audioFocusRequest: AudioFocusRequest? = null

    private val playbackAudioAttributes: AudioAttributes = AudioAttributes.Builder()
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .build()

    private val audioFocusChangeListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        when (focusChange) {
            AudioManager.AUDIOFOCUS_LOSS,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> pause()
        }
    }

    private val _playerState = MutableStateFlow(PlayerState(speed = 1.0f))
    val playerState: StateFlow<PlayerState> = _playerState.asStateFlow()

    fun loadAndPlay(
        recordingId: Long,
        filePath: String,
        durationMs: Long,
        autoPlay: Boolean = true
    ) {
        val normalizedPath = normalizeFilePath(filePath)
        val recordingSpeed = settingsManager.getRecordingSpeed(recordingId)
        val generation = loadGeneration.incrementAndGet()

        releaseCurrentPlayerLocked()

        synchronized(playerLock) {
            pendingFilePath = normalizedPath
            loadedRecordingId = recordingId
            loadedFilePath = normalizedPath
        }

        _playerState.value = PlayerState(
            currentRecordingId = recordingId,
            isPlaying = false,
            currentPositionMs = 0L,
            totalDurationMs = durationMs,
            speed = recordingSpeed
        )

        var newPlayer: MediaPlayer? = null
        try {
            val mp = MediaPlayer()
            newPlayer = mp
            mp.setAudioAttributes(playbackAudioAttributes)

            val sourceAttached = attachDataSource(mp, normalizedPath)
            if (!sourceAttached) {
                Log.e(tag, "Audio source unavailable or empty for recording $recordingId: $normalizedPath")
                releasePlayerInstance(mp)
                return
            }

            mp.prepare()
            mp.setVolume(1.0f, 1.0f)

            // If another recording was selected or playback was stopped while preparing, discard this player
            if (loadGeneration.get() != generation) {
                releasePlayerInstance(mp)
                return
            }

            val actualDuration = if (mp.duration > 0) mp.duration.toLong() else durationMs

            mp.setOnCompletionListener {
                abandonAudioFocus()
                progressJob?.cancel()
                _playerState.value = _playerState.value.copy(
                    isPlaying = false,
                    currentPositionMs = _playerState.value.totalDurationMs
                )
            }

            mp.setOnErrorListener { _, what, extra ->
                Log.e(tag, "MediaPlayer error: what=$what, extra=$extra")
                stop()
                true
            }

            synchronized(playerLock) {
                if (loadGeneration.get() != generation) {
                    releasePlayerInstance(mp)
                    return
                }
                mediaPlayer = mp
                isPrepared = true
                loadedRecordingId = recordingId
                loadedFilePath = normalizedPath
                pendingFilePath = normalizedPath
            }

            if (autoPlay) {
                requestAudioFocus()
                synchronized(playerLock) {
                    if (mediaPlayer === mp && isPrepared) {
                        mp.start()
                        if (recordingSpeed != 1.0f) {
                            applySpeedLocked(mp, recordingSpeed)
                        }
                    }
                }
                _playerState.value = PlayerState(
                    currentRecordingId = recordingId,
                    isPlaying = true,
                    currentPositionMs = 0L,
                    totalDurationMs = actualDuration,
                    speed = recordingSpeed
                )
                startProgressUpdates()
            } else {
                _playerState.value = PlayerState(
                    currentRecordingId = recordingId,
                    isPlaying = false,
                    currentPositionMs = 0L,
                    totalDurationMs = actualDuration,
                    speed = recordingSpeed
                )
            }
        } catch (e: Exception) {
            Log.e(tag, "Failed to load/play audio ($normalizedPath): ${e.message}", e)
            newPlayer?.let { releasePlayerInstance(it) }
            synchronized(playerLock) {
                if (mediaPlayer === newPlayer) {
                    mediaPlayer = null
                    isPrepared = false
                }
            }
            abandonAudioFocus()
            _playerState.value = _playerState.value.copy(isPlaying = false)
        }
    }

    private fun normalizeFilePath(rawPath: String): String {
        if (rawPath.startsWith("file://")) {
            return Uri.parse(rawPath).path ?: rawPath
        }
        return rawPath
    }

    private fun attachDataSource(mp: MediaPlayer, path: String): Boolean {
        if (path.isBlank()) return false

        if (path.startsWith("content://")) {
            val uri = Uri.parse(path)
            // Retry briefly if SAF provider hasn't finished exposing freshly written bytes
            for (attempt in 0 until 4) {
                try {
                    val pfd = context.contentResolver.openFileDescriptor(uri, "r")
                    if (pfd != null) {
                        val size = pfd.statSize
                        if (size == 0L && attempt < 3) {
                            pfd.close()
                            Thread.sleep(80L)
                            continue
                        }
                        if (size == 0L) {
                            pfd.close()
                            return false
                        }
                        pfd.use { descriptor ->
                            mp.setDataSource(descriptor.fileDescriptor)
                        }
                        return true
                    }
                } catch (e: Exception) {
                    Log.w(tag, "openFileDescriptor attempt $attempt failed for $uri: ${e.message}")
                    if (attempt < 3) {
                        try { Thread.sleep(80L) } catch (_: InterruptedException) {}
                    }
                }
            }
            // Fallback to Uri overload if FileDescriptor path was unavailable
            return try {
                mp.setDataSource(context, uri)
                true
            } catch (e: Exception) {
                Log.e(tag, "setDataSource(context, uri) failed for $uri: ${e.message}", e)
                false
            }
        } else {
            val file = File(path)
            for (attempt in 0 until 4) {
                if (file.exists() && file.length() > 0L) break
                if (attempt < 3) {
                    try { Thread.sleep(80L) } catch (_: InterruptedException) {}
                }
            }
            if (!file.exists() || file.length() <= 0L) {
                return false
            }
            return try {
                FileInputStream(file).use { fis ->
                    mp.setDataSource(fis.fd)
                }
                true
            } catch (e: Exception) {
                try {
                    mp.setDataSource(file.absolutePath)
                    true
                } catch (pathEx: Exception) {
                    Log.e(tag, "setDataSource(file) failed for ${file.absolutePath}: ${pathEx.message}", pathEx)
                    false
                }
            }
        }
    }

    fun togglePlayPause() {
        if (_playerState.value.isPlaying) {
            pause()
        } else {
            resume()
        }
    }

    fun pause() {
        progressJob?.cancel()
        synchronized(playerLock) {
            try {
                val mp = mediaPlayer
                if (mp != null && isPrepared) {
                    val current = mp.currentPosition.toLong()
                    if (current >= 0) {
                        _playerState.value = _playerState.value.copy(currentPositionMs = current)
                    }
                    if (mp.isPlaying) {
                        mp.pause()
                    }
                }
            } catch (e: Exception) {
                Log.w(tag, "Pause failed: ${e.message}")
            }
        }
        abandonAudioFocus()
        _playerState.value = _playerState.value.copy(isPlaying = false)
    }

    fun loadIfNotLoaded(
        recordingId: Long,
        filePath: String,
        durationMs: Long,
        autoPlay: Boolean = false
    ) {
        val normalizedPath = normalizeFilePath(filePath)
        val alreadyPrepared = synchronized(playerLock) {
            mediaPlayer != null &&
                isPrepared &&
                loadedRecordingId == recordingId &&
                loadedFilePath == normalizedPath
        }
        if (alreadyPrepared) {
            if (autoPlay && !_playerState.value.isPlaying) {
                resume()
            }
            return
        }
        loadAndPlay(recordingId, normalizedPath, durationMs, autoPlay = autoPlay)
    }

    fun resume() {
        val currentId = _playerState.value.currentRecordingId ?: return

        val needsReload: Boolean
        val reloadPath: String?
        synchronized(playerLock) {
            needsReload = mediaPlayer == null || !isPrepared || loadedRecordingId != currentId
            reloadPath = pendingFilePath ?: loadedFilePath
        }

        if (needsReload) {
            if (!reloadPath.isNullOrBlank()) {
                val savedPos = _playerState.value.currentPositionMs
                val totalDur = _playerState.value.totalDurationMs
                loadAndPlay(currentId, reloadPath, totalDur, autoPlay = true)
                if (savedPos > 0L && savedPos < _playerState.value.totalDurationMs) {
                    seekTo(savedPos)
                }
            }
            return
        }

        if (_playerState.value.totalDurationMs > 0L &&
            _playerState.value.currentPositionMs >= _playerState.value.totalDurationMs
        ) {
            seekTo(0L)
        }

        requestAudioFocus()
        val started = synchronized(playerLock) {
            try {
                val mp = mediaPlayer
                if (mp != null && isPrepared) {
                    mp.setVolume(1.0f, 1.0f)
                    mp.start()
                    val desiredSpeed = _playerState.value.speed
                    if (desiredSpeed != 1.0f) {
                        applySpeedLocked(mp, desiredSpeed)
                    }
                    true
                } else {
                    false
                }
            } catch (e: Exception) {
                Log.e(tag, "Resume failed: ${e.message}", e)
                false
            }
        }

        if (started) {
            _playerState.value = _playerState.value.copy(isPlaying = true)
            startProgressUpdates()
        } else {
            abandonAudioFocus()
            _playerState.value = _playerState.value.copy(isPlaying = false)
        }
    }

    fun seekTo(positionMs: Long) {
        val clamped = positionMs.coerceIn(0L, _playerState.value.totalDurationMs.coerceAtLeast(0L))
        synchronized(playerLock) {
            try {
                val mp = mediaPlayer
                if (mp != null && isPrepared) {
                    mp.seekTo(clamped.toInt())
                }
            } catch (e: Exception) {
                Log.w(tag, "Seek failed: ${e.message}")
            }
        }
        _playerState.value = _playerState.value.copy(currentPositionMs = clamped)
    }

    fun replay10() {
        val delta = settingsManager.skipBackwardSec.value * 1000L
        val newPos = (_playerState.value.currentPositionMs - delta).coerceAtLeast(0L)
        seekTo(newPos)
    }

    fun forward30() {
        val delta = settingsManager.skipForwardSec.value * 1000L
        val newPos = (_playerState.value.currentPositionMs + delta).coerceAtMost(_playerState.value.totalDurationMs)
        seekTo(newPos)
    }

    fun setSpeed(speed: Float) {
        val currentId = _playerState.value.currentRecordingId
        if (currentId != null) {
            settingsManager.setRecordingSpeed(currentId, speed)
        }
        _playerState.value = _playerState.value.copy(speed = speed)
        // Only apply PlaybackParams immediately while playing; on Android, calling
        // setPlaybackParams on a paused MediaPlayer can unintentionally resume playback.
        synchronized(playerLock) {
            val mp = mediaPlayer
            if (mp != null && isPrepared && _playerState.value.isPlaying) {
                applySpeedLocked(mp, speed)
            }
        }
    }

    private fun applySpeedLocked(mp: MediaPlayer, speed: Float) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                val params = try {
                    mp.playbackParams
                } catch (_: Exception) {
                    PlaybackParams()
                }
                params.speed = speed
                mp.playbackParams = params
            }
        } catch (e: Exception) {
            Log.w(tag, "Cannot set playback speed: ${e.message}")
        }
    }

    private fun startProgressUpdates() {
        progressJob?.cancel()
        progressJob = scope.launch {
            val stepMs = 50L
            while (isActive && _playerState.value.isPlaying) {
                val current = synchronized(playerLock) {
                    val mp = mediaPlayer
                    if (mp != null && isPrepared) {
                        try {
                            mp.currentPosition.toLong()
                        } catch (_: Exception) {
                            null
                        }
                    } else {
                        null
                    }
                }

                if (current == null) {
                    _playerState.value = _playerState.value.copy(isPlaying = false)
                    break
                }

                if (_playerState.value.currentPositionMs != current) {
                    _playerState.value = _playerState.value.copy(currentPositionMs = current)
                }
                delay(stepMs)
            }
        }
    }

    fun resetForRecording(recordingId: Long, durationMs: Long, filePath: String? = null) {
        stop()
        val recordingSpeed = settingsManager.getRecordingSpeed(recordingId)
        synchronized(playerLock) {
            pendingFilePath = filePath?.let { normalizeFilePath(it) }
            loadedRecordingId = null
            loadedFilePath = null
        }
        _playerState.value = PlayerState(
            currentRecordingId = recordingId,
            isPlaying = false,
            currentPositionMs = 0L,
            totalDurationMs = durationMs,
            speed = recordingSpeed
        )
    }

    fun stop() {
        loadGeneration.incrementAndGet()
        progressJob?.cancel()
        progressJob = null
        releaseCurrentPlayerLocked()
        abandonAudioFocus()
        _playerState.value = _playerState.value.copy(isPlaying = false)
    }

    fun release() {
        stop()
    }

    private fun releaseCurrentPlayerLocked() {
        val oldPlayer: MediaPlayer?
        synchronized(playerLock) {
            oldPlayer = mediaPlayer
            mediaPlayer = null
            isPrepared = false
            loadedRecordingId = null
            loadedFilePath = null
        }
        oldPlayer?.let { releasePlayerInstance(it) }
    }

    private fun releasePlayerInstance(mp: MediaPlayer) {
        try {
            if (mp.isPlaying) {
                mp.stop()
            }
        } catch (_: Exception) {}
        try {
            mp.reset()
        } catch (_: Exception) {}
        try {
            mp.release()
        } catch (_: Exception) {}
    }

    private fun requestAudioFocus() {
        val am = audioManager ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                    .setAudioAttributes(playbackAudioAttributes)
                    .setOnAudioFocusChangeListener(audioFocusChangeListener)
                    .build()
                audioFocusRequest = request
                am.requestAudioFocus(request)
            } else {
                @Suppress("DEPRECATION")
                am.requestAudioFocus(
                    audioFocusChangeListener,
                    AudioManager.STREAM_MUSIC,
                    AudioManager.AUDIOFOCUS_GAIN
                )
            }
        } catch (e: Exception) {
            Log.w(tag, "Audio focus request failed: ${e.message}")
        }
    }

    private fun abandonAudioFocus() {
        val am = audioManager ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                audioFocusRequest?.let { am.abandonAudioFocusRequest(it) }
                audioFocusRequest = null
            } else {
                @Suppress("DEPRECATION")
                am.abandonAudioFocus(audioFocusChangeListener)
            }
        } catch (_: Exception) {}
    }
}
