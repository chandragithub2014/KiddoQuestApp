package com.kidslearningadventure.feature.home

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kidslearningadventure.core.ui.components.AdventureMascot
import com.kidslearningadventure.core.ui.components.AdventureSkyBackground
import com.kidslearningadventure.core.ui.components.Chunky3DButton
import com.kidslearningadventure.core.ui.components.KidCard
import com.kidslearningadventure.core.ui.components.StarCounterBadge
import com.kidslearningadventure.core.ui.theme.AdventureColors

@Composable
fun HomeScreen(
    onStartAdventure: (levelNumber: Int) -> Unit,
    onContinueAdventure: (levelNumber: Int) -> Unit,
    onOpenLevelMap: () -> Unit,
    onOpenRewards: () -> Unit,
    onOpenParentSettings: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    AdventureSkyBackground {
        if (uiState.isLoading || uiState.overview == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = AdventureColors.OceanBlue)
            }
            return@AdventureSkyBackground
        }

        val overview = uiState.overview!!
        val currentLevel = overview.levels.firstOrNull {
            it.levelNumber == overview.currentPlayableLevel
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top bar: Star counter + Parent Settings button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StarCounterBadge(
                    starsEarned = overview.totalStarsEarned,
                    maxStars = overview.maxPossibleStars,
                    modifier = Modifier.clickable(onClick = onOpenRewards),
                )

                Surface(
                    onClick = onOpenParentSettings,
                    shape = CircleShape,
                    color = AdventureColors.CreamCard,
                    border = BorderStroke(2.dp, AdventureColors.CardBorder),
                    shadowElevation = 4.dp,
                    modifier = Modifier.size(54.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Parent Settings",
                            tint = AdventureColors.InkDark,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Hero Logo & Friendly Mascot
            AdventureMascot(size = 132.dp)

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "KiddoQuest",
                style = MaterialTheme.typography.headlineLarge,
                color = AdventureColors.InkDark,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
            )

            Text(
                text = "${overview.totalLevelsCount} Fun Levels • Offline & Kid-Safe",
                style = MaterialTheme.typography.bodyLarge,
                color = AdventureColors.OceanBlueShadow,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(22.dp))

            // Primary Action: Start Adventure (routes to active level once progress begins)
            val startTargetLevel = if (overview.completedLevelsCount >= overview.totalLevelsCount && overview.totalLevelsCount > 0) {
                1
            } else {
                overview.currentPlayableLevel
            }
            Chunky3DButton(
                text = "Start Adventure",
                subtitle = if (!overview.hasStartedAdventure || startTargetLevel == 1) {
                    "Begin from Level 1"
                } else {
                    currentLevel?.let { "Next: Level ${it.levelNumber} – ${it.title}" }
                        ?: "Next: Level $startTargetLevel"
                },
                icon = Icons.Rounded.PlayArrow,
                containerColor = AdventureColors.LeafGreen,
                shadowColor = AdventureColors.LeafGreenShadow,
                onClick = { onStartAdventure(startTargetLevel) },
                modifier = Modifier.fillMaxWidth(),
                height = 74.dp,
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Continue Adventure (highlights the current playable unlocked level)
            Chunky3DButton(
                text = "Continue Adventure",
                subtitle = currentLevel?.let { "Level ${it.levelNumber}: ${it.title}" }
                    ?: "Level ${overview.currentPlayableLevel}",
                icon = Icons.Rounded.FastForward,
                containerColor = AdventureColors.OceanBlue,
                shadowColor = AdventureColors.OceanBlueShadow,
                onClick = { onContinueAdventure(overview.currentPlayableLevel) },
                modifier = Modifier.fillMaxWidth(),
                height = 72.dp,
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Level Map Button
            Chunky3DButton(
                text = "Level Map",
                subtitle = "${overview.completedLevelsCount} of ${overview.totalLevelsCount} levels completed",
                icon = Icons.Rounded.Explore,
                containerColor = AdventureColors.Tangerine,
                shadowColor = AdventureColors.TangerineShadow,
                onClick = onOpenLevelMap,
                modifier = Modifier.fillMaxWidth(),
                height = 72.dp,
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Stars & Achievements Summary Card
            KidCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenRewards),
                contentPadding = PaddingValues(16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = AdventureColors.SunGold.copy(alpha = 0.22f),
                            modifier = Modifier.size(52.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.EmojiEvents,
                                    contentDescription = "Stars and Achievements",
                                    tint = AdventureColors.Tangerine,
                                    modifier = Modifier.size(30.dp),
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text(
                                text = "Stars & Achievements",
                                style = MaterialTheme.typography.titleMedium,
                                color = AdventureColors.InkDark,
                            )
                            Text(
                                text = "${overview.unlockedAchievementsCount} of ${overview.achievements.size} badges unlocked",
                                style = MaterialTheme.typography.bodyMedium,
                                color = AdventureColors.InkMuted,
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = AdventureColors.StarYellow,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${overview.totalStarsEarned}",
                            style = MaterialTheme.typography.titleLarge,
                            color = AdventureColors.InkDark,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
        }
    }
}
