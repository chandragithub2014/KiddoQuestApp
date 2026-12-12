package com.kidslearningadventure.domain.education

import com.kidslearningadventure.domain.model.Achievement
import com.kidslearningadventure.domain.model.AppSettings
import com.kidslearningadventure.domain.model.LevelAttemptRecord
import com.kidslearningadventure.domain.model.LevelCategory
import com.kidslearningadventure.domain.model.LevelStatus
import com.kidslearningadventure.domain.model.LevelSummary
import com.kidslearningadventure.domain.model.PassingRuleType
import com.kidslearningadventure.domain.progression.LevelManager
import com.kidslearningadventure.domain.repository.AdventureRepository
import com.kidslearningadventure.domain.repository.QuestionHistoryRepository
import com.kidslearningadventure.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class EducationalSessionEngineTest {

    private data class SampleQuestion(
        override val questionKey: String,
        override val correctAnswerDisplay: String,
    ) : EducationalQuestion {
        override val promptText: String = "Find $questionKey"
        override val spokenPrompt: String = "Find $questionKey"
    }

    @Test
    fun `completing 15 questions with 12 correct passes level 2 and avoids repeating those questions on retry`() = runTest {
        val adventureRepo = FakeAdventureRepo()
        val historyRepo = FakeQuestionHistoryRepo()
        val settingsRepo = FakeSettingsRepo()
        val levelManager = LevelManager(adventureRepo, settingsRepo)
        val engine = EducationalSessionEngine(
            adventureRepository = adventureRepo,
            questionHistoryRepository = historyRepo,
            questionPoolSelector = QuestionPoolSelector(),
            levelManager = levelManager,
        )

        val candidatePool = (1..40).map { SampleQuestion("miss_$it", "$it") }

        var state = engine.startSession(
            levelNumber = 2,
            candidatePool = candidatePool,
            attemptNumber = 1,
            random = Random(100),
        )

        assertEquals(15, state.totalQuestions)
        assertEquals(12, state.passingThreshold)

        val firstAttemptKeys = state.questions.map { it.questionKey }.toSet()
        assertEquals(15, firstAttemptKeys.size)

        // Answer 12 correctly and 3 incorrectly
        for (i in 0 until 15) {
            val isCorrect = i < 12
            state = engine.submitAnswer(
                state = state,
                userAnswerDisplay = if (isCorrect) state.currentQuestion!!.correctAnswerDisplay else "0",
                isCorrect = isCorrect,
            )
            assertTrue(state.isAwaitingNext)
            assertEquals(isCorrect, state.latestFeedback?.isCorrect)
            state = engine.advanceOrFinish(state, durationSeconds = 50, nowEpochMillis = 50_000L)
        }

        assertTrue(state.isFinished)
        assertEquals(12, state.correctCount)
        assertNotNull(state.evaluationResult)
        assertTrue(state.evaluationResult!!.passed)
        assertEquals(3, state.evaluationResult!!.unlockedNextLevelNumber)

        // Start a retry / second attempt -> must draw fresh questions not in firstAttemptKeys
        val retryState = engine.startSession(
            levelNumber = 2,
            candidatePool = candidatePool,
            attemptNumber = 2,
            random = Random(200),
        )

        val secondAttemptKeys = retryState.questions.map { it.questionKey }.toSet()
        assertEquals(15, secondAttemptKeys.size)
        assertTrue(secondAttemptKeys.intersect(firstAttemptKeys).isEmpty())
    }

    @Test
    fun `scoring 11 of 15 fails level 2 without unlocking level 3`() = runTest {
        val adventureRepo = FakeAdventureRepo()
        val historyRepo = FakeQuestionHistoryRepo()
        val settingsRepo = FakeSettingsRepo()
        val engine = EducationalSessionEngine(
            adventureRepository = adventureRepo,
            questionHistoryRepository = historyRepo,
            questionPoolSelector = QuestionPoolSelector(),
            levelManager = LevelManager(adventureRepo, settingsRepo),
        )

        val candidatePool = (1..25).map { SampleQuestion("q_$it", "$it") }
        var state = engine.startSession(levelNumber = 2, candidatePool = candidatePool, random = Random(9))

        for (i in 0 until 15) {
            val isCorrect = i < 11
            state = engine.submitAnswer(state, userAnswerDisplay = "x", isCorrect = isCorrect)
            state = engine.advanceOrFinish(state, durationSeconds = 40)
        }

        assertTrue(state.isFinished)
        assertFalse(state.evaluationResult!!.passed)
        assertEquals(0, state.evaluationResult!!.starsAwarded)
        assertEquals(null, state.evaluationResult!!.unlockedNextLevelNumber)
    }

    private class FakeQuestionHistoryRepo : QuestionHistoryRepository {
        private val history = mutableMapOf<Int, MutableList<String>>()

        override suspend fun getRecentQuestionKeys(levelNumber: Int, limit: Int): List<String> =
            history[levelNumber].orEmpty().asReversed().take(limit)

        override suspend fun recordAskedQuestions(
            levelNumber: Int,
            results: List<QuestionResult>,
            timestampEpochMillis: Long,
        ) {
            val list = history.getOrPut(levelNumber) { mutableListOf() }
            results.forEach { list.add(it.questionKey) }
        }

        override suspend fun clearHistoryForLevel(levelNumber: Int) {
            history.remove(levelNumber)
        }
    }

    private class FakeAdventureRepo : AdventureRepository {
        private val levels = mutableMapOf(
            1 to LevelSummary(1, "Target Shooting", "", LevelCategory.ARCADE_GAME, PassingRuleType.MINIMUM_SCORE, 20, 20, 20, LevelStatus.COMPLETED, 20, 3, 1),
            2 to LevelSummary(2, "Missing Number", "", LevelCategory.EDUCATION, PassingRuleType.MINIMUM_SCORE, 15, 12, 15, LevelStatus.UNLOCKED, 0, 0, 0),
            3 to LevelSummary(3, "Color Block Match", "", LevelCategory.PUZZLE_HYBRID, PassingRuleType.MINIMUM_SCORE, 500, 500, 500, LevelStatus.LOCKED, 0, 0, 0),
        )

        override suspend fun ensureInitialized() = Unit
        override fun observeLevels(): Flow<List<LevelSummary>> = MutableStateFlow(levels.values.toList())
        override fun observeAchievements(): Flow<List<Achievement>> = MutableStateFlow(emptyList())
        override fun observeAllAttempts(): Flow<List<LevelAttemptRecord>> = MutableStateFlow(emptyList())
        override suspend fun getAllLevels(): List<LevelSummary> = levels.values.toList()
        override suspend fun getLevel(levelNumber: Int): LevelSummary? = levels[levelNumber]
        override suspend fun getAchievements(): List<Achievement> = emptyList()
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
            val current = levels.getValue(levelNumber)
            levels[levelNumber] = current.copy(
                status = if (passed) LevelStatus.COMPLETED else current.status,
                highestScore = maxOf(current.highestScore, score),
                starsEarned = maxOf(current.starsEarned, starsAwarded),
                attemptsCount = current.attemptsCount + 1,
            )
            if (passed && unlockNextLevelNumber != null) {
                levels[unlockNextLevelNumber]?.let { next ->
                    levels[unlockNextLevelNumber] = next.copy(status = LevelStatus.UNLOCKED)
                }
            }
        }
        override suspend fun resetAllProgress() = Unit
    }

    private class FakeSettingsRepo : SettingsRepository {
        override fun observeSettings(): Flow<AppSettings> = MutableStateFlow(AppSettings())
        override suspend fun setVoiceEnabled(enabled: Boolean) = Unit
        override suspend fun setMusicEnabled(enabled: Boolean) = Unit
        override suspend fun setSfxEnabled(enabled: Boolean) = Unit
        override suspend fun setMusicVolume(volume: Float) = Unit
        override suspend fun setSfxVolume(volume: Float) = Unit
        override suspend fun setDailyPlaytimeLimitMinutes(minutes: Int) = Unit
        override suspend fun setDailyLimitEnabled(enabled: Boolean) = Unit
        override suspend fun addPlaytimeSeconds(secondsToAdd: Long) = Unit
        override suspend fun resetTodayPlaytime() = Unit
        override suspend fun resetPlaytime() = Unit
    }
}
