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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LevelManagerTest {

    @Test
    fun `passing level 1 unlocks level 2 awards stars and unlocks first adventure achievement`() = runTest {
        val repo = InMemoryAdventureRepository()
        val settingsRepo = InMemorySettingsRepository()
        val manager = LevelManager(repo, settingsRepo)

        assertTrue(manager.canAccessLevel(1))
        assertFalse(manager.canAccessLevel(2))

        val result = manager.submitAttempt(
            LevelAttemptSubmission(
                levelNumber = 1,
                score = 20,
                maxScore = 20,
                durationSeconds = 45,
            ),
            nowEpochMillis = 10_000L,
        )

        assertTrue(result.passed)
        assertEquals(3, result.starsAwarded)
        assertEquals(2, result.unlockedNextLevelNumber)
        assertTrue(LevelManager.ACHIEVEMENT_FIRST_ADVENTURE in result.newlyUnlockedAchievementIds)
        assertFalse(result.isGrandAdventureComplete)

        assertTrue(manager.canAccessLevel(2))
        assertEquals(2, manager.getCurrentPlayableLevel())
        assertEquals(45L, settingsRepo.playtimeSeconds)
    }

    @Test
    fun `failing level 2 with 11 of 15 does not unlock level 3 and awards zero stars`() = runTest {
        val repo = InMemoryAdventureRepository()
        val settingsRepo = InMemorySettingsRepository()
        val manager = LevelManager(repo, settingsRepo)

        // Unlock level 2 first
        manager.submitAttempt(LevelAttemptSubmission(1, score = 20, maxScore = 20, durationSeconds = 30))

        val result = manager.submitAttempt(
            LevelAttemptSubmission(
                levelNumber = 2,
                score = 11,
                maxScore = 15,
                durationSeconds = 60,
            ),
        )

        assertFalse(result.passed)
        assertEquals(0, result.starsAwarded)
        assertNull(result.unlockedNextLevelNumber)
        assertFalse(manager.canAccessLevel(3))
        assertEquals(2, manager.getCurrentPlayableLevel())
    }

    @Test
    fun `racing level 5 passes for top 3 finishes and fails for 4th place`() = runTest {
        val repo = InMemoryAdventureRepository()
        val settingsRepo = InMemorySettingsRepository()
        val manager = LevelManager(repo, settingsRepo)

        val failResult = manager.submitAttempt(
            LevelAttemptSubmission(
                levelNumber = 5,
                score = 4,
                maxScore = 3,
                durationSeconds = 40,
                finishPosition = 4,
            ),
        )
        assertFalse(failResult.passed)
        assertEquals(0, failResult.starsAwarded)
        assertNull(failResult.unlockedNextLevelNumber)

        val secondPlaceResult = manager.submitAttempt(
            LevelAttemptSubmission(
                levelNumber = 5,
                score = 2,
                maxScore = 3,
                durationSeconds = 38,
                finishPosition = 2,
            ),
        )
        assertTrue(secondPlaceResult.passed)
        assertEquals(2, secondPlaceResult.starsAwarded)
        assertEquals(6, secondPlaceResult.unlockedNextLevelNumber)

        val firstPlaceReplay = manager.submitAttempt(
            LevelAttemptSubmission(
                levelNumber = 5,
                score = 1,
                maxScore = 3,
                durationSeconds = 35,
                finishPosition = 1,
            ),
        )
        assertTrue(firstPlaceReplay.passed)
        assertEquals(3, firstPlaceReplay.starsAwarded)
        assertEquals(3, repo.getLevel(5)?.starsEarned)
    }

    @Test
    fun `replaying completed level preserves completion status and highest stars even if replay fails`() = runTest {
        val repo = InMemoryAdventureRepository()
        val settingsRepo = InMemorySettingsRepository()
        val manager = LevelManager(repo, settingsRepo)

        manager.submitAttempt(LevelAttemptSubmission(1, score = 20, maxScore = 20, durationSeconds = 30))
        val failedReplay = manager.submitAttempt(LevelAttemptSubmission(1, score = 5, maxScore = 20, durationSeconds = 20))

        assertFalse(failedReplay.passed)
        val level1 = repo.getLevel(1)!!
        assertEquals(LevelStatus.COMPLETED, level1.status)
        assertEquals(3, level1.starsEarned)
        assertEquals(20, level1.highestScore)
        assertEquals(2, level1.attemptsCount)
        assertTrue(manager.canAccessLevel(2))
    }

    @Test
    fun `completing all 12 levels unlocks grand adventure trophy and all achievements`() = runTest {
        val repo = InMemoryAdventureRepository()
        val settingsRepo = InMemorySettingsRepository()
        val manager = LevelManager(repo, settingsRepo)

        val passingSubmissions = listOf(
            LevelAttemptSubmission(1, 20, 20, 30),
            LevelAttemptSubmission(2, 12, 15, 45),
            LevelAttemptSubmission(3, 500, 500, 50),
            LevelAttemptSubmission(4, 18, 20, 55),
            LevelAttemptSubmission(5, 1, 3, 40, finishPosition = 1),
            LevelAttemptSubmission(6, 15, 15, 50),
            LevelAttemptSubmission(7, 15, 15, 35),
            LevelAttemptSubmission(8, 14, 15, 65),
            LevelAttemptSubmission(9, 2, 3, 42, finishPosition = 2),
            LevelAttemptSubmission(10, 19, 20, 60),
            LevelAttemptSubmission(11, 6, 6, 75),
            LevelAttemptSubmission(12, 12, 15, 90),
        )

        var lastResult = manager.submitAttempt(passingSubmissions.first())
        for (submission in passingSubmissions.drop(1)) {
            lastResult = manager.submitAttempt(submission)
        }

        assertTrue(lastResult.passed)
        assertTrue(lastResult.isGrandAdventureComplete)
        assertNull(lastResult.unlockedNextLevelNumber)
        assertTrue(LevelManager.ACHIEVEMENT_SEQUENCE_MASTER in lastResult.newlyUnlockedAchievementIds)
        assertTrue(LevelManager.ACHIEVEMENT_GRAND_ADVENTURE in lastResult.newlyUnlockedAchievementIds)
        assertTrue(repo.getAchievements().all { it.isUnlocked })
        for (level in 1..12) {
            assertTrue("Level $level should be replayable after completing all 12 levels", manager.canAccessLevel(level))
        }
    }

    @Test
    fun `completed levels stay replayable while future levels remain strictly locked`() = runTest {
        val repo = InMemoryAdventureRepository()
        val settingsRepo = InMemorySettingsRepository()
        val manager = LevelManager(repo, settingsRepo)

        // Complete Level 1 (Target Shooting - Game) -> Level 2 (Missing Number - Education) is now active
        manager.submitAttempt(LevelAttemptSubmission(1, score = 20, maxScore = 20, durationSeconds = 30))

        assertTrue("Current active Level 2 should be accessible", manager.canAccessLevel(2))
        assertTrue("Already completed Level 1 should remain replayable", manager.canAccessLevel(1))
        assertFalse("Should not skip ahead to Level 3 while Level 2 is unfinished", manager.canAccessLevel(3))
        assertFalse("Should not skip ahead to Level 5 car racing", manager.canAccessLevel(5))
    }

    private class InMemoryAdventureRepository : AdventureRepository {
        private val levelsMap = linkedMapOf(
            1 to makeLevel(1, "Target Shooting", PassingRuleType.MINIMUM_SCORE, 20, 20, 20, LevelStatus.UNLOCKED),
            2 to makeLevel(2, "Missing Number", PassingRuleType.MINIMUM_SCORE, 15, 12, 15, LevelStatus.LOCKED),
            3 to makeLevel(3, "Color Block Match", PassingRuleType.MINIMUM_SCORE, 500, 500, 500, LevelStatus.LOCKED),
            4 to makeLevel(4, "Greater or Less", PassingRuleType.MINIMUM_SCORE, 20, 18, 20, LevelStatus.LOCKED),
            5 to makeLevel(5, "Car Racing", PassingRuleType.MAX_FINISH_POSITION, 3, 3, 1, LevelStatus.LOCKED),
            6 to makeLevel(6, "Count the Objects", PassingRuleType.MINIMUM_SCORE, 15, 15, 15, LevelStatus.LOCKED),
            7 to makeLevel(7, "Balloon Shooting", PassingRuleType.MINIMUM_SCORE, 15, 15, 15, LevelStatus.LOCKED),
            8 to makeLevel(8, "Picture Spelling", PassingRuleType.MINIMUM_SCORE, 15, 14, 15, LevelStatus.LOCKED),
            9 to makeLevel(9, "Bike Racing", PassingRuleType.MAX_FINISH_POSITION, 3, 3, 1, LevelStatus.LOCKED),
            10 to makeLevel(10, "Sight Word Hero", PassingRuleType.MINIMUM_SCORE, 20, 18, 20, LevelStatus.LOCKED),
            11 to makeLevel(11, "Coloring Adventure", PassingRuleType.MINIMUM_SCORE, 6, 6, 6, LevelStatus.LOCKED),
            12 to makeLevel(12, "Number Sequence", PassingRuleType.MINIMUM_SCORE, 15, 12, 15, LevelStatus.LOCKED),
        )

        private val achievementsMap = linkedMapOf(
            LevelManager.ACHIEVEMENT_FIRST_ADVENTURE to Achievement(LevelManager.ACHIEVEMENT_FIRST_ADVENTURE, "First Star", "", "star", false, null),
            LevelManager.ACHIEVEMENT_NUMBER_EXPLORER to Achievement(LevelManager.ACHIEVEMENT_NUMBER_EXPLORER, "Number Explorer", "", "numbers", false, null),
            LevelManager.ACHIEVEMENT_SPEED_RACER to Achievement(LevelManager.ACHIEVEMENT_SPEED_RACER, "Speed Racer", "", "trophy", false, null),
            LevelManager.ACHIEVEMENT_WORD_CHAMPION to Achievement(LevelManager.ACHIEVEMENT_WORD_CHAMPION, "Word Champion", "", "book", false, null),
            LevelManager.ACHIEVEMENT_CREATIVE_ARTIST to Achievement(LevelManager.ACHIEVEMENT_CREATIVE_ARTIST, "Creative Artist", "", "palette", false, null),
            LevelManager.ACHIEVEMENT_SEQUENCE_MASTER to Achievement(LevelManager.ACHIEVEMENT_SEQUENCE_MASTER, "Sequence Master", "", "sequence", false, null),
            LevelManager.ACHIEVEMENT_GRAND_ADVENTURE to Achievement(LevelManager.ACHIEVEMENT_GRAND_ADVENTURE, "Adventure Legend", "", "crown", false, null),
        )

        private val attempts = mutableListOf<LevelAttemptRecord>()

        override suspend fun ensureInitialized() = Unit
        override fun observeLevels(): Flow<List<LevelSummary>> = MutableStateFlow(levelsMap.values.toList())
        override fun observeAchievements(): Flow<List<Achievement>> = MutableStateFlow(achievementsMap.values.toList())
        override fun observeAllAttempts(): Flow<List<LevelAttemptRecord>> = MutableStateFlow(attempts.toList())
        override suspend fun getAllLevels(): List<LevelSummary> = levelsMap.values.toList()
        override suspend fun getLevel(levelNumber: Int): LevelSummary? = levelsMap[levelNumber]
        override suspend fun getAchievements(): List<Achievement> = achievementsMap.values.toList()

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
            val current = levelsMap.getValue(levelNumber)
            levelsMap[levelNumber] = current.copy(
                status = if (current.status == LevelStatus.COMPLETED || passed) LevelStatus.COMPLETED else LevelStatus.UNLOCKED,
                highestScore = maxOf(current.highestScore, score),
                starsEarned = maxOf(current.starsEarned, starsAwarded),
                attemptsCount = current.attemptsCount + 1,
            )
            if (passed && unlockNextLevelNumber != null) {
                val next = levelsMap[unlockNextLevelNumber]
                if (next != null && next.status == LevelStatus.LOCKED) {
                    levelsMap[unlockNextLevelNumber] = next.copy(status = LevelStatus.UNLOCKED)
                }
            }
            unlockedAchievementIds.forEach { id ->
                val existing = achievementsMap[id]
                if (existing != null) {
                    achievementsMap[id] = existing.copy(isUnlocked = true, unlockedAtEpochMillis = timestampEpochMillis)
                }
            }
            attempts.add(
                LevelAttemptRecord(
                    attemptId = attempts.size + 1L,
                    levelNumber = levelNumber,
                    score = score,
                    maxScore = maxScore,
                    passed = passed,
                    starsAwarded = starsAwarded,
                    durationSeconds = durationSeconds,
                    completedAtEpochMillis = timestampEpochMillis,
                ),
            )
        }

        override suspend fun resetAllProgress() = Unit

        private fun makeLevel(
            number: Int,
            title: String,
            ruleType: PassingRuleType,
            totalItems: Int,
            passingThreshold: Int,
            targetScore: Int,
            status: LevelStatus,
        ) = LevelSummary(
            levelNumber = number,
            title = title,
            subtitle = "Goal",
            category = LevelCategory.EDUCATION,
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

    private class InMemorySettingsRepository : SettingsRepository {
        var playtimeSeconds: Long = 0L
        override fun observeSettings(): Flow<AppSettings> = MutableStateFlow(AppSettings(totalPlaytimeSeconds = playtimeSeconds))
        override suspend fun setVoiceEnabled(enabled: Boolean) = Unit
        override suspend fun setMusicEnabled(enabled: Boolean) = Unit
        override suspend fun setSfxEnabled(enabled: Boolean) = Unit
        override suspend fun setMusicVolume(volume: Float) = Unit
        override suspend fun setSfxVolume(volume: Float) = Unit
        override suspend fun setDailyPlaytimeLimitMinutes(minutes: Int) = Unit
        override suspend fun setDailyLimitEnabled(enabled: Boolean) = Unit
        override suspend fun addPlaytimeSeconds(secondsToAdd: Long) {
            playtimeSeconds += secondsToAdd
        }
        override suspend fun resetTodayPlaytime() = Unit
        override suspend fun resetPlaytime() {
            playtimeSeconds = 0L
        }
    }
}
