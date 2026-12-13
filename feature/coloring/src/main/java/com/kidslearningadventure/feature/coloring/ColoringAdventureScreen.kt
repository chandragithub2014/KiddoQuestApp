package com.kidslearningadventure.feature.coloring

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.FormatColorFill
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kidslearningadventure.core.ui.components.AdventureSkyBackground
import com.kidslearningadventure.core.ui.components.Chunky3DButton
import com.kidslearningadventure.core.ui.components.KidCard
import com.kidslearningadventure.core.ui.theme.AdventureColors
import com.kidslearningadventure.domain.model.LevelEvaluationResult

@Composable
fun ColoringAdventureScreen(
    onBack: () -> Unit,
    onCompleted: (LevelEvaluationResult) -> Unit,
    initialSceneId: String? = null,
    viewModel: ColoringAdventureViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(initialSceneId) {
        viewModel.initialize(initialSceneId)
    }

    // Guard against accidental hardware/gesture back exits while the child is actively painting
    BackHandler(enabled = state.hasUnsavedWork) {
        viewModel.toggleExitConfirmDialog(true)
    }

    AdventureSkyBackground {
        if (state.isLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = AdventureColors.BerryCoral)
            }
        } else {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding(),
            ) {
                val isWideLayout = maxWidth > maxHeight && maxWidth >= 600.dp

                if (isWideLayout) {
                    LandscapeColoringLayout(
                        state = state,
                        onRequestBack = {
                            if (state.hasUnsavedWork) {
                                viewModel.toggleExitConfirmDialog(true)
                            } else {
                                onBack()
                            }
                        },
                        onReplayVoice = viewModel::replayVoiceInstruction,
                        onOpenReference = { viewModel.toggleReferenceDialog(true) },
                        onOpenScenePicker = { viewModel.toggleScenePickerDialog(true) },
                        onFocusRegion = viewModel::focusRegion,
                        onActionCommitted = viewModel::onActionCommitted,
                        onSelectTool = viewModel::selectTool,
                        onSelectColor = viewModel::selectColor,
                        onSelectBrushSize = viewModel::selectBrushSize,
                        onUndo = viewModel::undo,
                        onRedo = viewModel::redo,
                        onRequestClear = { viewModel.toggleClearConfirmDialog(true) },
                    )
                } else {
                    PortraitColoringLayout(
                        state = state,
                        onRequestBack = {
                            if (state.hasUnsavedWork) {
                                viewModel.toggleExitConfirmDialog(true)
                            } else {
                                onBack()
                            }
                        },
                        onReplayVoice = viewModel::replayVoiceInstruction,
                        onOpenReference = { viewModel.toggleReferenceDialog(true) },
                        onOpenScenePicker = { viewModel.toggleScenePickerDialog(true) },
                        onFocusRegion = viewModel::focusRegion,
                        onActionCommitted = viewModel::onActionCommitted,
                        onSelectTool = viewModel::selectTool,
                        onSelectColor = viewModel::selectColor,
                        onSelectBrushSize = viewModel::selectBrushSize,
                        onUndo = viewModel::undo,
                        onRedo = viewModel::redo,
                        onRequestClear = { viewModel.toggleClearConfirmDialog(true) },
                    )
                }

                // Celebration overlay when all required regions are correctly painted
                val evaluation = state.completedEvaluation
                AnimatedVisibility(
                    visible = state.isCompletedCelebration && evaluation != null,
                    enter = fadeIn() + scaleIn(initialScale = 0.88f),
                    exit = fadeOut(),
                ) {
                    if (evaluation != null) {
                        PaintingCompletionOverlay(
                            scene = state.scene,
                            actions = state.actions,
                            evaluation = evaluation,
                            onCollectStars = { onCompleted(evaluation) },
                            onPaintAnother = { viewModel.toggleScenePickerDialog(true) },
                        )
                    }
                }
            }
        }
    }

    // Reference Guide Dialog
    if (state.showReferenceDialog) {
        ReferenceGuideDialog(
            scene = state.scene,
            validationByRegion = state.validationByRegion,
            onSpeakInstruction = { region -> viewModel.focusRegion(region.id) },
            onDismiss = { viewModel.toggleReferenceDialog(false) },
        )
    }

    // Clear Canvas Confirmation Dialog
    if (state.showClearConfirmDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.toggleClearConfirmDialog(false) },
            title = {
                Text(
                    text = "Clear Painting?",
                    fontWeight = FontWeight.ExtraBold,
                    color = AdventureColors.InkDark,
                )
            },
            text = {
                Text(
                    text = "This will erase all colors on your ${state.scene.title} picture so you can start fresh.",
                    color = AdventureColors.InkMuted,
                )
            },
            confirmButton = {
                TextButton(onClick = viewModel::confirmClearCanvas) {
                    Text("Yes, Clear", color = AdventureColors.BerryCoral, fontWeight = FontWeight.ExtraBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.toggleClearConfirmDialog(false) }) {
                    Text("Keep Painting", color = AdventureColors.OceanBlue, fontWeight = FontWeight.Bold)
                }
            },
        )
    }

    // Accidental Exit Confirmation Dialog
    if (state.showExitConfirmDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.toggleExitConfirmDialog(false) },
            title = {
                Text(
                    text = "Leave Painting?",
                    fontWeight = FontWeight.ExtraBold,
                    color = AdventureColors.InkDark,
                )
            },
            text = {
                Text(
                    text = "Your painting progress is saved automatically so you can finish it anytime!",
                    color = AdventureColors.InkMuted,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.toggleExitConfirmDialog(false)
                        onBack()
                    },
                ) {
                    Text("Leave", color = AdventureColors.BerryCoral, fontWeight = FontWeight.ExtraBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.toggleExitConfirmDialog(false) }) {
                    Text("Keep Painting", color = AdventureColors.LeafGreen, fontWeight = FontWeight.ExtraBold)
                }
            },
        )
    }

    // Picture / Scene Chooser Dialog
    if (state.showScenePickerDialog) {
        ScenePickerDialog(
            scenes = state.availableScenes,
            currentSceneId = state.scene.id,
            completedSceneIds = state.completedSceneIds,
            onSelectScene = viewModel::selectScene,
            onDismiss = { viewModel.toggleScenePickerDialog(false) },
        )
    }
}

@Composable
private fun PortraitColoringLayout(
    state: ColoringAdventureUiState,
    onRequestBack: () -> Unit,
    onReplayVoice: () -> Unit,
    onOpenReference: () -> Unit,
    onOpenScenePicker: () -> Unit,
    onFocusRegion: (String) -> Unit,
    onActionCommitted: (ColoringAction) -> Unit,
    onSelectTool: (PaintingTool) -> Unit,
    onSelectColor: (ColoringColor) -> Unit,
    onSelectBrushSize: (BrushSize) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onRequestClear: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ColoringTopBar(
            sceneTitle = state.scene.title,
            completedCount = state.completedRegionsCount,
            totalCount = state.totalRegionsCount,
            onBackClick = onRequestBack,
            onReferenceClick = onOpenReference,
            onPicturesClick = onOpenScenePicker,
        )

        GuidedInstructionStrip(
            scene = state.scene,
            activeRegion = state.activeRegion,
            validationByRegion = state.validationByRegion,
            feedbackMessage = state.feedbackMessage,
            isFeedbackPositive = state.isFeedbackPositive,
            onReplayVoice = onReplayVoice,
            onFocusRegion = onFocusRegion,
            onOpenReference = onOpenReference,
        )

        // Centered responsive square canvas occupying available middle space
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.Center,
        ) {
            PaintingCanvasCard(
                scene = state.scene,
                actions = state.actions,
                selectedTool = state.selectedTool,
                selectedColor = state.selectedColor,
                selectedBrushSize = state.selectedBrushSize,
                highlightedRegionId = state.activeRegionId,
                isInteractive = !state.isCompletedCelebration,
                onActionCommitted = onActionCommitted,
                modifier = Modifier
                    .fillMaxHeight()
                    .aspectRatio(1f, matchHeightConstraintsFirst = true),
            )
        }

        PaintingToolbarCard(
            selectedTool = state.selectedTool,
            selectedColor = state.selectedColor,
            selectedBrushSize = state.selectedBrushSize,
            canUndo = state.canUndo,
            canRedo = state.canRedo,
            canClear = state.actions.isNotEmpty() && !state.isCompletedCelebration,
            onSelectTool = onSelectTool,
            onSelectColor = onSelectColor,
            onSelectBrushSize = onSelectBrushSize,
            onUndo = onUndo,
            onRedo = onRedo,
            onRequestClear = onRequestClear,
        )
    }
}

@Composable
private fun LandscapeColoringLayout(
    state: ColoringAdventureUiState,
    onRequestBack: () -> Unit,
    onReplayVoice: () -> Unit,
    onOpenReference: () -> Unit,
    onOpenScenePicker: () -> Unit,
    onFocusRegion: (String) -> Unit,
    onActionCommitted: (ColoringAction) -> Unit,
    onSelectTool: (PaintingTool) -> Unit,
    onSelectColor: (ColoringColor) -> Unit,
    onSelectBrushSize: (BrushSize) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onRequestClear: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Left side: Large painting canvas
        Box(
            modifier = Modifier
                .weight(1.1f)
                .fillMaxHeight(),
            contentAlignment = Alignment.Center,
        ) {
            PaintingCanvasCard(
                scene = state.scene,
                actions = state.actions,
                selectedTool = state.selectedTool,
                selectedColor = state.selectedColor,
                selectedBrushSize = state.selectedBrushSize,
                highlightedRegionId = state.activeRegionId,
                isInteractive = !state.isCompletedCelebration,
                onActionCommitted = onActionCommitted,
                modifier = Modifier
                    .fillMaxHeight()
                    .aspectRatio(1f, matchHeightConstraintsFirst = true),
            )
        }

        // Right side: Top controls, guided instruction + side-by-side reference thumbnail, and toolbar
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ColoringTopBar(
                sceneTitle = state.scene.title,
                completedCount = state.completedRegionsCount,
                totalCount = state.totalRegionsCount,
                onBackClick = onRequestBack,
                onReferenceClick = onOpenReference,
                onPicturesClick = onOpenScenePicker,
            )

            GuidedInstructionStrip(
                scene = state.scene,
                activeRegion = state.activeRegion,
                validationByRegion = state.validationByRegion,
                feedbackMessage = state.feedbackMessage,
                isFeedbackPositive = state.isFeedbackPositive,
                onReplayVoice = onReplayVoice,
                onFocusRegion = onFocusRegion,
                onOpenReference = onOpenReference,
            )

            Spacer(modifier = Modifier.weight(1f))

            PaintingToolbarCard(
                selectedTool = state.selectedTool,
                selectedColor = state.selectedColor,
                selectedBrushSize = state.selectedBrushSize,
                canUndo = state.canUndo,
                canRedo = state.canRedo,
                canClear = state.actions.isNotEmpty() && !state.isCompletedCelebration,
                onSelectTool = onSelectTool,
                onSelectColor = onSelectColor,
                onSelectBrushSize = onSelectBrushSize,
                onUndo = onUndo,
                onRedo = onRedo,
                onRequestClear = onRequestClear,
            )
        }
    }
}

@Composable
private fun ColoringTopBar(
    sceneTitle: String,
    completedCount: Int,
    totalCount: Int,
    onBackClick: () -> Unit,
    onReferenceClick: () -> Unit,
    onPicturesClick: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            onClick = onBackClick,
            shape = CircleShape,
            color = AdventureColors.CreamCard,
            border = BorderStroke(2.dp, AdventureColors.CardBorder),
            shadowElevation = 3.dp,
            modifier = Modifier.size(44.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = AdventureColors.InkDark,
                    modifier = Modifier.size(24.dp),
                )
            }
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = sceneTitle,
                style = MaterialTheme.typography.titleMedium,
                color = AdventureColors.InkDark,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "$completedCount of $totalCount areas painted",
                style = MaterialTheme.typography.bodySmall,
                color = AdventureColors.InkMuted,
                fontWeight = FontWeight.Bold,
            )
        }

        // Reference Guide button
        Surface(
            onClick = onReferenceClick,
            shape = RoundedCornerShape(16.dp),
            color = AdventureColors.SunGold,
            border = BorderStroke(2.dp, AdventureColors.SunGoldShadow),
            shadowElevation = 2.dp,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Image,
                    contentDescription = "Color Guide",
                    tint = AdventureColors.InkDark,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "Guide",
                    style = MaterialTheme.typography.labelMedium,
                    color = AdventureColors.InkDark,
                    fontWeight = FontWeight.ExtraBold,
                )
            }
        }

        // Picture picker button so kids can try multiple illustrations
        Surface(
            onClick = onPicturesClick,
            shape = RoundedCornerShape(16.dp),
            color = AdventureColors.CreamCard,
            border = BorderStroke(2.dp, AdventureColors.CardBorder),
            shadowElevation = 2.dp,
        ) {
            Box(
                modifier = Modifier.padding(8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Collections,
                    contentDescription = "Choose Picture",
                    tint = AdventureColors.GrapePurple,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun GuidedInstructionStrip(
    scene: ColoringScene,
    activeRegion: PaintableRegion?,
    validationByRegion: Map<String, RegionValidationResult>,
    feedbackMessage: String?,
    isFeedbackPositive: Boolean,
    onReplayVoice: () -> Unit,
    onFocusRegion: (String) -> Unit,
    onOpenReference: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = AdventureColors.CreamCard,
        border = BorderStroke(2.dp, AdventureColors.CardBorder),
        shadowElevation = 3.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Live color-guide mini thumbnail right beside the instruction
                Surface(
                    onClick = onOpenReference,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(2.dp, AdventureColors.SunGold),
                    modifier = Modifier.size(48.dp),
                ) {
                    AndroidView(
                        factory = { ctx ->
                            ColoringCanvasView(ctx).apply {
                                isReferencePreview = true
                                isInteractionEnabled = false
                            }
                        },
                        update = { view ->
                            view.scene = scene
                            view.isReferencePreview = true
                        },
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                // Active instruction text + expected color swatch
                if (activeRegion != null) {
                    val expectedSwatch = Color(activeRegion.expectedColor.argb)
                    val swatchBorder = if (activeRegion.expectedColor == ColoringColor.WHITE) {
                        AdventureColors.InkMuted
                    } else {
                        Color.White
                    }
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(expectedSwatch)
                            .border(2.5.dp, swatchBorder, CircleShape),
                    )

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = activeRegion.instructionText,
                            style = MaterialTheme.typography.titleMedium,
                            color = AdventureColors.InkDark,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 2,
                        )
                        if (!feedbackMessage.isNullOrBlank()) {
                            Text(
                                text = feedbackMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isFeedbackPositive) {
                                    AdventureColors.LeafGreenShadow
                                } else {
                                    AdventureColors.TangerineShadow
                                },
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                } else {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "All areas painted!",
                            style = MaterialTheme.typography.titleMedium,
                            color = AdventureColors.LeafGreenShadow,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                }

                // Replay voice instruction button
                Surface(
                    onClick = onReplayVoice,
                    shape = CircleShape,
                    color = AdventureColors.OceanBlue,
                    shadowElevation = 2.dp,
                    modifier = Modifier.size(42.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = "Replay voice instruction",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }

            // Interactive color-coded checklist chips for every region in the illustration
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                scene.regions.forEach { region ->
                    val status = validationByRegion[region.id]?.status ?: RegionValidationStatus.UNPAINTED
                    val isSelected = activeRegion?.id == region.id
                    val chipBg = when (status) {
                        RegionValidationStatus.COMPLETED -> Color(0xFFE1F7E3)
                        RegionValidationStatus.WRONG_COLOR -> Color(0xFFFFF3E0)
                        else -> if (isSelected) Color(0xFFE3F2FD) else AdventureColors.SoftSurface
                    }
                    val chipBorder = when {
                        status == RegionValidationStatus.COMPLETED -> AdventureColors.LeafGreen
                        status == RegionValidationStatus.WRONG_COLOR -> AdventureColors.Tangerine
                        isSelected -> AdventureColors.OceanBlue
                        else -> AdventureColors.CardBorder
                    }

                    Surface(
                        onClick = { onFocusRegion(region.id) },
                        shape = RoundedCornerShape(14.dp),
                        color = chipBg,
                        border = BorderStroke(1.5.dp, chipBorder),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            if (status == RegionValidationStatus.COMPLETED) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Completed",
                                    tint = AdventureColors.LeafGreen,
                                    modifier = Modifier.size(15.dp),
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(13.dp)
                                        .clip(CircleShape)
                                        .background(Color(region.expectedColor.argb))
                                        .border(1.dp, AdventureColors.InkDark.copy(alpha = 0.35f), CircleShape),
                                )
                            }
                            Text(
                                text = region.displayName.replaceFirstChar { it.uppercase() },
                                style = MaterialTheme.typography.labelSmall,
                                color = AdventureColors.InkDark,
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PaintingCanvasCard(
    scene: ColoringScene,
    actions: List<ColoringAction>,
    selectedTool: PaintingTool,
    selectedColor: ColoringColor,
    selectedBrushSize: BrushSize,
    highlightedRegionId: String?,
    isInteractive: Boolean,
    onActionCommitted: (ColoringAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(26.dp),
        color = Color.White,
        border = BorderStroke(3.dp, AdventureColors.CardBorder),
        shadowElevation = 6.dp,
    ) {
        AndroidView(
            factory = { ctx ->
                ColoringCanvasView(ctx).apply {
                    this.scene = scene
                    this.actions = actions
                    this.selectedTool = selectedTool
                    this.selectedColor = selectedColor
                    this.selectedBrushSize = selectedBrushSize
                    this.highlightedRegionId = highlightedRegionId
                    this.isInteractionEnabled = isInteractive
                    this.onActionCommitted = onActionCommitted
                }
            },
            update = { view ->
                view.scene = scene
                view.actions = actions
                view.selectedTool = selectedTool
                view.selectedColor = selectedColor
                view.selectedBrushSize = selectedBrushSize
                view.highlightedRegionId = highlightedRegionId
                view.isInteractionEnabled = isInteractive
                view.onActionCommitted = onActionCommitted
            },
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(24.dp)),
        )
    }
}

@Composable
private fun PaintingToolbarCard(
    selectedTool: PaintingTool,
    selectedColor: ColoringColor,
    selectedBrushSize: BrushSize,
    canUndo: Boolean,
    canRedo: Boolean,
    canClear: Boolean,
    onSelectTool: (PaintingTool) -> Unit,
    onSelectColor: (ColoringColor) -> Unit,
    onSelectBrushSize: (BrushSize) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onRequestClear: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = AdventureColors.CreamCard,
        border = BorderStroke(2.dp, AdventureColors.CardBorder),
        shadowElevation = 4.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Row 1: Painting tools + Undo / Redo / Clear + Brush Sizes
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ToolButton(
                    icon = Icons.Rounded.FormatColorFill,
                    label = "Fill",
                    selected = selectedTool == PaintingTool.FILL,
                    accentColor = AdventureColors.OceanBlue,
                    onClick = { onSelectTool(PaintingTool.FILL) },
                )
                ToolButton(
                    icon = Icons.Rounded.Brush,
                    label = "Brush",
                    selected = selectedTool == PaintingTool.BRUSH,
                    accentColor = AdventureColors.GrapePurple,
                    onClick = { onSelectTool(PaintingTool.BRUSH) },
                )
                ToolButton(
                    icon = Icons.Rounded.CleaningServices,
                    label = "Eraser",
                    selected = selectedTool == PaintingTool.ERASER,
                    accentColor = AdventureColors.BerryCoral,
                    onClick = { onSelectTool(PaintingTool.ERASER) },
                )

                // Brush size dots (active for Brush & Eraser)
                if (selectedTool == PaintingTool.BRUSH || selectedTool == PaintingTool.ERASER) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(AdventureColors.SoftSurface)
                            .border(1.5.dp, AdventureColors.CardBorder, RoundedCornerShape(14.dp))
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        BrushSize.entries.forEach { size ->
                            val isSelected = selectedBrushSize == size
                            val dotSize = when (size) {
                                BrushSize.SMALL -> 10.dp
                                BrushSize.MEDIUM -> 16.dp
                                BrushSize.LARGE -> 22.dp
                            }
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isSelected) AdventureColors.SunGold else Color.Transparent,
                                    )
                                    .clickable { onSelectBrushSize(size) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(dotSize)
                                        .clip(CircleShape)
                                        .background(AdventureColors.InkDark),
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.width(2.dp))

                ActionIconButton(
                    icon = Icons.AutoMirrored.Rounded.Undo,
                    contentDescription = "Undo",
                    enabled = canUndo,
                    onClick = onUndo,
                )
                ActionIconButton(
                    icon = Icons.AutoMirrored.Rounded.Redo,
                    contentDescription = "Redo",
                    enabled = canRedo,
                    onClick = onRedo,
                )
                ActionIconButton(
                    icon = Icons.Rounded.DeleteSweep,
                    contentDescription = "Clear Canvas",
                    enabled = canClear,
                    tint = AdventureColors.BerryCoral,
                    onClick = onRequestClear,
                )
            }

            // Row 2: 10 Bright Kid-Friendly Color Swatches (two neat rows of 5 for zero clipping)
            val allColors = ColoringColor.entries
            val firstRow = allColors.take(5)
            val secondRow = allColors.drop(5)

            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                ColorSwatchRow(
                    colors = firstRow,
                    selectedColor = selectedColor,
                    isEraserActive = selectedTool == PaintingTool.ERASER,
                    onSelectColor = onSelectColor,
                )
                ColorSwatchRow(
                    colors = secondRow,
                    selectedColor = selectedColor,
                    isEraserActive = selectedTool == PaintingTool.ERASER,
                    onSelectColor = onSelectColor,
                )
            }
        }
    }
}

@Composable
private fun ColorSwatchRow(
    colors: List<ColoringColor>,
    selectedColor: ColoringColor,
    isEraserActive: Boolean,
    onSelectColor: (ColoringColor) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        colors.forEach { colorOption ->
            val isSelected = selectedColor == colorOption && !isEraserActive
            val swatchColor = Color(colorOption.argb)
            val isLightColor = colorOption == ColoringColor.WHITE || colorOption == ColoringColor.YELLOW
            val checkTint = if (isLightColor) AdventureColors.InkDark else Color.White
            val borderColor = when {
                isSelected -> AdventureColors.InkDark
                colorOption == ColoringColor.WHITE -> AdventureColors.LockedGray
                else -> Color.White
            }

            Box(
                modifier = Modifier
                    .size(if (isSelected) 44.dp else 40.dp)
                    .clip(CircleShape)
                    .background(swatchColor)
                    .border(
                        width = if (isSelected) 3.5.dp else 2.dp,
                        color = borderColor,
                        shape = CircleShape,
                    )
                    .clickable { onSelectColor(colorOption) },
                contentAlignment = Alignment.Center,
            ) {
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "${colorOption.displayName} selected",
                        tint = checkTint,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ToolButton(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) accentColor else AdventureColors.SoftSurface,
        border = BorderStroke(
            width = 2.dp,
            color = if (selected) accentColor else AdventureColors.CardBorder,
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) Color.White else AdventureColors.InkDark,
                modifier = Modifier.size(19.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) Color.White else AdventureColors.InkDark,
                fontWeight = FontWeight.ExtraBold,
            )
        }
    }
}

@Composable
private fun ActionIconButton(
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean,
    tint: Color = AdventureColors.InkDark,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        color = if (enabled) AdventureColors.SoftSurface else Color(0xFFF1F5F8),
        border = BorderStroke(1.5.dp, AdventureColors.CardBorder),
        modifier = Modifier.size(38.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (enabled) tint else AdventureColors.LockedGray,
                modifier = Modifier.size(21.dp),
            )
        }
    }
}

@Composable
private fun ReferenceGuideDialog(
    scene: ColoringScene,
    validationByRegion: Map<String, RegionValidationResult>,
    onSpeakInstruction: (PaintableRegion) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        KidCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
        ) {
            Text(
                text = "Color Guide: ${scene.title}",
                style = MaterialTheme.typography.titleLarge,
                color = AdventureColors.InkDark,
                fontWeight = FontWeight.ExtraBold,
            )
            Spacer(modifier = Modifier.height(10.dp))

            // Completed reference illustration preview
            Surface(
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(2.dp, AdventureColors.SunGold),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.White),
                    contentAlignment = Alignment.Center,
                ) {
                    AndroidView(
                        factory = { ctx ->
                            ColoringCanvasView(ctx).apply {
                                this.scene = scene
                                this.isReferencePreview = true
                                this.isInteractionEnabled = false
                            }
                        },
                        update = { view ->
                            view.scene = scene
                            view.isReferencePreview = true
                        },
                        modifier = Modifier
                            .fillMaxHeight()
                            .aspectRatio(1f),
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Complete list of instructions with color dots + voice tap
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(scene.regions, key = { it.id }) { region ->
                    val done = validationByRegion[region.id]?.status == RegionValidationStatus.COMPLETED
                    Surface(
                        onClick = { onSpeakInstruction(region) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (done) Color(0xFFE8F9E9) else AdventureColors.SoftSurface,
                        border = BorderStroke(
                            1.5.dp,
                            if (done) AdventureColors.LeafGreen else AdventureColors.CardBorder,
                        ),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(Color(region.expectedColor.argb))
                                    .border(1.5.dp, AdventureColors.InkDark.copy(alpha = 0.35f), CircleShape),
                            )
                            Text(
                                text = region.instructionText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = AdventureColors.InkDark,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f),
                            )
                            if (done) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Done",
                                    tint = AdventureColors.LeafGreen,
                                    modifier = Modifier.size(20.dp),
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = "Hear instruction",
                                    tint = AdventureColors.OceanBlue,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Chunky3DButton(
                text = "Back to Painting",
                onClick = onDismiss,
                containerColor = AdventureColors.OceanBlue,
                shadowColor = AdventureColors.OceanBlueShadow,
                height = 52.dp,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun ScenePickerDialog(
    scenes: List<ColoringScene>,
    currentSceneId: String,
    completedSceneIds: Set<String>,
    onSelectScene: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        KidCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Palette,
                    contentDescription = null,
                    tint = AdventureColors.BerryCoral,
                    modifier = Modifier.size(28.dp),
                )
                Text(
                    text = "Pick a Picture",
                    style = MaterialTheme.typography.titleLarge,
                    color = AdventureColors.InkDark,
                    fontWeight = FontWeight.ExtraBold,
                )
            }
            Spacer(modifier = Modifier.height(10.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(scenes, key = { it.id }) { item ->
                    val isDone = item.id in completedSceneIds
                    val isCurrent = item.id == currentSceneId
                    Surface(
                        onClick = { onSelectScene(item.id) },
                        shape = RoundedCornerShape(16.dp),
                        color = if (isCurrent) Color(0xFFE3F2FD) else AdventureColors.SoftSurface,
                        border = BorderStroke(
                            2.dp,
                            when {
                                isCurrent -> AdventureColors.OceanBlue
                                isDone -> AdventureColors.LeafGreen
                                else -> AdventureColors.CardBorder
                            },
                        ),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.5.dp, AdventureColors.CardBorder),
                                modifier = Modifier.size(54.dp),
                            ) {
                                AndroidView(
                                    factory = { ctx ->
                                        ColoringCanvasView(ctx).apply {
                                            this.scene = item
                                            this.isReferencePreview = true
                                            this.isInteractionEnabled = false
                                        }
                                    },
                                    update = { view ->
                                        view.scene = item
                                        view.isReferencePreview = true
                                    },
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = AdventureColors.InkDark,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                                Text(
                                    text = item.difficultyLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AdventureColors.InkMuted,
                                )
                            }

                            if (isDone) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Painted",
                                    tint = AdventureColors.LeafGreen,
                                    modifier = Modifier.size(26.dp),
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Chunky3DButton(
                text = "Close",
                onClick = onDismiss,
                containerColor = AdventureColors.OceanBlue,
                shadowColor = AdventureColors.OceanBlueShadow,
                height = 50.dp,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun PaintingCompletionOverlay(
    scene: ColoringScene,
    actions: List<ColoringAction>,
    evaluation: LevelEvaluationResult,
    onCollectStars: () -> Unit,
    onPaintAnother: () -> Unit,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "painting_celebration")
    val starScale by infiniteTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "star_pulse",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AdventureColors.InkDark.copy(alpha = 0.55f))
            .padding(20.dp),
        contentAlignment = Alignment.Center,
    ) {
        KidCard(
            modifier = Modifier.fillMaxWidth(),
            borderColor = AdventureColors.SunGold,
            contentPadding = PaddingValues(20.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(evaluation.starsAwarded.coerceIn(1, 3)) {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = null,
                        tint = AdventureColors.StarYellow,
                        modifier = Modifier
                            .size(44.dp)
                            .scale(starScale),
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Amazing Painting!",
                style = MaterialTheme.typography.headlineMedium,
                color = AdventureColors.InkDark,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                text = "Your ${scene.title} artwork is saved in Rewards!",
                style = MaterialTheme.typography.bodyMedium,
                color = AdventureColors.InkMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(12.dp))
            Surface(
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(2.5.dp, AdventureColors.LeafGreen),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(185.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.White),
                    contentAlignment = Alignment.Center,
                ) {
                    AndroidView(
                        factory = { ctx ->
                            ColoringCanvasView(ctx).apply {
                                this.scene = scene
                                this.actions = actions
                                this.isReferencePreview = false
                                this.isInteractionEnabled = false
                            }
                        },
                        update = { view ->
                            view.scene = scene
                            view.actions = actions
                        },
                        modifier = Modifier
                            .fillMaxHeight()
                            .aspectRatio(1f),
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Chunky3DButton(
                text = "Collect Stars!",
                icon = Icons.Rounded.AutoAwesome,
                onClick = onCollectStars,
                containerColor = AdventureColors.LeafGreen,
                shadowColor = AdventureColors.LeafGreenShadow,
                height = 58.dp,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(8.dp))
            Chunky3DButton(
                text = "Paint Another Picture",
                icon = Icons.Rounded.Palette,
                onClick = onPaintAnother,
                containerColor = AdventureColors.GrapePurple,
                shadowColor = AdventureColors.GrapePurpleShadow,
                height = 52.dp,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
