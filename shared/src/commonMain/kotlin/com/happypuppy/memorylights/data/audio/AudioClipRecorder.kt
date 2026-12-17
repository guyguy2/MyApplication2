package com.happypuppy.memorylights.data.audio

import com.happypuppy.memorylights.domain.GameConstants

/**
 * Failure categories surfaced when microphone capture cannot complete.
 */
enum class RecordingErrorReason {
    PERMISSION_DENIED,
    HARDWARE_UNAVAILABLE,
    INIT_FAILED,
    READ_FAILED,
    AUDIO_FOCUS_DENIED
}

/**
 * Result of a single microphone capture attempt.
 */
sealed interface RecordingResult {
    data class Captured(val samples: ShortArray, val sampleRate: Int) : RecordingResult {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is Captured) return false
            return samples.contentEquals(other.samples) && sampleRate == other.sampleRate
        }

        override fun hashCode(): Int = 31 * samples.contentHashCode() + sampleRate
    }

    data object Cancelled : RecordingResult

    data class Error(val reason: RecordingErrorReason) : RecordingResult
}

/**
 * Abstraction over microphone PCM capture so ViewModels and UI tests can inject fakes.
 */
interface AudioClipRecorder {
    suspend fun record(
        maxDurationMs: Long = GameConstants.CUSTOM_RECORDING_WINDOW_MS,
        sampleRate: Int = GameConstants.CUSTOM_AUDIO_SAMPLE_RATE,
        onProgress: (level: Float, elapsedMs: Long) -> Unit = { _, _ -> }
    ): RecordingResult

    fun stopRecording()

    fun cancelRecording()
}
