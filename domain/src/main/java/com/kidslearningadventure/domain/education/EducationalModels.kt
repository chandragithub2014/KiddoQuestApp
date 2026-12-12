package com.kidslearningadventure.domain.education

import com.kidslearningadventure.domain.model.LevelEvaluationResult

/**
 * Base contract implemented by every educational level's question model (Levels 2, 4, 6, 8, 10).
 */
interface EducationalQuestion {
    /** Stable unique identifier used to avoid duplicate or recently repeated questions. */
    val questionKey: String
    val promptText: String
    val spokenPrompt: String
    val correctAnswerDisplay: String
}

data class QuestionResult(
    val questionKey: String,
    val promptText: String,
    val userAnswer: String,
    val expectedAnswer: String,
    val isCorrect: Boolean,
)

data class AnswerFeedbackState(
    val isCorrect: Boolean,
    val headline: String,
    val detailMessage: String,
    val expectedAnswer: String,
)

data class EducationalSessionState<Q : EducationalQuestion>(
    val levelNumber: Int,
    val levelTitle: String,
    val questions: List<Q>,
    val currentIndex: Int = 0,
    val results: List<QuestionResult> = emptyList(),
    val correctCount: Int = 0,
    val passingThreshold: Int = 0,
    val latestFeedback: AnswerFeedbackState? = null,
    val isAwaitingNext: Boolean = false,
    val isFinished: Boolean = false,
    val evaluationResult: LevelEvaluationResult? = null,
    val attemptNumber: Int = 1,
) {
    val totalQuestions: Int get() = questions.size
    val currentQuestion: Q? get() = questions.getOrNull(currentIndex)
    val answeredCount: Int get() = results.size
    val progressFraction: Float
        get() = if (questions.isEmpty()) 0f else answeredCount.toFloat() / questions.size.toFloat()
}
