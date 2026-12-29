package com.kidslearningadventure.feature.education

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Check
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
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
import com.kidslearningadventure.domain.education.EducationalSessionState
import com.kidslearningadventure.domain.education.QuestionPoolSelector
import com.kidslearningadventure.domain.generator.NumberSequenceGenerator
import com.kidslearningadventure.domain.generator.NumberSequenceQuestion
import com.kidslearningadventure.domain.model.LevelEvaluationResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SequenceCirclePalette(
    val fill: Color,
    val shadow: Color,
    val text: Color,
)

private val DefaultSequencePalettes = listOf(
    SequenceCirclePalette(
        fill = AdventureColors.OceanBlue,
        shadow = AdventureColors.OceanBlueShadow,
        text = Color.White,
    ),
    SequenceCirclePalette(
        fill = AdventureColors.LeafGreen,
        shadow = AdventureColors.LeafGreenShadow,
        text = Color.White,
    ),
    SequenceCirclePalette(
        fill = AdventureColors.SunGold,
        shadow = AdventureColors.SunGoldShadow,
        text = AdventureColors.InkDark,
    ),
    SequenceCirclePalette(
        fill = AdventureColors.Tangerine,
        shadow = AdventureColors.TangerineShadow,
        text = Color.White,
    ),
    SequenceCirclePalette(
        fill = AdventureColors.GrapePurple,
        shadow = AdventureColors.GrapePurpleShadow,
        text = Color.White,
    ),
    SequenceCirclePalette(
        fill = Color(0xFFEC407A),
        shadow = Color(0xFFC2185B),
        text = Color.White,
    ),
)

@HiltViewModel
class NumberSequenceViewModel @Inject constructor(
    private val generator: NumberSequenceGenerator,
    private val poolSelector: QuestionPoolSelector,
    private val sessionEngine: EducationalSessionEngine,
    private val audioController: AdventureAudioController,
) : ViewModel() {

    private val _sessionState = MutableStateFlow<EducationalSessionState<NumberSequenceQuestion>?>(null)
    val sessionState: StateFlow<EducationalSessionState<NumberSequenceQuestion>?> = _sessionState.asStateFlow()

    private val _enteredByIndex = MutableStateFlow<Map<Int, String>>(emptyMap())
    val enteredByIndex: StateFlow<Map<Int, String>> = _enteredByIndex.asStateFlow()

    private val _selectedMissingIndex = MutableStateFlow<Int?>(null)
    val selectedMissingIndex: StateFlow<Int?> = _selectedMissingIndex.asStateFlow()

    private val _completionEvents = MutableSharedFlow<LevelEvaluationResult>(extraBufferCapacity = 2)
    val completionEvents: SharedFlow<LevelEvaluationResult> = _completionEvents.asSharedFlow()

    private var sessionStartMillis: Long = 0L
    private var attemptCounter: Int = 0

    init {
        startOrRestartSession()
    }

    fun startOrRestartSession() {
        viewModelScope.launch {
            attemptCounter++
            sessionStartMillis = System.currentTimeMillis()
            val recentKeys = sessionEngine.getRecentQuestionKeys(
                levelNumber = LEVEL_NUMBER,
                limit = 220,
            )
            val orderedQuestions = generator.selectProgressiveSessionQuestions(
                poolSelector = poolSelector,
                recentQuestionKeys = recentKeys,
                totalCount = NumberSequenceGenerator.DEFAULT_QUESTION_COUNT,
            )
            val state = sessionEngine.startOrderedSession(
                levelNumber = LEVEL_NUMBER,
                orderedQuestions = orderedQuestions,
                attemptNumber = attemptCounter,
            )
            _sessionState.value = state
            state.currentQuestion?.let { question ->
                resetInputsForQuestion(question)
                audioController.speak(question.spokenPrompt)
            }
        }
    }

    private fun resetInputsForQuestion(question: NumberSequenceQuestion) {
        _enteredByIndex.value = emptyMap()
        _selectedMissingIndex.value = question.missingIndices.firstOrNull()
    }

    fun onMissingCircleSelected(index: Int) {
        val state = _sessionState.value ?: return
        if (state.isAwaitingNext || state.isFinished) return
        val question = state.currentQuestion ?: return
        if (index !in question.missingIndices) return
        audioController.playTapSound()
        _selectedMissingIndex.value = index
    }

    fun onDigitPressed(digit: Int) {
        val state = _sessionState.value ?: return
        if (state.isAwaitingNext || state.isFinished) return
        val question = state.currentQuestion ?: return
        val targetIndex = _selectedMissingIndex.value ?: question.missingIndices.firstOrNull() ?: return

        val currentText = _enteredByIndex.value[targetIndex].orEmpty()
        if (currentText.length >= 3) return

        val nextText = if (currentText == "0") digit.toString() else currentText + digit.toString()
        val parsed = nextText.toIntOrNull()
        if (parsed != null && parsed > NumberSequenceGenerator.MAX_VALUE) {
            return
        }

        audioController.playTapSound()
        _enteredByIndex.value = _enteredByIndex.value + (targetIndex to nextText)
    }

    fun onBackspace() {
        val state = _sessionState.value ?: return
        if (state.isAwaitingNext || state.isFinished) return
        val targetIndex = _selectedMissingIndex.value ?: return
        val currentText = _enteredByIndex.value[targetIndex].orEmpty()
        if (currentText.isEmpty()) return

        audioController.playTapSound()
        val updated = currentText.dropLast(1)
        _enteredByIndex.value = if (updated.isEmpty()) {
            _enteredByIndex.value - targetIndex
        } else {
            _enteredByIndex.value + (targetIndex to updated)
        }
    }

    fun onClear() {
        val state = _sessionState.value ?: return
        if (state.isAwaitingNext || state.isFinished) return
        val targetIndex = _selectedMissingIndex.value ?: return

        audioController.playTapSound()
        _enteredByIndex.value = _enteredByIndex.value - targetIndex
    }

    fun onSubmit() {
        val current = _sessionState.value ?: return
        if (current.isAwaitingNext || current.isFinished) return
        val question = current.currentQuestion ?: return

        val answers = _enteredByIndex.value
        val allFilled = question.missingIndices.all { idx -> answers[idx]?.toIntOrNull() != null }
        if (!allFilled) return

        val allCorrect = question.missingIndices.all { idx ->
            answers[idx]?.toIntOrNull() == question.expectedValues[idx]
        }
        val userAnswerDisplay = question.missingIndices.joinToString(" and ") { idx ->
            answers[idx].orEmpty()
        }

        val updated = sessionEngine.submitAnswer(
            state = current,
            userAnswerDisplay = userAnswerDisplay,
            isCorrect = allCorrect,
        )
        val enrichedFeedback = updated.latestFeedback?.let { feedback ->
            if (allCorrect) {
                val praise = if (question.missingIndices.size == 1) {
                    "Excellent! You found the missing number!"
                } else {
                    "Excellent! You found both missing numbers!"
                }
                feedback.copy(
                    headline = praise,
                    detailMessage = "Sequence: ${question.fullSequence.joinToString(" → ")}",
                )
            } else {
                feedback.copy(
                    headline = "Good try! Let's keep going!",
                    detailMessage = "${question.hintMessage} Answer: ${question.correctAnswerDisplay}.",
                )
            }
        }
        _sessionState.value = updated.copy(latestFeedback = enrichedFeedback)

        if (allCorrect) {
            audioController.playCorrectSound()
            val praiseSpeech = if (question.missingIndices.size == 1) {
                "Excellent! You found the missing number! ${question.completedSpokenText}."
            } else {
                "Excellent! You found all the missing numbers! ${question.completedSpokenText}."
            }
            audioController.speak(praiseSpeech)
        } else {
            audioController.playIncorrectSound()
            audioController.speak("${question.hintMessage} The answer is ${question.correctAnswerDisplay}.")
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
                    resetInputsForQuestion(nextQuestion)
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

    companion object {
        const val LEVEL_NUMBER = 12
    }
}

@Composable
fun NumberSequenceScreen(
    onBack: () -> Unit,
    onCompleted: (LevelEvaluationResult) -> Unit,
    viewModel: NumberSequenceViewModel = hiltViewModel(),
) {
    val session by viewModel.sessionState.collectAsStateWithLifecycle()
    val enteredByIndex by viewModel.enteredByIndex.collectAsStateWithLifecycle()
    val selectedMissingIndex by viewModel.selectedMissingIndex.collectAsStateWithLifecycle()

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

        val allBlanksFilled = question.missingIndices.all { idx ->
            enteredByIndex[idx]?.toIntOrNull() != null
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
                    title = "Number Sequence",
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
                    .padding(horizontal = 16.dp, vertical = 8.dp),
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
                    // Pattern badge showing +5 or +10 clearly
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val badgeColor = if (question.step == NumberSequenceGenerator.STEP_FIVE) {
                            AdventureColors.GrapePurple
                        } else {
                            AdventureColors.OceanBlue
                        }
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = badgeColor.copy(alpha = 0.14f),
                            border = BorderStroke(2.dp, badgeColor),
                        ) {
                            Text(
                                text = "Pattern: +${question.step}",
                                style = MaterialTheme.typography.titleMedium,
                                color = badgeColor,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    NumberSequenceRow(
                        question = question,
                        enteredByIndex = enteredByIndex,
                        selectedMissingIndex = selectedMissingIndex,
                        isSubmitted = state.isAwaitingNext,
                        onMissingCircleClick = viewModel::onMissingCircleSelected,
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    val helperText = when {
                        state.isAwaitingNext -> "Complete sequence: ${question.fullSequence.joinToString(" → ")}"
                        question.missingIndices.size > 1 -> "Tap a yellow ? circle to type its number!"
                        else -> "Tap the yellow ? circle and enter the number."
                    }
                    Text(
                        text = helperText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = AdventureColors.InkMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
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

                // Large on-screen numeric keypad appears when an empty circle is selected
                AnimatedVisibility(
                    visible = selectedMissingIndex != null && !state.isAwaitingNext,
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    NumberKeyboard(
                        onDigitPress = viewModel::onDigitPressed,
                        onBackspace = viewModel::onBackspace,
                        onClear = viewModel::onClear,
                        onSubmit = viewModel::onSubmit,
                        submitEnabled = allBlanksFilled,
                        enabled = !state.isAwaitingNext,
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }
}

/**
 * Reusable horizontal row of colourful circular number nodes connected by directional arrows.
 * Responsive across phone and tablet widths with smooth horizontal scrolling only if needed.
 */
@Composable
fun NumberSequenceRow(
    question: NumberSequenceQuestion,
    enteredByIndex: Map<Int, String>,
    selectedMissingIndex: Int?,
    isSubmitted: Boolean,
    onMissingCircleClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val count = question.displaySequence.size.coerceAtLeast(1)

    BoxWithConstraints(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        val arrowCount = (count - 1).coerceAtLeast(0)
        val availableWidth = maxWidth
        val arrowWidth = 18.dp
        val spacing = 2.dp
        val computedCircleSize = (availableWidth - (arrowWidth * arrowCount) - (spacing * (arrowCount * 2))) / count
        val circleSize = computedCircleSize.coerceIn(48.dp, 68.dp)
        val needsScroll = (circleSize * count + arrowWidth * arrowCount + spacing * (arrowCount * 2)) > availableWidth

        val rowModifier = if (needsScroll) {
            Modifier.horizontalScroll(rememberScrollState())
        } else {
            Modifier.fillMaxWidth()
        }

        Row(
            modifier = rowModifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            question.displaySequence.forEachIndexed { index, fixedValue ->
                val isMissing = index in question.missingIndices
                val palette = DefaultSequencePalettes[index % DefaultSequencePalettes.size]
                val expectedValue = question.expectedValues[index]
                val typedValue = enteredByIndex[index].orEmpty()
                val isCorrectBlank = isSubmitted && isMissing && typedValue.toIntOrNull() == expectedValue
                val isWrongBlank = isSubmitted && isMissing && typedValue.toIntOrNull() != expectedValue

                val displayLabel = when {
                    !isMissing -> fixedValue.toString()
                    isSubmitted && expectedValue != null -> expectedValue.toString()
                    typedValue.isNotEmpty() -> typedValue
                    else -> "?"
                }

                SequenceNumberCircle(
                    label = displayLabel,
                    palette = palette,
                    circleSize = circleSize,
                    isMissing = isMissing,
                    isSelected = !isSubmitted && isMissing && selectedMissingIndex == index,
                    isCorrectReveal = isCorrectBlank,
                    isWrongReveal = isWrongBlank,
                    stepHint = question.step,
                    onClick = if (isMissing && !isSubmitted) {
                        { onMissingCircleClick(index) }
                    } else {
                        null
                    },
                )

                if (index < question.displaySequence.lastIndex) {
                    Spacer(modifier = Modifier.width(spacing))
                    SequenceArrowConnector(
                        width = arrowWidth,
                        tint = AdventureColors.OceanBlueShadow,
                    )
                    Spacer(modifier = Modifier.width(spacing))
                }
            }
        }
    }
}

/**
 * Reusable colourful circular number component supporting populated numbers,
 * selectable empty "?" circles, and animated correct/incorrect reveal states.
 */
@Composable
fun SequenceNumberCircle(
    label: String,
    palette: SequenceCirclePalette,
    circleSize: Dp,
    isMissing: Boolean,
    isSelected: Boolean,
    isCorrectReveal: Boolean,
    isWrongReveal: Boolean,
    stepHint: Int,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "missing_circle_pulse")
    val selectedPulse by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (isSelected) 1.07f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "selected_pulse",
    )

    val revealScale by animateFloatAsState(
        targetValue = if (isCorrectReveal) 1.10f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "reveal_scale",
    )

    val fillColor = when {
        isCorrectReveal -> AdventureColors.LeafGreen
        isWrongReveal -> AdventureColors.Tangerine
        isMissing && isSelected -> Color(0xFFFFF8DC)
        isMissing -> AdventureColors.CreamCard
        else -> palette.fill
    }

    val borderColor = when {
        isCorrectReveal -> AdventureColors.LeafGreenShadow
        isWrongReveal -> AdventureColors.TangerineShadow
        isMissing && isSelected -> AdventureColors.SunGoldShadow
        isMissing -> AdventureColors.SunGold
        else -> palette.shadow
    }

    val textColor = when {
        isCorrectReveal || isWrongReveal -> Color.White
        isMissing -> AdventureColors.InkDark
        else -> palette.text
    }

    val fontSize = when {
        circleSize >= 60.dp && label.length <= 2 -> 24.sp
        circleSize >= 60.dp -> 20.sp
        label.length >= 3 -> 16.sp
        else -> 20.sp
    }

    Box(
        modifier = modifier
            .size(circleSize)
            .scale(if (isCorrectReveal) revealScale else selectedPulse),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = CircleShape,
            color = fillColor,
            border = BorderStroke(
                width = if (isSelected || isCorrectReveal) 4.dp else 3.dp,
                color = borderColor,
            ),
            shadowElevation = if (isSelected || isCorrectReveal) 7.dp else 3.dp,
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (onClick != null) {
                        Modifier.clickable(onClick = onClick)
                    } else {
                        Modifier
                    },
                ),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = label,
                    fontSize = fontSize,
                    color = textColor,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                )
            }
        }

        if (isCorrectReveal) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .align(Alignment.BottomEnd)
                    .clip(CircleShape)
                    .background(Color.White),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Correct +$stepHint",
                    tint = AdventureColors.LeafGreenShadow,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}

/**
 * Reusable directional arrow connector between sequence circles.
 */
@Composable
fun SequenceArrowConnector(
    width: Dp = 18.dp,
    tint: Color = AdventureColors.OceanBlueShadow,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.width(width),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(width),
        )
    }
}
