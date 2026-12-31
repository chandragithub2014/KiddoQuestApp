package com.kidslearningadventure.feature.puzzle

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.kidslearningadventure.core.audio.AdventureAudioController
import com.kidslearningadventure.core.game.GameSurfaceHost
import com.kidslearningadventure.core.ui.components.Chunky3DButton
import com.kidslearningadventure.core.ui.components.KidCard
import com.kidslearningadventure.core.ui.theme.AdventureColors
import com.kidslearningadventure.domain.model.LevelAttemptSubmission
import com.kidslearningadventure.domain.model.LevelEvaluationResult
import com.kidslearningadventure.domain.progression.LevelManager
import com.kidslearningadventure.domain.repository.AdventureRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ColorBlockViewModel @Inject constructor(
    private val adventureRepository: AdventureRepository,
    private val levelManager: LevelManager,
    private val audioController: AdventureAudioController,
) : ViewModel() {

    val simulation = ColorBlockSimulation(targetScore = 500)

    private val _hudState = MutableStateFlow(simulation.snapshot())
    val hudState: StateFlow<ColorBlockSimulation.Snapshot> = _hudState.asStateFlow()

    private val _completionEvents = MutableSharedFlow<LevelEvaluationResult>(extraBufferCapacity = 2)
    val completionEvents: SharedFlow<LevelEvaluationResult> = _completionEvents.asSharedFlow()

    private var hasSubmittedResult = false

    init {
        viewModelScope.launch {
            adventureRepository.ensureInitialized()
            val config = adventureRepository.getLevel(3)
            if (config != null && config.targetScore > 0) {
                simulation.configureTargetScore(config.targetScore)
                _hudState.value = simulation.snapshot()
            }
            audioController.speak(
                "Match four blocks of the same color in a row or column to reach ${simulation.targetScore} points!",
            )
        }
    }

    fun moveLeft() {
        if (simulation.moveLeft()) {
            audioController.playTapSound()
        }
    }

    fun moveRight() {
        if (simulation.moveRight()) {
            audioController.playTapSound()
        }
    }

    fun dropBlock(onResult: (ColorBlockSimulation.StepResult) -> Unit) {
        val result = simulation.hardDrop()
        onResult(result)
    }

    fun onBlockLanded() {
        audioController.playTapSound()
    }

    fun onBlocksMatched() {
        audioController.playCorrectSound()
    }

    fun onSimulationTick(snapshot: ColorBlockSimulation.Snapshot) {
        _hudState.value = snapshot
        if (snapshot.isFinished && !hasSubmittedResult) {
            hasSubmittedResult = true
            viewModelScope.launch {
                val evaluation = levelManager.submitAttempt(
                    LevelAttemptSubmission(
                        levelNumber = 3,
                        score = snapshot.score,
                        maxScore = snapshot.targetScore,
                        durationSeconds = snapshot.elapsedSeconds,
                    ),
                )
                _completionEvents.emit(evaluation)
            }
        }
    }

    fun restartGame() {
        hasSubmittedResult = false
        simulation.reset()
        _hudState.value = simulation.snapshot()
    }

    override fun onCleared() {
        audioController.stopSpeech()
        super.onCleared()
    }
}

@Composable
fun ColorBlockMatchingScreen(
    onBack: () -> Unit,
    onCompleted: (LevelEvaluationResult) -> Unit,
    viewModel: ColorBlockViewModel = hiltViewModel(),
) {
    val hud by viewModel.hudState.collectAsStateWithLifecycle()
    var isPaused by rememberSaveable { mutableStateOf(false) }

    val renderer = remember(viewModel) {
        ColorBlockRenderer(
            simulation = viewModel.simulation,
            onBlockLanded = viewModel::onBlockLanded,
            onBlocksMatched = viewModel::onBlocksMatched,
            onStateTick = viewModel::onSimulationTick,
        )
    }

    LaunchedEffect(Unit) {
        viewModel.completionEvents.collect(onCompleted)
    }

    val nextSwatchColors = listOf(
        AdventureColors.BerryCoral,
        AdventureColors.OceanBlue,
        AdventureColors.SunGold,
        AdventureColors.LeafGreen,
    )

    Box(modifier = Modifier.fillMaxSize()) {
        GameSurfaceHost(
            renderer = renderer,
            isPaused = isPaused || hud.isFinished,
            modifier = Modifier.fillMaxSize(),
        )

        // Top HUD
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                onClick = onBack,
                shape = CircleShape,
                color = AdventureColors.CreamCard,
                border = BorderStroke(2.dp, AdventureColors.CardBorder),
                shadowElevation = 4.dp,
                modifier = Modifier.size(48.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = AdventureColors.InkDark,
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = AdventureColors.CreamCard,
                border = BorderStroke(2.5.dp, AdventureColors.GrapePurple),
                shadowElevation = 4.dp,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = "Score",
                        tint = AdventureColors.StarYellow,
                        modifier = Modifier.size(22.dp),
                    )
                    Text(
                        text = "${hud.score} / ${hud.targetScore}",
                        style = MaterialTheme.typography.titleLarge,
                        color = AdventureColors.InkDark,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Next block color indicator
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = AdventureColors.CreamCard,
                    border = BorderStroke(2.dp, AdventureColors.CardBorder),
                    shadowElevation = 3.dp,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "Next",
                            style = MaterialTheme.typography.bodyMedium,
                            color = AdventureColors.InkMuted,
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = nextSwatchColors[hud.nextColorIndex % nextSwatchColors.size],
                            modifier = Modifier.size(22.dp),
                        ) {}
                    }
                }

                Surface(
                    onClick = { isPaused = !isPaused },
                    shape = CircleShape,
                    color = AdventureColors.CreamCard,
                    border = BorderStroke(2.dp, AdventureColors.CardBorder),
                    shadowElevation = 4.dp,
                    modifier = Modifier.size(48.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                            contentDescription = "Pause",
                            tint = AdventureColors.InkDark,
                        )
                    }
                }
            }
        }

        // Bottom kid-friendly Left / DROP / Right controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Chunky3DButton(
                text = "Left",
                icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                containerColor = AdventureColors.OceanBlue,
                shadowColor = AdventureColors.OceanBlueShadow,
                onClick = viewModel::moveLeft,
                height = 64.dp,
                modifier = Modifier.weight(1f),
            )

            Chunky3DButton(
                text = "Drop",
                icon = Icons.Rounded.ArrowDownward,
                containerColor = AdventureColors.LeafGreen,
                shadowColor = AdventureColors.LeafGreenShadow,
                onClick = { viewModel.dropBlock(renderer::handleStepResult) },
                height = 64.dp,
                modifier = Modifier.weight(1f),
            )

            Chunky3DButton(
                text = "Right",
                icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                containerColor = AdventureColors.OceanBlue,
                shadowColor = AdventureColors.OceanBlueShadow,
                onClick = viewModel::moveRight,
                height = 64.dp,
                modifier = Modifier.weight(1f),
            )
        }

        // Pause Overlay
        if (isPaused) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                KidCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Game Paused",
                        style = MaterialTheme.typography.headlineMedium,
                        color = AdventureColors.InkDark,
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Chunky3DButton(
                        text = "Resume",
                        icon = Icons.Rounded.PlayArrow,
                        containerColor = AdventureColors.LeafGreen,
                        shadowColor = AdventureColors.LeafGreenShadow,
                        onClick = { isPaused = false },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Chunky3DButton(
                        text = "Restart",
                        icon = Icons.Rounded.Replay,
                        containerColor = AdventureColors.Tangerine,
                        shadowColor = AdventureColors.TangerineShadow,
                        onClick = {
                            renderer.clearEffects()
                            viewModel.restartGame()
                            isPaused = false
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}
