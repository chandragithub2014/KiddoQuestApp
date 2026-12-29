package com.kidslearningadventure.feature.parental

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kidslearningadventure.core.ui.components.AdventureSkyBackground
import com.kidslearningadventure.core.ui.components.AdventureTopBar
import com.kidslearningadventure.core.ui.components.KidCard
import com.kidslearningadventure.core.ui.theme.AdventureColors
import com.kidslearningadventure.domain.model.AppSettings
import com.kidslearningadventure.domain.model.LevelAttemptRecord
import com.kidslearningadventure.domain.model.LevelStatus
import com.kidslearningadventure.domain.model.LevelSummary
import com.kidslearningadventure.domain.model.PassingRuleType

@Composable
fun ParentDashboardScreen(
    onBack: () -> Unit,
    viewModel: ParentDashboardViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var isParentVerified by remember { mutableStateOf(false) }
    var challenge by remember { mutableStateOf(ParentalChallengeGenerator.generate()) }
    var showWrongAttemptMessage by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }
    var showResetTodayConfirmation by remember { mutableStateOf(false) }

    AdventureSkyBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            AdventureTopBar(
                title = if (isParentVerified) "Parent Dashboard" else "Parent Check",
                onBackClick = onBack,
            )

            if (!isParentVerified) {
                ParentalGateContent(
                    challenge = challenge,
                    showWrongAttemptMessage = showWrongAttemptMessage,
                    onSelectOption = { answer ->
                        if (answer == challenge.correctAnswer) {
                            showWrongAttemptMessage = false
                            isParentVerified = true
                        } else {
                            showWrongAttemptMessage = true
                            challenge = ParentalChallengeGenerator.generate()
                        }
                    },
                    onRefreshChallenge = {
                        showWrongAttemptMessage = false
                        challenge = ParentalChallengeGenerator.generate()
                    },
                )
            } else {
                ParentDashboardContent(
                    uiState = uiState,
                    onToggleVoice = viewModel::toggleVoice,
                    onToggleMusic = viewModel::toggleMusic,
                    onToggleSfx = viewModel::toggleSfx,
                    onMusicVolumeChange = viewModel::updateMusicVolume,
                    onSfxVolumeChange = viewModel::updateSfxVolume,
                    onTestAudio = viewModel::testAudioSample,
                    onToggleDailyLimit = viewModel::toggleDailyLimit,
                    onDailyLimitChange = viewModel::updateDailyPlaytimeLimit,
                    onResetTodayPlaytime = {
                        viewModel.resetTodayPlaytime()
                        showResetTodayConfirmation = true
                    },
                    onRequestResetAll = { showResetDialog = true },
                )
            }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = {
                Text(
                    text = "Reset All Game Progress?",
                    fontWeight = FontWeight.ExtraBold,
                )
            },
            text = {
                Text(
                    text = "This permanently resets all earned stars, achievements, educational scores, attempt history, and playtime counters, returning the adventure to Level 1.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.resetAllProgress()
                        showResetDialog = false
                    },
                ) {
                    Text(
                        text = "Yes, Reset All",
                        color = AdventureColors.BerryCoral,
                        fontWeight = FontWeight.Bold,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }

    if (showResetTodayConfirmation) {
        AlertDialog(
            onDismissRequest = { showResetTodayConfirmation = false },
            title = {
                Text(
                    text = "Today's Timer Reset",
                    fontWeight = FontWeight.ExtraBold,
                )
            },
            text = {
                Text("Today's playtime timer has been reset to 0 minutes. Your child can continue playing right away.")
            },
            confirmButton = {
                TextButton(onClick = { showResetTodayConfirmation = false }) {
                    Text("OK", fontWeight = FontWeight.Bold)
                }
            },
        )
    }
}

@Composable
private fun ParentalGateContent(
    challenge: ParentalChallenge,
    showWrongAttemptMessage: Boolean,
    onSelectOption: (Int) -> Unit,
    onRefreshChallenge: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        KidCard(
            modifier = Modifier.fillMaxWidth(),
            borderColor = AdventureColors.OceanBlue,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = AdventureColors.OceanBlue.copy(alpha = 0.16f),
                    modifier = Modifier.size(48.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = "Parent Gate",
                            tint = AdventureColors.OceanBlueShadow,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Adults Only",
                        style = MaterialTheme.typography.titleLarge,
                        color = AdventureColors.InkDark,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = "Solve this quick math check to enter",
                        style = MaterialTheme.typography.bodyMedium,
                        color = AdventureColors.InkMuted,
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = AdventureColors.SoftSurface,
                border = BorderStroke(1.5.dp, AdventureColors.CardBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = challenge.questionText,
                    style = MaterialTheme.typography.headlineMedium,
                    color = AdventureColors.InkDark,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 18.dp, horizontal = 12.dp),
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            val firstRow = challenge.options.take(2)
            val secondRow = challenge.options.drop(2)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                firstRow.forEach { option ->
                    ParentGateOptionButton(
                        value = option,
                        onClick = { onSelectOption(option) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                secondRow.forEach { option ->
                    ParentGateOptionButton(
                        value = option,
                        onClick = { onSelectOption(option) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            if (showWrongAttemptMessage) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "That wasn't quite right. Here is a fresh question to try.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AdventureColors.BerryCoral,
                    fontWeight = FontWeight.Bold,
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            TextButton(
                onClick = onRefreshChallenge,
                modifier = Modifier.align(Alignment.End),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("New Question")
            }
        }
    }
}

@Composable
private fun ParentGateOptionButton(
    value: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(2.dp, AdventureColors.OceanBlue),
        modifier = modifier.height(54.dp),
    ) {
        Text(
            text = "$value",
            style = MaterialTheme.typography.titleLarge,
            color = AdventureColors.InkDark,
            fontWeight = FontWeight.ExtraBold,
        )
    }
}

@Composable
private fun ParentDashboardContent(
    uiState: ParentDashboardUiState,
    onToggleVoice: (Boolean) -> Unit,
    onToggleMusic: (Boolean) -> Unit,
    onToggleSfx: (Boolean) -> Unit,
    onMusicVolumeChange: (Float) -> Unit,
    onSfxVolumeChange: (Float) -> Unit,
    onTestAudio: () -> Unit,
    onToggleDailyLimit: (Boolean) -> Unit,
    onDailyLimitChange: (Int) -> Unit,
    onResetTodayPlaytime: () -> Unit,
    onRequestResetAll: () -> Unit,
) {
    val overview = uiState.overview
    val settings = uiState.settings
    val levelsByNumber = remember(overview?.levels) {
        overview?.levels.orEmpty().associateBy { it.levelNumber }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // 1. Overview KPI Grid
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            DashboardKpiCard(
                label = "Levels Completed",
                value = "${overview?.completedLevelsCount ?: 0} / ${overview?.totalLevelsCount ?: 12}",
                accentColor = AdventureColors.LeafGreen,
                modifier = Modifier.weight(1f),
            )
            DashboardKpiCard(
                label = "Total Stars",
                value = "${overview?.totalStarsEarned ?: 0} / ${overview?.maxPossibleStars ?: 36}",
                accentColor = AdventureColors.SunGoldShadow,
                modifier = Modifier.weight(1f),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            DashboardKpiCard(
                label = "Today's Playtime",
                value = formatDurationMinutes(settings.todayPlaytimeSeconds),
                accentColor = AdventureColors.OceanBlue,
                modifier = Modifier.weight(1f),
            )
            DashboardKpiCard(
                label = "Total Playtime",
                value = formatDurationMinutes(settings.totalPlaytimeSeconds),
                accentColor = AdventureColors.GrapePurple,
                modifier = Modifier.weight(1f),
            )
        }

        // 2. Educational Scores Breakdown (Levels 2, 4, 6, 8, 10)
        KidCard(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.School,
                    contentDescription = null,
                    tint = AdventureColors.OceanBlueShadow,
                    modifier = Modifier.size(26.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Educational Scores",
                    style = MaterialTheme.typography.titleLarge,
                    color = AdventureColors.InkDark,
                    fontWeight = FontWeight.ExtraBold,
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Best scores across Numbers, Comparison, Counting, Spelling, Sight Words, Coloring & Sequences",
                style = MaterialTheme.typography.bodyMedium,
                color = AdventureColors.InkMuted,
            )
            Spacer(modifier = Modifier.height(12.dp))

            uiState.educationalLevels.forEachIndexed { index, level ->
                EducationalScoreRow(level = level)
                if (index < uiState.educationalLevels.lastIndex) {
                    HorizontalDivider(
                        color = AdventureColors.CardBorder,
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                }
            }
        }

        // 3. All Levels Summary
        KidCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "All ${overview?.totalLevelsCount ?: 12} Adventure Levels",
                style = MaterialTheme.typography.titleLarge,
                color = AdventureColors.InkDark,
                fontWeight = FontWeight.ExtraBold,
            )
            Spacer(modifier = Modifier.height(10.dp))

            overview?.levels.orEmpty().forEachIndexed { index, level ->
                AllLevelSummaryRow(level = level)
                if (index < (overview?.levels?.lastIndex ?: 0)) {
                    HorizontalDivider(
                        color = AdventureColors.CardBorder,
                        modifier = Modifier.padding(vertical = 6.dp),
                    )
                }
            }
        }

        // 4. Recent Activity Log
        KidCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Recent Activity",
                    style = MaterialTheme.typography.titleLarge,
                    color = AdventureColors.InkDark,
                    fontWeight = FontWeight.ExtraBold,
                )
                Text(
                    text = "${uiState.totalAttemptsCount} total",
                    style = MaterialTheme.typography.labelMedium,
                    color = AdventureColors.InkMuted,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))

            if (uiState.recentAttempts.isEmpty()) {
                Text(
                    text = "No completed attempts yet. Start Level 1 to begin tracking learning progress.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AdventureColors.InkMuted,
                )
            } else {
                uiState.recentAttempts.forEachIndexed { index, attempt ->
                    val levelInfo = levelsByNumber[attempt.levelNumber]
                    RecentAttemptRow(
                        attempt = attempt,
                        levelTitle = levelInfo?.title ?: "Level ${attempt.levelNumber}",
                        isRaceLevel = levelInfo?.passingRuleType == PassingRuleType.MAX_FINISH_POSITION,
                    )
                    if (index < uiState.recentAttempts.lastIndex) {
                        HorizontalDivider(
                            color = AdventureColors.CardBorder,
                            modifier = Modifier.padding(vertical = 6.dp),
                        )
                    }
                }
            }
        }

        // 5. Audio & Voice Controls
        KidCard(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = null,
                    tint = AdventureColors.OceanBlueShadow,
                    modifier = Modifier.size(26.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Audio & Voice Controls",
                    style = MaterialTheme.typography.titleLarge,
                    color = AdventureColors.InkDark,
                    fontWeight = FontWeight.ExtraBold,
                )
            }
            Spacer(modifier = Modifier.height(10.dp))

            ParentSettingSwitchRow(
                label = "Offline Voice Instructions",
                checked = settings.isVoiceEnabled,
                onCheckedChange = onToggleVoice,
            )

            ParentSettingSwitchRow(
                label = "Background Music",
                checked = settings.isMusicEnabled,
                onCheckedChange = onToggleMusic,
            )
            Text(
                text = "Music Volume: ${(settings.musicVolume * 100).toInt()}%",
                style = MaterialTheme.typography.bodyMedium,
                color = AdventureColors.InkMuted,
            )
            Slider(
                value = settings.musicVolume,
                onValueChange = onMusicVolumeChange,
                enabled = settings.isMusicEnabled,
            )

            ParentSettingSwitchRow(
                label = "Sound Effects",
                checked = settings.isSfxEnabled,
                onCheckedChange = onToggleSfx,
            )
            Text(
                text = "Sound Effects Volume: ${(settings.sfxVolume * 100).toInt()}%",
                style = MaterialTheme.typography.bodyMedium,
                color = AdventureColors.InkMuted,
            )
            Slider(
                value = settings.sfxVolume,
                onValueChange = onSfxVolumeChange,
                enabled = settings.isSfxEnabled,
            )

            Spacer(modifier = Modifier.height(6.dp))
            OutlinedButton(
                onClick = onTestAudio,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Test Voice & Sound Effects")
            }
        }

        // 6. Daily Playtime Limit Controls
        DailyPlaytimeCard(
            settings = settings,
            onToggleDailyLimit = onToggleDailyLimit,
            onDailyLimitChange = onDailyLimitChange,
            onResetTodayPlaytime = onResetTodayPlaytime,
        )

        // 7. Reset All Progress
        KidCard(
            modifier = Modifier.fillMaxWidth(),
            borderColor = AdventureColors.BerryCoral.copy(alpha = 0.5f),
        ) {
            Text(
                text = "Reset Adventure",
                style = MaterialTheme.typography.titleMedium,
                color = AdventureColors.InkDark,
                fontWeight = FontWeight.ExtraBold,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Start over from Level 1 with zero stars and fresh educational history.",
                style = MaterialTheme.typography.bodyMedium,
                color = AdventureColors.InkMuted,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onRequestResetAll,
                colors = ButtonDefaults.buttonColors(containerColor = AdventureColors.BerryCoral),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) {
                Icon(imageVector = Icons.Rounded.Refresh, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Reset All Game Progress",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
    }
}

@Composable
private fun DashboardKpiCard(
    label: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    KidCard(
        modifier = modifier,
        contentPadding = PaddingValues(14.dp),
        borderColor = accentColor.copy(alpha = 0.45f),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = AdventureColors.InkMuted,
            fontWeight = FontWeight.Bold,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            color = accentColor,
            fontWeight = FontWeight.ExtraBold,
        )
    }
}

@Composable
private fun EducationalScoreRow(level: LevelSummary) {
    val statusColor = when (level.status) {
        LevelStatus.COMPLETED -> AdventureColors.LeafGreen
        LevelStatus.UNLOCKED -> AdventureColors.OceanBlue
        LevelStatus.LOCKED -> AdventureColors.LockedGray
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "L${level.levelNumber}: ${level.title}",
                style = MaterialTheme.typography.titleMedium,
                color = AdventureColors.InkDark,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "Best: ${level.highestScore} / ${level.totalItems}  •  Pass: ${level.passingThreshold}+  •  ${level.attemptsCount} ${if (level.attemptsCount == 1) "try" else "tries"}",
                style = MaterialTheme.typography.bodyMedium,
                color = AdventureColors.InkMuted,
            )
        }

        Column(horizontalAlignment = Alignment.End) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                repeat(3) { idx ->
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = null,
                        tint = if (idx < level.starsEarned) AdventureColors.StarYellow else AdventureColors.StarEmpty,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Text(
                text = when (level.status) {
                    LevelStatus.COMPLETED -> "Passed"
                    LevelStatus.UNLOCKED -> "Active"
                    LevelStatus.LOCKED -> "Locked"
                },
                style = MaterialTheme.typography.labelMedium,
                color = statusColor,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun AllLevelSummaryRow(level: LevelSummary) {
    val bestLabel = when {
        level.attemptsCount == 0 -> "Not played"
        level.passingRuleType == PassingRuleType.MAX_FINISH_POSITION -> {
            val rank = level.highestScore.coerceAtLeast(1)
            "Best Rank: #$rank"
        }
        else -> "Best: ${level.highestScore} / ${level.targetScore}"
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            shape = CircleShape,
            color = when (level.status) {
                LevelStatus.COMPLETED -> AdventureColors.LeafGreen
                LevelStatus.UNLOCKED -> AdventureColors.OceanBlue
                LevelStatus.LOCKED -> AdventureColors.LockedGray
            },
            modifier = Modifier.size(30.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (level.status == LevelStatus.LOCKED) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = "Locked",
                        tint = Color.White,
                        modifier = Modifier.size(15.dp),
                    )
                } else {
                    Text(
                        text = "${level.levelNumber}",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = level.title,
                style = MaterialTheme.typography.bodyLarge,
                color = AdventureColors.InkDark,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "$bestLabel • ${level.attemptsCount} ${if (level.attemptsCount == 1) "attempt" else "attempts"}",
                style = MaterialTheme.typography.bodyMedium,
                color = AdventureColors.InkMuted,
            )
        }

        if (level.status == LevelStatus.COMPLETED) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = "Completed",
                tint = AdventureColors.LeafGreen,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun RecentAttemptRow(
    attempt: LevelAttemptRecord,
    levelTitle: String,
    isRaceLevel: Boolean,
) {
    val scoreText = if (isRaceLevel) {
        "Finished #${attempt.score}"
    } else {
        "Score ${attempt.score} / ${attempt.maxScore}"
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "L${attempt.levelNumber} • $levelTitle",
                style = MaterialTheme.typography.bodyLarge,
                color = AdventureColors.InkDark,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "$scoreText • ${attempt.durationSeconds}s",
                style = MaterialTheme.typography.bodyMedium,
                color = AdventureColors.InkMuted,
            )
        }

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (attempt.passed) {
                AdventureColors.LeafGreen.copy(alpha = 0.16f)
            } else {
                AdventureColors.BerryCoral.copy(alpha = 0.16f)
            },
        ) {
            Text(
                text = if (attempt.passed) "Passed ★${attempt.starsAwarded}" else "Retry",
                style = MaterialTheme.typography.labelMedium,
                color = if (attempt.passed) AdventureColors.LeafGreenShadow else AdventureColors.BerryCoralShadow,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
    }
}

@Composable
private fun DailyPlaytimeCard(
    settings: AppSettings,
    onToggleDailyLimit: (Boolean) -> Unit,
    onDailyLimitChange: (Int) -> Unit,
    onResetTodayPlaytime: () -> Unit,
) {
    val usedProgress = (settings.todayPlaytimeSeconds.toFloat() /
        settings.dailyPlaytimeLimitSeconds.coerceAtLeast(60L).toFloat()).coerceIn(0f, 1f)

    KidCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.Schedule,
                contentDescription = null,
                tint = AdventureColors.OceanBlueShadow,
                modifier = Modifier.size(26.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Daily Playtime Limit",
                style = MaterialTheme.typography.titleLarge,
                color = AdventureColors.InkDark,
                fontWeight = FontWeight.ExtraBold,
            )
        }
        Spacer(modifier = Modifier.height(8.dp))

        ParentSettingSwitchRow(
            label = "Enable Daily Limit",
            checked = settings.isDailyLimitEnabled,
            onCheckedChange = onToggleDailyLimit,
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "Daily Limit: ${settings.dailyPlaytimeLimitMinutes} minutes",
            style = MaterialTheme.typography.titleMedium,
            color = AdventureColors.InkDark,
            fontWeight = FontWeight.Bold,
        )
        Slider(
            value = settings.dailyPlaytimeLimitMinutes.toFloat(),
            onValueChange = { onDailyLimitChange(it.toInt()) },
            valueRange = 10f..120f,
            steps = 21,
            enabled = settings.isDailyLimitEnabled,
        )

        Text(
            text = "Used today: ${formatDurationMinutes(settings.todayPlaytimeSeconds)} of ${settings.dailyPlaytimeLimitMinutes} min",
            style = MaterialTheme.typography.bodyMedium,
            color = if (settings.isDailyPlaytimeLimitReached) {
                AdventureColors.BerryCoral
            } else {
                AdventureColors.InkMuted
            },
            fontWeight = if (settings.isDailyPlaytimeLimitReached) FontWeight.Bold else FontWeight.Normal,
        )
        Spacer(modifier = Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { usedProgress },
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(6.dp)),
            color = if (settings.isDailyPlaytimeLimitReached) AdventureColors.BerryCoral else AdventureColors.OceanBlue,
            trackColor = AdventureColors.StarEmpty,
            strokeCap = StrokeCap.Round,
        )

        Spacer(modifier = Modifier.height(12.dp))
        OutlinedButton(
            onClick = onResetTodayPlaytime,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Reset Today's Timer (Grant More Time)")
        }
    }
}

@Composable
private fun ParentSettingSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = AdventureColors.InkDark,
            modifier = Modifier.weight(1f),
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

private fun formatDurationMinutes(seconds: Long): String {
    val totalMinutes = seconds / 60L
    val hours = totalMinutes / 60L
    val mins = totalMinutes % 60L
    return when {
        hours > 0L -> "${hours}h ${mins}m"
        totalMinutes == 0L && seconds > 0L -> "<1 min"
        else -> "$totalMinutes min"
    }
}
