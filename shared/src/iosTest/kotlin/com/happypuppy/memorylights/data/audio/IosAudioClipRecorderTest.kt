package com.happypuppy.memorylights.data.audio

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class IosAudioClipRecorderTest {

    @Test
    fun lockedSampleBufferStopAndSnapshotIsThreadSafeUnderConcurrentAppends() = runBlocking {
        val buffer = LockedSampleBuffer(initialCapacity = 1024)
        val chunkSize = 64
        val firstBatchWritten = CompletableDeferred<Unit>()
        val snapshotTaken = CompletableDeferred<Unit>()

        val producer = launch(Dispatchers.Default) {
            var chunkIndex = 0
            while (chunkIndex < 500) {
                val value = ((chunkIndex % 100) + 1) / 100f
                val chunk = FloatArray(chunkSize) { value }
                val accepted = buffer.appendIfOpen(chunk) { true }
                if (chunkIndex == 10) {
                    firstBatchWritten.complete(Unit)
                }
                if (!accepted && snapshotTaken.isCompleted) {
                    break
                }
                chunkIndex++
            }
            firstBatchWritten.complete(Unit)
        }

        firstBatchWritten.await()
        val snapshot = withContext(Dispatchers.IO) {
            buffer.stopAndSnapshot()
        }
        snapshotTaken.complete(Unit)
        producer.join()

        assertTrue(snapshot.isNotEmpty(), "Expected at least one chunk before stop")
        assertEquals(0, snapshot.size % chunkSize, "Snapshot size must be a whole multiple of chunkSize")

        for (offset in snapshot.indices step chunkSize) {
            val expected = snapshot[offset]
            for (i in 0 until chunkSize) {
                assertEquals(expected, snapshot[offset + i], "Torn chunk detected at offset $offset")
            }
        }

        val snapshotSizeBefore = snapshot.size
        val acceptedAfterStop = buffer.appendIfOpen(FloatArray(chunkSize) { 0.5f }) { true }
        assertFalse(acceptedAfterStop, "Buffer must reject appends after stopAndSnapshot")
        assertEquals(snapshotSizeBefore, snapshot.size)
    }

    @Test
    fun lockedSampleBufferRejectsAppendsWhenGuardPredicateIsFalseOrClosed() {
        val buffer = LockedSampleBuffer(initialCapacity = 16)
        assertTrue(buffer.appendIfOpen(floatArrayOf(0.25f, -0.25f)) { true })
        assertFalse(buffer.appendIfOpen(floatArrayOf(0.75f)) { false })

        buffer.close()
        assertFalse(buffer.appendIfOpen(floatArrayOf(0.5f)) { true })

        val snapshot = buffer.stopAndSnapshot()
        assertEquals(listOf(0.25f, -0.25f), snapshot)
    }

    @Test
    fun resampleToMonoPcm16HandlesEmptyAndSameRate() {
        assertEquals(0, resampleToMonoPcm16(emptyList(), 44_100.0, 44_100.0).size)

        val pcm = resampleToMonoPcm16(
            input = listOf(0f, 1f, -1f, 0.5f, -0.5f),
            inputRate = 44_100.0,
            targetRate = 44_100.0,
        )
        assertContentEquals(
            shortArrayOf(0, 32767, -32767, 16384, -16383),
            pcm,
        )
    }

    @Test
    fun resampleToMonoPcm16ResamplesLinearlyAcrossRates() {
        // Downsample 48 kHz -> 24 kHz (2:1 ratio)
        val downsampled = resampleToMonoPcm16(
            input = listOf(0f, 0.5f, 1f, 0.5f),
            inputRate = 48_000.0,
            targetRate = 24_000.0,
        )
        assertContentEquals(shortArrayOf(0, 32767), downsampled)

        // Downsample 48 kHz -> 44.1 kHz (typical iOS hardware mic rate to target rate)
        val input48k = List(480) { i -> i / 479f }
        val resampled44k = resampleToMonoPcm16(
            input = input48k,
            inputRate = 48_000.0,
            targetRate = 44_100.0,
        )
        assertTrue(resampled44k.size in 440..441, "Expected 440 or 441 samples, got ${resampled44k.size}")
        assertEquals(0.toShort(), resampled44k.first())
        assertTrue(resampled44k.last() > 32_000)
        for (i in 1 until resampled44k.size) {
            assertTrue(resampled44k[i] >= resampled44k[i - 1], "Expected monotonic ramp at index $i")
        }
    }

    @Test
    fun shouldReactivateAudioSessionReturnsTrueOnlyOnActiveNormalCompletion() {
        assertTrue(shouldReactivateAudioSession(cancelRequested = false, isActive = true))
        assertFalse(shouldReactivateAudioSession(cancelRequested = true, isActive = true))
        assertFalse(shouldReactivateAudioSession(cancelRequested = false, isActive = false))
        assertFalse(shouldReactivateAudioSession(cancelRequested = true, isActive = false))
    }
}
