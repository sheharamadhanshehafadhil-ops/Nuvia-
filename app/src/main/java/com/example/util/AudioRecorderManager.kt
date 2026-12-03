package com.example.util

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import android.util.Log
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
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Recording status states for the STT & Audio Recording feature.
 */
sealed class AudioRecordingState {
    object Idle : AudioRecordingState()
    data class Recording(val durationMs: Long, val normalizedAmplitude: Float) : AudioRecordingState()
    data class Paused(val durationMs: Long) : AudioRecordingState()
    data class Completed(val audioFile: File, val durationMs: Long) : AudioRecordingState()
    data class Error(val message: String) : AudioRecordingState()
}

/**
 * Basic Audio Recording functionality utilizing Android's MediaRecorder subsystem
 * and audio permission checks to prepare for Speech-To-Text (STT) and voice messaging.
 */
class AudioRecorderManager(private val context: Context) {

    companion object {
        private const val TAG = "AudioRecorderManager"
        private const val SAMPLING_RATE_HZ = 44100
        private const val BIT_RATE = 128000
    }

    private var mediaRecorder: MediaRecorder? = null
    private var currentOutputFile: File? = null
    private var recordingStartTime = 0L
    private var pausedDuration = 0L
    private var pauseStartTime = 0L
    private var isPaused = false

    private val _recordingState = MutableStateFlow<AudioRecordingState>(AudioRecordingState.Idle)
    val recordingState: StateFlow<AudioRecordingState> = _recordingState.asStateFlow()

    private val _amplitudeFlow = MutableStateFlow(0f)
    val amplitudeFlow: StateFlow<Float> = _amplitudeFlow.asStateFlow()

    private val _recordingDurationMs = MutableStateFlow(0L)
    val recordingDurationMs: StateFlow<Long> = _recordingDurationMs.asStateFlow()

    private var pollingJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.Default)

    /**
     * Starts audio recording to an M4A/AAC file in cache dir.
     * Requires RECORD_AUDIO permission before invocation.
     */
    fun startRecording(customFileName: String? = null): Result<File> {
        if (!AudioPermissionHelper.hasRecordAudioPermission(context)) {
            val errorMsg = "Microphone permission is required to record audio."
            _recordingState.value = AudioRecordingState.Error(errorMsg)
            return Result.failure(SecurityException(errorMsg))
        }

        stopAndReleaseRecorder()

        return try {
            val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val fileName = customFileName ?: "AUDIO_STT_$timeStamp.m4a"
            val outputDir = File(context.cacheDir, "audio_recordings").apply {
                if (!exists()) mkdirs()
            }
            val file = File(outputDir, fileName)
            currentOutputFile = file

            val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }

            recorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioSamplingRate(SAMPLING_RATE_HZ)
                setAudioEncodingBitRate(BIT_RATE)
                setOutputFile(file.absolutePath)
                prepare()
                start()
            }

            mediaRecorder = recorder
            recordingStartTime = System.currentTimeMillis()
            pausedDuration = 0L
            isPaused = false
            _recordingState.value = AudioRecordingState.Recording(0L, 0f)

            startAmplitudePolling()

            Log.i(TAG, "Audio recording started successfully: ${file.absolutePath}")
            Result.success(file)
        } catch (e: IOException) {
            Log.e(TAG, "Failed to start recording: ${e.message}", e)
            stopAndReleaseRecorder()
            _recordingState.value = AudioRecordingState.Error("Failed to initialize audio recorder: ${e.message}")
            Result.failure(e)
        } catch (e: Exception) {
            Log.e(TAG, "Unexpected error starting recording: ${e.message}", e)
            stopAndReleaseRecorder()
            _recordingState.value = AudioRecordingState.Error(e.message ?: "Recording failed")
            Result.failure(e)
        }
    }

    /**
     * Pauses current recording if supported on Android 7.0+ (API 24+).
     */
    fun pauseRecording() {
        if (mediaRecorder != null && !isPaused && Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            try {
                mediaRecorder?.pause()
                isPaused = true
                pauseStartTime = System.currentTimeMillis()
                val totalDuration = (pauseStartTime - recordingStartTime) - pausedDuration
                _recordingState.value = AudioRecordingState.Paused(totalDuration)
                Log.d(TAG, "Recording paused at $totalDuration ms")
            } catch (e: Exception) {
                Log.w(TAG, "Failed to pause recording: ${e.message}")
            }
        }
    }

    /**
     * Resumes a paused recording.
     */
    fun resumeRecording() {
        if (mediaRecorder != null && isPaused && Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            try {
                mediaRecorder?.resume()
                isPaused = false
                pausedDuration += (System.currentTimeMillis() - pauseStartTime)
                val totalDuration = (System.currentTimeMillis() - recordingStartTime) - pausedDuration
                _recordingState.value = AudioRecordingState.Recording(totalDuration, _amplitudeFlow.value)
                Log.d(TAG, "Recording resumed")
            } catch (e: Exception) {
                Log.w(TAG, "Failed to resume recording: ${e.message}")
            }
        }
    }

    /**
     * Stops audio recording, releases hardware resources, and returns the recorded file.
     */
    fun stopRecording(): File? {
        pollingJob?.cancel()
        pollingJob = null

        val file = currentOutputFile
        val totalDuration = if (recordingStartTime > 0) {
            (System.currentTimeMillis() - recordingStartTime) - pausedDuration
        } else 0L

        try {
            mediaRecorder?.apply {
                try {
                    stop()
                } catch (e: Exception) {
                    Log.w(TAG, "MediaRecorder stop failed (possibly too short): ${e.message}")
                }
                release()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Error releasing media recorder: ${e.message}")
        } finally {
            mediaRecorder = null
        }

        if (file != null && file.exists() && file.length() > 0) {
            _recordingState.value = AudioRecordingState.Completed(file, totalDuration)
            _recordingDurationMs.value = totalDuration
            Log.i(TAG, "Recording completed: ${file.name} (${file.length()} bytes, $totalDuration ms)")
            return file
        } else {
            _recordingState.value = AudioRecordingState.Idle
            return null
        }
    }

    /**
     * Cancels recording and deletes the temporary audio file.
     */
    fun cancelRecording() {
        pollingJob?.cancel()
        pollingJob = null

        try {
            mediaRecorder?.apply {
                try {
                    stop()
                } catch (e: Exception) {
                    // Ignore stop error on cancellation
                }
                release()
            }
        } catch (e: Exception) {
            // Ignore
        } finally {
            mediaRecorder = null
        }

        currentOutputFile?.let {
            if (it.exists()) it.delete()
        }
        currentOutputFile = null
        _recordingState.value = AudioRecordingState.Idle
        _amplitudeFlow.value = 0f
        _recordingDurationMs.value = 0L
    }

    private fun startAmplitudePolling() {
        pollingJob?.cancel()
        pollingJob = scope.launch {
            while (isActive && mediaRecorder != null) {
                if (!isPaused) {
                    val currentDuration = (System.currentTimeMillis() - recordingStartTime) - pausedDuration
                    _recordingDurationMs.value = currentDuration

                    val maxAmp = try {
                        mediaRecorder?.maxAmplitude ?: 0
                    } catch (e: Exception) {
                        0
                    }

                    // Normalize amplitude from 0..32767 to 0f..1f with non-linear scale for visual responsiveness
                    val normalized = (maxAmp / 32767f).coerceIn(0f, 1f)
                    _amplitudeFlow.value = normalized
                    _recordingState.value = AudioRecordingState.Recording(currentDuration, normalized)
                }
                delay(80)
            }
        }
    }

    private fun stopAndReleaseRecorder() {
        pollingJob?.cancel()
        pollingJob = null
        try {
            mediaRecorder?.release()
        } catch (e: Exception) {
            // Ignore
        }
        mediaRecorder = null
    }

    fun isRecording(): Boolean {
        return _recordingState.value is AudioRecordingState.Recording
    }
}
