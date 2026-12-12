package com.kidslearningadventure.feature.adventure

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.kidslearningadventure.core.audio.AdventureAudioController
import com.kidslearningadventure.core.ui.components.AdventureMascot
import com.kidslearningadventure.core.ui.components.AdventureSkyBackground
import com.kidslearningadventure.core.ui.components.Chunky3DButton
import com.kidslearningadventure.core.ui.components.KidCard
import com.kidslearningadventure.core.ui.theme.AdventureColors
import com.kidslearningadventure.domain.usecase.ObserveAdventureOverviewUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class LevelResultViewModel @Inject constructor(
    observeAdventureOverviewUseCase: ObserveAdventureOverviewUseCase,
    private val audioController: AdventureAudioController,
) : ViewModel() {
    val levelTitlesByNumber: StateFlow<Map<Int, String>> = observeAdventureOverviewUseCase()
        .map { overview -> overview.levels.associate { it.levelNumber to it.title } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = emptyMap(),
        )

    fun announceResult(
        passed: Boolean,
        score: Int,
        maxScore: Int,
        starsAwarded: Int,
        finishPosition: Int?,
    ) {
        audioController.announceScoreAndResult(
            passed = passed,
            score = score,
            maxScore = maxScore,
            starsAwarded = starsAwarded,
            finishPosition = finishPosition,
        )
    }
}

@Composable
fun CommonLevelResultRoute(
    levelNumber: Int,
    passed: Boolean,
    score: Int,
    maxScore: Int,
    starsAwarded: Int,
    unlockedNextLevelNumber: Int?,
    finishPosition: Int?,
    isGrandAdventureComplete: Boolean,
    onNextLevel: (Int) -> Unit,
    onRetry: () -> Unit,
    onBackToMap: () -> Unit,
    viewModel: LevelResultViewModel = hiltViewModel(),
) {
    val titles by viewModel.levelTitlesByNumber.collectAsStateWithLifecycle()
    val levelTitle = titles[levelNumber] ?: "Adventure Level"

    LaunchedEffect(levelNumber, passed, score, starsAwarded) {
        viewModel.announceResult(
            passed = passed,
            score = score,
            maxScore = maxScore,
            starsAwarded = starsAwarded,
            finishPosition = finishPosition,
        )
    }

    CommonLevelResultScreen(
        levelNumber = levelNumber,
        levelTitle = levelTitle,
        passed = passed,
        score = score,
        maxScore = maxScore,
        starsAwarded = starsAwarded,
        unlockedNextLevelNumber = unlockedNextLevelNumber,
        finishPosition = finishPosition,
        isGrandAdventureComplete = isGrandAdventureComplete,
        onNextLevel = onNextLevel,
        onRetry = onRetry,
        onBackToMap = onBackToMap,
    )
}

/**
 * Reusable Common Level Result Screen shared across all ten levels.
 * Displays celebration confetti + stars + Next Level on pass, or encouraging feedback + Retry on fail.
 */
@Composable
fun CommonLevelResultScreen(
    levelNumber: Int,
    levelTitle: String,
    passed: Boolean,
    score: Int,
    maxScore: Int,
    starsAwarded: Int,
    unlockedNextLevelNumber: Int?,
    finishPosition: Int? = null,
    isGrandAdventureComplete: Boolean = false,
    onNextLevel: (Int) -> Unit,
    onRetry: () -> Unit,
    onBackToMap: () -> Unit,
) {
    val starScales = remember { List(3) { Animatable(0f) } }

    LaunchedEffect(passed, starsAwarded) {
        starScales.forEach { it.snapTo(0f) }
        for (i in 0 until 3) {
            delay(180L)
            starScales[i].animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
        }
    }

    AdventureSkyBackground {
        if (passed) {
            CelebrationConfettiOverlay(modifier = Modifier.fillMaxSize())
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            // Hero Mascot or Grand Trophy
            if (isGrandAdventureComplete) {
                Icon(
                    imageVector = Icons.Rounded.EmojiEvents,
                    contentDescription = "Grand Adventure Trophy",
                    tint = AdventureColors.SunGold,
                    modifier = Modifier.size(128.dp),
                )
            } else {
                AdventureMascot(size = 122.dp)
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = when {
                    isGrandAdventureComplete -> "Grand Adventure Complete!"
                    passed -> "Awesome Job!"
                    else -> "Nice Try, Explorer!"
                },
                style = MaterialTheme.typography.displayLarge,
                color = AdventureColors.InkDark,
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.ExtraBold,
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Level $levelNumber • $levelTitle",
                style = MaterialTheme.typography.titleMedium,
                color = AdventureColors.OceanBlueShadow,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Animated Stars Row
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(3) { index ->
                    val earned = passed && index < starsAwarded
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = if (earned) "Star earned" else "Star empty",
                        tint = if (earned) AdventureColors.StarYellow else AdventureColors.StarEmpty,
                        modifier = Modifier
                            .size(if (index == 1) 66.dp else 54.dp)
                            .scale(starScales[index].value),
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Score & Feedback Card
            KidCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = if (finishPosition != null && finishPosition > 0) {
                            "Finished #${finishPosition}"
                        } else {
                            "Score: $score / $maxScore"
                        },
                        style = MaterialTheme.typography.headlineLarge,
                        color = AdventureColors.InkDark,
                        fontWeight = FontWeight.ExtraBold,
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = when {
                            isGrandAdventureComplete ->
                                "You finished all 10 levels and earned the Adventure Trophy!"
                            passed ->
                                "You earned $starsAwarded ${if (starsAwarded == 1) "star" else "stars"}! Ready for the next adventure?"
                            else ->
                                "You did great practicing! Try again to earn your stars and unlock the next level."
                        },
                        style = MaterialTheme.typography.bodyLarge,
                        color = AdventureColors.InkMuted,
                        textAlign = TextAlign.Center,
                    )

                    if (passed && unlockedNextLevelNumber != null) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = AdventureColors.LeafGreen.copy(alpha = 0.16f),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LockOpen,
                                    contentDescription = null,
                                    tint = AdventureColors.LeafGreenShadow,
                                    modifier = Modifier.size(20.dp),
                                )
                                Text(
                                    text = "Level $unlockedNextLevelNumber Unlocked!",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = AdventureColors.LeafGreenShadow,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Action Buttons
            if (passed && unlockedNextLevelNumber != null) {
                Chunky3DButton(
                    text = "Next Level",
                    subtitle = "Continue to Level $unlockedNextLevelNumber",
                    icon = Icons.AutoMirrored.Rounded.ArrowForward,
                    containerColor = AdventureColors.LeafGreen,
                    shadowColor = AdventureColors.LeafGreenShadow,
                    onClick = { onNextLevel(unlockedNextLevelNumber) },
                    modifier = Modifier.fillMaxWidth(),
                    height = 72.dp,
                )
                Spacer(modifier = Modifier.height(12.dp))
            }

            if (!passed) {
                Chunky3DButton(
                    text = "Try Again",
                    subtitle = "Play Level $levelNumber again",
                    icon = Icons.Rounded.Replay,
                    containerColor = AdventureColors.Tangerine,
                    shadowColor = AdventureColors.TangerineShadow,
                    onClick = onRetry,
                    modifier = Modifier.fillMaxWidth(),
                    height = 72.dp,
                )
                Spacer(modifier = Modifier.height(12.dp))
            } else {
                Chunky3DButton(
                    text = "Play Again",
                    icon = Icons.Rounded.Replay,
                    containerColor = AdventureColors.OceanBlue,
                    shadowColor = AdventureColors.OceanBlueShadow,
                    onClick = onRetry,
                    modifier = Modifier.fillMaxWidth(),
                    height = 64.dp,
                )
                Spacer(modifier = Modifier.height(12.dp))
            }

            Chunky3DButton(
                text = "Adventure Map",
                icon = Icons.Rounded.Explore,
                containerColor = AdventureColors.GrapePurple,
                shadowColor = AdventureColors.GrapePurpleShadow,
                onClick = onBackToMap,
                modifier = Modifier.fillMaxWidth(),
                height = 64.dp,
            )
        }
    }
}

@Composable
private fun CelebrationConfettiOverlay(modifier: Modifier = Modifier) {
    val infiniteTransition = rememberInfiniteTransition(label = "confetti")
    val fallProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "confetti_fall",
    )

    val colors = remember {
        listOf(
            AdventureColors.SunGold,
            AdventureColors.BerryCoral,
            AdventureColors.OceanBlue,
            AdventureColors.LeafGreen,
            AdventureColors.GrapePurple,
            AdventureColors.Tangerine,
        )
    }

    Canvas(modifier = modifier) {
        val count = 28
        for (i in 0 until count) {
            val xFraction = ((i * 37) % 100) / 100f
            val yOffset = ((fallProgress + (i * 0.13f)) % 1f)
            val x = size.width * xFraction
            val y = size.height * yOffset
            val radius = 7f + (i % 4) * 3f
            drawCircle(
                color = colors[i % colors.size].copy(alpha = 0.78f),
                radius = radius,
                center = Offset(x, y),
            )
        }
    }
}
