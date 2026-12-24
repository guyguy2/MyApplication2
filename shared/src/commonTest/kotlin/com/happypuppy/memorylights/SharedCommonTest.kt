package com.happypuppy.memorylights

import com.happypuppy.memorylights.data.audio.AudioPcmProcessor
import com.happypuppy.memorylights.domain.enums.CustomSoundSlot
import com.happypuppy.memorylights.domain.enums.SimonButton
import com.happypuppy.memorylights.platform.PlatformStore
import com.happypuppy.memorylights.platform.currentPlatformStore
import com.happypuppy.memorylights.platform.formatFixedDecimal
import com.happypuppy.memorylights.ui.screens.PRIVACY_POLICY_URL
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class SharedCommonTest {

    @Test
    fun aboutPrivacyUrlAndPlatformStoreAreValid() {
        assertEquals("https://guyguy2.github.io/MemoryLights/privacy.html", PRIVACY_POLICY_URL)
        assertTrue(currentPlatformStore() in PlatformStore.entries)
    }

    @Test
    fun formatFixedDecimalRoundsCleanly() {
        assertEquals("0.0", formatFixedDecimal(0.0, 1))
        assertEquals("3.5", formatFixedDecimal(3.46, 1))
        assertEquals("1.25", formatFixedDecimal(1.254, 2))
        assertEquals("1.26", formatFixedDecimal(1.256, 2))
        assertEquals("-2.10", formatFixedDecimal(-2.1, 2))
    }

    @Test
    fun encodeAndReadWavDurationRoundTripsInCommonKotlin() {
        val sampleRate = 44_100
        val halfSecond = ShortArray(sampleRate / 2) { i ->
            if (i % 2 == 0) 10_000 else -10_000
        }
        val wav = AudioPcmProcessor.encodeWav(halfSecond, sampleRate)
        val durationMs = AudioPcmProcessor.readWavDurationMs(wav)
        assertNotNull(durationMs)
        assertEquals(500L, durationMs)
    }

    @Test
    fun melodyPitchRatesStayWithinValidPlaybackRange() {
        SimonButton.entries.forEach { button ->
            val rate = CustomSoundSlot.melodyPitchRateFor(button)
            assertEquals(true, rate in 0.5f..2.0f)
        }
    }
}
