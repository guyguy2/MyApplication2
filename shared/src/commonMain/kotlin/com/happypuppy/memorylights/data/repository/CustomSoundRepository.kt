package com.happypuppy.memorylights.data.repository

import com.happypuppy.memorylights.data.audio.AudioPcmProcessor
import com.happypuppy.memorylights.domain.enums.CustomSoundSlot
import com.happypuppy.memorylights.domain.enums.SoundPack
import com.happypuppy.memorylights.domain.model.CustomSlotMetadata
import com.happypuppy.memorylights.platform.CustomSoundStorage
import com.happypuppy.memorylights.platform.logW
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext

/**
 * Manages persisted user-recorded custom sound WAV files in app-private storage,
 * per-slot metadata state, and custom pack preferences.
 */
class CustomSoundRepository internal constructor(
    private val storage: CustomSoundStorage,
    private val settingsRepository: SettingsRepository,
    private val scope: CoroutineScope,
    private val ownsScope: Boolean,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {

    constructor(
        storage: CustomSoundStorage,
        settingsRepository: SettingsRepository,
        scope: CoroutineScope,
        ioDispatcher: CoroutineDispatcher = Dispatchers.IO
    ) : this(
        storage = storage,
        settingsRepository = settingsRepository,
        scope = scope,
        ownsScope = false,
        ioDispatcher = ioDispatcher
    )

    companion object {
        private const val TAG = "CustomSoundRepository"
        const val CUSTOM_SOUNDS_DIR_NAME = "custom_sounds"

        fun create(
            storage: CustomSoundStorage,
            settingsRepository: SettingsRepository,
            ioDispatcher: CoroutineDispatcher = Dispatchers.IO
        ): CustomSoundRepository = CustomSoundRepository(
            storage = storage,
            settingsRepository = settingsRepository,
            scope = CoroutineScope(SupervisorJob() + ioDispatcher),
            ownsScope = true,
            ioDispatcher = ioDispatcher
        )
    }

    private val _slotsMetadata = MutableStateFlow(scanMetadata())
    val slotsMetadata: StateFlow<Map<CustomSoundSlot, CustomSlotMetadata>> = _slotsMetadata.asStateFlow()

    private val _fallbackSoundPack = MutableStateFlow(SoundPack.STANDARD)
    val fallbackSoundPack: StateFlow<SoundPack> = _fallbackSoundPack.asStateFlow()

    private val _oneSoundMelodyEnabled = MutableStateFlow(false)
    val oneSoundMelodyEnabled: StateFlow<Boolean> = _oneSoundMelodyEnabled.asStateFlow()

    init {
        settingsRepository.settingsFlow
            .onEach { settings ->
                _fallbackSoundPack.value = settings.customFallbackSoundPack
                _oneSoundMelodyEnabled.value = settings.customOneSoundMelodyEnabled
            }
            .launchIn(scope)
    }

    fun getExistingSlotPath(slot: CustomSoundSlot): String? =
        storage.getExistingPath(slot.fileName)

    fun readSlotBytes(slot: CustomSoundSlot): ByteArray? =
        storage.readBytes(slot.fileName)

    suspend fun saveSlotWav(
        slot: CustomSoundSlot,
        wavBytes: ByteArray,
        durationMs: Long
    ): String = withContext(ioDispatcher) {
        val path = storage.writeAtomic(slot.fileName, wavBytes)
        _slotsMetadata.update { current ->
            current + (slot to CustomSlotMetadata(slot = slot, isRecorded = true, durationMs = durationMs))
        }
        path
    }

    suspend fun clearSlot(slot: CustomSoundSlot) = withContext(ioDispatcher) {
        if (!storage.delete(slot.fileName)) {
            logW(TAG, "Failed to delete custom sound file: ${slot.fileName}")
        }
        _slotsMetadata.update { current ->
            current + (slot to CustomSlotMetadata(slot = slot, isRecorded = false, durationMs = 0L))
        }
    }

    suspend fun clearAllSlots() = withContext(ioDispatcher) {
        CustomSoundSlot.entries.forEach { slot ->
            if (!storage.delete(slot.fileName)) {
                logW(TAG, "Failed to delete custom sound file during reset: ${slot.fileName}")
            }
        }
        _slotsMetadata.value = CustomSoundSlot.entries.associateWith { slot ->
            CustomSlotMetadata(slot = slot, isRecorded = false, durationMs = 0L)
        }
    }

    fun setFallbackSoundPack(pack: SoundPack) {
        if (!pack.isBuiltIn) {
            logW(TAG, "Ignoring non-built-in fallback sound pack: ${pack.name}")
            return
        }
        _fallbackSoundPack.value = pack
        settingsRepository.setCustomFallbackSoundPack(pack)
    }

    fun setOneSoundMelodyEnabled(enabled: Boolean) {
        _oneSoundMelodyEnabled.value = enabled
        settingsRepository.setCustomOneSoundMelodyEnabled(enabled)
    }

    fun refreshMetadata() {
        _slotsMetadata.value = scanMetadata()
    }

    private fun scanMetadata(): Map<CustomSoundSlot, CustomSlotMetadata> =
        CustomSoundSlot.entries.associateWith { slot ->
            val bytes = storage.readBytes(slot.fileName)
            if (bytes != null) {
                val durationMs = try {
                    AudioPcmProcessor.readWavDurationMs(bytes) ?: 0L
                } catch (e: Exception) {
                    logW(TAG, "Failed to parse WAV duration for ${slot.fileName}", e)
                    0L
                }
                CustomSlotMetadata(slot = slot, isRecorded = true, durationMs = durationMs)
            } else {
                CustomSlotMetadata(slot = slot, isRecorded = false, durationMs = 0L)
            }
        }

    fun close() {
        if (ownsScope) {
            scope.cancel()
        }
    }
}
