package com.happypuppy.memorylights.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import com.happypuppy.memorylights.domain.model.GameStatistics
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

const val STATISTICS_DATASTORE_NAME = "statistics"

/**
 * DataStore-backed statistics manager.
 *
 * Reads are exposed as a Flow so callers stay off the main thread.
 * Writes are fire-and-forget on an IO scope; persistence completes asynchronously.
 */
class StatisticsRepository constructor(
    private val dataStore: DataStore<Preferences>,
    private val scope: CoroutineScope,
    private val ownsScope: Boolean
) {

    /**
     * Test-friendly constructor. Caller retains ownership of the supplied [scope]
     * and is responsible for cancelling it.
     */
    constructor(
        dataStore: DataStore<Preferences>,
        scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    ) : this(dataStore, scope, ownsScope = false)

    companion object {
        private val KEY_GAMES_PLAYED = intPreferencesKey("games_played")
        private val KEY_TOTAL_SCORE = intPreferencesKey("total_score")
        private val KEY_BEST_STREAK = intPreferencesKey("best_streak")
        private val KEY_CURRENT_STREAK = intPreferencesKey("current_streak")
        private val KEY_PREVIOUS_LEVEL = intPreferencesKey("previous_level")

        fun create(dataStore: DataStore<Preferences>): StatisticsRepository =
            StatisticsRepository(
                dataStore = dataStore,
                scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
                ownsScope = true
            )
    }

    val statisticsFlow: Flow<GameStatistics> = dataStore.data.map { prefs ->
        GameStatistics(
            gamesPlayed = prefs[KEY_GAMES_PLAYED] ?: 0,
            totalScore = prefs[KEY_TOTAL_SCORE] ?: 0,
            bestStreak = prefs[KEY_BEST_STREAK] ?: 0
        )
    }

    /**
     * Record a finished game's result. F7 win-streak semantics:
     * `bestStreak` tracks the longest run of consecutive games where each
     * exceeded the previous game's level. A run is broken whenever the
     * player matches or fails to beat the prior level. The first game of
     * a run counts as 1 (any score > 0 starts a streak from a baseline of 0).
     */
    fun recordGameResult(score: Int, sequenceLength: Int) {
        scope.launch {
            dataStore.edit { prefs ->
                val gamesPlayed = prefs[KEY_GAMES_PLAYED] ?: 0
                val totalScore = prefs[KEY_TOTAL_SCORE] ?: 0
                val bestStreak = prefs[KEY_BEST_STREAK] ?: 0
                val currentStreak = prefs[KEY_CURRENT_STREAK] ?: 0
                val previousLevel = prefs[KEY_PREVIOUS_LEVEL] ?: 0

                val newCurrentStreak = if (score > previousLevel) currentStreak + 1 else 0
                val newBestStreak = maxOf(bestStreak, newCurrentStreak)

                prefs[KEY_GAMES_PLAYED] = gamesPlayed + 1
                prefs[KEY_TOTAL_SCORE] = totalScore + score
                prefs[KEY_BEST_STREAK] = newBestStreak
                prefs[KEY_CURRENT_STREAK] = newCurrentStreak
                prefs[KEY_PREVIOUS_LEVEL] = score
            }
        }
    }

    fun resetStatistics() {
        scope.launch {
            dataStore.edit { prefs ->
                prefs.clear()
            }
        }
    }

    /**
     * Cancels the internal write scope if this repository owns it.
     * Wired through Koin's `onClose` so unit tests and explicit `stopKoin()`
     * calls release the background job; on real devices the process death
     * cleans up unowned scopes anyway.
     */
    fun close() {
        if (ownsScope) {
            scope.cancel()
        }
    }
}
