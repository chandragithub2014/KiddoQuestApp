package com.kidslearningadventure.feature.rewards

import android.graphics.BitmapFactory
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LinearScale
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kidslearningadventure.core.ui.components.AdventureSkyBackground
import com.kidslearningadventure.core.ui.components.AdventureTopBar
import com.kidslearningadventure.core.ui.components.Chunky3DButton
import com.kidslearningadventure.core.ui.components.KidCard
import com.kidslearningadventure.core.ui.theme.AdventureColors
import com.kidslearningadventure.domain.model.Achievement
import com.kidslearningadventure.domain.model.LevelStatus
import com.kidslearningadventure.domain.model.LevelSummary
import com.kidslearningadventure.domain.model.SavedColoringArtwork
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun RewardsScreen(
    onBack: () -> Unit,
    onPlayLevel: (Int) -> Unit,
    onReplayArtwork: (String) -> Unit = {},
    viewModel: RewardsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val overview = uiState.overview
    val totalStars = overview?.totalStarsEarned ?: 0
    val maxStars = overview?.maxPossibleStars?.takeIf { it > 0 } ?: 36
    val completedCount = overview?.completedLevelsCount ?: 0
    val totalLevels = overview?.totalLevelsCount?.takeIf { it > 0 } ?: 12
    val achievements = overview?.achievements.orEmpty()
    val levels = overview?.levels.orEmpty()
    val savedArtworks = uiState.savedArtworks
    var selectedArtwork by remember { mutableStateOf<SavedColoringArtwork?>(null) }

    AdventureSkyBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            AdventureTopBar(
                title = "Stars & Trophies",
                onBackClick = onBack,
            )

            LazyColumn(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                item(key = "star_bank") {
                    StarBankHeroCard(
                        starsEarned = totalStars,
                        maxStars = maxStars,
                        completedLevels = completedCount,
                        totalLevels = totalLevels,
                    )
                }

                item(key = "grand_trophy") {
                    GrandAdventureTrophyCard(
                        isUnlocked = uiState.isGrandTrophyUnlocked,
                        completedLevels = completedCount,
                        totalLevels = totalLevels,
                        onClick = { viewModel.onGrandTrophyTapped(uiState.isGrandTrophyUnlocked) },
                    )
                }

                item(key = "badges_header") {
                    SectionHeading(
                        title = "Achievement Badges",
                        trailing = "${overview?.unlockedAchievementsCount ?: 0} / ${achievements.size}",
                    )
                }

                items(achievements, key = { it.id }) { achievement ->
                    AchievementBadgeCard(
                        achievement = achievement,
                        onClick = { viewModel.onAchievementTapped(achievement) },
                    )
                }

                if (savedArtworks.isNotEmpty()) {
                    item(key = "art_gallery_header") {
                        Spacer(modifier = Modifier.height(4.dp))
                        SectionHeading(
                            title = "My Saved Paintings",
                            trailing = "${savedArtworks.size} Saved",
                        )
                    }

                    item(key = "art_gallery_row") {
                        SavedArtworksGalleryRow(
                            artworks = savedArtworks,
                            onOpenArtwork = { artwork ->
                                viewModel.onArtworkOpened(artwork)
                                selectedArtwork = artwork
                            },
                        )
                    }
                }

                item(key = "level_stars_header") {
                    Spacer(modifier = Modifier.height(4.dp))
                    SectionHeading(
                        title = "Level Star Shelf",
                        trailing = "$completedCount / $totalLevels Done",
                    )
                }

                items(levels, key = { "level_star_${it.levelNumber}" }) { level ->
                    val canPlay = level.status != LevelStatus.LOCKED
                    LevelStarShelfRow(
                        level = level,
                        canPlay = canPlay,
                        onPlay = { onPlayLevel(level.levelNumber) },
                    )
                }

                item(key = "bottom_spacer") {
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }

    val previewArtwork = selectedArtwork
    if (previewArtwork != null) {
        SavedArtworkPreviewDialog(
            artwork = previewArtwork,
            onPaintAgain = {
                val sceneId = previewArtwork.sceneId
                selectedArtwork = null
                onReplayArtwork(sceneId)
            },
            onDismiss = { selectedArtwork = null },
        )
    }
}

@Composable
private fun SectionHeading(
    title: String,
    trailing: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = AdventureColors.InkDark,
            fontWeight = FontWeight.ExtraBold,
        )
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = AdventureColors.CreamCard,
            border = BorderStroke(1.5.dp, AdventureColors.CardBorder),
        ) {
            Text(
                text = trailing,
                style = MaterialTheme.typography.labelMedium,
                color = AdventureColors.OceanBlueShadow,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
    }
}

@Composable
private fun StarBankHeroCard(
    starsEarned: Int,
    maxStars: Int,
    completedLevels: Int,
    totalLevels: Int,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "star_bank_pulse")
    val starScale by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "star_scale",
    )
    val animatedProgress by animateFloatAsState(
        targetValue = (starsEarned.toFloat() / maxStars.coerceAtLeast(1)).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 700),
        label = "star_progress",
    )

    KidCard(
        modifier = Modifier.fillMaxWidth(),
        borderColor = AdventureColors.SunGold,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "STAR BANK",
                    style = MaterialTheme.typography.labelMedium,
                    color = AdventureColors.TangerineShadow,
                    fontWeight = FontWeight.ExtraBold,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "$starsEarned / $maxStars Stars",
                    style = MaterialTheme.typography.headlineLarge,
                    color = AdventureColors.InkDark,
                    fontWeight = FontWeight.ExtraBold,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "$completedLevels of $totalLevels levels completed",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AdventureColors.InkMuted,
                )
            }

            Surface(
                shape = CircleShape,
                color = AdventureColors.SunGold.copy(alpha = 0.22f),
                border = BorderStroke(2.dp, AdventureColors.SunGold),
                modifier = Modifier
                    .size(72.dp)
                    .scale(starScale),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = "Total Stars",
                        tint = AdventureColors.StarYellow,
                        modifier = Modifier.size(46.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        LinearProgressIndicator(
            progress = { animatedProgress },
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp)
                .clip(RoundedCornerShape(8.dp)),
            color = AdventureColors.SunGold,
            trackColor = AdventureColors.StarEmpty,
            strokeCap = StrokeCap.Round,
        )
    }
}

@Composable
private fun GrandAdventureTrophyCard(
    isUnlocked: Boolean,
    completedLevels: Int,
    totalLevels: Int,
    onClick: () -> Unit,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "trophy_glow")
    val glowPulse by infiniteTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "trophy_glow_scale",
    )

    KidCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        containerColor = if (isUnlocked) Color(0xFFFFF8DC) else AdventureColors.CreamCard,
        borderColor = if (isUnlocked) AdventureColors.SunGold else AdventureColors.CardBorder,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .scale(if (isUnlocked) glowPulse else 1f),
                contentAlignment = Alignment.Center,
            ) {
                GrandTrophyCanvas(isUnlocked = isUnlocked)
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Grand Adventure Trophy",
                    style = MaterialTheme.typography.titleLarge,
                    color = AdventureColors.InkDark,
                    fontWeight = FontWeight.ExtraBold,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (isUnlocked) {
                        "Champion! You conquered all $totalLevels adventure levels!"
                    } else {
                        val remaining = (totalLevels - completedLevels).coerceAtLeast(0)
                        "Complete $remaining more level${if (remaining == 1) "" else "s"} to unlock the Golden Trophy."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isUnlocked) AdventureColors.LeafGreenShadow else AdventureColors.InkMuted,
                )
            }
        }
    }
}

@Composable
private fun GrandTrophyCanvas(
    isUnlocked: Boolean,
    modifier: Modifier = Modifier,
) {
    val cupPrimary = if (isUnlocked) AdventureColors.SunGold else AdventureColors.LockedGray
    val cupHighlight = if (isUnlocked) Color(0xFFFFE57F) else Color(0xFFD5E0EA)
    val cupShadow = if (isUnlocked) AdventureColors.SunGoldShadow else AdventureColors.LockedGrayShadow
    val baseColor = if (isUnlocked) Color(0xFF6D4C41) else AdventureColors.LockedGrayShadow

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        if (isUnlocked) {
            drawCircle(
                color = AdventureColors.SunGold.copy(alpha = 0.22f),
                radius = w * 0.48f,
                center = Offset(w * 0.5f, h * 0.46f),
            )
        }

        // Trophy handles
        drawArc(
            color = cupShadow,
            startAngle = 90f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.14f, h * 0.22f),
            size = Size(w * 0.24f, h * 0.30f),
            style = Stroke(width = w * 0.06f, cap = StrokeCap.Round),
        )
        drawArc(
            color = cupShadow,
            startAngle = -90f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.62f, h * 0.22f),
            size = Size(w * 0.24f, h * 0.30f),
            style = Stroke(width = w * 0.06f, cap = StrokeCap.Round),
        )

        // Cup body
        val cupPath = Path().apply {
            moveTo(w * 0.25f, h * 0.16f)
            lineTo(w * 0.75f, h * 0.16f)
            quadraticTo(w * 0.74f, h * 0.58f, w * 0.50f, h * 0.62f)
            quadraticTo(w * 0.26f, h * 0.58f, w * 0.25f, h * 0.16f)
            close()
        }
        drawPath(cupPath, color = cupPrimary)

        // Glossy stripe
        drawRoundRect(
            color = cupHighlight,
            topLeft = Offset(w * 0.34f, h * 0.21f),
            size = Size(w * 0.10f, h * 0.28f),
            cornerRadius = CornerRadius(10f, 10f),
        )

        // Stem
        drawRoundRect(
            color = cupShadow,
            topLeft = Offset(w * 0.43f, h * 0.60f),
            size = Size(w * 0.14f, h * 0.16f),
            cornerRadius = CornerRadius(6f, 6f),
        )

        // Pedestal base
        drawRoundRect(
            color = baseColor,
            topLeft = Offset(w * 0.26f, h * 0.74f),
            size = Size(w * 0.48f, h * 0.14f),
            cornerRadius = CornerRadius(8f, 8f),
        )
    }
}

@Composable
private fun AchievementBadgeCard(
    achievement: Achievement,
    onClick: () -> Unit,
) {
    val dateFormatter = remember { SimpleDateFormat("MMM d", Locale.getDefault()) }
    val badgeIcon = remember(achievement.iconKey) { iconForAchievement(achievement.iconKey) }
    val badgeColor = remember(achievement.iconKey, achievement.isUnlocked) {
        if (!achievement.isUnlocked) {
            AdventureColors.LockedGray
        } else {
            when (achievement.iconKey) {
                "star" -> AdventureColors.SunGold
                "numbers" -> AdventureColors.OceanBlue
                "trophy" -> AdventureColors.BerryCoral
                "book" -> AdventureColors.GrapePurple
                "palette" -> AdventureColors.BerryCoral
                "sequence" -> AdventureColors.OceanBlue
                "crown" -> AdventureColors.Tangerine
                else -> AdventureColors.LeafGreen
            }
        }
    }

    KidCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        containerColor = if (achievement.isUnlocked) AdventureColors.CreamCard else Color(0xFFF3F7FA),
        borderColor = if (achievement.isUnlocked) badgeColor else AdventureColors.CardBorder,
        contentPadding = PaddingValues(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = CircleShape,
                color = badgeColor.copy(alpha = if (achievement.isUnlocked) 0.20f else 0.30f),
                border = BorderStroke(2.dp, badgeColor),
                modifier = Modifier.size(56.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (achievement.isUnlocked) badgeIcon else Icons.Rounded.Lock,
                        contentDescription = achievement.title,
                        tint = if (achievement.isUnlocked) badgeColor else Color.White,
                        modifier = Modifier.size(30.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = achievement.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (achievement.isUnlocked) AdventureColors.InkDark else AdventureColors.InkMuted,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    if (achievement.isUnlocked) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Unlocked",
                            tint = AdventureColors.LeafGreen,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = achievement.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = AdventureColors.InkMuted,
                )
                val unlockedAt = achievement.unlockedAtEpochMillis
                if (achievement.isUnlocked && unlockedAt != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    val formatted = dateFormatter.format(Date(unlockedAt))
                    Text(
                        text = "Unlocked $formatted",
                        style = MaterialTheme.typography.labelMedium,
                        color = AdventureColors.LeafGreenShadow,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun LevelStarShelfRow(
    level: LevelSummary,
    canPlay: Boolean,
    onPlay: () -> Unit,
) {
    val isLocked = level.status == LevelStatus.LOCKED
    val badgeColor = when (level.status) {
        LevelStatus.COMPLETED -> AdventureColors.LeafGreen
        LevelStatus.UNLOCKED -> AdventureColors.OceanBlue
        LevelStatus.LOCKED -> AdventureColors.LockedGray
    }

    Surface(
        onClick = onPlay,
        enabled = canPlay && !isLocked,
        shape = RoundedCornerShape(22.dp),
        color = if (isLocked) Color(0xFFF0F5F9) else AdventureColors.CreamCard,
        border = BorderStroke(2.dp, if (isLocked) AdventureColors.CardBorder else badgeColor),
        shadowElevation = if (isLocked) 1.dp else 3.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = CircleShape,
                color = badgeColor,
                modifier = Modifier.size(42.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (isLocked) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "Locked",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp),
                        )
                    } else {
                        Text(
                            text = "${level.levelNumber}",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = level.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isLocked) AdventureColors.InkMuted else AdventureColors.InkDark,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = when {
                        isLocked -> "Locked"
                        level.attemptsCount == 0 -> "Ready to play!"
                        else -> "Best: ${level.highestScore} • ${level.attemptsCount} ${if (level.attemptsCount == 1) "try" else "tries"}"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = AdventureColors.InkMuted,
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                repeat(3) { index ->
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = null,
                        tint = if (index < level.starsEarned) {
                            AdventureColors.StarYellow
                        } else {
                            AdventureColors.StarEmpty
                        },
                        modifier = Modifier.size(22.dp),
                    )
                }
                if (canPlay && !isLocked) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Play Level ${level.levelNumber}",
                        tint = badgeColor,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
        }
    }
}

private fun iconForAchievement(iconKey: String): ImageVector = when (iconKey) {
    "star" -> Icons.Rounded.Star
    "numbers" -> Icons.Rounded.Calculate
    "trophy" -> Icons.Rounded.DirectionsCar
    "book" -> Icons.Rounded.MenuBook
    "palette" -> Icons.Rounded.Palette
    "sequence" -> Icons.Rounded.LinearScale
    "crown" -> Icons.Rounded.EmojiEvents
    else -> Icons.Rounded.EmojiEvents
}

@Composable
private fun SavedArtworksGalleryRow(
    artworks: List<SavedColoringArtwork>,
    onOpenArtwork: (SavedColoringArtwork) -> Unit,
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        items(artworks, key = { it.sceneId }) { artwork ->
            SavedArtworkThumbnailCard(
                artwork = artwork,
                onClick = { onOpenArtwork(artwork) },
            )
        }
    }
}

@Composable
private fun SavedArtworkThumbnailCard(
    artwork: SavedColoringArtwork,
    onClick: () -> Unit,
) {
    val imagePath = artwork.savedImagePath
    val imageBitmap = remember(imagePath, artwork.updatedAtEpochMillis) {
        if (!imagePath.isNullOrBlank() && File(imagePath).exists()) {
            BitmapFactory.decodeFile(imagePath)?.asImageBitmap()
        } else {
            null
        }
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = AdventureColors.CreamCard,
        border = BorderStroke(2.dp, AdventureColors.BerryCoral),
        shadowElevation = 4.dp,
        modifier = Modifier.width(148.dp),
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White),
                contentAlignment = Alignment.Center,
            ) {
                if (imageBitmap != null) {
                    Image(
                        bitmap = imageBitmap,
                        contentDescription = artwork.sceneTitle,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = artwork.sceneTitle,
                        tint = AdventureColors.BerryCoral,
                        modifier = Modifier.size(44.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = artwork.sceneTitle,
                style = MaterialTheme.typography.titleSmall,
                color = AdventureColors.InkDark,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "Tap to view",
                style = MaterialTheme.typography.bodySmall,
                color = AdventureColors.BerryCoralShadow,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun SavedArtworkPreviewDialog(
    artwork: SavedColoringArtwork,
    onPaintAgain: () -> Unit,
    onDismiss: () -> Unit,
) {
    val dateFormatter = remember { SimpleDateFormat("MMM d, yyyy", Locale.getDefault()) }
    val imagePath = artwork.savedImagePath
    val completedAt = artwork.completedAtEpochMillis
    val imageBitmap = remember(imagePath, artwork.updatedAtEpochMillis) {
        if (!imagePath.isNullOrBlank() && File(imagePath).exists()) {
            BitmapFactory.decodeFile(imagePath)?.asImageBitmap()
        } else {
            null
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        KidCard(
            modifier = Modifier.fillMaxWidth(),
            borderColor = AdventureColors.BerryCoral,
            contentPadding = PaddingValues(18.dp),
        ) {
            Text(
                text = artwork.sceneTitle,
                style = MaterialTheme.typography.headlineSmall,
                color = AdventureColors.InkDark,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            if (completedAt != null) {
                Text(
                    text = "Painted on ${dateFormatter.format(Date(completedAt))}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AdventureColors.InkMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            Surface(
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(2.dp, AdventureColors.CardBorder),
                color = Color.White,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (imageBitmap != null) {
                        Image(
                            bitmap = imageBitmap,
                            contentDescription = artwork.sceneTitle,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Palette,
                            contentDescription = null,
                            tint = AdventureColors.BerryCoral,
                            modifier = Modifier.size(64.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Chunky3DButton(
                text = "Paint Again",
                icon = Icons.Rounded.Replay,
                onClick = onPaintAgain,
                containerColor = AdventureColors.LeafGreen,
                shadowColor = AdventureColors.LeafGreenShadow,
                height = 54.dp,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(8.dp))
            Chunky3DButton(
                text = "Close",
                onClick = onDismiss,
                containerColor = AdventureColors.OceanBlue,
                shadowColor = AdventureColors.OceanBlueShadow,
                height = 48.dp,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

