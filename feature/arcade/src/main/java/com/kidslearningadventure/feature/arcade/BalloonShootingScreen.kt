package com.kidslearningadventure.feature.arcade

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Timer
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

@HiltViewModel
class BalloonShootingViewModel @Inject constructor(
    private val levelManager: LevelManager,
    private val audioController: AdventureAudioController,
) : ViewModel() {

    val simulation = BalloonShootingSimulation(balloonGoal = 15, totalDurationSeconds = 75f)

    private val _hudState = MutableStateFlow(simulation.snapshot())
    val hudState: StateFlow<BalloonShootingSimulation.Snapshot> = _hudState.asStateFlow()

    private val _completionEvents = MutableSharedFlow<LevelEvaluationResult>(extraBufferCapacity = 2)
    val completionEvents: SharedFlow<LevelEvaluationResult> = _completionEvents.asSharedFlow()

    private var hasSubmittedResult = false

    init {
        audioController.speak("Move the shooter and pop 15 colorful balloons!")
    }

    fun onDartFired() {
        audioController.playTapSound()
    }

    fun onBalloonPopped() {
        audioController.playPopSound()
    }

    fun onShootButtonTapped() {
        if (simulation.fireDart()) {
            audioController.playTapSound()
        }
    }

    fun setMoveDirection(direction: Int) {
        simulation.setMoveDirection(direction)
    }

    fun onSimulationTick(snapshot: BalloonShootingSimulation.Snapshot) {
        _hudState.value = snapshot
        if (snapshot.isFinished && !hasSubmittedResult) {
            hasSubmittedResult = true
            viewModelScope.launch {
                val evaluation = levelManager.submitAttempt(
                    LevelAttemptSubmission(
                        levelNumber = 7,
                        score = snapshot.burstCount,
                        maxScore = snapshot.balloonGoal,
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
fun BalloonShootingScreen(
    onBack: () -> Unit,
    onCompleted: (LevelEvaluationResult) -> Unit,
    viewModel: BalloonShootingViewModel = hiltViewModel(),
) {
    val hud by viewModel.hudState.collectAsStateWithLifecycle()
    var isPaused by rememberSaveable { mutableStateOf(false) }

    val renderer = remember(viewModel) {
        BalloonShootingRenderer(
            simulation = viewModel.simulation,
            onBalloonPopped = viewModel::onBalloonPopped,
            onDartFired = viewModel::onDartFired,
            onStateTick = viewModel::onSimulationTick,
        )
    }

    LaunchedEffect(Unit) {
        viewModel.completionEvents.collect(onCompleted)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Dedicated 60fps SurfaceView game layer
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
                border = BorderStroke(2.5.dp, AdventureColors.OceanBlue),
                shadowElevation = 4.dp,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Celebration,
                        contentDescription = "Balloons popped",
                        tint = AdventureColors.BerryCoral,
                        modifier = Modifier.size(22.dp),
                    )
                    Text(
                        text = "${hud.burstCount} / ${hud.balloonGoal}",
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
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = AdventureColors.CreamCard,
                    border = BorderStroke(2.dp, AdventureColors.Tangerine),
                    shadowElevation = 4.dp,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Timer,
                            contentDescription = "Time left",
                            tint = AdventureColors.Tangerine,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = "${hud.remainingSeconds}s",
                            style = MaterialTheme.typography.titleMedium,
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
        }

        // Large touch-friendly Left / SHOOT / Right control bar at bottom
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HoldDirectionPad(
                icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                contentDescription = "Move Left",
                onHoldChanged = { holding -> viewModel.setMoveDirection(if (holding) -1 else 0) },
                modifier = Modifier.weight(1f),
            )

            Chunky3DButton(
                text = "POP!",
                containerColor = AdventureColors.BerryCoral,
                shadowColor = AdventureColors.BerryCoralShadow,
                onClick = viewModel::onShootButtonTapped,
                height = 64.dp,
                modifier = Modifier.weight(1.35f),
            )

            HoldDirectionPad(
                icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "Move Right",
                onHoldChanged = { holding -> viewModel.setMoveDirection(if (holding) 1 else 0) },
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

@Composable
private fun HoldDirectionPad(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onHoldChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = AdventureColors.OceanBlue,
        border = BorderStroke(3.dp, AdventureColors.OceanBlueShadow),
        shadowElevation = 5.dp,
        modifier = modifier
            .height(66.dp)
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
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = Color.White,
                modifier = Modifier.size(40.dp),
            )
        }
    }
}
