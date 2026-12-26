package com.happypuppy.memorylights.data.manager

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.SoundPool
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.happypuppy.memorylights.domain.enums.SimonButton
import io.mockk.Runs
import io.mockk.clearMocks
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class SimonSoundManagerTest {

    private lateinit var context: Context
    private lateinit var audioManager: AudioManager
    private lateinit var vibratorManager: VibratorManager
    private lateinit var vibrator: Vibrator
    private lateinit var soundPool: SoundPool
    private lateinit var audioAttributes: AudioAttributes
    private lateinit var audioFocusRequest: AudioFocusRequest
    private lateinit var soundManager: SimonSoundManager

    @Before
    fun setUp() {
        context = mockk(relaxed = true)
        audioManager = mockk(relaxed = true)
        vibratorManager = mockk(relaxed = true)
        vibrator = mockk(relaxed = true)
        soundPool = mockk(relaxed = true)
        audioAttributes = mockk(relaxed = true)
        audioFocusRequest = mockk(relaxed = true)

        every { context.applicationContext } returns context
        every { context.getSystemService(Context.AUDIO_SERVICE) } returns audioManager
        every { context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) } returns vibratorManager
        every { vibratorManager.defaultVibrator } returns vibrator
        every { vibrator.hasVibrator() } returns true
        every {
            audioManager.requestAudioFocus(any<AudioFocusRequest>())
        } returns AudioManager.AUDIOFOCUS_REQUEST_GRANTED

        val loadListenerSlot = slot<SoundPool.OnLoadCompleteListener>()
        every { soundPool.setOnLoadCompleteListener(capture(loadListenerSlot)) } just Runs

        var nextSampleId = 1
        every { soundPool.load(any<Context>(), any<Int>(), any<Int>()) } answers { nextSampleId++ }
        every { soundPool.play(any(), any(), any(), any(), any(), any()) } returns 101

        soundManager = SimonSoundManager(
            context = context,
            customSoundRepository = null,
            soundPoolFactory = { soundPool },
            audioAttributesFactory = { audioAttributes },
            audioFocusRequestFactory = { _, _ -> audioFocusRequest }
        )

        for (sampleId in 1 until nextSampleId) {
            loadListenerSlot.captured.onLoadComplete(soundPool, sampleId, 0)
        }
    }

    @Test
    fun `AUDIOFOCUS_LOSS_TRANSIENT pauses playback without abandoning audio focus`() {
        assertTrue(soundManager.requestAudioFocus())
        soundManager.playSound(SimonButton.GREEN, isPlayerPressed = false)
        clearMocks(soundPool, audioManager, vibrator, answers = false)

        soundManager.audioFocusChangeListener.onAudioFocusChange(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT)

        assertTrue(soundManager.isPaused)
        assertFalse(soundManager.hasAudioFocus)
        assertFalse(soundManager.canVibrate())
        verify(exactly = 1) { soundPool.stop(101) }
        verify(exactly = 1) { soundPool.autoPause() }
        verify(exactly = 0) { audioManager.abandonAudioFocusRequest(any()) }

        // While paused by transient focus loss, neither audio nor haptics fire.
        soundManager.playSound(SimonButton.GREEN, isPlayerPressed = true)
        verify(exactly = 0) { soundPool.play(any(), any(), any(), any(), any(), any()) }
        verify(exactly = 0) { vibrator.vibrate(anyNullable<VibrationEffect>()) }
    }

    @Test
    fun `AUDIOFOCUS_GAIN after transient loss restores playback and haptics without re-requesting focus`() {
        assertTrue(soundManager.requestAudioFocus())
        soundManager.audioFocusChangeListener.onAudioFocusChange(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT)
        assertTrue(soundManager.isPaused)
        assertFalse(soundManager.canVibrate())

        clearMocks(soundPool, audioManager, vibrator, answers = false)

        soundManager.audioFocusChangeListener.onAudioFocusChange(AudioManager.AUDIOFOCUS_GAIN)

        assertFalse(soundManager.isPaused)
        assertTrue(soundManager.hasAudioFocus)
        assertTrue(soundManager.canVibrate())
        verify(exactly = 1) { soundPool.autoResume() }
        verify(exactly = 0) { audioManager.requestAudioFocus(any<AudioFocusRequest>()) }

        // Audio and haptics work again after transient focus gain.
        soundManager.playSound(SimonButton.GREEN, isPlayerPressed = true)
        verify(atLeast = 1) { soundPool.play(any(), any(), any(), any(), any(), any()) }
        verify(exactly = 1) { vibrator.vibrate(anyNullable<VibrationEffect>()) }
    }

    @Test
    fun `AUDIOFOCUS_LOSS permanent pauses playback and abandons audio focus`() {
        assertTrue(soundManager.requestAudioFocus())
        clearMocks(soundPool, audioManager, answers = false)

        soundManager.audioFocusChangeListener.onAudioFocusChange(AudioManager.AUDIOFOCUS_LOSS)

        assertTrue(soundManager.isPaused)
        assertFalse(soundManager.hasAudioFocus)
        assertFalse(soundManager.canVibrate())
        verify(exactly = 1) { soundPool.autoPause() }
        verify(exactly = 1) { audioManager.abandonAudioFocusRequest(audioFocusRequest) }
    }
}
