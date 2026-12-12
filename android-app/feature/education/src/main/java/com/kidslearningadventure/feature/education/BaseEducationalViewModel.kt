package com.kidslearningadventure.feature.education

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kidslearningadventure.core.audio.AdventureAudioController
import com.kidslearningadventure.domain.education.EducationalQuestion
import com.kidslearningadventure.domain.education.EducationalSessionEngine
import com.kidslearningadventure.domain.education.EducationalSessionState
import com.kidslearningadventure.domain.model.LevelEvaluationResult
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Shared ViewModel foundation for Levels 2, 4, 6, 8, and 10 so session management,
 * offline voice playback, scoring, and LevelManager completion are never duplicated.
 */
abstract class BaseEducationalViewModel<Q : EducationalQuestion>(
    private val levelNumber: Int,
    private val sessionEngine: EducationalSessionEngine,
    protected val audioController: AdventureAudioController,
) : ViewModel() {

    private val _sessionState = MutableStateFlow<EducationalSessionState<Q>?>(null)
    val sessionState: StateFlow<EducationalSessionState<Q>?> = _sessionState.asStateFlow()

    private val _completionEvents = MutableSharedFlow<LevelEvaluationResult>(extraBufferCapacity = 2)
    val completionEvents: SharedFlow<LevelEvaluationResult> = _completionEvents.asSharedFlow()

    private var sessionStartMillis: Long = 0L
    private var attemptCounter: Int = 0

    protected abstract fun buildCandidatePool(): List<Q>

    protected open fun onQuestionChanged(question: Q) = Unit

    fun startOrRestartSession() {
        viewModelScope.launch {
            attemptCounter++
            sessionStartMillis = System.currentTimeMillis()
            val pool = buildCandidatePool()
            val state = sessionEngine.startSession(
                levelNumber = levelNumber,
                candidatePool = pool,
                attemptNumber = attemptCounter,
            )
            _sessionState.value = state
            state.currentQuestion?.let { question ->
                onQuestionChanged(question)
                audioController.speak(question.spokenPrompt)
            }
        }
    }

    protected fun submitEvaluatedAnswer(
        userAnswerDisplay: String,
        isCorrect: Boolean,
    ) {
        val current = _sessionState.value ?: return
        if (current.isAwaitingNext || current.isFinished) return

        val updated = sessionEngine.submitAnswer(
            state = current,
            userAnswerDisplay = userAnswerDisplay,
            isCorrect = isCorrect,
        )
        _sessionState.value = updated

        if (isCorrect) {
            audioController.announceCorrect()
        } else {
            audioController.announceIncorrect(current.currentQuestion?.correctAnswerDisplay)
        }
    }

    fun continueToNextQuestion() {
        val current = _sessionState.value ?: return
        if (!current.isAwaitingNext || current.isFinished) return

        viewModelScope.launch {
            audioController.playTapSound()
            val elapsedSeconds = ((System.currentTimeMillis() - sessionStartMillis) / 1000L)
                .toInt()
                .coerceAtLeast(1)

            val updated = sessionEngine.advanceOrFinish(
                state = current,
                durationSeconds = elapsedSeconds,
            )
            _sessionState.value = updated

            if (updated.isFinished) {
                updated.evaluationResult?.let { result ->
                    _completionEvents.emit(result)
                }
            } else {
                updated.currentQuestion?.let { nextQuestion ->
                    onQuestionChanged(nextQuestion)
                    audioController.speak(nextQuestion.spokenPrompt)
                }
            }
        }
    }

    fun replayAudio() {
        val question = _sessionState.value?.currentQuestion
        if (question != null) {
            audioController.speak(question.spokenPrompt)
        } else {
            audioController.replayLastSpeech()
        }
    }

    fun stopAudio() {
        audioController.stopSpeech()
    }

    override fun onCleared() {
        audioController.stopSpeech()
        super.onCleared()
    }
}
