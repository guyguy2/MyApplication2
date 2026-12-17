package com.happypuppy.memorylights.di

import com.happypuppy.memorylights.data.audio.AndroidAudioClipRecorder
import com.happypuppy.memorylights.data.audio.AudioClipRecorder
import com.happypuppy.memorylights.data.manager.SimonSoundManager
import com.happypuppy.memorylights.data.repository.CustomSoundRepository
import com.happypuppy.memorylights.data.repository.SettingsRepository
import com.happypuppy.memorylights.data.repository.StatisticsRepository
import com.happypuppy.memorylights.data.repository.createAndroidCustomSoundRepository
import com.happypuppy.memorylights.data.repository.createAndroidSettingsRepository
import com.happypuppy.memorylights.data.repository.createAndroidStatisticsRepository
import com.happypuppy.memorylights.platform.PlatformAppInfo
import com.happypuppy.memorylights.platform.PlatformExternalActions
import com.happypuppy.memorylights.platform.ScoreSharer
import com.happypuppy.memorylights.platform.SoundEngine
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.onClose
import org.koin.core.module.dsl.withOptions
import org.koin.dsl.bind
import org.koin.dsl.module

/**
 * Android application module for Dependency Injection.
 */
val appModule = module {
    includes(sharedModule)

    // Settings repository for persisting game settings (uses DataStore with SharedPreferences migration)
    single<SettingsRepository> {
        createAndroidSettingsRepository(androidContext())
    }.withOptions {
        onClose { it?.close() }
    }

    // Custom recorded sound file repository (app-private filesDir/custom_sounds/)
    single<CustomSoundRepository> {
        createAndroidCustomSoundRepository(androidContext(), get())
    }.withOptions {
        onClose { it?.close() }
    }

    // Microphone PCM recorder abstraction
    single<AudioClipRecorder> {
        AndroidAudioClipRecorder(androidContext())
    }

    // Process-lifetime singleton SoundEngine backed by Android SoundPool + Vibrator.
    single { SimonSoundManager(androidContext(), get()) } bind SoundEngine::class withOptions {
        onClose { it?.release() }
    }

    // DataStore-backed statistics repository
    single<StatisticsRepository> {
        createAndroidStatisticsRepository(androidContext())
    }.withOptions {
        onClose { it?.close() }
    }

    // Android platform UI services
    single<ScoreSharer> { AndroidScoreSharer(androidContext()) }
    single<PlatformAppInfo> { AndroidAppInfo(androidContext()) }
    single<PlatformExternalActions> { AndroidExternalActions(androidContext()) }
}
