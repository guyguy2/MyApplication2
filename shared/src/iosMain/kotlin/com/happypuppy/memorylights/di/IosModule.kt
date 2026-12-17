package com.happypuppy.memorylights.di

import com.happypuppy.memorylights.data.audio.AudioClipRecorder
import com.happypuppy.memorylights.data.audio.IosAudioClipRecorder
import com.happypuppy.memorylights.data.audio.IosSoundEngine
import com.happypuppy.memorylights.data.repository.CustomSoundRepository
import com.happypuppy.memorylights.data.repository.DataStoreSettingsRepository
import com.happypuppy.memorylights.data.repository.IosCustomSoundStorage
import com.happypuppy.memorylights.data.repository.SETTINGS_DATASTORE_NAME
import com.happypuppy.memorylights.data.repository.STATISTICS_DATASTORE_NAME
import com.happypuppy.memorylights.data.repository.SettingsRepository
import com.happypuppy.memorylights.data.repository.StatisticsRepository
import com.happypuppy.memorylights.data.repository.createIosDataStore
import com.happypuppy.memorylights.platform.IosAppInfo
import com.happypuppy.memorylights.platform.IosExternalActions
import com.happypuppy.memorylights.platform.PlatformAppInfo
import com.happypuppy.memorylights.platform.PlatformExternalActions
import com.happypuppy.memorylights.platform.ScoreSharer
import com.happypuppy.memorylights.platform.SoundEngine
import com.happypuppy.memorylights.ui.share.IosScoreSharer
import org.koin.core.context.startKoin
import org.koin.core.module.dsl.onClose
import org.koin.core.module.dsl.withOptions
import org.koin.dsl.module
import org.koin.mp.KoinPlatformTools

val iosModule = module {
    includes(sharedModule)

    single<SettingsRepository> {
        DataStoreSettingsRepository.create(createIosDataStore(SETTINGS_DATASTORE_NAME))
    }.withOptions {
        onClose { it?.close() }
    }

    single<StatisticsRepository> {
        StatisticsRepository.create(createIosDataStore(STATISTICS_DATASTORE_NAME))
    }.withOptions {
        onClose { it?.close() }
    }

    single<CustomSoundRepository> {
        CustomSoundRepository.create(
            storage = IosCustomSoundStorage(),
            settingsRepository = get(),
        )
    }.withOptions {
        onClose { it?.close() }
    }

    single<AudioClipRecorder> { IosAudioClipRecorder() }

    single<SoundEngine> { IosSoundEngine(get()) }.withOptions {
        onClose { it?.release() }
    }

    single<ScoreSharer> { IosScoreSharer() }
    single<PlatformAppInfo> { IosAppInfo() }
    single<PlatformExternalActions> { IosExternalActions() }
}

fun initIosKoin() {
    if (KoinPlatformTools.defaultContext().getOrNull() == null) {
        startKoin {
            modules(iosModule)
        }
    }
}
