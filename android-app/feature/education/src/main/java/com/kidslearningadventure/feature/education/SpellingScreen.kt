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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lightbulb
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
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kidslearningadventure.core.audio.AdventureAudioController
import com.kidslearningadventure.core.ui.components.AdventureSkyBackground
import com.kidslearningadventure.core.ui.components.AdventureTopBar
import com.kidslearningadventure.core.ui.education.AlphabetKeyboard
import com.kidslearningadventure.core.ui.education.AnswerFeedback
import com.kidslearningadventure.core.ui.education.EducationalProgressIndicator
import com.kidslearningadventure.core.ui.education.QuestionDisplay
import com.kidslearningadventure.core.ui.education.ScoreDisplay
import com.kidslearningadventure.core.ui.education.VoiceInstruction
import com.kidslearningadventure.core.ui.theme.AdventureColors
import com.kidslearningadventure.domain.education.EducationalSessionEngine
import com.kidslearningadventure.domain.generator.SpellingQuestion
import com.kidslearningadventure.domain.generator.SpellingQuestionGenerator
import com.kidslearningadventure.domain.model.LevelEvaluationResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject

data class SpellingInputState(
    val letters: List<Char?> = emptyList(),
    val activeSlotIndex: Int = 0,
    val showHint: Boolean = false,
) {
    val isComplete: Boolean get() = letters.isNotEmpty() && letters.all { it != null }
    val currentWord: String get() = letters.mapNotNull { it }.joinToString("")
}

@HiltViewModel
class SpellingViewModel @Inject constructor(
    private val generator: SpellingQuestionGenerator,
    sessionEngine: EducationalSessionEngine,
    audioController: AdventureAudioController,
) : BaseEducationalViewModel<SpellingQuestion>(
    levelNumber = 8,
    sessionEngine = sessionEngine,
    audioController = audioController,
) {
    private val _inputState = MutableStateFlow(SpellingInputState())
    val inputState: StateFlow<SpellingInputState> = _inputState.asStateFlow()

    init {
        startOrRestartSession()
    }

    override fun buildCandidatePool(): List<SpellingQuestion> =
        generator.generateCandidatePool()

    override fun onQuestionChanged(question: SpellingQuestion) {
        _inputState.value = SpellingInputState(
            letters = List(question.word.length) { null },
            activeSlotIndex = 0,
            showHint = false,
        )
    }

    /**
     * Allows the child to tap any letter box to correct that individual letter directly.
     */
    fun onSlotTapped(index: Int) {
        if (sessionState.value?.isAwaitingNext == true) return
        val current = _inputState.value
        if (index !in current.letters.indices) return
        audioController.playTapSound()
        _inputState.update { state ->
            state.copy(activeSlotIndex = index)
        }
    }

    fun onLetterPressed(letter: Char) {
        if (sessionState.value?.isAwaitingNext == true) return
        audioController.playTapSound()
        _inputState.update { state ->
            if (state.letters.isEmpty()) return@update state
            val mutable = state.letters.toMutableList()
            val targetIdx = state.activeSlotIndex.coerceIn(0, mutable.lastIndex)
            mutable[targetIdx] = letter

            // Move cursor to next empty slot, or next index if all filled
            val nextEmpty = mutable.indexOfFirst { it == null }
            val nextIdx = when {
                nextEmpty != -1 -> nextEmpty
                targetIdx < mutable.lastIndex -> targetIdx + 1
                else -> mutable.lastIndex
            }
            state.copy(letters = mutable, activeSlotIndex = nextIdx)
        }
    }

    fun onBackspace() {
        if (sessionState.value?.isAwaitingNext == true) return
        audioController.playTapSound()
        _inputState.update { state ->
            if (state.letters.isEmpty()) return@update state
            val mutable = state.letters.toMutableList()
            val idx = state.activeSlotIndex.coerceIn(0, mutable.lastIndex)
            if (mutable[idx] != null) {
                mutable[idx] = null
                state.copy(letters = mutable, activeSlotIndex = idx)
            } else {
                val prevFilled = (idx - 1 downTo 0).firstOrNull { mutable[it] != null }
                if (prevFilled != null) {
                    mutable[prevFilled] = null
                    state.copy(letters = mutable, activeSlotIndex = prevFilled)
                } else {
                    state
                }
            }
        }
    }

    fun onClear() {
        if (sessionState.value?.isAwaitingNext == true) return
        audioController.playTapSound()
        _inputState.update { state ->
            state.copy(
                letters = List(state.letters.size) { null },
                activeSlotIndex = 0,
            )
        }
    }

    fun toggleHint() {
        audioController.playTapSound()
        _inputState.update { it.copy(showHint = !it.showHint) }
    }

    fun onSubmit() {
        val question = sessionState.value?.currentQuestion ?: return
        val input = _inputState.value
        if (!input.isComplete) return
        val spelled = input.currentWord
        submitEvaluatedAnswer(
            userAnswerDisplay = spelled,
            isCorrect = spelled.equals(question.word, ignoreCase = true),
        )
    }
}

@Composable
fun SpellingScreen(
    onBack: () -> Unit,
    onCompleted: (LevelEvaluationResult) -> Unit,
    viewModel: SpellingViewModel = hiltViewModel(),
) {
    val session by viewModel.sessionState.collectAsStateWithLifecycle()
    val inputState by viewModel.inputState.collectAsStateWithLifecycle()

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
                    title = "Picture Spelling",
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
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                EducationalProgressIndicator(
                    currentQuestionNumber = state.currentIndex + 1,
                    totalQuestions = state.totalQuestions,
                )

                VoiceInstruction(
                    instructionText = question.friendlyClue,
                    onReplayAudio = viewModel::replayAudio,
                )

                QuestionDisplay {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        SpellingWordIllustration(
                            artworkKey = question.artworkKey,
                            size = 120.dp,
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // Optional Spelling Reference Hint toggle
                        Surface(
                            onClick = viewModel::toggleHint,
                            shape = RoundedCornerShape(14.dp),
                            color = AdventureColors.SunGold.copy(alpha = 0.24f),
                            border = BorderStroke(1.5.dp, AdventureColors.SunGold),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lightbulb,
                                    contentDescription = "Spelling hint",
                                    tint = AdventureColors.SunGoldShadow,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (inputState.showHint) {
                                        "Hint: ${question.word}"
                                    } else {
                                        "Show Spelling Hint"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = AdventureColors.InkDark,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Tappable individual letter boxes
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            inputState.letters.forEachIndexed { index, letter ->
                                val isActive = index == inputState.activeSlotIndex && !state.isAwaitingNext
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = when {
                                        isActive -> Color(0xFFFFF8DB)
                                        letter != null -> AdventureColors.SoftSurface
                                        else -> Color.White
                                    },
                                    border = BorderStroke(
                                        width = if (isActive) 3.dp else 2.dp,
                                        color = if (isActive) AdventureColors.SunGold else AdventureColors.GrapePurple,
                                    ),
                                    shadowElevation = if (isActive) 5.dp else 2.dp,
                                    modifier = Modifier
                                        .size(width = 54.dp, height = 62.dp)
                                        .clickable(
                                            enabled = !state.isAwaitingNext,
                                            onClick = { viewModel.onSlotTapped(index) },
                                        ),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = letter?.toString() ?: "_",
                                            style = MaterialTheme.typography.headlineLarge,
                                            color = if (letter != null) {
                                                AdventureColors.InkDark
                                            } else {
                                                AdventureColors.LockedGrayShadow
                                            },
                                            fontWeight = FontWeight.ExtraBold,
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = "Tap any letter box to fix a letter",
                            style = MaterialTheme.typography.bodyMedium,
                            color = AdventureColors.InkMuted,
                            textAlign = TextAlign.Center,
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

                AlphabetKeyboard(
                    onLetterPress = viewModel::onLetterPressed,
                    onBackspace = viewModel::onBackspace,
                    onClear = viewModel::onClear,
                    onSubmit = viewModel::onSubmit,
                    submitEnabled = inputState.isComplete,
                    enabled = !state.isAwaitingNext,
                )

                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }
}
