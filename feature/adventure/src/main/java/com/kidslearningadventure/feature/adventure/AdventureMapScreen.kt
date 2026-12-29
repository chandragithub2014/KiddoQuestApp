package com.kidslearningadventure.feature.adventure

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Abc
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DirectionsBike
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Filter3
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.LinearScale
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kidslearningadventure.core.ui.components.AdventureMascot
import com.kidslearningadventure.core.ui.components.AdventureSkyBackground
import com.kidslearningadventure.core.ui.components.AdventureTopBar
import com.kidslearningadventure.core.ui.components.StarCounterBadge
import com.kidslearningadventure.core.ui.theme.AdventureColors
import com.kidslearningadventure.domain.model.LevelStatus
import com.kidslearningadventure.domain.model.LevelSummary

@Composable
fun AdventureMapScreen(
    onBack: () -> Unit,
    onOpenLevel: (Int) -> Unit,
    viewModel: AdventureMapViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is AdventureMapEvent.OpenLevel -> onOpenLevel(event.levelNumber)
            }
        }
    }

    AdventureSkyBackground {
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
                    title = "Adventure Map",
                    onBackClick = onBack,
                    modifier = Modifier.weight(1f),
                )
                StarCounterBadge(
                    starsEarned = uiState.totalStarsEarned,
                    maxStars = uiState.maxPossibleStars,
                )
            }

            // Friendly non-blocking banner if a child taps a locked level
            AnimatedVisibility(
                visible = uiState.lockedBannerMessage != null,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                Surface(
                    onClick = viewModel::dismissLockedMessage,
                    shape = RoundedCornerShape(18.dp),
                    color = AdventureColors.SunGold,
                    border = BorderStroke(2.dp, AdventureColors.SunGoldShadow),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = AdventureColors.InkDark,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = uiState.lockedBannerMessage.orEmpty(),
                            style = MaterialTheme.typography.bodyLarge,
                            color = AdventureColors.InkDark,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            if (uiState.isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = AdventureColors.OceanBlue)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                ) {
                    itemsIndexed(
                        items = uiState.levels,
                        key = { _, level -> level.levelNumber },
                    ) { index, level ->
                        val isCurrentPlayable =
                            level.levelNumber == uiState.currentPlayableLevel &&
                                level.status != LevelStatus.LOCKED
                        val alignStart = index % 2 == 0
                        val hasNext = index < uiState.levels.lastIndex
                        val nextUnlocked = hasNext && uiState.levels[index + 1].status != LevelStatus.LOCKED

                        AdventureMapNodeRow(
                            level = level,
                            isCurrentPlayable = isCurrentPlayable,
                            isReplayEnabled = true,
                            alignStart = alignStart,
                            onTap = { viewModel.onLevelSelected(level) },
                        )

                        if (hasNext) {
                            WindingTrailConnector(
                                fromLeftToRight = alignStart,
                                isPathUnlocked = nextUnlocked || level.status == LevelStatus.COMPLETED,
                            )
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(24.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun AdventureMapNodeRow(
    level: LevelSummary,
    isCurrentPlayable: Boolean,
    isReplayEnabled: Boolean,
    alignStart: Boolean,
    onTap: () -> Unit,
) {
    val palette = levelVisualStyle(level.levelNumber)
    val isLocked = level.status == LevelStatus.LOCKED
    val isCompleted = level.status == LevelStatus.COMPLETED
    val isPlayableNow = isCurrentPlayable || (isCompleted && isReplayEnabled)

    val infiniteTransition = rememberInfiniteTransition(label = "current_node_pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (isCurrentPlayable) 1.05f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse_scale",
    )

    val nodeColor = if (isLocked) AdventureColors.LockedGray else palette.primary
    val borderColor = when {
        isCurrentPlayable -> AdventureColors.SunGold
        isCompleted -> AdventureColors.LeafGreen
        isLocked -> AdventureColors.LockedGrayShadow
        else -> palette.shadow
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = if (alignStart) 4.dp else 28.dp,
                end = if (alignStart) 28.dp else 4.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = if (isLocked) Color(0xFFEDF3F8) else AdventureColors.CreamCard,
            border = BorderStroke(
                width = if (isCurrentPlayable) 4.dp else 2.5.dp,
                color = borderColor,
            ),
            shadowElevation = if (isCurrentPlayable) 9.dp else if (isLocked) 1.dp else 5.dp,
            modifier = Modifier
                .fillMaxWidth()
                .scale(pulseScale)
                .clickable(onClick = onTap),
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Circular 3D Level Medallion
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(68.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(if (isLocked) AdventureColors.LockedGrayShadow else palette.shadow),
                    )
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                            .background(nodeColor),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isLocked) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = "Locked",
                                tint = Color.White,
                                modifier = Modifier.size(28.dp),
                            )
                        } else {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = palette.icon,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(24.dp),
                                )
                                Text(
                                    text = "${level.levelNumber}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                            }
                        }
                    }

                    if (isCompleted) {
                        Surface(
                            shape = CircleShape,
                            color = AdventureColors.LeafGreen,
                            border = BorderStroke(2.dp, Color.White),
                            modifier = Modifier
                                .size(24.dp)
                                .align(Alignment.BottomEnd),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Completed",
                                    tint = Color.White,
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "Level ${level.levelNumber}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isLocked) AdventureColors.InkMuted else palette.shadow,
                            fontWeight = FontWeight.ExtraBold,
                        )

                        if (isCurrentPlayable) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = AdventureColors.SunGold,
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = null,
                                        tint = AdventureColors.InkDark,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = "PLAY",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = AdventureColors.InkDark,
                                        fontWeight = FontWeight.ExtraBold,
                                    )
                                }
                            }
                        } else if (isCompleted) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = AdventureColors.LeafGreen.copy(alpha = 0.18f),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = if (isPlayableNow) Icons.Rounded.Replay else Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = AdventureColors.LeafGreenShadow,
                                        modifier = Modifier.size(13.dp),
                                    )
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Text(
                                        text = if (isPlayableNow) "Replay" else "Done",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = AdventureColors.LeafGreenShadow,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = level.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = if (isLocked) AdventureColors.InkMuted else AdventureColors.InkDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Text(
                        text = level.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = AdventureColors.InkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    // Stars row
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        repeat(3) { starIndex ->
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = if (starIndex < level.starsEarned) {
                                    AdventureColors.StarYellow
                                } else {
                                    AdventureColors.StarEmpty
                                },
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        if (level.highestScore > 0) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Best: ${level.highestScore}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = AdventureColors.InkMuted,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }

                if (isCurrentPlayable) {
                    Spacer(modifier = Modifier.width(6.dp))
                    AdventureMascot(size = 48.dp)
                }
            }
        }
    }
}

@Composable
private fun WindingTrailConnector(
    fromLeftToRight: Boolean,
    isPathUnlocked: Boolean,
) {
    val trailColor = if (isPathUnlocked) AdventureColors.SunGold else Color.White.copy(alpha = 0.78f)
    val borderColor = if (isPathUnlocked) AdventureColors.SunGoldShadow else AdventureColors.LockedGray

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(34.dp),
    ) {
        val startX = if (fromLeftToRight) size.width * 0.24f else size.width * 0.76f
        val endX = if (fromLeftToRight) size.width * 0.76f else size.width * 0.24f
        val midY = size.height * 0.5f

        val path = Path().apply {
            moveTo(startX, 0f)
            cubicTo(
                startX,
                midY,
                endX,
                midY,
                endX,
                size.height,
            )
        }

        drawPath(
            path = path,
            color = borderColor,
            style = Stroke(
                width = 12f,
                cap = StrokeCap.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 16f), 0f),
            ),
        )
        drawPath(
            path = path,
            color = trailColor,
            style = Stroke(
                width = 7f,
                cap = StrokeCap.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 16f), 0f),
            ),
        )
    }
}

private data class LevelVisualStyle(
    val primary: Color,
    val shadow: Color,
    val icon: ImageVector,
)

private fun levelVisualStyle(levelNumber: Int): LevelVisualStyle = when (levelNumber) {
    1 -> LevelVisualStyle(AdventureColors.BerryCoral, AdventureColors.BerryCoralShadow, Icons.Rounded.GpsFixed)
    2 -> LevelVisualStyle(AdventureColors.OceanBlue, AdventureColors.OceanBlueShadow, Icons.Rounded.Pin)
    3 -> LevelVisualStyle(AdventureColors.GrapePurple, AdventureColors.GrapePurpleShadow, Icons.Rounded.GridView)
    4 -> LevelVisualStyle(AdventureColors.Tangerine, AdventureColors.TangerineShadow, Icons.Rounded.Balance)
    5 -> LevelVisualStyle(AdventureColors.BerryCoral, AdventureColors.BerryCoralShadow, Icons.Rounded.DirectionsCar)
    6 -> LevelVisualStyle(AdventureColors.LeafGreen, AdventureColors.LeafGreenShadow, Icons.Rounded.Filter3)
    7 -> LevelVisualStyle(AdventureColors.OceanBlue, AdventureColors.OceanBlueShadow, Icons.Rounded.Celebration)
    8 -> LevelVisualStyle(AdventureColors.GrapePurple, AdventureColors.GrapePurpleShadow, Icons.Rounded.Abc)
    9 -> LevelVisualStyle(AdventureColors.Tangerine, AdventureColors.TangerineShadow, Icons.Rounded.DirectionsBike)
    10 -> LevelVisualStyle(AdventureColors.LeafGreen, AdventureColors.LeafGreenShadow, Icons.Rounded.MenuBook)
    11 -> LevelVisualStyle(AdventureColors.BerryCoral, AdventureColors.BerryCoralShadow, Icons.Rounded.Palette)
    12 -> LevelVisualStyle(AdventureColors.OceanBlue, AdventureColors.OceanBlueShadow, Icons.Rounded.LinearScale)
    else -> LevelVisualStyle(AdventureColors.OceanBlue, AdventureColors.OceanBlueShadow, Icons.Rounded.AutoAwesome)
}
