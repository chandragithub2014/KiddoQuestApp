package com.kidslearningadventure.feature.education

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kidslearningadventure.core.audio.AdventureAudioController
import com.kidslearningadventure.core.ui.components.AdventureSkyBackground
import com.kidslearningadventure.core.ui.components.AdventureTopBar
import com.kidslearningadventure.core.ui.education.AnswerFeedback
import com.kidslearningadventure.core.ui.education.EducationalProgressIndicator
import com.kidslearningadventure.core.ui.education.NumberKeyboard
import com.kidslearningadventure.core.ui.education.QuestionDisplay
import com.kidslearningadventure.core.ui.education.ScoreDisplay
import com.kidslearningadventure.core.ui.education.VoiceInstruction
import com.kidslearningadventure.core.ui.theme.AdventureColors
import com.kidslearningadventure.domain.education.EducationalSessionEngine
import com.kidslearningadventure.domain.generator.MissingNumberGenerator
import com.kidslearningadventure.domain.generator.MissingNumberQuestion
import com.kidslearningadventure.domain.model.LevelEvaluationResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

@HiltViewModel
class MissingNumberViewModel @Inject constructor(
    private val generator: MissingNumberGenerator,
    sessionEngine: EducationalSessionEngine,
    audioController: AdventureAudioController,
) : BaseEducationalViewModel<MissingNumberQuestion>(
    levelNumber = 2,
    sessionEngine = sessionEngine,
    audioController = audioController,
) {
    private val _enteredDigits = MutableStateFlow("")
    val enteredDigits: StateFlow<String> = _enteredDigits.asStateFlow()

    init {
        startOrRestartSession()
    }

    override fun buildCandidatePool(): List<MissingNumberQuestion> =
        generator.generateCandidatePool()

    override fun onQuestionChanged(question: MissingNumberQuestion) {
        _enteredDigits.value = ""
    }

    fun onDigitPressed(digit: Int) {
        if (sessionState.value?.isAwaitingNext == true) return
        val current = _enteredDigits.value
        if (current.length >= 3) return
        audioController.playTapSound()
        _enteredDigits.value = if (current == "0") digit.toString() else current + digit.toString()
    }

    fun onBackspace() {
        if (sessionState.value?.isAwaitingNext == true) return
        audioController.playTapSound()
        _enteredDigits.value = _enteredDigits.value.dropLast(1)
    }

    fun onClear() {
        if (sessionState.value?.isAwaitingNext == true) return
        audioController.playTapSound()
        _enteredDigits.value = ""
    }

    fun onSubmit() {
        val question = sessionState.value?.currentQuestion ?: return
        val typed = _enteredDigits.value.toIntOrNull() ?: return
        submitEvaluatedAnswer(
            userAnswerDisplay = typed.toString(),
            isCorrect = typed == question.missingValue,
        )
    }
}

@Composable
fun MissingNumberScreen(
    onBack: () -> Unit,
    onCompleted: (LevelEvaluationResult) -> Unit,
    viewModel: MissingNumberViewModel = hiltViewModel(),
) {
    val session by viewModel.sessionState.collectAsStateWithLifecycle()
    val enteredDigits by viewModel.enteredDigits.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.completionEvents.collect(onCompleted)
    }

    DisposableEffect(Unit) {
        onDispose { viewModel.stopAudio() }
    }

    AdventureSkyBackground {
        val state = session
        val question = state?.currentQuestion
        if (state == null || question == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = AdventureColors.OceanBlue)
            }
            return@AdventureSkyBackground
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AdventureTopBar(
                    title = "Missing Number",
                    onBackClick = onBack,
                    modifier = Modifier.weight(1f),
                )
                ScoreDisplay(
                    score = state.correctCount,
                    passingThreshold = state.passingThreshold,
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                EducationalProgressIndicator(
                    currentQuestionNumber = state.currentIndex + 1,
                    totalQuestions = state.totalQuestions,
                )

                VoiceInstruction(
                    instructionText = question.promptText,
                    onReplayAudio = viewModel::replayAudio,
                )

                QuestionDisplay {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        question.sequence.forEach { number ->
                            val isBlank = number == null
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = if (isBlank) Color(0xFFFFF8DB) else AdventureColors.SoftSurface,
                                border = BorderStroke(
                                    width = if (isBlank) 3.dp else 2.dp,
                                    color = if (isBlank) AdventureColors.SunGold else AdventureColors.OceanBlue,
                                ),
                                shadowElevation = if (isBlank) 5.dp else 2.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(74.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = when {
                                            !isBlank -> number.toString()
                                            enteredDigits.isNotEmpty() -> enteredDigits
                                            else -> "?"
                                        },
                                        style = MaterialTheme.typography.headlineLarge,
                                        color = if (isBlank) {
                                            AdventureColors.OceanBlueShadow
                                        } else {
                                            AdventureColors.InkDark
                                        },
                                        fontWeight = FontWeight.ExtraBold,
                                    )
                                }
                            }
                        }
                    }
                }

                val feedback = state.latestFeedback
                AnswerFeedback(
                    visible = state.isAwaitingNext && feedback != null,
                    isCorrect = feedback?.isCorrect == true,
                    headline = feedback?.headline.orEmpty(),
                    detailMessage = feedback?.detailMessage.orEmpty(),
                    isLastQuestion = state.currentIndex == state.totalQuestions - 1,
                    onContinue = viewModel::continueToNextQuestion,
                )

                NumberKeyboard(
                    onDigitPress = viewModel::onDigitPressed,
                    onBackspace = viewModel::onBackspace,
                    onClear = viewModel::onClear,
                    onSubmit = viewModel::onSubmit,
                    submitEnabled = enteredDigits.isNotEmpty(),
                    enabled = !state.isAwaitingNext,
                )

                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }
}
