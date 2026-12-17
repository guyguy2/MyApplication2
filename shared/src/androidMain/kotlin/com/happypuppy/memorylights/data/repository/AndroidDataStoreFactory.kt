package com.happypuppy.memorylights.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import com.happypuppy.memorylights.platform.AndroidCustomSoundStorage
import java.io.File

private const val LEGACY_SETTINGS_PREFS_NAME = "simon_game_prefs"
private const val LEGACY_STATISTICS_PREFS_NAME = "simon_statistics"

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = SETTINGS_DATASTORE_NAME,
    produceMigrations = { context ->
        listOf(SharedPreferencesMigration(context, LEGACY_SETTINGS_PREFS_NAME))
    }
)

private val Context.statisticsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = STATISTICS_DATASTORE_NAME,
    produceMigrations = { context ->
        listOf(SharedPreferencesMigration(context, LEGACY_STATISTICS_PREFS_NAME))
    }
)

fun createAndroidSettingsRepository(context: Context): DataStoreSettingsRepository =
    DataStoreSettingsRepository.create(context.settingsDataStore)

fun createAndroidStatisticsRepository(context: Context): StatisticsRepository =
    StatisticsRepository.create(context.statisticsDataStore)

fun createAndroidCustomSoundRepository(
    context: Context,
    settingsRepository: SettingsRepository,
): CustomSoundRepository = CustomSoundRepository.create(
    storage = AndroidCustomSoundStorage(
        File(context.filesDir, CustomSoundRepository.CUSTOM_SOUNDS_DIR_NAME),
    ),
    settingsRepository = settingsRepository,
)
