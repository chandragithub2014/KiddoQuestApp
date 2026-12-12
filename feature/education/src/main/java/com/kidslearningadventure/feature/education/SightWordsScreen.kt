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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import com.kidslearningadventure.core.ui.components.Chunky3DButton
import com.kidslearningadventure.core.ui.education.AnswerFeedback
import com.kidslearningadventure.core.ui.education.EducationalProgressIndicator
import com.kidslearningadventure.core.ui.education.QuestionDisplay
import com.kidslearningadventure.core.ui.education.ScoreDisplay
import com.kidslearningadventure.core.ui.education.VoiceInstruction
import com.kidslearningadventure.core.ui.theme.AdventureColors
import com.kidslearningadventure.domain.education.EducationalSessionEngine
import com.kidslearningadventure.domain.generator.SightWordGenerator
import com.kidslearningadventure.domain.generator.SightWordQuestion
import com.kidslearningadventure.domain.model.LevelEvaluationResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

@HiltViewModel
class SightWordsViewModel @Inject constructor(
    private val generator: SightWordGenerator,
    sessionEngine: EducationalSessionEngine,
    audioController: AdventureAudioController,
) : BaseEducationalViewModel<SightWordQuestion>(
    levelNumber = 10,
    sessionEngine = sessionEngine,
    audioController = audioController,
) {
    private val _selectedWord = MutableStateFlow<String?>(null)
    val selectedWord: StateFlow<String?> = _selectedWord.asStateFlow()

    init {
        startOrRestartSession()
    }

    override fun buildCandidatePool(): List<SightWordQuestion> =
        generator.generateCandidatePool()

    override fun onQuestionChanged(question: SightWordQuestion) {
        _selectedWord.value = null
    }

    fun onWordCardSelected(word: String) {
        val question = sessionState.value?.currentQuestion ?: return
        if (sessionState.value?.isAwaitingNext == true) return
        _selectedWord.value = word
        submitEvaluatedAnswer(
            userAnswerDisplay = word,
            isCorrect = word.equals(question.targetWord, ignoreCase = true),
        )
    }
}

@Composable
fun SightWordsScreen(
    onBack: () -> Unit,
    onCompleted: (LevelEvaluationResult) -> Unit,
    viewModel: SightWordsViewModel = hiltViewModel(),
) {
    val session by viewModel.sessionState.collectAsStateWithLifecycle()
    val selectedWord by viewModel.selectedWord.collectAsStateWithLifecycle()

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
                    title = "Sight Word Hero",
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
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                EducationalProgressIndicator(
                    currentQuestionNumber = state.currentIndex + 1,
                    totalQuestions = state.totalQuestions,
                )

                VoiceInstruction(
                    instructionText = "Identify the sight word!",
                    onReplayAudio = viewModel::replayAudio,
                )

                QuestionDisplay {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "Find the word:",
                            style = MaterialTheme.typography.titleMedium,
                            color = AdventureColors.InkMuted,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = Color(0xFFFFF8DB),
                            border = BorderStroke(3.dp, AdventureColors.SunGold),
                        ) {
                            Text(
                                text = question.targetWord,
                                fontSize = 42.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = AdventureColors.InkDark,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 28.dp, vertical = 10.dp),
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Chunky3DButton(
                            text = "Hear Word Again",
                            icon = Icons.AutoMirrored.Rounded.VolumeUp,
                            containerColor = AdventureColors.OceanBlue,
                            shadowColor = AdventureColors.OceanBlueShadow,
                            onClick = viewModel::replayAudio,
                            height = 56.dp,
                            modifier = Modifier.fillMaxWidth(0.78f),
                        )
                    }
                }

                // Selectable Sight Word Option Cards
                val cardAccents = listOf(
                    AdventureColors.BerryCoral,
                    AdventureColors.GrapePurple,
                    AdventureColors.Tangerine,
                )

                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    question.options.forEachIndexed { index, optionWord ->
                        val isSelected = selectedWord == optionWord
                        val isCorrectTarget = state.isAwaitingNext && optionWord == question.targetWord
                        val bgColor = when {
                            isCorrectTarget -> Color(0xFFDDFCE0)
                            isSelected && !isCorrectTarget -> Color(0xFFFFE5E2)
                            else -> AdventureColors.CreamCard
                        }
                        val borderColor = when {
                            isCorrectTarget -> AdventureColors.LeafGreen
                            isSelected -> AdventureColors.BerryCoral
                            else -> cardAccents[index % cardAccents.size]
                        }

                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = bgColor,
                            border = BorderStroke(3.5.dp, borderColor),
                            shadowElevation = 5.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(74.dp)
                                .clickable(
                                    enabled = !state.isAwaitingNext,
                                    onClick = { viewModel.onWordCardSelected(optionWord) },
                                ),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = optionWord,
                                    fontSize = 32.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = AdventureColors.InkDark,
                                )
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

                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }
}
