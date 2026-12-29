package com.kidslearningadventure.domain.progression

import com.kidslearningadventure.domain.model.LevelAttemptSubmission
import com.kidslearningadventure.domain.model.LevelEvaluationResult
import com.kidslearningadventure.domain.model.LevelStatus
import com.kidslearningadventure.domain.model.LevelSummary
import com.kidslearningadventure.domain.model.PassingRuleType
import com.kidslearningadventure.domain.repository.AdventureRepository
import com.kidslearningadventure.domain.repository.SettingsRepository
import javax.inject.Inject

/**
 * Centralized manager responsible for evaluating level completion criteria,
 * awarding stars, unlocking subsequent levels, recording retries, and updating achievements.
 */
class LevelManager @Inject constructor(
    private val adventureRepository: AdventureRepository,
    private val settingsRepository: SettingsRepository,
) {

    /**
     * Checks whether the child met the configured passing criteria for the level.
     */
    fun isPassing(
        level: LevelSummary,
        score: Int,
        finishPosition: Int?,
    ): Boolean = when (level.passingRuleType) {
        PassingRuleType.MINIMUM_SCORE -> score >= level.passingThreshold
        PassingRuleType.MAX_FINISH_POSITION -> {
            val rank = finishPosition ?: score
            rank in 1..level.passingThreshold
        }
    }

    /**
     * Awards 0 stars on failure, or 1–3 stars on passing performance.
     */
    fun calculateStars(
        level: LevelSummary,
        score: Int,
        maxScore: Int,
        finishPosition: Int?,
        passed: Boolean,
    ): Int {
        if (!passed) return 0

        return when (level.passingRuleType) {
            PassingRuleType.MAX_FINISH_POSITION -> {
                val rank = finishPosition ?: score
                when (rank) {
                    1 -> 3
                    2 -> 2
                    else -> 1
                }
            }
            PassingRuleType.MINIMUM_SCORE -> {
                val denominator = maxOf(maxScore, level.targetScore, level.passingThreshold, 1)
                val ratio = score.toFloat() / denominator.toFloat()
                when {
                    ratio >= 0.95f || score >= denominator -> 3
                    ratio >= 0.85f -> 2
                    else -> 1
                }
            }
        }
    }

    /**
     * Enforces sequential unlocking while allowing completed levels to be replayed:
     * - Level N > 1 is NEVER accessible unless all preceding levels (1..N-1) are completed.
     * - Already completed levels remain unlocked and replayable anytime.
     * - Future uncompleted levels beyond the current active level stay strictly locked.
     */
    suspend fun canAccessLevel(
        levelNumber: Int,
        allowReplayEarlierCompleted: Boolean = true,
    ): Boolean {
        adventureRepository.ensureInitialized()
        val allLevels = adventureRepository.getAllLevels().sortedBy { it.levelNumber }
        val target = allLevels.firstOrNull { it.levelNumber == levelNumber } ?: return false
        if (target.status == LevelStatus.LOCKED) return false

        val allPreviousCompleted = allLevels
            .filter { it.levelNumber < levelNumber }
            .all { it.status == LevelStatus.COMPLETED }
        if (!allPreviousCompleted) return false

        val currentUncompleted = allLevels.firstOrNull { it.status == LevelStatus.UNLOCKED }
            ?: return true // All levels completed -> free replay unlocked

        return when {
            levelNumber == currentUncompleted.levelNumber -> true
            levelNumber < currentUncompleted.levelNumber -> allowReplayEarlierCompleted
            else -> false
        }
    }

    /**
     * Returns the next playable level number for "Continue Adventure".
     */
    suspend fun getCurrentPlayableLevel(): Int {
        adventureRepository.ensureInitialized()
        val levels = adventureRepository.getAllLevels()
        return levels.firstOrNull { it.status == LevelStatus.UNLOCKED }?.levelNumber
            ?: levels.lastOrNull { it.status == LevelStatus.COMPLETED }?.levelNumber
            ?: 1
    }

    /**
     * Evaluates an attempt, persists score/progress/unlock state atomically, tracks playtime,
     * and unlocks any newly earned achievements.
     */
    suspend fun submitAttempt(
        submission: LevelAttemptSubmission,
        nowEpochMillis: Long = System.currentTimeMillis(),
    ): LevelEvaluationResult {
        adventureRepository.ensureInitialized()
        val allLevels = adventureRepository.getAllLevels()
        val level = allLevels.firstOrNull { it.levelNumber == submission.levelNumber }
            ?: error("Unknown levelNumber: ${submission.levelNumber}")

        val passed = isPassing(level, submission.score, submission.finishPosition)
        val starsAwarded = calculateStars(
            level = level,
            score = submission.score,
            maxScore = submission.maxScore,
            finishPosition = submission.finishPosition,
            passed = passed,
        )

        val nextLevelNumber = if (passed && level.levelNumber < allLevels.size) {
            val nextLevel = allLevels.firstOrNull { it.levelNumber == level.levelNumber + 1 }
            if (nextLevel != null) nextLevel.levelNumber else null
        } else {
            null
        }

        val completedLevelsAfter = buildSet {
            allLevels.filter { it.status == LevelStatus.COMPLETED }.forEach { add(it.levelNumber) }
            if (passed) add(level.levelNumber)
        }

        val existingUnlockedIds = adventureRepository.getAchievements()
            .filter { it.isUnlocked }
            .map { it.id }
            .toSet()

        val newlyUnlockedAchievements = evaluateNewlyUnlockedAchievements(
            completedLevels = completedLevelsAfter,
            alreadyUnlocked = existingUnlockedIds,
        )

        adventureRepository.saveAttemptAndProgress(
            levelNumber = level.levelNumber,
            score = submission.score,
            maxScore = submission.maxScore,
            passed = passed,
            starsAwarded = starsAwarded,
            durationSeconds = submission.durationSeconds.coerceAtLeast(0),
            unlockNextLevelNumber = nextLevelNumber,
            unlockedAchievementIds = newlyUnlockedAchievements,
            timestampEpochMillis = nowEpochMillis,
        )

        if (submission.durationSeconds > 0) {
            settingsRepository.addPlaytimeSeconds(submission.durationSeconds.toLong())
        }

        val isGrandComplete = passed &&
            level.levelNumber == TOTAL_LEVELS &&
            completedLevelsAfter.size >= TOTAL_LEVELS

        return LevelEvaluationResult(
            levelNumber = level.levelNumber,
            levelTitle = level.title,
            passed = passed,
            score = submission.score,
            maxScore = submission.maxScore,
            finishPosition = submission.finishPosition,
            passingRuleType = level.passingRuleType,
            passingThreshold = level.passingThreshold,
            starsAwarded = starsAwarded,
            unlockedNextLevelNumber = nextLevelNumber,
            newlyUnlockedAchievementIds = newlyUnlockedAchievements,
            isGrandAdventureComplete = isGrandComplete,
        )
    }

    private fun evaluateNewlyUnlockedAchievements(
        completedLevels: Set<Int>,
        alreadyUnlocked: Set<String>,
    ): List<String> = buildList {
        if (1 in completedLevels && ACHIEVEMENT_FIRST_ADVENTURE !in alreadyUnlocked) {
            add(ACHIEVEMENT_FIRST_ADVENTURE)
        }
        if (2 in completedLevels && 4 in completedLevels && ACHIEVEMENT_NUMBER_EXPLORER !in alreadyUnlocked) {
            add(ACHIEVEMENT_NUMBER_EXPLORER)
        }
        if (5 in completedLevels && 9 in completedLevels && ACHIEVEMENT_SPEED_RACER !in alreadyUnlocked) {
            add(ACHIEVEMENT_SPEED_RACER)
        }
        if (8 in completedLevels && 10 in completedLevels && ACHIEVEMENT_WORD_CHAMPION !in alreadyUnlocked) {
            add(ACHIEVEMENT_WORD_CHAMPION)
        }
        if (11 in completedLevels && ACHIEVEMENT_CREATIVE_ARTIST !in alreadyUnlocked) {
            add(ACHIEVEMENT_CREATIVE_ARTIST)
        }
        if (12 in completedLevels && ACHIEVEMENT_SEQUENCE_MASTER !in alreadyUnlocked) {
            add(ACHIEVEMENT_SEQUENCE_MASTER)
        }
        if ((1..TOTAL_LEVELS).all { it in completedLevels } && ACHIEVEMENT_GRAND_ADVENTURE !in alreadyUnlocked) {
            add(ACHIEVEMENT_GRAND_ADVENTURE)
        }
    }

    companion object {
        const val TOTAL_LEVELS = 12
        const val ACHIEVEMENT_FIRST_ADVENTURE = "first_adventure"
        const val ACHIEVEMENT_NUMBER_EXPLORER = "number_explorer"
        const val ACHIEVEMENT_SPEED_RACER = "speed_racer"
        const val ACHIEVEMENT_WORD_CHAMPION = "word_champion"
        const val ACHIEVEMENT_CREATIVE_ARTIST = "creative_artist"
        const val ACHIEVEMENT_SEQUENCE_MASTER = "sequence_master"
        const val ACHIEVEMENT_GRAND_ADVENTURE = "grand_adventure"
    }
}
