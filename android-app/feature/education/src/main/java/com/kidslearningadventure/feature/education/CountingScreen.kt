package com.kidslearningadventure.feature.education

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import com.kidslearningadventure.domain.generator.CountingQuestion
import com.kidslearningadventure.domain.generator.CountingQuestionGenerator
import com.kidslearningadventure.domain.model.LevelEvaluationResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

@HiltViewModel
class CountingViewModel @Inject constructor(
    private val generator: CountingQuestionGenerator,
    sessionEngine: EducationalSessionEngine,
    audioController: AdventureAudioController,
) : BaseEducationalViewModel<CountingQuestion>(
    levelNumber = 6,
    sessionEngine = sessionEngine,
    audioController = audioController,
) {
    private val _enteredCount = MutableStateFlow("")
    val enteredCount: StateFlow<String> = _enteredCount.asStateFlow()

    init {
        startOrRestartSession()
    }

    override fun buildCandidatePool(): List<CountingQuestion> =
        generator.generateCandidatePool()

    override fun onQuestionChanged(question: CountingQuestion) {
        _enteredCount.value = ""
    }

    fun onDigitPressed(digit: Int) {
        if (sessionState.value?.isAwaitingNext == true) return
        val current = _enteredCount.value
        if (current.length >= 2) return
        audioController.playTapSound()
        _enteredCount.value = if (current == "0") digit.toString() else current + digit.toString()
    }

    fun onBackspace() {
        if (sessionState.value?.isAwaitingNext == true) return
        audioController.playTapSound()
        _enteredCount.value = _enteredCount.value.dropLast(1)
    }

    fun onClear() {
        if (sessionState.value?.isAwaitingNext == true) return
        audioController.playTapSound()
        _enteredCount.value = ""
    }

    fun onSubmit() {
        val question = sessionState.value?.currentQuestion ?: return
        val typed = _enteredCount.value.toIntOrNull() ?: return
        submitEvaluatedAnswer(
            userAnswerDisplay = typed.toString(),
            isCorrect = typed == question.count,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CountingScreen(
    onBack: () -> Unit,
    onCompleted: (LevelEvaluationResult) -> Unit,
    viewModel: CountingViewModel = hiltViewModel(),
) {
    val session by viewModel.sessionState.collectAsStateWithLifecycle()
    val enteredCount by viewModel.enteredCount.collectAsStateWithLifecycle()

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
                    title = "Count Objects",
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
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        maxItemsInEachRow = 4,
                    ) {
                        repeat(question.count) {
                            CountingObjectIllustration(
                                type = question.objectType,
                                size = if (question.count <= 6) 62.dp else 50.dp,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Your Answer:",
                            style = MaterialTheme.typography.titleMedium,
                            color = AdventureColors.InkMuted,
                        )
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xFFFFF8DB),
                            modifier = Modifier.padding(start = 10.dp),
                        ) {
                            Text(
                                text = enteredCount.ifEmpty { "?" },
                                style = MaterialTheme.typography.headlineMedium,
                                color = AdventureColors.OceanBlueShadow,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 22.dp, vertical = 6.dp),
                            )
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
                    submitEnabled = enteredCount.isNotEmpty(),
                    enabled = !state.isAwaitingNext,
                )

                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }
}
