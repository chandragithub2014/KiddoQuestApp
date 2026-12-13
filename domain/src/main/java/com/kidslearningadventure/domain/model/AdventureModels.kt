package com.kidslearningadventure.domain.model

enum class LevelCategory {
    ARCADE_GAME,
    EDUCATION,
    PUZZLE_HYBRID,
    RACING_GAME,
    EDUCATION_HYBRID,
}

enum class PassingRuleType {
    MINIMUM_SCORE,
    MAX_FINISH_POSITION,
}

enum class LevelStatus {
    LOCKED,
    UNLOCKED,
    COMPLETED,
}

data class LevelSummary(
    val levelNumber: Int,
    val title: String,
    val subtitle: String,
    val category: LevelCategory,
    val passingRuleType: PassingRuleType,
    val totalItems: Int,
    val passingThreshold: Int,
    val targetScore: Int,
    val status: LevelStatus,
    val highestScore: Int,
    val starsEarned: Int,
    val attemptsCount: Int,
)

data class LevelAttemptSubmission(
    val levelNumber: Int,
    val score: Int,
    val maxScore: Int,
    val durationSeconds: Int,
    val finishPosition: Int? = null,
)

data class LevelEvaluationResult(
    val levelNumber: Int,
    val levelTitle: String,
    val passed: Boolean,
    val score: Int,
    val maxScore: Int,
    val finishPosition: Int?,
    val passingRuleType: PassingRuleType,
    val passingThreshold: Int,
    val starsAwarded: Int,
    val unlockedNextLevelNumber: Int?,
    val newlyUnlockedAchievementIds: List<String>,
    val isGrandAdventureComplete: Boolean,
)

data class LevelAttemptRecord(
    val attemptId: Long,
    val levelNumber: Int,
    val score: Int,
    val maxScore: Int,
    val passed: Boolean,
    val starsAwarded: Int,
    val durationSeconds: Int,
    val completedAtEpochMillis: Long,
)

data class Achievement(
    val id: String,
    val title: String,
    val description: String,
    val iconKey: String,
    val isUnlocked: Boolean,
    val unlockedAtEpochMillis: Long?,
)

data class AppSettings(
    val isVoiceEnabled: Boolean = true,
    val isMusicEnabled: Boolean = true,
    val isSfxEnabled: Boolean = true,
    val musicVolume: Float = 0.7f,
    val sfxVolume: Float = 0.85f,
    val dailyPlaytimeLimitMinutes: Int = 30,
    val isDailyLimitEnabled: Boolean = true,
    val totalPlaytimeSeconds: Long = 0L,
    val todayPlaytimeSeconds: Long = 0L,
) {
    val dailyPlaytimeLimitSeconds: Long get() = dailyPlaytimeLimitMinutes * 60L
    val isDailyPlaytimeLimitReached: Boolean
        get() = isDailyLimitEnabled && todayPlaytimeSeconds >= dailyPlaytimeLimitSeconds
    val remainingDailySeconds: Long
        get() = (dailyPlaytimeLimitSeconds - todayPlaytimeSeconds).coerceAtLeast(0L)
}

data class AdventureOverview(
    val levels: List<LevelSummary>,
    val achievements: List<Achievement>,
    val totalStarsEarned: Int,
    val maxPossibleStars: Int,
    val completedLevelsCount: Int,
    val totalLevelsCount: Int,
    val currentPlayableLevel: Int,
    val hasStartedAdventure: Boolean,
    val unlockedAchievementsCount: Int,
)

data class SavedColoringArtwork(
    val sceneId: String,
    val sceneTitle: String,
    val isCompleted: Boolean,
    val serializedState: String,
    val savedImagePath: String?,
    val completedAtEpochMillis: Long?,
    val updatedAtEpochMillis: Long,
)
