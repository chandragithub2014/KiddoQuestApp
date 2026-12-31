package com.kidslearningadventure.feature.racing

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.DirectionsBike
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Palette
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

private val playerPaintPalette = listOf(
    Color(0xFFFF4B4B), // Racing Red
    Color(0xFF2B9CFF), // Sky Blue
    Color(0xFF45C954), // Meadow Green
    Color(0xFF8F6BFF), // Grape Purple
    Color(0xFFFFB300), // Sun Gold
)

private val rivalMarkerPalette = listOf(
    Color(0xFF2B9CFF),
    Color(0xFF45C954),
    Color(0xFF8F6BFF),
    Color(0xFFFF9538),
)

abstract class BaseRacingViewModel(
    val mode: RacingMode,
    private val levelManager: LevelManager,
    private val audioController: AdventureAudioController,
) : ViewModel() {

    val simulation = RacingSimulation(mode = mode)

    private val _hudState = MutableStateFlow(simulation.snapshot())
    val hudState: StateFlow<RacingSimulation.Snapshot> = _hudState.asStateFlow()

    private val _calloutBanner = MutableStateFlow<String?>(null)
    val calloutBanner: StateFlow<String?> = _calloutBanner.asStateFlow()

    private val _completionEvents = MutableSharedFlow<LevelEvaluationResult>(extraBufferCapacity = 2)
    val completionEvents: SharedFlow<LevelEvaluationResult> = _completionEvents.asSharedFlow()

    private var hasSubmittedResult = false
    private var bannerToken = 0

    init {
        audioController.speak(mode.voiceIntro)
    }

    fun setSteerDirection(direction: Int) {
        simulation.setSteerDirection(direction)
    }

    fun onStartRaceClicked() {
        audioController.playTapSound()
        hasSubmittedResult = false
        simulation.reset(startWithCountdown = true)
        _hudState.value = simulation.snapshot()
        _calloutBanner.value = null
    }

    fun onColorSelected() {
        audioController.playTapSound()
    }

    fun onSimulationEvent(events: RacingSimulation.StepEvents) {
        when (val tick = events.countdownTick) {
            3, 2, 1 -> {
                audioController.playTapSound()
                audioController.speak(tick.toString(), flushQueue = true)
            }
            0 -> {
                audioController.playCelebrationSound()
                audioController.speak("Go!", flushQueue = true)
                showCallout("GO!", durationMs = 950L)
            }
            else -> Unit
        }

        if (events.collectedBoost) {
            audioController.playCorrectSound()
            showCallout("Star Boost!", durationMs = 900L)
        } else if (events.hitSpeedPad) {
            audioController.playCorrectSound()
            showCallout("Turbo Pad!", durationMs = 850L)
        } else if (events.startedJump) {
            audioController.playPopSound()
            showCallout("Big Jump!", durationMs = 850L)
        } else if (events.collectedCoin) {
            audioController.playPopSound()
        }

        if (events.hitObstacle) {
            audioController.playIncorrectSound()
            showCallout("Oops! Keep going!", durationMs = 800L)
        } else if (events.bumpedRival) {
            audioController.playTapSound()
        }

        if (events.tookFirstPlace) {
            audioController.speak("Awesome! You're in first place!", flushQueue = true)
            showCallout("1st Place!", durationMs = 1200L)
        } else if (events.enteredFinalStretch) {
            audioController.speak("Final stretch! Go go go!", flushQueue = true)
            showCallout("Final Stretch!", durationMs = 1200L)
        }

        if (events.finishedRace) {
            audioController.playCelebrationSound()
        }
    }

    fun onSimulationTick(snapshot: RacingSimulation.Snapshot) {
        _hudState.value = snapshot
        if (snapshot.isFinished && !hasSubmittedResult) {
            hasSubmittedResult = true
            val finalRank = snapshot.finishPosition ?: snapshot.positionRank
            showCallout("Finish! ${ordinalRank(finalRank)} Place!", durationMs = 1500L)
            viewModelScope.launch {
                // Brief celebration moment so players see the finish arch & confetti
                delay(650L)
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
        simulation.reset(startWithCountdown = true)
        _hudState.value = simulation.snapshot()
        _calloutBanner.value = null
    }

    private fun showCallout(message: String, durationMs: Long) {
        val currentToken = ++bannerToken
        _calloutBanner.value = message
        viewModelScope.launch {
            delay(durationMs)
            if (bannerToken == currentToken) {
                _calloutBanner.value = null
            }
        }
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
    val calloutBanner by viewModel.calloutBanner.collectAsStateWithLifecycle()
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    var isPaused by rememberSaveable { mutableStateOf(false) }
    var isWaitingToStart by rememberSaveable { mutableStateOf(true) }
    var selectedColorIndex by rememberSaveable { mutableIntStateOf(0) }

    val selectedColor = playerPaintPalette[selectedColorIndex]

    val renderer = remember(viewModel) {
        RacingRenderer(
            simulation = viewModel.simulation,
            onEvent = viewModel::onSimulationEvent,
            onStateTick = viewModel::onSimulationTick,
        )
    }

    LaunchedEffect(selectedColor) {
        renderer.setPlayerColor(selectedColor.toArgb())
    }

    LaunchedEffect(isWaitingToStart) {
        renderer.setPreRacePreview(isWaitingToStart)
    }

    LaunchedEffect(Unit) {
        viewModel.completionEvents.collect(onCompleted)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        GameSurfaceHost(
            renderer = renderer,
            isPaused = isPaused,
            modifier = Modifier.fillMaxSize(),
        )

        // Top HUD: Back, Position Badge, Coin Counter, Pause + Rival Progress Track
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

                // Rank badge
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
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = "Race Position",
                            tint = AdventureColors.StarYellow,
                            modifier = Modifier.size(22.dp),
                        )
                        Text(
                            text = "${ordinalRank(hud.positionRank)} / ${hud.totalRacers}",
                            style = MaterialTheme.typography.titleMedium,
                            color = AdventureColors.InkDark,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                }

                // Coin pill (only shown once race begins to keep header uncluttered)
                if (!isWaitingToStart) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = AdventureColors.CreamCard,
                        border = BorderStroke(2.dp, AdventureColors.SunGold),
                        shadowElevation = 4.dp,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MonetizationOn,
                                contentDescription = "Coins",
                                tint = AdventureColors.SunGoldShadow,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = "${hud.coinsCollected}",
                                style = MaterialTheme.typography.titleMedium,
                                color = AdventureColors.InkDark,
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }
                    }
                }

                Surface(
                    onClick = { if (!isWaitingToStart) isPaused = !isPaused },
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
                            tint = if (isWaitingToStart) AdventureColors.InkMuted else AdventureColors.InkDark,
                        )
                    }
                }
            }

            // Live mini-track progress bar with rival dots and finish flag
            if (!isWaitingToStart) {
                RaceMiniProgressTrack(
                    playerProgress = hud.progressFraction,
                    playerColor = selectedColor,
                    isBoosted = hud.isBoosted,
                    rivalMarkers = hud.rivalMarkers,
                )
            }
        }

        // Countdown Traffic-Light Overlay (3 - 2 - 1)
        AnimatedVisibility(
            visible = !isWaitingToStart && !isPaused && hud.phase == RacePhase.COUNTDOWN && hud.countdownNumber > 0,
            enter = scaleIn() + fadeIn(),
            exit = scaleOut() + fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = if (isLandscape) 86.dp else 132.dp),
        ) {
            val lightColor = when (hud.countdownNumber) {
                3 -> AdventureColors.BerryCoral
                2 -> AdventureColors.SunGold
                else -> AdventureColors.LeafGreen
            }
            Surface(
                shape = CircleShape,
                color = lightColor,
                border = BorderStroke(6.dp, Color.White),
                shadowElevation = 10.dp,
                modifier = Modifier.size(if (isLandscape) 82.dp else 104.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = hud.countdownNumber.toString(),
                        style = if (isLandscape) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.displayMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Black,
                    )
                }
            }
        }

        // Transient Cheer Callout ("GO!", "Star Boost!", "Big Jump!", "1st Place!", "Final Stretch!")
        AnimatedVisibility(
            visible = calloutBanner != null && !isWaitingToStart && !isPaused,
            enter = scaleIn() + fadeIn(),
            exit = scaleOut() + fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = if (isLandscape) 86.dp else 132.dp),
        ) {
            calloutBanner?.let { message ->
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = AdventureColors.CreamCard,
                    border = BorderStroke(3.dp, AdventureColors.SunGold),
                    shadowElevation = 8.dp,
                ) {
                    Text(
                        text = message,
                        style = MaterialTheme.typography.headlineSmall,
                        color = AdventureColors.InkDark,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 22.dp, vertical = 10.dp),
                    )
                }
            }
        }

        // Bottom Steering Controls (hidden while choosing vehicle color)
        if (!isWaitingToStart && !hud.isFinished) {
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
                    buttonHeight = if (isLandscape) 60.dp else 74.dp,
                    modifier = Modifier.weight(1f),
                )

                SteerHoldButton(
                    label = "RIGHT",
                    icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    onHoldChanged = { holding -> viewModel.setSteerDirection(if (holding) 1 else 0) },
                    buttonHeight = if (isLandscape) 60.dp else 74.dp,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Pre-Race Color Picker Card over Live Scenic Starting Grid
        if (isWaitingToStart) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding(),
                contentAlignment = if (isLandscape) Alignment.Center else Alignment.BottomCenter,
            ) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = if (isLandscape) 12.dp else 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    KidCard(modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = if (viewModel.mode == RacingMode.CAR) {
                                Icons.Rounded.DirectionsCar
                            } else {
                                Icons.Rounded.DirectionsBike
                            },
                            contentDescription = null,
                            tint = selectedColor,
                            modifier = Modifier.size(32.dp),
                        )
                        Column {
                            Text(
                                text = "Level ${viewModel.mode.levelNumber}: ${viewModel.mode.title}",
                                style = MaterialTheme.typography.headlineSmall,
                                color = AdventureColors.InkDark,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            Text(
                                text = viewModel.mode.subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = AdventureColors.InkMuted,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Palette,
                            contentDescription = null,
                            tint = AdventureColors.InkMuted,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = if (viewModel.mode == RacingMode.CAR) {
                                "Choose your car color:"
                            } else {
                                "Choose your bike color:"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = AdventureColors.InkDark,
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        playerPaintPalette.forEachIndexed { idx, swatchColor ->
                            val isSelected = idx == selectedColorIndex
                            val swatchScale by animateFloatAsState(
                                targetValue = if (isSelected) 1.15f else 1f,
                                label = "swatchScale",
                            )
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .scale(swatchScale)
                                    .clip(CircleShape)
                                    .background(swatchColor)
                                    .border(
                                        width = if (isSelected) 4.dp else 2.dp,
                                        color = if (isSelected) AdventureColors.InkDark else Color.White,
                                        shape = CircleShape,
                                    )
                                    .clickable {
                                        selectedColorIndex = idx
                                        viewModel.onColorSelected()
                                    },
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Chunky3DButton(
                        text = "RACE!",
                        icon = Icons.Rounded.Flag,
                        containerColor = AdventureColors.LeafGreen,
                        shadowColor = AdventureColors.LeafGreenShadow,
                        onClick = {
                            renderer.clearEffects()
                            isWaitingToStart = false
                            viewModel.onStartRaceClicked()
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Drag anywhere or hold arrows • Top 3 wins!",
                        style = MaterialTheme.typography.bodySmall,
                        color = AdventureColors.InkMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                }
            }
        }

        // Pause Overlay
        if (isPaused) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f)),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    KidCard(modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth()) {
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
                    Spacer(modifier = Modifier.height(10.dp))
                    Chunky3DButton(
                        text = "Change Color",
                        icon = Icons.Rounded.Palette,
                        containerColor = AdventureColors.OceanBlue,
                        shadowColor = AdventureColors.OceanBlueShadow,
                        onClick = {
                            renderer.clearEffects()
                            isPaused = false
                            isWaitingToStart = true
                            viewModel.restartRace()
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                }
            }
        }
    }
}

@Composable
private fun RaceMiniProgressTrack(
    playerProgress: Float,
    playerColor: Color,
    isBoosted: Boolean,
    rivalMarkers: List<RacingSimulation.RivalMarker>,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .height(20.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            val usableWidth = (maxWidth - 18.dp).coerceAtLeast(0.dp)

            // Track background bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.White.copy(alpha = 0.88f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(playerProgress.coerceIn(0.03f, 1f))
                        .height(10.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isBoosted) AdventureColors.SunGold else AdventureColors.LeafGreen),
                )
            }

            // Tiny rival position dots
            rivalMarkers.forEach { marker ->
                val dotColor = rivalMarkerPalette[marker.colorIndex % rivalMarkerPalette.size]
                Box(
                    modifier = Modifier
                        .offset(x = usableWidth * marker.progress.coerceIn(0f, 1f))
                        .size(11.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                        .border(1.5.dp, Color.White, CircleShape),
                )
            }

            // Player position marker (largest, drawn on top)
            Box(
                modifier = Modifier
                    .offset(x = usableWidth * playerProgress.coerceIn(0f, 1f))
                    .size(17.dp)
                    .clip(CircleShape)
                    .background(playerColor)
                    .border(2.5.dp, Color.White, CircleShape),
            )
        }

        Spacer(modifier = Modifier.width(6.dp))

        Surface(
            shape = CircleShape,
            color = AdventureColors.CreamCard,
            border = BorderStroke(1.5.dp, AdventureColors.InkDark),
            modifier = Modifier.size(24.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Flag,
                    contentDescription = "Finish Line",
                    tint = AdventureColors.InkDark,
                    modifier = Modifier.size(15.dp),
                )
            }
        }
    }
}

@Composable
private fun SteerHoldButton(
    label: String,
    icon: ImageVector,
    onHoldChanged: (Boolean) -> Unit,
    buttonHeight: Dp = 74.dp,
    modifier: Modifier = Modifier,
) {
    var isPressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        label = "steerButtonScale",
    )

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = if (isPressed) AdventureColors.OceanBlueShadow else AdventureColors.OceanBlue,
        border = BorderStroke(3.dp, Color.White.copy(alpha = 0.72f)),
        shadowElevation = if (isPressed) 2.dp else 7.dp,
        modifier = modifier
            .height(buttonHeight)
            .scale(scale)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        isPressed = true
                        onHoldChanged(true)
                        try {
                            tryAwaitRelease()
                        } finally {
                            isPressed = false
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
