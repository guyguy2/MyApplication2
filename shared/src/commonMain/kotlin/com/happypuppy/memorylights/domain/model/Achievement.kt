package com.happypuppy.memorylights.domain.model

import com.happypuppy.memorylights.resources.Res
import com.happypuppy.memorylights.resources.achievement_blitz_champion_desc
import com.happypuppy.memorylights.resources.achievement_blitz_champion_title
import com.happypuppy.memorylights.resources.achievement_daily_done_desc
import com.happypuppy.memorylights.resources.achievement_daily_done_title
import com.happypuppy.memorylights.resources.achievement_first_win_desc
import com.happypuppy.memorylights.resources.achievement_first_win_title
import com.happypuppy.memorylights.resources.achievement_level_10_desc
import com.happypuppy.memorylights.resources.achievement_level_10_title
import com.happypuppy.memorylights.resources.achievement_level_25_desc
import com.happypuppy.memorylights.resources.achievement_level_25_title
import com.happypuppy.memorylights.resources.achievement_speedrun_30s_desc
import com.happypuppy.memorylights.resources.achievement_speedrun_30s_title
import com.happypuppy.memorylights.resources.achievement_streak_3_desc
import com.happypuppy.memorylights.resources.achievement_streak_3_title
import com.happypuppy.memorylights.resources.achievement_streak_7_desc
import com.happypuppy.memorylights.resources.achievement_streak_7_title
import org.jetbrains.compose.resources.StringResource

/**
 * Local achievements (F8). Each entry is a self-contained badge unlocked when the
 * paired predicate in [evaluate] fires. Achievement state is persisted as a
 * `Set<String>` of [Achievement.name] values in `SettingsRepository` so the
 * data layer never imports a UI-facing enum.
 *
 * Ordering in this enum drives display order on the Statistics screen.
 */
enum class Achievement(
    val titleRes: StringResource,
    val descriptionRes: StringResource
) {
    FirstWin(
        titleRes = Res.string.achievement_first_win_title,
        descriptionRes = Res.string.achievement_first_win_desc
    ),
    Level10(
        titleRes = Res.string.achievement_level_10_title,
        descriptionRes = Res.string.achievement_level_10_desc
    ),
    Level25(
        titleRes = Res.string.achievement_level_25_title,
        descriptionRes = Res.string.achievement_level_25_desc
    ),
    Streak3(
        titleRes = Res.string.achievement_streak_3_title,
        descriptionRes = Res.string.achievement_streak_3_desc
    ),
    Streak7(
        titleRes = Res.string.achievement_streak_7_title,
        descriptionRes = Res.string.achievement_streak_7_desc
    ),
    BlitzChampion(
        titleRes = Res.string.achievement_blitz_champion_title,
        descriptionRes = Res.string.achievement_blitz_champion_desc
    ),
    Speedrun30s(
        titleRes = Res.string.achievement_speedrun_30s_title,
        descriptionRes = Res.string.achievement_speedrun_30s_desc
    ),
    DailyDone(
        titleRes = Res.string.achievement_daily_done_title,
        descriptionRes = Res.string.achievement_daily_done_desc
    );

    companion object {
        /**
         * Compute the full set of achievements that should be unlocked given the
         * supplied snapshot. Callers compare against the current persisted set to
         * find newly-earned entries. Pure function — no side effects.
         *
         * @param level Level reached on the just-finished game (0 if not a game-over event).
         * @param gamesPlayed Total finished games **including** the current one.
         * @param bestStreak Best win streak after recording the current result.
         * @param blitzWon True if the current event is a completed Speed Blitz run.
         * @param blitzElapsedMs Elapsed time of the just-finished blitz run; ignored unless blitzWon.
         * @param dailyCompleted True if a Daily Challenge run was just recorded.
         */
        fun evaluate(
            level: Int,
            gamesPlayed: Int,
            bestStreak: Int,
            blitzWon: Boolean,
            blitzElapsedMs: Long,
            dailyCompleted: Boolean
        ): Set<Achievement> = buildSet {
            if (gamesPlayed >= 1) add(FirstWin)
            if (level >= 10) add(Level10)
            if (level >= 25) add(Level25)
            if (bestStreak >= 3) add(Streak3)
            if (bestStreak >= 7) add(Streak7)
            if (blitzWon) add(BlitzChampion)
            if (blitzWon && blitzElapsedMs in 1..30_000L) add(Speedrun30s)
            if (dailyCompleted) add(DailyDone)
        }

        /** Returns [Achievement] values whose [name] is present in [ids]; unknown ids are silently dropped. */
        fun fromIds(ids: Set<String>): Set<Achievement> {
            if (ids.isEmpty()) return emptySet()
            val byName = entries.associateBy { it.name }
            return ids.mapNotNullTo(mutableSetOf()) { byName[it] }
        }
    }
}
