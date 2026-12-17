package com.happypuppy.memorylights.data.audio

import com.happypuppy.memorylights.domain.GameConstants
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Outcome of processing raw 16-bit mono PCM audio captured from the microphone.
 */
sealed interface AudioProcessResult {
    data class Success(
        val pcmSamples: ShortArray,
        val wavBytes: ByteArray,
        val durationMs: Long,
        val wasTruncated: Boolean
    ) : AudioProcessResult {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is Success) return false
            return pcmSamples.contentEquals(other.pcmSamples) &&
                wavBytes.contentEquals(other.wavBytes) &&
                durationMs == other.durationMs &&
                wasTruncated == other.wasTruncated
        }

        override fun hashCode(): Int {
            var result = pcmSamples.contentHashCode()
            result = 31 * result + wavBytes.contentHashCode()
            result = 31 * result + durationMs.hashCode()
            result = 31 * result + wasTruncated.hashCode()
            return result
        }
    }

    data object TooQuiet : AudioProcessResult

    data class TooShort(
        val durationMs: Long,
        val minDurationMs: Long
    ) : AudioProcessResult
}

/**
 * Pure-Kotlin PCM DSP pipeline for user-recorded custom sounds.
 *
 * Performs DC-offset removal, too-quiet detection (-40 dBFS floor), leading and
 * trailing silence trimming (8% of peak + absolute floor, 5 ms pre-roll), duration
 * validation, over-max truncation with 20 ms cosine fade-out, 5 ms cosine fade-in,
 * peak normalization to -1.0 dBFS, and 44.1 kHz 16-bit mono PCM WAV encoding.
 */
object AudioPcmProcessor {

    private const val FULL_SCALE_MAX = 32767.0
    private const val WAV_HEADER_BYTES = 44
    private const val PCM_CHANNELS = 1
    private const val PCM_BITS_PER_SAMPLE = 16
    private const val BYTES_PER_SAMPLE = 2

    fun process(
        rawSamples: ShortArray,
        minDurationMs: Long,
        maxDurationMs: Long,
        sampleRate: Int = GameConstants.CUSTOM_AUDIO_SAMPLE_RATE
    ): AudioProcessResult {
        if (rawSamples.isEmpty() || sampleRate <= 0) {
            return AudioProcessResult.TooQuiet
        }

        // 1. Remove DC offset in double precision.
        var sum = 0.0
        for (sample in rawSamples) {
            sum += sample.toDouble()
        }
        val mean = sum / rawSamples.size

        val centered = DoubleArray(rawSamples.size)
        var peak = 0.0
        for (i in rawSamples.indices) {
            val value = rawSamples[i].toDouble() - mean
            centered[i] = value
            val magnitude = abs(value)
            if (magnitude > peak) {
                peak = magnitude
            }
        }

        // 2. Reject silent or too-quiet clips (peak below -40 dBFS).
        if (peak <= 0.0) {
            return AudioProcessResult.TooQuiet
        }
        val peakDbfs = 20.0 * log10(peak / FULL_SCALE_MAX)
        if (peakDbfs < GameConstants.CUSTOM_TOO_QUIET_DBFS) {
            return AudioProcessResult.TooQuiet
        }

        // 3. Trim leading and trailing silence using relative (8% of peak) + absolute floor.
        val threshold = max(
            peak * GameConstants.CUSTOM_TRIM_RELATIVE_THRESHOLD,
            GameConstants.CUSTOM_TRIM_ABSOLUTE_FLOOR
        )
        var firstAbove = -1
        var lastAbove = -1
        for (i in centered.indices) {
            if (abs(centered[i]) >= threshold) {
                if (firstAbove == -1) {
                    firstAbove = i
                }
                lastAbove = i
            }
        }
        if (firstAbove == -1 || lastAbove < firstAbove) {
            return AudioProcessResult.TooQuiet
        }

        val preRollSamples = ((sampleRate.toLong() * GameConstants.CUSTOM_TRIM_PRE_ROLL_MS) / 1000L).toInt()
        val trimStart = max(0, firstAbove - preRollSamples)
        val trimEnd = min(centered.lastIndex, lastAbove + preRollSamples)
        val trimmedCount = trimEnd - trimStart + 1
        val trimmedDurationMs = (trimmedCount.toLong() * 1000L) / sampleRate

        // 4. Validate minimum duration AFTER silence trimming.
        val minSamples = ((minDurationMs * sampleRate.toLong()) / 1000L).toInt()
        if (trimmedCount < minSamples) {
            return AudioProcessResult.TooShort(
                durationMs = trimmedDurationMs,
                minDurationMs = minDurationMs
            )
        }

        // 5. Truncate over-max clips to the slot cap.
        val maxSamples = ((maxDurationMs * sampleRate.toLong()) / 1000L).toInt()
        val wasTruncated = trimmedCount > maxSamples
        val finalCount = min(trimmedCount, maxSamples)
        val slice = DoubleArray(finalCount)
        var sliceSum = 0.0
        for (i in 0 until finalCount) {
            val value = centered[trimStart + i]
            slice[i] = value
            sliceSum += value
        }

        // 6. Re-center DC offset on the trimmed slice before applying fades.
        val sliceMean = sliceSum / finalCount
        for (i in 0 until finalCount) {
            slice[i] -= sliceMean
        }

        // 7. Apply smooth half-cosine fade-in (5 ms) and fade-out (20 ms on truncation, 5 ms tail).
        val fadeInSamples = min(
            finalCount / 2,
            ((sampleRate.toLong() * GameConstants.CUSTOM_TRIM_FADE_IN_MS) / 1000L).toInt()
        )
        for (i in 0 until fadeInSamples) {
            val gain = 0.5 * (1.0 - cos(PI * i.toDouble() / fadeInSamples.toDouble()))
            slice[i] *= gain
        }

        val fadeOutMs = if (wasTruncated) {
            GameConstants.CUSTOM_TRIM_FADE_OUT_MS
        } else {
            GameConstants.CUSTOM_TRIM_TAIL_FADE_OUT_MS
        }
        val fadeOutSamples = min(
            finalCount / 2,
            ((sampleRate.toLong() * fadeOutMs) / 1000L).toInt()
        )
        for (i in 0 until fadeOutSamples) {
            val gain = 0.5 * (1.0 - cos(PI * i.toDouble() / fadeOutSamples.toDouble()))
            slice[finalCount - 1 - i] *= gain
        }

        // 8. Peak-normalize to -1.0 dBFS (matching built-in sound packs).
        var postFadePeak = 0.0
        for (value in slice) {
            val magnitude = abs(value)
            if (magnitude > postFadePeak) {
                postFadePeak = magnitude
            }
        }
        if (postFadePeak <= 0.0) {
            return AudioProcessResult.TooQuiet
        }

        val targetPeak = FULL_SCALE_MAX * 10.0.pow(GameConstants.CUSTOM_TARGET_PEAK_DBFS / 20.0)
        val scale = targetPeak / postFadePeak
        val pcmSamples = ShortArray(finalCount) { i ->
            (slice[i] * scale)
                .roundToInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }

        val wavBytes = encodeWav(pcmSamples, sampleRate)
        val finalDurationMs = (finalCount.toLong() * 1000L) / sampleRate
        return AudioProcessResult.Success(
            pcmSamples = pcmSamples,
            wavBytes = wavBytes,
            durationMs = finalDurationMs,
            wasTruncated = wasTruncated
        )
    }

    /**
     * Encode 16-bit mono PCM samples into a canonical 44-byte RIFF/WAVE file.
     */
    fun encodeWav(
        samples: ShortArray,
        sampleRate: Int = GameConstants.CUSTOM_AUDIO_SAMPLE_RATE
    ): ByteArray {
        val dataSize = samples.size * BYTES_PER_SAMPLE
        val byteRate = sampleRate * PCM_CHANNELS * BYTES_PER_SAMPLE
        val blockAlign = PCM_CHANNELS * BYTES_PER_SAMPLE
        val out = ByteArray(WAV_HEADER_BYTES + dataSize)
        var pos = 0

        fun putAscii(text: String) {
            for (ch in text) out[pos++] = ch.code.toByte()
        }
        fun putShortLe(v: Int) {
            out[pos++] = (v and 0xFF).toByte()
            out[pos++] = ((v ushr 8) and 0xFF).toByte()
        }
        fun putIntLe(v: Int) {
            out[pos++] = (v and 0xFF).toByte()
            out[pos++] = ((v ushr 8) and 0xFF).toByte()
            out[pos++] = ((v ushr 16) and 0xFF).toByte()
            out[pos++] = ((v ushr 24) and 0xFF).toByte()
        }

        // RIFF header
        putAscii("RIFF")
        putIntLe(36 + dataSize)
        putAscii("WAVE")

        // fmt subchunk
        putAscii("fmt ")
        putIntLe(16) // PCM fmt chunk size
        putShortLe(1) // AudioFormat = 1 (PCM)
        putShortLe(PCM_CHANNELS)
        putIntLe(sampleRate)
        putIntLe(byteRate)
        putShortLe(blockAlign)
        putShortLe(PCM_BITS_PER_SAMPLE)

        // data subchunk
        putAscii("data")
        putIntLe(dataSize)
        for (sample in samples) {
            putShortLe(sample.toInt())
        }

        return out
    }

    private fun readShortLe(bytes: ByteArray, offset: Int): Int =
        (bytes[offset].toInt() and 0xFF) or (bytes[offset + 1].toInt() shl 8)

    private fun readIntLe(bytes: ByteArray, offset: Int): Int =
        (bytes[offset].toInt() and 0xFF) or
            ((bytes[offset + 1].toInt() and 0xFF) shl 8) or
            ((bytes[offset + 2].toInt() and 0xFF) shl 16) or
            (bytes[offset + 3].toInt() shl 24)

    /**
     * Parse duration in milliseconds from a RIFF/WAVE byte array, or null if malformed.
     */
    fun readWavDurationMs(bytes: ByteArray): Long? {
        if (bytes.size < WAV_HEADER_BYTES) return null
        val riff = bytes.decodeToString(0, 4)
        val wave = bytes.decodeToString(8, 12)
        if (riff != "RIFF" || wave != "WAVE") return null

        val channels = readShortLe(bytes, 22)
        val sampleRate = readIntLe(bytes, 24)
        val bitsPerSample = readShortLe(bytes, 34)
        if (channels <= 0 || sampleRate <= 0 || bitsPerSample <= 0) return null

        var offset = 12
        while (offset + 8 <= bytes.size) {
            val chunkId = bytes.decodeToString(offset, offset + 4)
            val chunkSize = readIntLe(bytes, offset + 4)
            if (chunkSize < 0) return null
            if (chunkId == "data") {
                val bytesPerFrame = channels * (bitsPerSample / 8)
                if (bytesPerFrame <= 0) return null
                val availableDataBytes = min(chunkSize, bytes.size - (offset + 8))
                val frameCount = availableDataBytes.toLong() / bytesPerFrame.toLong()
                return (frameCount * 1000L) / sampleRate.toLong()
            }
            offset += 8 + chunkSize + (chunkSize and 1)
        }
        return null
    }

    /**
     * Compute a perceptual [0f..1f] input level for the live recording meter from an RMS window.
     */
    fun computeNormalizedLevel(samples: ShortArray, count: Int = samples.size): Float {
        val length = min(count, samples.size)
        if (length <= 0) return 0f
        var sumSquares = 0.0
        for (i in 0 until length) {
            val normalized = samples[i].toDouble() / FULL_SCALE_MAX
            sumSquares += normalized * normalized
        }
        val rms = sqrt(sumSquares / length)
        if (rms <= 1e-5) return 0f
        val dbfs = 20.0 * log10(rms)
        // Map [-50 dBFS .. -3 dBFS] linearly into [0f .. 1f]
        return ((dbfs + 50.0) / 47.0).toFloat().coerceIn(0f, 1f)
    }
}
