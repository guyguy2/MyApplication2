package com.happypuppy.memorylights.platform

import androidx.compose.runtime.Composable
import com.happypuppy.memorylights.domain.enums.CustomSoundSlot
import com.happypuppy.memorylights.domain.enums.SimonButton
import com.happypuppy.memorylights.domain.enums.SoundPack
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToLong

expect fun logD(tag: String, message: String)
expect fun logW(tag: String, message: String, throwable: Throwable? = null)
expect fun logE(tag: String, message: String, throwable: Throwable? = null)

expect fun currentEpochDay(): Long
expect fun currentTimeMillis(): Long

/**
 * Pure-Kotlin fixed-decimal formatter (replaces JVM/Android `%.1f` / `%.2f` format specifiers
 * for Compose Multiplatform string resources).
 */
fun formatFixedDecimal(value: Double, decimals: Int): String {
    if (!value.isFinite()) return "0"
    if (decimals <= 0) return value.roundToLong().toString()
    val factor = 10.0.pow(decimals)
    val scaled = (value * factor).roundToLong()
    val sign = if (scaled < 0) "-" else ""
    val absScaled = abs(scaled)
    val factorLong = factor.roundToLong()
    val whole = absScaled / factorLong
    val frac = (absScaled % factorLong).toString().padStart(decimals, '0')
    return "$sign$whole.$frac"
}

/**
 * Cross-platform sound & haptic engine abstraction used by ViewModels in `:shared`.
 * Implemented by `SimonSoundManager` on Android (`SoundPool` + `Vibrator`) and
 * `IosSoundEngine` on iOS (`AVAudioEngine` + `AVAudioUnitVarispeed` + UIKit haptics).
 */
interface SoundEngine {
    fun setOnSoundsLoadedListener(callback: (Boolean, String?) -> Unit)
    fun areSoundsLoaded(): Boolean
    fun getLoadError(): String?
    fun setSoundPack(soundPack: SoundPack)
    fun setCustomFallbackPack(pack: SoundPack)
    fun setOneSoundMelodyEnabled(enabled: Boolean)
    fun setVibrationEnabled(enabled: Boolean)
    fun isVibrationEnabled(): Boolean
    fun setSoundMuted(muted: Boolean)
    fun isSoundMuted(): Boolean
    fun playSound(button: SimonButton, isPlayerPressed: Boolean = false)
    fun playButtonReleaseHaptic()
    fun playLevelUpSound()
    fun playSpeedUpSound()
    fun playHighScoreSound()
    fun playBlitzVictorySound()
    fun playErrorSound()
    fun stopAllSounds()
    fun pauseSounds()
    fun resumeSounds()
    fun prepareForRecording()
    suspend fun reloadCustomSlot(slot: CustomSoundSlot): Boolean
    suspend fun reloadCustomPack(): Boolean
    suspend fun playCustomSlotPreview(slot: CustomSoundSlot)
    fun release()
}

/**
 * Cross-platform app-private file storage for user-recorded custom WAV files.
 */
interface CustomSoundStorage {
    fun existsAndValid(fileName: String): Boolean
    fun readBytes(fileName: String): ByteArray?
    fun writeAtomic(fileName: String, bytes: ByteArray): String
    fun delete(fileName: String): Boolean
    fun getExistingPath(fileName: String): String?
}

data class ShareCardStrings(
    val brand: String,
    val label: String,
    val bestScoreText: String,
    val modeLabel: String,
    val shareMessage: String,
    val chooserTitle: String,
)

interface ScoreSharer {
    fun shareScore(
        level: Int,
        bestScore: Int,
        is6ButtonMode: Boolean,
        strings: ShareCardStrings,
    )
}

interface PlatformAppInfo {
    val versionName: String
    val versionCode: Long
    val fullVersionInfo: String
}

interface PlatformExternalActions {
    fun openStoreReview(): Boolean
    fun openUrl(url: String): Boolean
}

interface MicrophonePermissionController {
    val hasMicrophone: Boolean
    fun requestOrProceed(
        onGranted: () -> Unit,
        onShowRationale: () -> Unit,
        onShowDeniedSettings: () -> Unit,
    )
    fun launchPermissionRequest(
        onGranted: () -> Unit,
        onDenied: () -> Unit,
    )
    fun openAppSettings(): Boolean
}

enum class PlatformStore {
    GOOGLE_PLAY,
    APP_STORE,
}

expect fun currentPlatformStore(): PlatformStore

@Composable
expect fun rememberMicrophonePermissionController(): MicrophonePermissionController

@Composable
expect fun rememberReducedMotionEnabled(): Boolean
