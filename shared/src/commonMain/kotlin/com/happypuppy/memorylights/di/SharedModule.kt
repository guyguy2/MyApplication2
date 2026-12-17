package com.happypuppy.memorylights.di

import com.happypuppy.memorylights.ui.viewmodels.CustomSoundsViewModel
import com.happypuppy.memorylights.ui.viewmodels.SimonGameViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/**
 * Cross-platform Koin bindings shared by Android (`:app`) and iOS (`iosMain`).
 * Platform modules provide `SettingsRepository`, `StatisticsRepository`,
 * `CustomSoundRepository`, `AudioClipRecorder`, `SoundEngine`, `ScoreSharer`,
 * `PlatformAppInfo`, and `PlatformExternalActions`.
 */
val sharedModule = module {
    viewModelOf(::SimonGameViewModel)
    viewModel { CustomSoundsViewModel(get(), get(), get()) }
}
