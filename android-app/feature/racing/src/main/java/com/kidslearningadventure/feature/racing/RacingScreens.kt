package com.kidslearningadventure.feature.racing

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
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
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

abstract class BaseRacingViewModel(
    val mode: RacingMode,
    private val levelManager: LevelManager,
    private val audioController: AdventureAudioController,
) : ViewModel() {

    val simulation = RacingSimulation(mode = mode)

    private val _hudState = MutableStateFlow(simulation.snapshot())
    val hudState: StateFlow<RacingSimulation.Snapshot> = _hudState.asStateFlow()

    private val _completionEvents = MutableSharedFlow<LevelEvaluationResult>(extraBufferCapacity = 2)
    val completionEvents: SharedFlow<LevelEvaluationResult> = _completionEvents.asSharedFlow()

    private var hasSubmittedResult = false

    init {
        audioController.speak(mode.voiceIntro)
    }

    fun setSteerDirection(direction: Int) {
        simulation.setSteerDirection(direction)
    }

    fun onBoostCollected() {
        audioController.playCorrectSound()
    }

    fun onObstacleBumped() {
        audioController.playIncorrectSound()
    }

    fun onSimulationTick(snapshot: RacingSimulation.Snapshot) {
        _hudState.value = snapshot
        if (snapshot.isFinished && !hasSubmittedResult) {
            hasSubmittedResult = true
            val finalRank = snapshot.finishPosition ?: snapshot.positionRank
            viewModelScope.launch {
                val evaluation = levelManager.submitAttempt(
                    LevelAttemptSubmission(
                        levelNumber = mode.levelNumber,
                        score = finalRank,
                        maxScore = 3,
                        durationSeconds = snapshot.elapsedSeconds,
                        finishPosition = finalRank,
                    ),
                )
                _completionEvents.emit(evaluation)
            }
        }
    }

    fun restartRace() {
        hasSubmittedResult = false
        simulation.reset()
        _hudState.value = simulation.snapshot()
    }

    override fun onCleared() {
        audioController.stopSpeech()
        super.onCleared()
    }
}

@HiltViewModel
class CarRacingViewModel @Inject constructor(
    levelManager: LevelManager,
    audioController: AdventureAudioController,
) : BaseRacingViewModel(RacingMode.CAR, levelManager, audioController)

@HiltViewModel
class BikeRacingViewModel @Inject constructor(
    levelManager: LevelManager,
    audioController: AdventureAudioController,
) : BaseRacingViewModel(RacingMode.BIKE, levelManager, audioController)

@Composable
fun CarRacingScreen(
    onBack: () -> Unit,
    onCompleted: (LevelEvaluationResult) -> Unit,
    viewModel: CarRacingViewModel = hiltViewModel(),
) {
    RacingGameScreen(
        onBack = onBack,
        onCompleted = onCompleted,
        viewModel = viewModel,
    )
}

@Composable
fun BikeRacingScreen(
    onBack: () -> Unit,
    onCompleted: (LevelEvaluationResult) -> Unit,
    viewModel: BikeRacingViewModel = hiltViewModel(),
) {
    RacingGameScreen(
        onBack = onBack,
        onCompleted = onCompleted,
        viewModel = viewModel,
    )
}

@Composable
private fun RacingGameScreen(
    onBack: () -> Unit,
    onCompleted: (LevelEvaluationResult) -> Unit,
    viewModel: BaseRacingViewModel,
) {
    val hud by viewModel.hudState.collectAsStateWithLifecycle()
    var isPaused by remember { mutableStateOf(false) }

    val renderer = remember(viewModel) {
        RacingRenderer(
            simulation = viewModel.simulation,
            onBoostCollected = viewModel::onBoostCollected,
            onObstacleBumped = viewModel::onObstacleBumped,
            onStateTick = viewModel::onSimulationTick,
        )
    }

    LaunchedEffect(Unit) {
        viewModel.completionEvents.collect(onCompleted)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        GameSurfaceHost(
            renderer = renderer,
            isPaused = isPaused || hud.isFinished,
            modifier = Modifier.fillMaxSize(),
        )

        // Top HUD: Back, Position Badge, Progress Bar, Pause
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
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
                    border = BorderStroke(
                        2.5.dp,
                        if (hud.positionRank <= 3) AdventureColors.LeafGreen else AdventureColors.Tangerine,
                    ),
                    shadowElevation = 4.dp,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = "Race Position",
                            tint = AdventureColors.StarYellow,
                            modifier = Modifier.size(24.dp),
                        )
                        Text(
                            text = "${ordinalRank(hud.positionRank)} / ${hud.totalRacers}",
                            style = MaterialTheme.typography.titleLarge,
                            color = AdventureColors.InkDark,
                            fontWeight = FontWeight.ExtraBold,
                        )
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

            // Race progress bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(12.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.White.copy(alpha = 0.85f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(hud.progressFraction.coerceIn(0.04f, 1f))
                        .height(12.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (hud.isBoosted) AdventureColors.SunGold else AdventureColors.LeafGreen),
                )
            }
        }

        // Large Left / Right Steering Controls at Bottom
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            SteerHoldButton(
                label = "LEFT",
                icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                onHoldChanged = { holding -> viewModel.setSteerDirection(if (holding) -1 else 0) },
                modifier = Modifier.weight(1f),
            )

            SteerHoldButton(
                label = "RIGHT",
                icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                onHoldChanged = { holding -> viewModel.setSteerDirection(if (holding) 1 else 0) },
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
                        text = "${viewModel.mode.title} Paused",
                        style = MaterialTheme.typography.headlineMedium,
                        color = AdventureColors.InkDark,
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Chunky3DButton(
                        text = "Resume Race",
                        icon = Icons.Rounded.PlayArrow,
                        containerColor = AdventureColors.LeafGreen,
                        shadowColor = AdventureColors.LeafGreenShadow,
                        onClick = { isPaused = false },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Chunky3DButton(
                        text = "Restart Race",
                        icon = Icons.Rounded.Replay,
                        containerColor = AdventureColors.Tangerine,
                        shadowColor = AdventureColors.TangerineShadow,
                        onClick = {
                            renderer.clearEffects()
                            viewModel.restartRace()
                            isPaused = false
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun SteerHoldButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onHoldChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = AdventureColors.OceanBlue,
        border = BorderStroke(3.dp, AdventureColors.OceanBlueShadow),
        shadowElevation = 6.dp,
        modifier = modifier
            .height(74.dp)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        onHoldChanged(true)
                        try {
                            tryAwaitRelease()
                        } finally {
                            onHoldChanged(false)
                        }
                    },
                )
            },
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(38.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                fontWeight = FontWeight.ExtraBold,
            )
        }
    }
}

private fun ordinalRank(rank: Int): String = when (rank) {
    1 -> "1st"
    2 -> "2nd"
    3 -> "3rd"
    else -> "${rank}th"
}
