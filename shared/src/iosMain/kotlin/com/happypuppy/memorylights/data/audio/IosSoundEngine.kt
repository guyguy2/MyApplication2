package com.happypuppy.memorylights.data.audio

import com.happypuppy.memorylights.data.repository.CustomSoundRepository
import com.happypuppy.memorylights.domain.enums.CustomSoundSlot
import com.happypuppy.memorylights.domain.enums.SimonButton
import com.happypuppy.memorylights.domain.enums.SoundPack
import com.happypuppy.memorylights.platform.SoundEngine
import com.happypuppy.memorylights.platform.logD
import com.happypuppy.memorylights.platform.logE
import com.happypuppy.memorylights.platform.logW
import kotlinx.cinterop.ExperimentalForeignApi
import platform.AVFAudio.AVAudioEngine
import platform.AVFAudio.AVAudioFile
import platform.AVFAudio.AVAudioFormat
import platform.AVFAudio.AVAudioPCMBuffer
import platform.AVFAudio.AVAudioPlayerNode
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryAmbient
import platform.AVFAudio.AVAudioUnitVarispeed
import platform.AVFAudio.setActive
import platform.Foundation.NSBundle
import platform.Foundation.NSURL
import platform.UIKit.UIImpactFeedbackGenerator
import platform.UIKit.UIImpactFeedbackStyle
import platform.UIKit.UINotificationFeedbackGenerator
import platform.UIKit.UINotificationFeedbackType

/**
 * iOS SoundEngine backed by `AVAudioEngine`, preloaded `AVAudioPCMBuffer`s,
 * a polyphonic pool of `AVAudioPlayerNode` + `AVAudioUnitVarispeed` voices
 * (supporting 1-Sound Melody pitch scaling), and UIKit haptic feedback.
 */
@OptIn(ExperimentalForeignApi::class)
class IosSoundEngine(
    private val customSoundRepository: CustomSoundRepository? = null,
) : SoundEngine {

    companion object {
        private const val TAG = "IosSoundEngine"
        private const val VOICE_COUNT = 6
        private const val SOUNDS_SUBDIR = "Sounds"
    }

    private data class Voice(
        val player: AVAudioPlayerNode,
        val varispeed: AVAudioUnitVarispeed,
    )

    private val engine = AVAudioEngine()
    private val monoFormat = AVAudioFormat(
        standardFormatWithSampleRate = 44_100.0,
        channels = 1u,
    )
    private val voices: List<Voice> = List(VOICE_COUNT) {
        val player = AVAudioPlayerNode()
        val varispeed = AVAudioUnitVarispeed()
        engine.attachNode(player)
        engine.attachNode(varispeed)
        engine.connect(player, to = varispeed, format = monoFormat)
        engine.connect(varispeed, to = engine.mainMixerNode, format = monoFormat)
        Voice(player = player, varispeed = varispeed)
    }

    private var nextVoiceIndex = 0
    private val bufferCache = mutableMapOf<String, AVAudioPCMBuffer>()
    private val customSlotBuffers = mutableMapOf<CustomSoundSlot, AVAudioPCMBuffer?>()

    private var currentSoundPack: SoundPack = SoundPack.STANDARD
    private var customFallbackPack: SoundPack =
        customSoundRepository?.fallbackSoundPack?.value ?: SoundPack.STANDARD
    private var oneSoundMelodyEnabled: Boolean =
        customSoundRepository?.oneSoundMelodyEnabled?.value ?: false
    private var vibrateEnabled: Boolean = true
    private var soundMuted: Boolean = false
    private var isPaused: Boolean = false
    private var isReleased: Boolean = false
    private var onSoundsLoadedListener: ((Boolean, String?) -> Unit)? = null

    private val lightImpact = UIImpactFeedbackGenerator(style = UIImpactFeedbackStyle.UIImpactFeedbackStyleLight)
    private val mediumImpact = UIImpactFeedbackGenerator(style = UIImpactFeedbackStyle.UIImpactFeedbackStyleMedium)
    private val notificationFeedback = UINotificationFeedbackGenerator()

    init {
        configureAmbientSession()
        preloadPack(currentSoundPack)
        preloadUniversalSfx()
        startEngineIfNeeded()
    }

    private fun configureAmbientSession() {
        try {
            val session = AVAudioSession.sharedInstance()
            session.setCategory(AVAudioSessionCategoryAmbient, error = null)
            session.setActive(true, error = null)
        } catch (e: Exception) {
            logW(TAG, "Failed to configure AVAudioSession", e)
        }
    }

    private fun startEngineIfNeeded(): Boolean {
        if (isReleased || isPaused) return false
        if (engine.running) return true
        return try {
            configureAmbientSession()
            engine.prepare()
            engine.startAndReturnError(null)
        } catch (e: Exception) {
            logE(TAG, "Failed to start AVAudioEngine", e)
            false
        }
    }

    private fun loadBundleBuffer(resourceName: String): AVAudioPCMBuffer? {
        bufferCache[resourceName]?.let { return it }
        val url = NSBundle.mainBundle.URLForResource(
            name = resourceName,
            withExtension = "wav",
            subdirectory = SOUNDS_SUBDIR,
        ) ?: NSBundle.mainBundle.URLForResource(
            name = resourceName,
            withExtension = "wav",
        )
        if (url == null) {
            logW(TAG, "Missing bundled sound: $resourceName.wav")
            return null
        }
        return loadUrlBuffer(url)?.also { bufferCache[resourceName] = it }
    }

    private fun loadUrlBuffer(url: NSURL): AVAudioPCMBuffer? {
        return try {
            val file = AVAudioFile(forReading = url, error = null)
            val frameCount = file.length.toUInt()
            if (frameCount == 0u) return null
            val buffer = AVAudioPCMBuffer(
                pCMFormat = file.processingFormat,
                frameCapacity = frameCount,
            )
            val ok = file.readIntoBuffer(buffer, error = null)
            if (ok) buffer else null
        } catch (e: Exception) {
            logW(TAG, "Failed to decode audio file: ${url.path}", e)
            null
        }
    }

    private fun preloadUniversalSfx() {
        listOf(
            "sfx_pad_click",
            "sfx_level_up",
            "sfx_speed_up",
            "sfx_high_score",
            "sfx_blitz_victory",
        ).forEach { loadBundleBuffer(it) }
    }

    private fun preloadPack(pack: SoundPack) {
        if (pack == SoundPack.CUSTOM) {
            reloadCustomBuffersSync()
            preloadBuiltInPack(customFallbackPack.takeIf { it.isBuiltIn } ?: SoundPack.STANDARD)
        } else {
            preloadBuiltInPack(pack)
        }
    }

    private fun preloadBuiltInPack(pack: SoundPack) {
        val prefix = pack.resourcePrefix
        SimonButton.entries.forEach { button ->
            loadBundleBuffer("${prefix}_${button.name.lowercase()}_tone")
        }
        loadBundleBuffer("${prefix}_error_tone")
    }

    private fun reloadCustomBuffersSync() {
        customSlotBuffers.clear()
        CustomSoundSlot.entries.forEach { slot ->
            val path = customSoundRepository?.getExistingSlotPath(slot)
            customSlotBuffers[slot] = path?.let { loadUrlBuffer(NSURL.fileURLWithPath(it)) }
        }
    }

    private fun playBuffer(buffer: AVAudioPCMBuffer?, rate: Float = 1.0f) {
        if (soundMuted || isPaused || isReleased || buffer == null) return
        if (buffer.format.channelCount != monoFormat.channelCount ||
            buffer.format.sampleRate != monoFormat.sampleRate
        ) {
            logW(
                TAG,
                "Skipping buffer with mismatched format (${buffer.format.sampleRate}Hz/${buffer.format.channelCount}ch)",
            )
            return
        }
        if (!startEngineIfNeeded()) return
        val voice = voices[nextVoiceIndex]
        nextVoiceIndex = (nextVoiceIndex + 1) % voices.size
        try {
            voice.player.stop()
            voice.varispeed.rate = rate.coerceIn(0.5f, 2.0f)
            voice.player.scheduleBuffer(buffer, completionHandler = null)
            voice.player.play()
        } catch (e: Exception) {
            logW(TAG, "Failed to play AVAudioPCMBuffer", e)
        }
    }

    private fun resolveButtonBufferAndRate(button: SimonButton): Pair<AVAudioPCMBuffer?, Float> {
        if (currentSoundPack == SoundPack.CUSTOM) {
            if (oneSoundMelodyEnabled) {
                val melodyBuffer = customSlotBuffers[CustomSoundSlot.MELODY]
                if (melodyBuffer != null) {
                    return melodyBuffer to CustomSoundSlot.melodyPitchRateFor(button)
                }
            }
            val slot = CustomSoundSlot.fromButton(button)
            customSlotBuffers[slot]?.let { return it to 1.0f }
            val fallback = customFallbackPack.takeIf { it.isBuiltIn } ?: SoundPack.STANDARD
            return loadBundleBuffer("${fallback.resourcePrefix}_${button.name.lowercase()}_tone") to 1.0f
        }
        return loadBundleBuffer("${currentSoundPack.resourcePrefix}_${button.name.lowercase()}_tone") to 1.0f
    }

    private fun resolveErrorBuffer(): AVAudioPCMBuffer? {
        if (currentSoundPack == SoundPack.CUSTOM) {
            customSlotBuffers[CustomSoundSlot.ERROR]?.let { return it }
            val fallback = customFallbackPack.takeIf { it.isBuiltIn } ?: SoundPack.STANDARD
            return loadBundleBuffer("${fallback.resourcePrefix}_error_tone")
        }
        return loadBundleBuffer("${currentSoundPack.resourcePrefix}_error_tone")
    }

    private fun hapticImpact(heavy: Boolean = false) {
        if (!vibrateEnabled || isPaused) return
        val gen = if (heavy) mediumImpact else lightImpact
        gen.prepare()
        gen.impactOccurred()
    }

    private fun hapticNotification(type: UINotificationFeedbackType) {
        if (!vibrateEnabled || isPaused) return
        notificationFeedback.prepare()
        notificationFeedback.notificationOccurred(type)
    }

    override fun setOnSoundsLoadedListener(callback: (Boolean, String?) -> Unit) {
        onSoundsLoadedListener = callback
        callback(true, null)
    }

    override fun areSoundsLoaded(): Boolean = true

    override fun getLoadError(): String? = null

    override fun setSoundPack(soundPack: SoundPack) {
        currentSoundPack = soundPack
        preloadPack(soundPack)
    }

    override fun setCustomFallbackPack(pack: SoundPack) {
        if (!pack.isBuiltIn) return
        customFallbackPack = pack
        if (currentSoundPack == SoundPack.CUSTOM) {
            preloadBuiltInPack(pack)
        }
    }

    override fun setOneSoundMelodyEnabled(enabled: Boolean) {
        oneSoundMelodyEnabled = enabled
    }

    override fun setVibrationEnabled(enabled: Boolean) {
        vibrateEnabled = enabled
    }

    override fun isVibrationEnabled(): Boolean = vibrateEnabled

    override fun setSoundMuted(muted: Boolean) {
        soundMuted = muted
        if (muted) stopAllSounds()
    }

    override fun isSoundMuted(): Boolean = soundMuted

    override fun playSound(button: SimonButton, isPlayerPressed: Boolean) {
        if (isPlayerPressed) {
            hapticImpact(heavy = true)
            playBuffer(loadBundleBuffer("sfx_pad_click"), rate = 1.0f)
        }
        val (buffer, rate) = resolveButtonBufferAndRate(button)
        playBuffer(buffer, rate = rate)
    }

    override fun playButtonReleaseHaptic() {
        hapticImpact(heavy = false)
    }

    override fun playLevelUpSound() {
        hapticNotification(UINotificationFeedbackType.UINotificationFeedbackTypeSuccess)
        playBuffer(loadBundleBuffer("sfx_level_up"))
    }

    override fun playSpeedUpSound() {
        hapticNotification(UINotificationFeedbackType.UINotificationFeedbackTypeWarning)
        playBuffer(loadBundleBuffer("sfx_speed_up"))
    }

    override fun playHighScoreSound() {
        hapticNotification(UINotificationFeedbackType.UINotificationFeedbackTypeSuccess)
        playBuffer(loadBundleBuffer("sfx_high_score"))
    }

    override fun playBlitzVictorySound() {
        hapticNotification(UINotificationFeedbackType.UINotificationFeedbackTypeSuccess)
        playBuffer(loadBundleBuffer("sfx_blitz_victory"))
    }

    override fun playErrorSound() {
        hapticNotification(UINotificationFeedbackType.UINotificationFeedbackTypeError)
        playBuffer(resolveErrorBuffer())
    }

    override fun stopAllSounds() {
        voices.forEach { it.player.stop() }
    }

    override fun pauseSounds() {
        isPaused = true
        stopAllSounds()
        if (engine.running) {
            engine.pause()
        }
    }

    override fun resumeSounds() {
        isPaused = false
        startEngineIfNeeded()
    }

    override fun prepareForRecording() {
        stopAllSounds()
        if (engine.running) {
            engine.stop()
        }
    }

    override suspend fun reloadCustomSlot(slot: CustomSoundSlot): Boolean {
        val path = customSoundRepository?.getExistingSlotPath(slot)
        customSlotBuffers[slot] = path?.let { loadUrlBuffer(NSURL.fileURLWithPath(it)) }
        return true
    }

    override suspend fun reloadCustomPack(): Boolean {
        reloadCustomBuffersSync()
        return true
    }

    override suspend fun playCustomSlotPreview(slot: CustomSoundSlot) {
        if (soundMuted || isPaused || isReleased) return
        val fallback = customFallbackPack.takeIf { it.isBuiltIn } ?: SoundPack.STANDARD
        when {
            slot.isMelody -> {
                val buf = customSlotBuffers[CustomSoundSlot.MELODY]
                playBuffer(buf, rate = 1.0f)
            }
            slot.isError -> {
                val buf = customSlotBuffers[CustomSoundSlot.ERROR]
                    ?: loadBundleBuffer("${fallback.resourcePrefix}_error_tone")
                playBuffer(buf, rate = 1.0f)
            }
            slot.button != null -> {
                val melodyBuf = if (oneSoundMelodyEnabled) customSlotBuffers[CustomSoundSlot.MELODY] else null
                if (melodyBuf != null) {
                    playBuffer(melodyBuf, rate = CustomSoundSlot.melodyPitchRateFor(slot.button))
                } else {
                    val buf = customSlotBuffers[slot]
                        ?: loadBundleBuffer("${fallback.resourcePrefix}_${slot.button.name.lowercase()}_tone")
                    playBuffer(buf, rate = 1.0f)
                }
            }
        }
        logD(TAG, "Played preview for custom slot ${slot.name}")
    }

    override fun release() {
        isReleased = true
        stopAllSounds()
        if (engine.running) {
            engine.stop()
        }
        bufferCache.clear()
        customSlotBuffers.clear()
    }
}
