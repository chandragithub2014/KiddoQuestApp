package com.kidslearningadventure.feature.education

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kidslearningadventure.core.audio.AdventureAudioController
import com.kidslearningadventure.core.ui.components.AdventureSkyBackground
import com.kidslearningadventure.core.ui.components.AdventureTopBar
import com.kidslearningadventure.core.ui.education.AnswerFeedback
import com.kidslearningadventure.core.ui.education.EducationalProgressIndicator
import com.kidslearningadventure.core.ui.education.QuestionDisplay
import com.kidslearningadventure.core.ui.education.ScoreDisplay
import com.kidslearningadventure.core.ui.education.VoiceInstruction
import com.kidslearningadventure.core.ui.theme.AdventureColors
import com.kidslearningadventure.domain.education.EducationalSessionEngine
import com.kidslearningadventure.domain.generator.ComparisonType
import com.kidslearningadventure.domain.generator.NumberComparisonGenerator
import com.kidslearningadventure.domain.generator.NumberComparisonQuestion
import com.kidslearningadventure.domain.model.LevelEvaluationResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

@HiltViewModel
class NumberComparisonViewModel @Inject constructor(
    private val generator: NumberComparisonGenerator,
    sessionEngine: EducationalSessionEngine,
    audioController: AdventureAudioController,
) : BaseEducationalViewModel<NumberComparisonQuestion>(
    levelNumber = 4,
    sessionEngine = sessionEngine,
    audioController = audioController,
) {
    private val _selectedNumber = MutableStateFlow<Int?>(null)
    val selectedNumber: StateFlow<Int?> = _selectedNumber.asStateFlow()

    init {
        startOrRestartSession()
    }

    override fun buildCandidatePool(): List<NumberComparisonQuestion> =
        generator.generateCandidatePool()

    override fun onQuestionChanged(question: NumberComparisonQuestion) {
        _selectedNumber.value = null
    }

    fun onNumberSelected(chosenNumber: Int) {
        val question = sessionState.value?.currentQuestion ?: return
        if (sessionState.value?.isAwaitingNext == true) return
        _selectedNumber.value = chosenNumber
        submitEvaluatedAnswer(
            userAnswerDisplay = chosenNumber.toString(),
            isCorrect = chosenNumber == question.expectedNumber,
        )
    }
}

@Composable
fun NumberComparisonScreen(
    onBack: () -> Unit,
    onCompleted: (LevelEvaluationResult) -> Unit,
    viewModel: NumberComparisonViewModel = hiltViewModel(),
) {
    val session by viewModel.sessionState.collectAsStateWithLifecycle()
    val selectedNumber by viewModel.selectedNumber.collectAsStateWithLifecycle()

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
                    title = "Greater or Less",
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
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                EducationalProgressIndicator(
                    currentQuestionNumber = state.currentIndex + 1,
                    totalQuestions = state.totalQuestions,
                )

                VoiceInstruction(
                    instructionText = question.spokenPrompt,
                    onReplayAudio = viewModel::replayAudio,
                )

                QuestionDisplay {
                    val isGreater = question.comparisonType == ComparisonType.GREATER
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isGreater) {
                            AdventureColors.LeafGreen.copy(alpha = 0.16f)
                        } else {
                            AdventureColors.Tangerine.copy(alpha = 0.18f)
                        },
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    ) {
                        Text(
                            text = if (isGreater) "TAP THE GREATER (BIGGER) NUMBER" else "TAP THE SMALLER NUMBER",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (isGreater) AdventureColors.LeafGreenShadow else AdventureColors.TangerineShadow,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        ComparisonNumberCard(
                            number = question.leftNumber,
                            accentColor = AdventureColors.OceanBlue,
                            isSelected = selectedNumber == question.leftNumber,
                            isCorrectTarget = state.isAwaitingNext && question.leftNumber == question.expectedNumber,
                            enabled = !state.isAwaitingNext,
                            onClick = { viewModel.onNumberSelected(question.leftNumber) },
                            modifier = Modifier.weight(1f),
                        )

                        ComparisonNumberCard(
                            number = question.rightNumber,
                            accentColor = AdventureColors.GrapePurple,
                            isSelected = selectedNumber == question.rightNumber,
                            isCorrectTarget = state.isAwaitingNext && question.rightNumber == question.expectedNumber,
                            enabled = !state.isAwaitingNext,
                            onClick = { viewModel.onNumberSelected(question.rightNumber) },
                            modifier = Modifier.weight(1f),
                        )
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
            }
        }
    }
}

@Composable
private fun ComparisonNumberCard(
    number: Int,
    accentColor: Color,
    isSelected: Boolean,
    isCorrectTarget: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bgColor = when {
        isCorrectTarget -> Color(0xFFDDFCE0)
        isSelected && !isCorrectTarget -> Color(0xFFFFE5E2)
        else -> AdventureColors.CreamCard
    }
    val borderColor = when {
        isCorrectTarget -> AdventureColors.LeafGreen
        isSelected -> AdventureColors.BerryCoral
        else -> accentColor
    }

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = bgColor,
        border = BorderStroke(4.dp, borderColor),
        shadowElevation = 6.dp,
        modifier = modifier
            .height(148.dp)
            .clickable(enabled = enabled, onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = number.toString(),
                fontSize = 54.sp,
                fontWeight = FontWeight.ExtraBold,
                color = AdventureColors.InkDark,
            )
        }
    }
}
