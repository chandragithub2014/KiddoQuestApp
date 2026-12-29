package com.kidslearningadventure.domain.education

import com.kidslearningadventure.domain.model.LevelAttemptSubmission
import com.kidslearningadventure.domain.progression.LevelManager
import com.kidslearningadventure.domain.repository.AdventureRepository
import com.kidslearningadventure.domain.repository.QuestionHistoryRepository
import javax.inject.Inject
import kotlin.random.Random

/**
 * Reusable educational engine shared across Levels 2, 4, 6, 8, and 10.
 * Handles session creation, history-aware question randomization, answer scoring,
 * feedback generation, history persistence, retry cycling, and LevelManager submission.
 */
class EducationalSessionEngine @Inject constructor(
    private val adventureRepository: AdventureRepository,
    private val questionHistoryRepository: QuestionHistoryRepository,
    private val questionPoolSelector: QuestionPoolSelector,
    private val levelManager: LevelManager,
) {

    suspend fun <Q : EducationalQuestion> startSession(
        levelNumber: Int,
        candidatePool: List<Q>,
        attemptNumber: Int = 1,
        questionCountOverride: Int? = null,
        random: Random = Random.Default,
    ): EducationalSessionState<Q> {
        adventureRepository.ensureInitialized()
        val level = adventureRepository.getLevel(levelNumber)
            ?: error("Unknown educational levelNumber: $levelNumber")

        val desiredCount = questionCountOverride ?: level.totalItems.coerceAtLeast(1)
        val poolSize = candidatePool.distinctBy { it.questionKey }.size
        val recentKeys = questionHistoryRepository.getRecentQuestionKeys(
            levelNumber = levelNumber,
            limit = maxOf(poolSize, desiredCount * 3),
        )

        val selected = questionPoolSelector.selectQuestions(
            candidatePool = candidatePool,
            count = desiredCount,
            recentQuestionKeys = recentKeys,
            random = random,
        )

        return EducationalSessionState(
            levelNumber = level.levelNumber,
            levelTitle = level.title,
            questions = selected,
            currentIndex = 0,
            results = emptyList(),
            correctCount = 0,
            passingThreshold = level.passingThreshold,
            latestFeedback = null,
            isAwaitingNext = false,
            isFinished = selected.isEmpty(),
            evaluationResult = null,
            attemptNumber = attemptNumber,
        )
    }

    suspend fun getRecentQuestionKeys(levelNumber: Int, limit: Int): List<String> =
        questionHistoryRepository.getRecentQuestionKeys(levelNumber, limit)

    suspend fun <Q : EducationalQuestion> startOrderedSession(
        levelNumber: Int,
        orderedQuestions: List<Q>,
        attemptNumber: Int = 1,
    ): EducationalSessionState<Q> {
        adventureRepository.ensureInitialized()
        val level = adventureRepository.getLevel(levelNumber)
            ?: error("Unknown educational levelNumber: $levelNumber")

        val uniqueQuestions = orderedQuestions.distinctBy { it.questionKey }
        return EducationalSessionState(
            levelNumber = level.levelNumber,
            levelTitle = level.title,
            questions = uniqueQuestions,
            currentIndex = 0,
            results = emptyList(),
            correctCount = 0,
            passingThreshold = level.passingThreshold,
            latestFeedback = null,
            isAwaitingNext = false,
            isFinished = uniqueQuestions.isEmpty(),
            evaluationResult = null,
            attemptNumber = attemptNumber,
        )
    }

    fun <Q : EducationalQuestion> submitAnswer(
        state: EducationalSessionState<Q>,
        userAnswerDisplay: String,
        isCorrect: Boolean,
    ): EducationalSessionState<Q> {
        if (state.isFinished || state.isAwaitingNext) return state
        val question = state.currentQuestion ?: return state

        val result = QuestionResult(
            questionKey = question.questionKey,
            promptText = question.promptText,
            userAnswer = userAnswerDisplay,
            expectedAnswer = question.correctAnswerDisplay,
            isCorrect = isCorrect,
        )

        val feedback = if (isCorrect) {
            AnswerFeedbackState(
                isCorrect = true,
                headline = "Awesome! That's right!",
                detailMessage = "Answer: ${question.correctAnswerDisplay}",
                expectedAnswer = question.correctAnswerDisplay,
            )
        } else {
            AnswerFeedbackState(
                isCorrect = false,
                headline = "Good try!",
                detailMessage = "The right answer is ${question.correctAnswerDisplay}.",
                expectedAnswer = question.correctAnswerDisplay,
            )
        }

        return state.copy(
            results = state.results + result,
            correctCount = state.correctCount + if (isCorrect) 1 else 0,
            latestFeedback = feedback,
            isAwaitingNext = true,
        )
    }

    suspend fun <Q : EducationalQuestion> advanceOrFinish(
        state: EducationalSessionState<Q>,
        durationSeconds: Int,
        nowEpochMillis: Long = System.currentTimeMillis(),
    ): EducationalSessionState<Q> {
        if (state.isFinished) return state

        val nextIndex = state.currentIndex + 1
        if (nextIndex < state.questions.size) {
            return state.copy(
                currentIndex = nextIndex,
                latestFeedback = null,
                isAwaitingNext = false,
            )
        }

        // Persist asked questions so subsequent attempts avoid repeats until pool exhaustion
        questionHistoryRepository.recordAskedQuestions(
            levelNumber = state.levelNumber,
            results = state.results,
            timestampEpochMillis = nowEpochMillis,
        )

        val evaluation = levelManager.submitAttempt(
            submission = LevelAttemptSubmission(
                levelNumber = state.levelNumber,
                score = state.correctCount,
                maxScore = state.totalQuestions,
                durationSeconds = durationSeconds,
            ),
            nowEpochMillis = nowEpochMillis,
        )

        return state.copy(
            isAwaitingNext = false,
            isFinished = true,
            evaluationResult = evaluation,
        )
    }
}
