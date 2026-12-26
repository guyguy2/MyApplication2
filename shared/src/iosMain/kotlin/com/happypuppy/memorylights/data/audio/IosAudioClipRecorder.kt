package com.happypuppy.memorylights.data.audio

import com.happypuppy.memorylights.platform.currentTimeMillis
import com.happypuppy.memorylights.platform.logE
import com.happypuppy.memorylights.platform.logW
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.get
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import platform.AVFAudio.AVAudioEngine
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryAmbient
import platform.AVFAudio.AVAudioSessionCategoryOptionDefaultToSpeaker
import platform.AVFAudio.AVAudioSessionCategoryPlayAndRecord
import platform.AVFAudio.AVAudioSessionRecordPermissionGranted
import platform.AVFAudio.setActive
import platform.Foundation.NSLock
import kotlin.concurrent.Volatile
import kotlin.math.abs
import kotlin.math.roundToInt

private inline fun <T> NSLock.withLock(block: () -> T): T {
    lock()
    return try {
        block()
    } finally {
        unlock()
    }
}

/**
 * Thread-safe capture buffer guarded by [NSLock] so CoreAudio's real-time tap callback
 * and the recording coroutine can append, stop, and snapshot samples without data races.
 */
internal class LockedSampleBuffer(initialCapacity: Int = 0) {
    private val lock = NSLock()
    private val samples = ArrayList<Float>(initialCapacity)
    private var accepting: Boolean = true

    fun appendIfOpen(chunk: FloatArray, canAccept: () -> Boolean): Boolean {
        if (chunk.isEmpty()) return false
        return lock.withLock {
            if (!accepting || !canAccept()) return@withLock false
            for (sample in chunk) {
                samples.add(sample)
            }
            true
        }
    }

    fun stopAndSnapshot(): List<Float> = lock.withLock {
        accepting = false
        samples.toList()
    }

    fun close() {
        lock.withLock {
            accepting = false
        }
    }
}

internal fun shouldReactivateAudioSession(
    cancelRequested: Boolean,
    isActive: Boolean,
): Boolean = !cancelRequested && isActive

internal fun resampleToMonoPcm16(
    input: List<Float>,
    inputRate: Double,
    targetRate: Double,
): ShortArray {
    if (input.isEmpty()) return ShortArray(0)
    if (inputRate <= 0.0 || targetRate <= 0.0 || abs(inputRate - targetRate) < 1.0) {
        return ShortArray(input.size) { i ->
            (input[i] * 32767f).roundToInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
    }
    val ratio = inputRate / targetRate
    val outCount = (input.size / ratio).toInt().coerceAtLeast(1)
    return ShortArray(outCount) { outIdx ->
        val srcPos = outIdx * ratio
        val idx0 = srcPos.toInt().coerceIn(0, input.lastIndex)
        val idx1 = (idx0 + 1).coerceIn(0, input.lastIndex)
        val frac = (srcPos - idx0).toFloat()
        val sample = input[idx0] * (1f - frac) + input[idx1] * frac
        (sample * 32767f).roundToInt()
            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            .toShort()
    }
}

/**
 * iOS [AudioClipRecorder] capturing microphone audio via `AVAudioEngine` input tap,
 * downmixing & linearly resampling to 44.1 kHz mono 16-bit PCM for [AudioPcmProcessor].
 */
@OptIn(ExperimentalForeignApi::class)
class IosAudioClipRecorder : AudioClipRecorder {

    companion object {
        private const val TAG = "IosAudioClipRecorder"
    }

    @Volatile
    private var stopRequested: Boolean = false

    @Volatile
    private var cancelRequested: Boolean = false

    override suspend fun record(
        maxDurationMs: Long,
        sampleRate: Int,
        onProgress: (level: Float, elapsedMs: Long) -> Unit,
    ): RecordingResult = withContext(Dispatchers.IO) {
        stopRequested = false
        cancelRequested = false

        val session = AVAudioSession.sharedInstance()
        if (session.recordPermission != AVAudioSessionRecordPermissionGranted) {
            return@withContext RecordingResult.Error(RecordingErrorReason.PERMISSION_DENIED)
        }

        val engine = AVAudioEngine()
        var tapInstalled = false
        var coroutineCancelled = false
        val captureBuffer = LockedSampleBuffer(initialCapacity = sampleRate * 4)
        var inputSampleRate = sampleRate.toDouble()
        val startMs = currentTimeMillis()

        try {
            val configured = session.setCategory(
                AVAudioSessionCategoryPlayAndRecord,
                withOptions = AVAudioSessionCategoryOptionDefaultToSpeaker,
                error = null,
            )
            if (!configured || !session.setActive(true, error = null)) {
                return@withContext RecordingResult.Error(RecordingErrorReason.AUDIO_FOCUS_DENIED)
            }

            val inputNode = engine.inputNode
            val hwFormat = inputNode.outputFormatForBus(0u)
            if (hwFormat.sampleRate <= 0.0 || hwFormat.channelCount == 0u) {
                return@withContext RecordingResult.Error(RecordingErrorReason.HARDWARE_UNAVAILABLE)
            }
            inputSampleRate = hwFormat.sampleRate

            inputNode.installTapOnBus(
                bus = 0u,
                bufferSize = 1024u,
                format = hwFormat,
            ) { buffer, _ ->
                if (stopRequested || cancelRequested || buffer == null) return@installTapOnBus
                val frames = buffer.frameLength.toInt()
                val channelData = buffer.floatChannelData ?: return@installTapOnBus
                val ch0 = channelData[0] ?: return@installTapOnBus
                if (frames <= 0) return@installTapOnBus

                val chunkFloats = FloatArray(frames)
                val chunkPcm = ShortArray(frames)
                for (i in 0 until frames) {
                    val sample = ch0[i].coerceIn(-1f, 1f)
                    chunkFloats[i] = sample
                    chunkPcm[i] = (sample * 32767f).roundToInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        .toShort()
                }
                if (!captureBuffer.appendIfOpen(chunkFloats) { !stopRequested && !cancelRequested }) {
                    return@installTapOnBus
                }
                val level = AudioPcmProcessor.computeNormalizedLevel(chunkPcm, frames)
                val elapsed = (currentTimeMillis() - startMs).coerceAtMost(maxDurationMs)
                onProgress(level, elapsed)
            }
            tapInstalled = true

            engine.prepare()
            if (!engine.startAndReturnError(null)) {
                return@withContext RecordingResult.Error(RecordingErrorReason.INIT_FAILED)
            }

            while (isActive && !stopRequested && !cancelRequested) {
                val elapsed = currentTimeMillis() - startMs
                if (elapsed >= maxDurationMs) break
                delay(25L)
            }

            if (cancelRequested || !isActive) {
                captureBuffer.close()
                return@withContext RecordingResult.Cancelled
            }

            stopRequested = true
            if (tapInstalled) {
                engine.inputNode.removeTapOnBus(0u)
                tapInstalled = false
            }
            if (engine.running) {
                engine.stop()
            }

            val snapshot = captureBuffer.stopAndSnapshot()
            val resampled = resampleToMonoPcm16(
                input = snapshot,
                inputRate = inputSampleRate,
                targetRate = sampleRate.toDouble(),
            )
            RecordingResult.Captured(samples = resampled, sampleRate = sampleRate)
        } catch (ce: CancellationException) {
            coroutineCancelled = true
            throw ce
        } catch (e: Exception) {
            logE(TAG, "iOS microphone capture failed", e)
            RecordingResult.Error(RecordingErrorReason.READ_FAILED)
        } finally {
            try {
                captureBuffer.close()
                if (tapInstalled) {
                    engine.inputNode.removeTapOnBus(0u)
                    tapInstalled = false
                }
                if (engine.running) {
                    engine.stop()
                }
                session.setCategory(AVAudioSessionCategoryAmbient, error = null)
                if (shouldReactivateAudioSession(
                        cancelRequested = cancelRequested || coroutineCancelled,
                        isActive = isActive,
                    )
                ) {
                    session.setActive(true, error = null)
                }
            } catch (e: Exception) {
                logW(TAG, "Error cleaning up iOS audio capture", e)
            }
        }
    }

    override fun stopRecording() {
        stopRequested = true
    }

    override fun cancelRecording() {
        cancelRequested = true
    }
}
