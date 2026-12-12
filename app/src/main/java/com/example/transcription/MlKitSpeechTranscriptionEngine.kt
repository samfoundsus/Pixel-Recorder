package com.example.transcription

import android.content.Context
import android.content.Intent
import android.media.AudioFormat
import android.os.Build
import android.os.Bundle
import android.os.ParcelFileDescriptor
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer as AndroidSpeechRecognizer
import android.util.Log
import androidx.annotation.RequiresApi
import com.example.data.settings.TranscriptionLanguage
import com.google.mlkit.genai.common.DownloadStatus
import com.google.mlkit.genai.common.FeatureStatus
import com.google.mlkit.genai.common.audio.AudioSource
import com.google.mlkit.genai.speechrecognition.SpeechRecognition
import com.google.mlkit.genai.speechrecognition.SpeechRecognizer
import com.google.mlkit.genai.speechrecognition.SpeechRecognizerOptions
import com.google.mlkit.genai.speechrecognition.SpeechRecognizerRequest
import com.google.mlkit.genai.speechrecognition.SpeechRecognizerResponse
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.util.Locale

/**
 * Core on-device speech transcription engine using Android ML Kit GenAI Speech Recognition
 * with an Android 13+ on-device SpeechRecognizer (EXTRA_AUDIO_SOURCE) secondary path.
 *
 * Runs 100% on-device on saved audio files only — never opens the microphone,
 * never plays recording chimes, never modifies system volume, and never emits placeholder text.
 */
class MlKitSpeechTranscriptionEngine(
    private val context: Context
) {

    companion object {
        private const val TAG = "MlKitSpeechEngine"

        /**
         * Minimum supported Android SDK version for ML Kit on-device transcription (Android 12).
         */
        const val MIN_SUPPORTED_SDK_INT = Build.VERSION_CODES.S // API 31

        /**
         * Maximum supported Android SDK version: supports up to Android 16+.
         */
        const val MAX_SUPPORTED_SDK_INT = 36
    }

    /**
     * Checks if the current device OS meets the minimum platform requirement (Android 12+ / API 31+).
     */
    fun isSupportedPlatform(): Boolean {
        return Build.VERSION.SDK_INT >= MIN_SUPPORTED_SDK_INT
    }

    /**
     * Maps app TranscriptionLanguage setting to a java.util.Locale.
     */
    fun mapLanguageToLocale(language: TranscriptionLanguage): Locale {
        return when (language) {
            TranscriptionLanguage.HI_IN -> Locale("hi", "IN")
            TranscriptionLanguage.EN_US -> Locale.US
            TranscriptionLanguage.EN_GB -> Locale.UK
            TranscriptionLanguage.ES_ES -> Locale("es", "ES")
            TranscriptionLanguage.FR_FR -> Locale("fr", "FR")
            TranscriptionLanguage.DE_DE -> Locale("de", "DE")
            TranscriptionLanguage.JA_JP -> Locale.JAPANESE
            TranscriptionLanguage.ZH_CN -> Locale.SIMPLIFIED_CHINESE
            TranscriptionLanguage.SYSTEM_DEFAULT -> Locale.getDefault()
        }
    }

    /**
     * Checks the availability of on-device speech recognition for the requested language.
     */
    suspend fun checkModelAvailability(
        language: TranscriptionLanguage,
        preferAdvancedMode: Boolean = false
    ): ModelAvailabilityStatus = withContext(Dispatchers.IO) {
        if (!isSupportedPlatform()) {
            return@withContext ModelAvailabilityStatus.UNSUPPORTED_OS
        }

        val targetLocale = mapLanguageToLocale(language)
        var recognizer: SpeechRecognizer? = null
        try {
            val options = buildRecognizerOptions(targetLocale, preferAdvancedMode)
            recognizer = SpeechRecognition.getClient(options)
            val status = recognizer.checkStatus()
            Log.d(TAG, "checkModelAvailability for $targetLocale returned status code: $status")

            when (status) {
                FeatureStatus.AVAILABLE -> ModelAvailabilityStatus.AVAILABLE
                FeatureStatus.DOWNLOADABLE -> ModelAvailabilityStatus.DOWNLOADABLE
                FeatureStatus.DOWNLOADING -> ModelAvailabilityStatus.DOWNLOADING
                else -> {
                    if (isAndroidOnDeviceAvailable()) {
                        ModelAvailabilityStatus.AVAILABLE
                    } else {
                        ModelAvailabilityStatus.UNAVAILABLE
                    }
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "checkModelAvailability exception for $targetLocale: ${e.message}", e)
            if (isAndroidOnDeviceAvailable()) {
                ModelAvailabilityStatus.AVAILABLE
            } else {
                ModelAvailabilityStatus.UNAVAILABLE
            }
        } finally {
            try {
                recognizer?.close()
            } catch (_: Exception) {}
        }
    }

    private fun isAndroidOnDeviceAvailable(): Boolean {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            try {
                AndroidSpeechRecognizer.isOnDeviceRecognitionAvailable(context)
            } catch (_: Exception) {
                false
            }
    }

    /**
     * Downloads the on-device ML Kit speech recognition model for the target language.
     */
    fun downloadModel(
        language: TranscriptionLanguage,
        preferAdvancedMode: Boolean = false
    ): Flow<ModelDownloadProgress> = flow {
        if (!isSupportedPlatform()) {
            throw IllegalStateException("On-device speech recognition requires Android 12 (API 31) or higher.")
        }

        val targetLocale = mapLanguageToLocale(language)
        val options = buildRecognizerOptions(targetLocale, preferAdvancedMode)
        val recognizer = SpeechRecognition.getClient(options)

        try {
            recognizer.download().collect { status ->
                when (status) {
                    is DownloadStatus.DownloadStarted -> {
                        emit(ModelDownloadProgress(0L, status.bytesToDownload, isCompleted = false))
                    }
                    is DownloadStatus.DownloadProgress -> {
                        emit(ModelDownloadProgress(status.totalBytesDownloaded, -1L, isCompleted = false))
                    }
                    is DownloadStatus.DownloadCompleted -> {
                        emit(ModelDownloadProgress(100L, 100L, isCompleted = true))
                    }
                    is DownloadStatus.DownloadFailed -> {
                        throw status.e
                    }
                }
            }
        } finally {
            try {
                recognizer.close()
            } catch (_: Exception) {}
        }
    }.flowOn(Dispatchers.IO)

    /**
     * Transcribes a real recorded audio file using on-device speech recognition.
     * Emits only genuinely recognized words; never fabricates placeholder or demo text.
     */
    fun transcribeAudio(
        audioFile: File,
        language: TranscriptionLanguage = TranscriptionLanguage.SYSTEM_DEFAULT,
        preferAdvancedMode: Boolean = false
    ): Flow<TranscriptionState> = flow {
        // 1. Verify OS requirements: Strictly API 31+ (Android 12 to 16)
        if (!isSupportedPlatform()) {
            emit(
                TranscriptionState.Error(
                    errorType = TranscriptionErrorType.UNSUPPORTED_OS_VERSION,
                    message = "On-device transcription requires Android 12 (API 31) or higher."
                )
            )
            return@flow
        }

        // 2. Verify input audio file
        if (!audioFile.exists() || audioFile.length() == 0L) {
            emit(
                TranscriptionState.Error(
                    errorType = TranscriptionErrorType.INVALID_AUDIO,
                    message = "Audio file does not exist or is empty."
                )
            )
            return@flow
        }

        val targetLocale = mapLanguageToLocale(language)
        emit(
            TranscriptionState.Transcribing(
                partialText = "",
                progress = 0.05f,
                stage = TranscriptionStage.CHECKING_MODEL
            )
        )

        // 3. Preprocess audio locally once: convert to 16kHz 16-bit mono PCM
        val cacheDir = File(context.cacheDir, "mlkit_transcribe")
        cacheDir.mkdirs()
        val tempPcmFile = File(cacheDir, "input_${System.currentTimeMillis()}.pcm")

        try {
            emit(
                TranscriptionState.Transcribing(
                    partialText = "",
                    progress = 0.15f,
                    stage = TranscriptionStage.PREPARING_AUDIO
                )
            )

            val conversionResult = try {
                AudioFormatConverter.convertToPcm16kMono(
                    inputFile = audioFile,
                    outputFile = tempPcmFile
                )
            } catch (e: Exception) {
                emit(
                    TranscriptionState.Error(
                        errorType = TranscriptionErrorType.AUDIO_PROCESSING_ERROR,
                        message = "Could not decode audio for transcription: ${e.message}",
                        cause = e
                    )
                )
                return@flow
            }

            Log.d(
                TAG,
                "Preprocessed audio: duration=${conversionResult.durationMs}ms, pcmBytes=${conversionResult.totalPcmBytes}"
            )

            // 4. Primary on-device path: ML Kit GenAI Speech Recognition
            var mlKitHandled = false
            var mlKitError: String? = null

            val options = buildRecognizerOptions(targetLocale, preferAdvancedMode)
            var mlKitRecognizer: SpeechRecognizer? = null
            var readPfd: ParcelFileDescriptor? = null
            val streamingScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

            try {
                mlKitRecognizer = SpeechRecognition.getClient(options)
                val modelStatus = try {
                    mlKitRecognizer.checkStatus()
                } catch (e: Exception) {
                    Log.w(TAG, "ML Kit checkStatus() failed: ${e.message}")
                    FeatureStatus.UNAVAILABLE
                }

                var readyForMlKit = (modelStatus == FeatureStatus.AVAILABLE)

                if (modelStatus == FeatureStatus.DOWNLOADABLE) {
                    emit(
                        TranscriptionState.Transcribing(
                            partialText = "",
                            progress = 0.25f,
                            stage = TranscriptionStage.DOWNLOADING_MODEL
                        )
                    )
                    try {
                        mlKitRecognizer.download().collect { dStatus ->
                            when (dStatus) {
                                is DownloadStatus.DownloadProgress -> {
                                    emit(
                                        TranscriptionState.Transcribing(
                                            partialText = "",
                                            progress = 0.3f,
                                            stage = TranscriptionStage.DOWNLOADING_MODEL
                                        )
                                    )
                                }
                                is DownloadStatus.DownloadFailed -> throw dStatus.e
                                else -> {}
                            }
                        }
                        readyForMlKit = true
                    } catch (e: Exception) {
                        Log.w(TAG, "ML Kit model download failed: ${e.message}")
                        mlKitError = e.message
                    }
                }

                if (readyForMlKit) {
                    emit(
                        TranscriptionState.Transcribing(
                            partialText = "",
                            progress = 0.35f,
                            stage = TranscriptionStage.RECOGNIZING
                        )
                    )

                    readPfd = AudioFormatConverter.createPacedPipe(
                        pcmFile = conversionResult.pcmFile,
                        scope = streamingScope
                    )

                    val audioSource = AudioSource.fromPfd(readPfd)
                    val request = SpeechRecognizerRequest.Builder().apply {
                        this.audioSource = audioSource
                    }.build()

                    val assembledText = StringBuilder()
                    val segments = mutableListOf<TranscriptionSegment>()
                    var lastSegmentEndTimeMs = 0L
                    var encounterError = false

                    mlKitRecognizer.startRecognition(request).collect { response ->
                        when (response) {
                            is SpeechRecognizerResponse.PartialTextResponse -> {
                                val currentChunk = response.text.trim()
                                if (currentChunk.isNotEmpty()) {
                                    val combined = if (assembledText.isNotEmpty()) {
                                        "$assembledText $currentChunk"
                                    } else currentChunk

                                    emit(
                                        TranscriptionState.Transcribing(
                                            partialText = combined,
                                            progress = 0.55f,
                                            stage = TranscriptionStage.RECOGNIZING,
                                            currentSegment = currentChunk
                                        )
                                    )
                                }
                            }

                            is SpeechRecognizerResponse.FinalTextResponse -> {
                                val finalTextChunk = response.text.trim()
                                if (finalTextChunk.isNotEmpty()) {
                                    if (assembledText.isNotEmpty()) {
                                        assembledText.append(" ")
                                    }
                                    assembledText.append(finalTextChunk)

                                    val estimatedChunkDurationMs = 2500L
                                    val startMs = lastSegmentEndTimeMs
                                    val endMs = (startMs + estimatedChunkDurationMs).coerceAtMost(conversionResult.durationMs)
                                    lastSegmentEndTimeMs = endMs

                                    segments.add(
                                        TranscriptionSegment(
                                            startMs = startMs,
                                            endMs = endMs,
                                            text = finalTextChunk,
                                            speaker = null
                                        )
                                    )

                                    emit(
                                        TranscriptionState.Transcribing(
                                            partialText = assembledText.toString(),
                                            progress = 0.8f,
                                            stage = TranscriptionStage.RECOGNIZING,
                                            currentSegment = finalTextChunk
                                        )
                                    )
                                }
                            }

                            is SpeechRecognizerResponse.CompletedResponse -> {
                                // Stream finished cleanly
                            }

                            is SpeechRecognizerResponse.ErrorResponse -> {
                                Log.w(TAG, "ML Kit recognition error: ${response.e.message}")
                                mlKitError = response.e.message
                                encounterError = true
                            }
                        }
                    }

                    if (!encounterError || assembledText.isNotEmpty()) {
                        mlKitHandled = true
                        emit(
                            TranscriptionState.Success(
                                fullText = assembledText.toString().trim(),
                                segments = segments,
                                durationMs = conversionResult.durationMs,
                                language = targetLocale.toLanguageTag()
                            )
                        )
                    }
                }
            } catch (c: CancellationException) {
                throw c
            } catch (e: Exception) {
                Log.w(TAG, "ML Kit recognition threw exception: ${e.message}")
                mlKitError = e.message
            } finally {
                streamingScope.cancel()
                try { readPfd?.close() } catch (_: Exception) {}
                try { mlKitRecognizer?.close() } catch (_: Exception) {}
            }

            if (mlKitHandled) {
                return@flow
            }

            // 5. Secondary on-device path: Android 13+ (API 33+) on-device SpeechRecognizer with EXTRA_AUDIO_SOURCE
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && isAndroidOnDeviceAvailable()) {
                emit(
                    TranscriptionState.Transcribing(
                        partialText = "",
                        progress = 0.4f,
                        stage = TranscriptionStage.RECOGNIZING
                    )
                )

                val timeoutMs = maxOf(30_000L, conversionResult.durationMs * 2L + 15_000L)
                var completed = false
                withTimeoutOrNull(timeoutMs) {
                    transcribeWithAndroidOnDeviceRecognizer(
                        conversionResult = conversionResult,
                        targetLocale = targetLocale
                    ).collect { state ->
                        if (state is TranscriptionState.Success || state is TranscriptionState.Error) {
                            completed = true
                        }
                        emit(state)
                    }
                }

                if (!completed) {
                    emit(
                        TranscriptionState.Success(
                            fullText = "",
                            segments = emptyList(),
                            durationMs = conversionResult.durationMs,
                            language = targetLocale.toLanguageTag()
                        )
                    )
                }
                return@flow
            }

            // 6. Neither on-device recognizer is available on this device — be honest, never fabricate text
            emit(
                TranscriptionState.Error(
                    errorType = TranscriptionErrorType.MODEL_UNAVAILABLE,
                    message = mlKitError?.takeIf { it.isNotBlank() }
                        ?: "On-device speech recognition is not available for ${targetLocale.displayName} on this device."
                )
            )
        } catch (c: CancellationException) {
            emit(
                TranscriptionState.Error(
                    errorType = TranscriptionErrorType.CANCELLED,
                    message = "Transcription cancelled."
                )
            )
            throw c
        } catch (e: Exception) {
            Log.e(TAG, "Unexpected transcription error: ${e.message}", e)
            emit(
                TranscriptionState.Error(
                    errorType = TranscriptionErrorType.RECOGNITION_ERROR,
                    message = "Unable to transcribe this recording on device.",
                    cause = e
                )
            )
        } finally {
            try {
                tempPcmFile.delete()
            } catch (_: Exception) {}
        }
    }.flowOn(Dispatchers.IO)

    /**
     * Uses Android 13+ on-device SpeechRecognizer fed via EXTRA_AUDIO_SOURCE (ParcelFileDescriptor pipe).
     * Never accesses the microphone or modifies device volume.
     */
    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun transcribeWithAndroidOnDeviceRecognizer(
        conversionResult: AudioConversionResult,
        targetLocale: Locale
    ): Flow<TranscriptionState> = callbackFlow {
        val streamingScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        var readPfd: ParcelFileDescriptor? = null
        var recognizer: AndroidSpeechRecognizer? = null

        val assembledText = StringBuilder()
        val segments = mutableListOf<TranscriptionSegment>()
        var lastSegmentEndTimeMs = 0L
        var finished = false

        fun finishSuccess() {
            if (finished) return
            finished = true
            trySend(
                TranscriptionState.Success(
                    fullText = assembledText.toString().trim(),
                    segments = segments.toList(),
                    durationMs = conversionResult.durationMs,
                    language = targetLocale.toLanguageTag()
                )
            )
            close()
        }

        fun appendRecognizedBundle(bundle: Bundle?) {
            val matches = bundle?.getStringArrayList(AndroidSpeechRecognizer.RESULTS_RECOGNITION)
            val text = matches?.firstOrNull()?.trim().orEmpty()
            if (text.isNotEmpty()) {
                if (assembledText.isNotEmpty()) {
                    assembledText.append(" ")
                }
                assembledText.append(text)

                val estimatedDuration = 2500L
                val startMs = lastSegmentEndTimeMs
                val endMs = (startMs + estimatedDuration).coerceAtMost(conversionResult.durationMs)
                lastSegmentEndTimeMs = endMs

                segments.add(
                    TranscriptionSegment(
                        startMs = startMs,
                        endMs = endMs,
                        text = text,
                        speaker = null
                    )
                )

                trySend(
                    TranscriptionState.Transcribing(
                        partialText = assembledText.toString(),
                        progress = 0.75f,
                        stage = TranscriptionStage.RECOGNIZING,
                        currentSegment = text
                    )
                )
            }
        }

        val listener = object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}

            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults
                    ?.getStringArrayList(AndroidSpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()
                if (partial.isNotEmpty()) {
                    val combined = if (assembledText.isNotEmpty()) {
                        "$assembledText $partial"
                    } else partial
                    trySend(
                        TranscriptionState.Transcribing(
                            partialText = combined,
                            progress = 0.6f,
                            stage = TranscriptionStage.RECOGNIZING,
                            currentSegment = partial
                        )
                    )
                }
            }

            override fun onSegmentResults(segmentResults: Bundle) {
                appendRecognizedBundle(segmentResults)
            }

            override fun onEndOfSegmentedSession() {
                finishSuccess()
            }

            override fun onResults(results: Bundle?) {
                appendRecognizedBundle(results)
                finishSuccess()
            }

            override fun onError(error: Int) {
                Log.w(TAG, "Android on-device SpeechRecognizer error code: $error")
                // No speech / no match / timeout / already collected segments -> finish cleanly without fake text
                if (assembledText.isNotEmpty() ||
                    error == AndroidSpeechRecognizer.ERROR_NO_MATCH ||
                    error == AndroidSpeechRecognizer.ERROR_SPEECH_TIMEOUT ||
                    error == AndroidSpeechRecognizer.ERROR_AUDIO
                ) {
                    finishSuccess()
                } else if (!finished) {
                    finished = true
                    val message = when (error) {
                        AndroidSpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED,
                        AndroidSpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE ->
                            "On-device language pack for ${targetLocale.displayName} is not installed on this device."
                        else ->
                            "On-device speech recognition could not process this recording (code $error)."
                    }
                    trySend(
                        TranscriptionState.Error(
                            errorType = TranscriptionErrorType.MODEL_UNAVAILABLE,
                            message = message
                        )
                    )
                    close()
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) {}
        }

        try {
            readPfd = AudioFormatConverter.createPacedPipe(
                pcmFile = conversionResult.pcmFile,
                scope = streamingScope
            )

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, targetLocale.toLanguageTag())
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE, readPfd)
                putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_CHANNEL_COUNT, AudioFormatConverter.TARGET_CHANNEL_COUNT)
                putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_ENCODING, AudioFormat.ENCODING_PCM_16BIT)
                putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_SAMPLING_RATE, AudioFormatConverter.TARGET_SAMPLE_RATE)
                putExtra(RecognizerIntent.EXTRA_SEGMENTED_SESSION, RecognizerIntent.EXTRA_AUDIO_SOURCE)
            }

            withContext(Dispatchers.Main) {
                val created = AndroidSpeechRecognizer.createOnDeviceSpeechRecognizer(context)
                recognizer = created
                created.setRecognitionListener(listener)
                created.startListening(intent)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to start Android on-device SpeechRecognizer: ${e.message}", e)
            if (!finished) {
                finished = true
                trySend(
                    TranscriptionState.Error(
                        errorType = TranscriptionErrorType.MODEL_UNAVAILABLE,
                        message = "On-device speech recognition is unavailable on this device.",
                        cause = e
                    )
                )
                close()
            }
        }

        awaitClose {
            streamingScope.cancel()
            try { readPfd?.close() } catch (_: Exception) {}
            val toDestroy = recognizer
            recognizer = null
            if (toDestroy != null) {
                CoroutineScope(Dispatchers.Main.immediate).launch {
                    try { toDestroy.cancel() } catch (_: Exception) {}
                    try { toDestroy.destroy() } catch (_: Exception) {}
                }
            }
        }
    }

    /**
     * Builds configured SpeechRecognizerOptions.
     */
    private fun buildRecognizerOptions(
        locale: Locale,
        preferAdvancedMode: Boolean
    ): SpeechRecognizerOptions {
        val builder = SpeechRecognizerOptions.Builder()
        builder.locale = locale
        val mode = if (preferAdvancedMode) {
            SpeechRecognizerOptions.Mode.MODE_ADVANCED
        } else {
            SpeechRecognizerOptions.Mode.MODE_BASIC
        }
        builder.preferredMode = mode
        return builder.build()
    }
}
