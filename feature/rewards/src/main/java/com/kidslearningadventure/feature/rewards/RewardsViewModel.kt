package com.kidslearningadventure.feature.rewards

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kidslearningadventure.core.audio.AdventureAudioController
import com.kidslearningadventure.domain.model.Achievement
import com.kidslearningadventure.domain.model.AdventureOverview
import com.kidslearningadventure.domain.model.SavedColoringArtwork
import com.kidslearningadventure.domain.usecase.ObserveAdventureOverviewUseCase
import com.kidslearningadventure.domain.usecase.ObserveSavedArtworksUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class RewardsUiState(
    val overview: AdventureOverview? = null,
    val savedArtworks: List<SavedColoringArtwork> = emptyList(),
    val isLoading: Boolean = true,
) {
    val isGrandTrophyUnlocked: Boolean
        get() {
            val data = overview ?: return false
            return data.totalLevelsCount > 0 && data.completedLevelsCount >= data.totalLevelsCount
        }
}

@HiltViewModel
class RewardsViewModel @Inject constructor(
    observeAdventureOverviewUseCase: ObserveAdventureOverviewUseCase,
    observeSavedArtworksUseCase: ObserveSavedArtworksUseCase,
    private val audioController: AdventureAudioController,
) : ViewModel() {

    val uiState: StateFlow<RewardsUiState> = combine(
        observeAdventureOverviewUseCase(),
        observeSavedArtworksUseCase(),
    ) { overview, artworks ->
        RewardsUiState(
            overview = overview,
            savedArtworks = artworks.filter { it.isCompleted },
            isLoading = false,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = RewardsUiState(),
    )

    fun onAchievementTapped(achievement: Achievement) {
        if (achievement.isUnlocked) {
            audioController.playCorrectSound()
            audioController.speak("You earned ${achievement.title}! ${achievement.description}")
        } else {
            audioController.playTapSound()
            audioController.speak("${achievement.title}. ${achievement.description}")
        }
    }

    fun onGrandTrophyTapped(isUnlocked: Boolean) {
        if (isUnlocked) {
            audioController.playCelebrationSound()
            audioController.speak("Hooray! You won the Grand Adventure Trophy by finishing all eleven levels!")
        } else {
            audioController.playTapSound()
            audioController.speak("Complete all eleven adventure levels to unlock the golden Grand Trophy!")
        }
    }

    fun onArtworkOpened(artwork: SavedColoringArtwork) {
        audioController.playCorrectSound()
        audioController.speak("Look at your ${artwork.sceneTitle} painting! Great job!")
    }
}
