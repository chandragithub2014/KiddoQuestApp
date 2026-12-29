package com.kidslearningadventure.domain.progression

import com.kidslearningadventure.domain.model.Achievement
import com.kidslearningadventure.domain.model.AppSettings
import com.kidslearningadventure.domain.model.LevelAttemptRecord
import com.kidslearningadventure.domain.model.LevelAttemptSubmission
import com.kidslearningadventure.domain.model.LevelCategory
import com.kidslearningadventure.domain.model.LevelStatus
import com.kidslearningadventure.domain.model.LevelSummary
import com.kidslearningadventure.domain.model.PassingRuleType
import com.kidslearningadventure.domain.repository.AdventureRepository
import com.kidslearningadventure.domain.repository.SettingsRepository
import com.kidslearningadventure.domain.usecase.ObserveAdventureOverviewUseCase
import com.kidslearningadventure.domain.usecase.ResetAdventureProgressUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * End-to-end integration test simulating a child progressing through all 12 levels
 * (including failures, retries, replays, racing best-rank preservation, achievements,
 * Grand Adventure completion, and full parental reset).
 */
class AdventureEndToEndProgressionTest {

    @Test
    fun `full 12-level journey respects every threshold, preserves best race rank, and resets cleanly`() = runTest {
        val repo = FullAdventureMemoryRepository()
        val settingsRepo = FullSettingsMemoryRepository()
        val levelManager = LevelManager(repo, settingsRepo)
        val observeOverview = ObserveAdventureOverviewUseCase(repo)
        val resetProgress = ResetAdventureProgressUseCase(repo, settingsRepo)

        // Initial state: only Level 1 unlocked, 0 stars, 0 achievements
        val initialOverview = observeOverview().first()
        assertEquals(1, initialOverview.currentPlayableLevel)
        assertEquals(0, initialOverview.totalStarsEarned)
        assertEquals(36, initialOverview.maxPossibleStars)
        assertEquals(0, initialOverview.completedLevelsCount)
        assertFalse(initialOverview.hasStartedAdventure)
        assertTrue(levelManager.canAccessLevel(1))
        for (lvl in 2..12) {
            assertFalse("Level $lvl must start locked", levelManager.canAccessLevel(lvl))
        }

        // Fail Level 1 (19/20) -> Level 2 must remain locked
        val l1Fail = levelManager.submitAttempt(LevelAttemptSubmission(1, score = 19, maxScore = 20, durationSeconds = 25))
        assertFalse(l1Fail.passed)
        assertFalse(levelManager.canAccessLevel(2))

        // Pass all 12 levels at their exact required thresholds
        val passingJourney = listOf(
            LevelAttemptSubmission(1, score = 20, maxScore = 20, durationSeconds = 35),
            LevelAttemptSubmission(2, score = 12, maxScore = 15, durationSeconds = 50),
            LevelAttemptSubmission(3, score = 500, maxScore = 500, durationSeconds = 60),
            LevelAttemptSubmission(4, score = 18, maxScore = 20, durationSeconds = 55),
            LevelAttemptSubmission(5, score = 1, maxScore = 3, durationSeconds = 42, finishPosition = 1),
            LevelAttemptSubmission(6, score = 15, maxScore = 15, durationSeconds = 48),
            LevelAttemptSubmission(7, score = 15, maxScore = 15, durationSeconds = 38),
            LevelAttemptSubmission(8, score = 14, maxScore = 15, durationSeconds = 70),
            LevelAttemptSubmission(9, score = 2, maxScore = 3, durationSeconds = 45, finishPosition = 2),
            LevelAttemptSubmission(10, score = 18, maxScore = 20, durationSeconds = 65),
            LevelAttemptSubmission(11, score = 6, maxScore = 6, durationSeconds = 80),
            LevelAttemptSubmission(12, score = 12, maxScore = 15, durationSeconds = 95),
        )

        var lastEvaluation = levelManager.submitAttempt(passingJourney.first())
        assertTrue(lastEvaluation.passed)
        assertEquals(2, lastEvaluation.unlockedNextLevelNumber)

        for (submission in passingJourney.drop(1)) {
            assertTrue("Level ${submission.levelNumber} should be unlocked", levelManager.canAccessLevel(submission.levelNumber))
            lastEvaluation = levelManager.submitAttempt(submission)
            assertTrue("Level ${submission.levelNumber} should pass", lastEvaluation.passed)
            val expectedNext = if (submission.levelNumber < 12) submission.levelNumber + 1 else null
            assertEquals(expectedNext, lastEvaluation.unlockedNextLevelNumber)
        }

        assertTrue(lastEvaluation.isGrandAdventureComplete)
        assertNull(lastEvaluation.unlockedNextLevelNumber)

        // Replay Level 5 with a worse 4th-place finish -> best rank (#1) and 3 stars must stay preserved
        val raceReplayFail = levelManager.submitAttempt(
            LevelAttemptSubmission(5, score = 4, maxScore = 3, durationSeconds = 40, finishPosition = 4),
        )
        assertFalse(raceReplayFail.passed)
        val level5AfterReplay = repo.getLevel(5)!!
        assertEquals(LevelStatus.COMPLETED, level5AfterReplay.status)
        assertEquals(1, level5AfterReplay.highestScore)
        assertEquals(3, level5AfterReplay.starsEarned)

        val completedOverview = observeOverview().first()
        assertEquals(12, completedOverview.completedLevelsCount)
        assertEquals(7, completedOverview.unlockedAchievementsCount)
        assertTrue(completedOverview.totalStarsEarned >= 12)
        assertTrue(settingsRepo.currentSettings.totalPlaytimeSeconds > 0L)

        // Parent resets all game progress -> returns cleanly to Level 1 unlocked and zeroed stats
        resetProgress()

        val afterReset = observeOverview().first()
        assertEquals(1, afterReset.currentPlayableLevel)
        assertEquals(0, afterReset.completedLevelsCount)
        assertEquals(0, afterReset.totalStarsEarned)
        assertEquals(0, afterReset.unlockedAchievementsCount)
        assertFalse(afterReset.hasStartedAdventure)
        assertEquals(0L, settingsRepo.currentSettings.totalPlaytimeSeconds)
        assertEquals(0L, settingsRepo.currentSettings.todayPlaytimeSeconds)
        assertTrue(levelManager.canAccessLevel(1))
        assertFalse(levelManager.canAccessLevel(2))
    }

    private class FullAdventureMemoryRepository : AdventureRepository {
        private val levelsFlow = MutableStateFlow(seedLevels())
        private val achievementsFlow = MutableStateFlow(seedAchievements())
        private val attemptsFlow = MutableStateFlow<List<LevelAttemptRecord>>(emptyList())

        override suspend fun ensureInitialized() = Unit
        override fun observeLevels(): Flow<List<LevelSummary>> = levelsFlow
        override fun observeAchievements(): Flow<List<Achievement>> = achievementsFlow
        override fun observeAllAttempts(): Flow<List<LevelAttemptRecord>> = attemptsFlow
        override suspend fun getAllLevels(): List<LevelSummary> = levelsFlow.value
        override suspend fun getLevel(levelNumber: Int): LevelSummary? =
            levelsFlow.value.firstOrNull { it.levelNumber == levelNumber }
        override suspend fun getAchievements(): List<Achievement> = achievementsFlow.value

        override suspend fun saveAttemptAndProgress(
            levelNumber: Int,
            score: Int,
            maxScore: Int,
            passed: Boolean,
            starsAwarded: Int,
            durationSeconds: Int,
            unlockNextLevelNumber: Int?,
            unlockedAchievementIds: List<String>,
            timestampEpochMillis: Long,
        ) {
            val updatedLevels = levelsFlow.value.map { level ->
                when (level.levelNumber) {
                    levelNumber -> {
                        val isLowerBetter = level.passingRuleType == PassingRuleType.MAX_FINISH_POSITION
                        val bestScore = when {
                            isLowerBetter && level.highestScore > 0 && score > 0 -> minOf(level.highestScore, score)
                            isLowerBetter -> if (score > 0) score else level.highestScore
                            else -> maxOf(level.highestScore, score)
                        }
                        level.copy(
                            status = if (level.status == LevelStatus.COMPLETED || passed) LevelStatus.COMPLETED else LevelStatus.UNLOCKED,
                            highestScore = bestScore,
                            starsEarned = maxOf(level.starsEarned, starsAwarded),
                            attemptsCount = level.attemptsCount + 1,
                        )
                    }
                    unlockNextLevelNumber -> {
                        if (passed && level.status == LevelStatus.LOCKED) {
                            level.copy(status = LevelStatus.UNLOCKED)
                        } else {
                            level
                        }
                    }
                    else -> level
                }
            }
            levelsFlow.value = updatedLevels

            if (unlockedAchievementIds.isNotEmpty()) {
                val ids = unlockedAchievementIds.toSet()
                achievementsFlow.value = achievementsFlow.value.map { achievement ->
                    if (achievement.id in ids) {
                        achievement.copy(isUnlocked = true, unlockedAtEpochMillis = timestampEpochMillis)
                    } else {
                        achievement
                    }
                }
            }

            attemptsFlow.value = listOf(
                LevelAttemptRecord(
                    attemptId = attemptsFlow.value.size + 1L,
                    levelNumber = levelNumber,
                    score = score,
                    maxScore = maxScore,
                    passed = passed,
                    starsAwarded = starsAwarded,
                    durationSeconds = durationSeconds,
                    completedAtEpochMillis = timestampEpochMillis,
                ),
            ) + attemptsFlow.value
        }

        override suspend fun resetAllProgress() {
            levelsFlow.value = seedLevels()
            achievementsFlow.value = seedAchievements()
            attemptsFlow.value = emptyList()
        }

        private fun seedLevels(): List<LevelSummary> = listOf(
            level(1, "Target Shooting", LevelCategory.ARCADE_GAME, PassingRuleType.MINIMUM_SCORE, 20, 20, 20, LevelStatus.UNLOCKED),
            level(2, "Missing Number", LevelCategory.EDUCATION, PassingRuleType.MINIMUM_SCORE, 15, 12, 15, LevelStatus.LOCKED),
            level(3, "Color Block Match", LevelCategory.PUZZLE_HYBRID, PassingRuleType.MINIMUM_SCORE, 500, 500, 500, LevelStatus.LOCKED),
            level(4, "Greater or Less", LevelCategory.EDUCATION, PassingRuleType.MINIMUM_SCORE, 20, 18, 20, LevelStatus.LOCKED),
            level(5, "Car Racing", LevelCategory.RACING_GAME, PassingRuleType.MAX_FINISH_POSITION, 3, 3, 1, LevelStatus.LOCKED),
            level(6, "Count the Objects", LevelCategory.EDUCATION, PassingRuleType.MINIMUM_SCORE, 15, 15, 15, LevelStatus.LOCKED),
            level(7, "Balloon Shooting", LevelCategory.ARCADE_GAME, PassingRuleType.MINIMUM_SCORE, 15, 15, 15, LevelStatus.LOCKED),
            level(8, "Picture Spelling", LevelCategory.EDUCATION, PassingRuleType.MINIMUM_SCORE, 15, 14, 15, LevelStatus.LOCKED),
            level(9, "Bike Racing", LevelCategory.RACING_GAME, PassingRuleType.MAX_FINISH_POSITION, 3, 3, 1, LevelStatus.LOCKED),
            level(10, "Sight Word Hero", LevelCategory.EDUCATION_HYBRID, PassingRuleType.MINIMUM_SCORE, 20, 18, 20, LevelStatus.LOCKED),
            level(11, "Coloring Adventure", LevelCategory.EDUCATION_HYBRID, PassingRuleType.MINIMUM_SCORE, 6, 6, 6, LevelStatus.LOCKED),
            level(12, "Number Sequence", LevelCategory.EDUCATION, PassingRuleType.MINIMUM_SCORE, 15, 12, 15, LevelStatus.LOCKED),
        )

        private fun seedAchievements(): List<Achievement> = listOf(
            Achievement(LevelManager.ACHIEVEMENT_FIRST_ADVENTURE, "First Star", "", "star", false, null),
            Achievement(LevelManager.ACHIEVEMENT_NUMBER_EXPLORER, "Number Explorer", "", "numbers", false, null),
            Achievement(LevelManager.ACHIEVEMENT_SPEED_RACER, "Speed Racer", "", "trophy", false, null),
            Achievement(LevelManager.ACHIEVEMENT_WORD_CHAMPION, "Word Champion", "", "book", false, null),
            Achievement(LevelManager.ACHIEVEMENT_CREATIVE_ARTIST, "Creative Artist", "", "palette", false, null),
            Achievement(LevelManager.ACHIEVEMENT_SEQUENCE_MASTER, "Sequence Master", "", "sequence", false, null),
            Achievement(LevelManager.ACHIEVEMENT_GRAND_ADVENTURE, "Adventure Legend", "", "crown", false, null),
        )

        private fun level(
            number: Int,
            title: String,
            category: LevelCategory,
            ruleType: PassingRuleType,
            totalItems: Int,
            passingThreshold: Int,
            targetScore: Int,
            status: LevelStatus,
        ) = LevelSummary(
            levelNumber = number,
            title = title,
            subtitle = "Goal",
            category = category,
            passingRuleType = ruleType,
            totalItems = totalItems,
            passingThreshold = passingThreshold,
            targetScore = targetScore,
            status = status,
            highestScore = 0,
            starsEarned = 0,
            attemptsCount = 0,
        )
    }

    private class FullSettingsMemoryRepository : SettingsRepository {
        private val settingsFlow = MutableStateFlow(AppSettings())
        val currentSettings: AppSettings get() = settingsFlow.value

        override fun observeSettings(): Flow<AppSettings> = settingsFlow
        override suspend fun setVoiceEnabled(enabled: Boolean) {
            settingsFlow.value = settingsFlow.value.copy(isVoiceEnabled = enabled)
        }
        override suspend fun setMusicEnabled(enabled: Boolean) {
            settingsFlow.value = settingsFlow.value.copy(isMusicEnabled = enabled)
        }
        override suspend fun setSfxEnabled(enabled: Boolean) {
            settingsFlow.value = settingsFlow.value.copy(isSfxEnabled = enabled)
        }
        override suspend fun setMusicVolume(volume: Float) {
            settingsFlow.value = settingsFlow.value.copy(musicVolume = volume)
        }
        override suspend fun setSfxVolume(volume: Float) {
            settingsFlow.value = settingsFlow.value.copy(sfxVolume = volume)
        }
        override suspend fun setDailyPlaytimeLimitMinutes(minutes: Int) {
            settingsFlow.value = settingsFlow.value.copy(dailyPlaytimeLimitMinutes = minutes)
        }
        override suspend fun setDailyLimitEnabled(enabled: Boolean) {
            settingsFlow.value = settingsFlow.value.copy(isDailyLimitEnabled = enabled)
        }
        override suspend fun addPlaytimeSeconds(secondsToAdd: Long) {
            val current = settingsFlow.value
            settingsFlow.value = current.copy(
                totalPlaytimeSeconds = current.totalPlaytimeSeconds + secondsToAdd,
                todayPlaytimeSeconds = current.todayPlaytimeSeconds + secondsToAdd,
            )
        }
        override suspend fun resetTodayPlaytime() {
            settingsFlow.value = settingsFlow.value.copy(todayPlaytimeSeconds = 0L)
        }
        override suspend fun resetPlaytime() {
            settingsFlow.value = settingsFlow.value.copy(
                totalPlaytimeSeconds = 0L,
                todayPlaytimeSeconds = 0L,
            )
        }
    }
}
