package com.kidslearningadventure.domain.usecase

import com.kidslearningadventure.domain.model.Achievement
import com.kidslearningadventure.domain.model.LevelCategory
import com.kidslearningadventure.domain.model.LevelStatus
import com.kidslearningadventure.domain.model.LevelSummary
import com.kidslearningadventure.domain.model.PassingRuleType
import com.kidslearningadventure.domain.repository.AdventureRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ObserveAdventureOverviewUseCaseTest {

    @Test
    fun `computes initial overview with level 1 playable and zero stars`() = runTest {
        val fakeRepo = FakeAdventureRepository(
            levels = listOf(
                sampleLevel(1, LevelStatus.UNLOCKED, stars = 0, attempts = 0),
                sampleLevel(2, LevelStatus.LOCKED, stars = 0, attempts = 0),
            ),
            achievements = listOf(
                Achievement("a1", "First Star", "Desc", "star", isUnlocked = false, unlockedAtEpochMillis = null),
            ),
        )

        val overview = ObserveAdventureOverviewUseCase(fakeRepo)().first()

        assertEquals(0, overview.totalStarsEarned)
        assertEquals(6, overview.maxPossibleStars)
        assertEquals(0, overview.completedLevelsCount)
        assertEquals(1, overview.currentPlayableLevel)
        assertFalse(overview.hasStartedAdventure)
        assertEquals(0, overview.unlockedAchievementsCount)
    }

    @Test
    fun `computes active playable level and earned stars after completing level 1`() = runTest {
        val fakeRepo = FakeAdventureRepository(
            levels = listOf(
                sampleLevel(1, LevelStatus.COMPLETED, stars = 3, attempts = 1),
                sampleLevel(2, LevelStatus.UNLOCKED, stars = 0, attempts = 0),
                sampleLevel(3, LevelStatus.LOCKED, stars = 0, attempts = 0),
            ),
            achievements = listOf(
                Achievement("a1", "First Star", "Desc", "star", isUnlocked = true, unlockedAtEpochMillis = 1234L),
            ),
        )

        val overview = ObserveAdventureOverviewUseCase(fakeRepo)().first()

        assertEquals(3, overview.totalStarsEarned)
        assertEquals(1, overview.completedLevelsCount)
        assertEquals(2, overview.currentPlayableLevel)
        assertTrue(overview.hasStartedAdventure)
        assertEquals(1, overview.unlockedAchievementsCount)
    }

    private fun sampleLevel(
        levelNumber: Int,
        status: LevelStatus,
        stars: Int,
        attempts: Int,
    ) = LevelSummary(
        levelNumber = levelNumber,
        title = "Level $levelNumber",
        subtitle = "Goal",
        category = LevelCategory.EDUCATION,
        passingRuleType = PassingRuleType.MINIMUM_SCORE,
        totalItems = 15,
        passingThreshold = 12,
        targetScore = 15,
        status = status,
        highestScore = stars * 5,
        starsEarned = stars,
        attemptsCount = attempts,
    )

    private class FakeAdventureRepository(
        levels: List<LevelSummary>,
        achievements: List<Achievement>,
    ) : AdventureRepository {
        private val levelsFlow = MutableStateFlow(levels)
        private val achievementsFlow = MutableStateFlow(achievements)

        override suspend fun ensureInitialized() = Unit
        override fun observeLevels(): Flow<List<LevelSummary>> = levelsFlow
        override fun observeAchievements(): Flow<List<Achievement>> = achievementsFlow
        override fun observeAllAttempts(): Flow<List<com.kidslearningadventure.domain.model.LevelAttemptRecord>> =
            MutableStateFlow(emptyList())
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
        ) = Unit
        override suspend fun resetAllProgress() = Unit
    }
}
