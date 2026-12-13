package com.kidslearningadventure.feature.coloring

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kidslearningadventure.core.audio.AdventureAudioController
import com.kidslearningadventure.domain.model.LevelAttemptSubmission
import com.kidslearningadventure.domain.model.LevelEvaluationResult
import com.kidslearningadventure.domain.model.SavedColoringArtwork
import com.kidslearningadventure.domain.progression.LevelManager
import com.kidslearningadventure.domain.repository.ColoringRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

data class ColoringAdventureUiState(
    val isLoading: Boolean = true,
    val scene: ColoringScene = ColoringSceneCatalog.allScenes.first(),
    val actions: List<ColoringAction> = emptyList(),
    val redoStack: List<ColoringAction> = emptyList(),
    val selectedTool: PaintingTool = PaintingTool.FILL,
    val selectedColor: ColoringColor = ColoringColor.RED,
    val selectedBrushSize: BrushSize = BrushSize.MEDIUM,
    val validationByRegion: Map<String, RegionValidationResult> = emptyMap(),
    val activeRegionId: String? = null,
    val feedbackMessage: String? = null,
    val isFeedbackPositive: Boolean = true,
    val showReferenceDialog: Boolean = false,
    val showClearConfirmDialog: Boolean = false,
    val showExitConfirmDialog: Boolean = false,
    val showScenePickerDialog: Boolean = false,
    val isCompletedCelebration: Boolean = false,
    val completedEvaluation: LevelEvaluationResult? = null,
    val savedImagePath: String? = null,
    val completedSceneIds: Set<String> = emptySet(),
    val availableScenes: List<ColoringScene> = ColoringSceneCatalog.allScenes,
) {
    val completedRegionsCount: Int
        get() = validationByRegion.values.count { it.status == RegionValidationStatus.COMPLETED }

    val totalRegionsCount: Int
        get() = scene.regions.size

    val activeRegion: PaintableRegion?
        get() = scene.regions.firstOrNull { it.id == activeRegionId }
            ?: scene.regions.firstOrNull {
                validationByRegion[it.id]?.status != RegionValidationStatus.COMPLETED
            }

    val canUndo: Boolean get() = actions.isNotEmpty() && !isCompletedCelebration
    val canRedo: Boolean get() = redoStack.isNotEmpty() && !isCompletedCelebration
    val hasUnsavedWork: Boolean get() = actions.isNotEmpty() && !isCompletedCelebration
}

@HiltViewModel
class ColoringAdventureViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val coloringRepository: ColoringRepository,
    private val levelManager: LevelManager,
    private val audioController: AdventureAudioController,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ColoringAdventureUiState())
    val uiState: StateFlow<ColoringAdventureUiState> = _uiState.asStateFlow()

    private var initializedKey: String? = null
    private var sessionStartMillis: Long = System.currentTimeMillis()
    private var isSubmittingCompletion: Boolean = false

    fun initialize(requestedSceneId: String?) {
        val key = requestedSceneId ?: "__auto__"
        if (initializedKey == key && !_uiState.value.isLoading) return
        initializedKey = key

        viewModelScope.launch {
            val savedArtworks = coloringRepository.observeAllArtworks().first()
            val completedIds = savedArtworks.filter { it.isCompleted }.map { it.sceneId }.toSet()

            val chosenScene: ColoringScene
            val restoredActions: List<ColoringAction>

            if (!requestedSceneId.isNullOrBlank()) {
                chosenScene = ColoringSceneCatalog.sceneById(requestedSceneId)
                val existing = savedArtworks.firstOrNull { it.sceneId == chosenScene.id }
                // When replaying a completed painting from Rewards, start fresh so the child can repaint it!
                // If it was an unfinished draft, resume their strokes.
                restoredActions = if (existing != null && !existing.isCompleted) {
                    ColoringStateSerializer.decode(existing.serializedState)
                } else {
                    emptyList()
                }
            } else {
                // Resume an interrupted unfinished draft if one exists
                val inProgressDraft = savedArtworks
                    .filter { !it.isCompleted && it.serializedState.isNotBlank() }
                    .maxByOrNull { it.updatedAtEpochMillis }

                if (inProgressDraft != null) {
                    chosenScene = ColoringSceneCatalog.sceneById(inProgressDraft.sceneId)
                    restoredActions = ColoringStateSerializer.decode(inProgressDraft.serializedState)
                } else {
                    val lastPlayedId = savedArtworks.maxByOrNull { it.updatedAtEpochMillis }?.sceneId
                    chosenScene = ColoringSceneCatalog.pickNextScene(
                        completedSceneIds = completedIds,
                        lastPlayedSceneId = lastPlayedId,
                    )
                    restoredActions = emptyList()
                }
            }

            loadSceneIntoState(
                scene = chosenScene,
                initialActions = restoredActions,
                completedSceneIds = completedIds,
                speakOpeningInstruction = true,
            )
        }
    }

    fun selectScene(sceneId: String) {
        audioController.playTapSound()
        viewModelScope.launch {
            val savedArtworks = coloringRepository.observeAllArtworks().first()
            val completedIds = savedArtworks.filter { it.isCompleted }.map { it.sceneId }.toSet()
            val chosenScene = ColoringSceneCatalog.sceneById(sceneId)
            val existing = savedArtworks.firstOrNull { it.sceneId == sceneId }
            val restoredActions = if (existing != null && !existing.isCompleted) {
                ColoringStateSerializer.decode(existing.serializedState)
            } else {
                emptyList()
            }

            loadSceneIntoState(
                scene = chosenScene,
                initialActions = restoredActions,
                completedSceneIds = completedIds,
                speakOpeningInstruction = true,
            )
        }
    }

    private fun loadSceneIntoState(
        scene: ColoringScene,
        initialActions: List<ColoringAction>,
        completedSceneIds: Set<String>,
        speakOpeningInstruction: Boolean,
    ) {
        sessionStartMillis = System.currentTimeMillis()
        isSubmittingCompletion = false

        val validation = ColoringEngine.evaluateScene(scene, initialActions)
        val nextActive = pickNextActiveRegion(scene, validation, preferredRegionId = null)
        val defaultColor = nextActive?.expectedColor ?: ColoringColor.RED

        _uiState.value = ColoringAdventureUiState(
            isLoading = false,
            scene = scene,
            actions = initialActions,
            redoStack = emptyList(),
            selectedTool = PaintingTool.FILL,
            selectedColor = defaultColor,
            selectedBrushSize = BrushSize.MEDIUM,
            validationByRegion = validation,
            activeRegionId = nextActive?.id,
            feedbackMessage = if (initialActions.isNotEmpty()) {
                "Welcome back! Let's finish painting ${scene.title}!"
            } else {
                null
            },
            isFeedbackPositive = true,
            showScenePickerDialog = false,
            isCompletedCelebration = false,
            completedEvaluation = null,
            completedSceneIds = completedSceneIds,
        )

        if (speakOpeningInstruction && nextActive != null) {
            val prefix = if (initialActions.isNotEmpty()) {
                "Welcome back! "
            } else {
                "Let's paint the ${scene.title}! "
            }
            audioController.speak("$prefix${nextActive.instructionText}")
        }
    }

    fun selectTool(tool: PaintingTool) {
        audioController.playTapSound()
        _uiState.update { it.copy(selectedTool = tool) }
    }

    fun selectColor(color: ColoringColor) {
        audioController.playTapSound()
        _uiState.update { state ->
            // Automatically switch away from Eraser when the child picks a paint color
            val nextTool = if (state.selectedTool == PaintingTool.ERASER) {
                PaintingTool.FILL
            } else {
                state.selectedTool
            }
            state.copy(
                selectedColor = color,
                selectedTool = nextTool,
            )
        }
    }

    fun selectBrushSize(size: BrushSize) {
        audioController.playTapSound()
        _uiState.update { it.copy(selectedBrushSize = size) }
    }

    fun focusRegion(regionId: String) {
        val state = _uiState.value
        val region = state.scene.regions.firstOrNull { it.id == regionId } ?: return
        audioController.playTapSound()
        _uiState.update {
            it.copy(
                activeRegionId = region.id,
                feedbackMessage = null,
            )
        }
        audioController.speak(region.instructionText)
    }

    fun replayVoiceInstruction() {
        val active = _uiState.value.activeRegion
        if (active != null) {
            audioController.speak(active.instructionText)
        } else {
            audioController.replayLastSpeech()
        }
    }

    fun toggleReferenceDialog(show: Boolean) {
        audioController.playTapSound()
        _uiState.update { it.copy(showReferenceDialog = show) }
    }

    fun toggleClearConfirmDialog(show: Boolean) {
        audioController.playTapSound()
        _uiState.update { it.copy(showClearConfirmDialog = show) }
    }

    fun toggleExitConfirmDialog(show: Boolean) {
        audioController.playTapSound()
        _uiState.update { it.copy(showExitConfirmDialog = show) }
    }

    fun toggleScenePickerDialog(show: Boolean) {
        audioController.playTapSound()
        _uiState.update { it.copy(showScenePickerDialog = show) }
    }

    fun onActionCommitted(action: ColoringAction) {
        val current = _uiState.value
        if (current.isLoading || current.isCompletedCelebration || isSubmittingCompletion) return

        val previousStatus = current.validationByRegion[action.regionId]?.status
        val newActions = current.actions + action
        val validation = ColoringEngine.evaluateScene(current.scene, newActions)
        val region = current.scene.regions.firstOrNull { it.id == action.regionId }
        val newResult = validation[action.regionId]
        val isAllComplete = ColoringEngine.isSceneComplete(current.scene, validation)

        val nextActive = if (isAllComplete) {
            null
        } else {
            pickNextActiveRegion(
                scene = current.scene,
                validation = validation,
                preferredRegionId = current.activeRegionId,
            )
        }

        var feedback: String? = null
        var positive = true

        if (region != null && newResult != null) {
            when (newResult.status) {
                RegionValidationStatus.COMPLETED -> {
                    if (previousStatus != RegionValidationStatus.COMPLETED) {
                        if (!isAllComplete) {
                            audioController.playCorrectSound()
                            feedback = "Great job! The ${region.displayName} looks awesome!"
                            positive = true
                            val nextPrompt = nextActive?.instructionText.orEmpty()
                            audioController.speak("Great job! $nextPrompt")
                        }
                    } else {
                        audioController.playPopSound()
                    }
                }
                RegionValidationStatus.WRONG_COLOR -> {
                    // Encouraging, gentle guidance without harsh buzzer sounds
                    audioController.playTapSound()
                    val targetColorName = region.expectedColor.displayName.uppercase()
                    feedback = "Nice try! Let's color the ${region.displayName} $targetColorName!"
                    positive = false
                    audioController.speak("Nice try! ${region.instructionText}")
                }
                RegionValidationStatus.IN_PROGRESS -> {
                    audioController.playPopSound()
                    feedback = "Keep painting the ${region.displayName} ${region.expectedColor.displayName.uppercase()}!"
                    positive = true
                }
                RegionValidationStatus.UNPAINTED -> {
                    audioController.playTapSound()
                    feedback = "Cleared the ${region.displayName}. Ready to paint again!"
                    positive = true
                }
            }
        }

        _uiState.update { state ->
            state.copy(
                actions = newActions,
                redoStack = emptyList(),
                validationByRegion = validation,
                activeRegionId = nextActive?.id,
                feedbackMessage = feedback,
                isFeedbackPositive = positive,
            )
        }

        if (isAllComplete) {
            handlePaintingCompleted(current.scene, newActions)
        } else {
            persistDraft(current.scene, newActions)
        }
    }

    fun undo() {
        val current = _uiState.value
        if (!current.canUndo) return
        audioController.playTapSound()

        val removed = current.actions.last()
        val updatedActions = current.actions.dropLast(1)
        val validation = ColoringEngine.evaluateScene(current.scene, updatedActions)
        val nextActive = pickNextActiveRegion(current.scene, validation, current.activeRegionId)

        _uiState.update { state ->
            state.copy(
                actions = updatedActions,
                redoStack = state.redoStack + removed,
                validationByRegion = validation,
                activeRegionId = nextActive?.id,
                feedbackMessage = "Undid last step — keep going!",
                isFeedbackPositive = true,
            )
        }
        persistDraft(current.scene, updatedActions)
    }

    fun redo() {
        val current = _uiState.value
        if (!current.canRedo) return
        audioController.playTapSound()

        val restored = current.redoStack.last()
        val updatedActions = current.actions + restored
        val validation = ColoringEngine.evaluateScene(current.scene, updatedActions)
        val isAllComplete = ColoringEngine.isSceneComplete(current.scene, validation)
        val nextActive = if (isAllComplete) {
            null
        } else {
            pickNextActiveRegion(current.scene, validation, current.activeRegionId)
        }

        _uiState.update { state ->
            state.copy(
                actions = updatedActions,
                redoStack = state.redoStack.dropLast(1),
                validationByRegion = validation,
                activeRegionId = nextActive?.id,
                feedbackMessage = "Restored your stroke!",
                isFeedbackPositive = true,
            )
        }

        if (isAllComplete) {
            handlePaintingCompleted(current.scene, updatedActions)
        } else {
            persistDraft(current.scene, updatedActions)
        }
    }

    fun confirmClearCanvas() {
        val current = _uiState.value
        audioController.playTapSound()
        val emptyActions = emptyList<ColoringAction>()
        val validation = ColoringEngine.evaluateScene(current.scene, emptyActions)
        val firstRegion = current.scene.regions.firstOrNull()

        _uiState.update { state ->
            state.copy(
                actions = emptyActions,
                redoStack = emptyList(),
                validationByRegion = validation,
                activeRegionId = firstRegion?.id,
                showClearConfirmDialog = false,
                feedbackMessage = "Fresh canvas ready! Let's start painting!",
                isFeedbackPositive = true,
            )
        }
        persistDraft(current.scene, emptyActions)
        if (firstRegion != null) {
            audioController.speak("Canvas cleared! ${firstRegion.instructionText}")
        }
    }

    private fun persistDraft(scene: ColoringScene, actions: List<ColoringAction>) {
        viewModelScope.launch(Dispatchers.IO) {
            val existing = coloringRepository.getArtwork(scene.id)
            val now = System.currentTimeMillis()
            val encoded = ColoringStateSerializer.encode(actions)
            coloringRepository.saveArtwork(
                SavedColoringArtwork(
                    sceneId = scene.id,
                    sceneTitle = scene.title,
                    isCompleted = existing?.isCompleted ?: false,
                    serializedState = encoded,
                    savedImagePath = existing?.savedImagePath,
                    completedAtEpochMillis = existing?.completedAtEpochMillis,
                    updatedAtEpochMillis = now,
                ),
            )
        }
    }

    private fun handlePaintingCompleted(
        scene: ColoringScene,
        actions: List<ColoringAction>,
    ) {
        if (isSubmittingCompletion) return
        isSubmittingCompletion = true

        audioController.playCelebrationSound()
        audioController.speak(
            "Wonderful painting! You colored the whole ${scene.title} picture! You are a Creative Artist!",
        )

        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val durationSeconds = ((now - sessionStartMillis) / 1000L).toInt().coerceAtLeast(1)

            val savedPath = withContext(Dispatchers.IO) {
                val path = ColoringArtworkExporter.savePaintingToPng(appContext, scene, actions)
                coloringRepository.saveArtwork(
                    SavedColoringArtwork(
                        sceneId = scene.id,
                        sceneTitle = scene.title,
                        isCompleted = true,
                        serializedState = ColoringStateSerializer.encode(actions),
                        savedImagePath = path,
                        completedAtEpochMillis = now,
                        updatedAtEpochMillis = now,
                    ),
                )
                path
            }

            // Full guided completion always awards full stars with zero penalty for undo/redo/eraser
            val evaluation = levelManager.submitAttempt(
                LevelAttemptSubmission(
                    levelNumber = LEVEL_NUMBER,
                    score = scene.regions.size,
                    maxScore = scene.regions.size,
                    durationSeconds = durationSeconds,
                ),
            )

            _uiState.update { state ->
                state.copy(
                    isCompletedCelebration = true,
                    completedEvaluation = evaluation,
                    savedImagePath = savedPath,
                    completedSceneIds = state.completedSceneIds + scene.id,
                    feedbackMessage = "Masterpiece complete! Saved to your Art Gallery!",
                    isFeedbackPositive = true,
                )
            }
        }
    }

    private fun pickNextActiveRegion(
        scene: ColoringScene,
        validation: Map<String, RegionValidationResult>,
        preferredRegionId: String?,
    ): PaintableRegion? {
        if (preferredRegionId != null) {
            val preferred = scene.regions.firstOrNull { it.id == preferredRegionId }
            if (preferred != null && validation[preferred.id]?.status != RegionValidationStatus.COMPLETED) {
                return preferred
            }
        }
        return scene.regions.firstOrNull {
            validation[it.id]?.status == RegionValidationStatus.WRONG_COLOR
        } ?: scene.regions.firstOrNull {
            validation[it.id]?.status != RegionValidationStatus.COMPLETED
        }
    }

    override fun onCleared() {
        audioController.stopSpeech()
        super.onCleared()
    }

    companion object {
        const val LEVEL_NUMBER = 11
    }
}
