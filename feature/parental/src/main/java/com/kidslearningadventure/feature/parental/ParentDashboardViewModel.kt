package com.kidslearningadventure.feature.parental

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kidslearningadventure.core.audio.AdventureAudioController
import com.kidslearningadventure.domain.model.AdventureOverview
import com.kidslearningadventure.domain.model.AppSettings
import com.kidslearningadventure.domain.model.LevelAttemptRecord
import com.kidslearningadventure.domain.model.LevelCategory
import com.kidslearningadventure.domain.model.LevelSummary
import com.kidslearningadventure.domain.usecase.ObserveAdventureOverviewUseCase
import com.kidslearningadventure.domain.usecase.ObserveAttemptHistoryUseCase
import com.kidslearningadventure.domain.usecase.ObserveSettingsUseCase
import com.kidslearningadventure.domain.usecase.ResetAdventureProgressUseCase
import com.kidslearningadventure.domain.usecase.UpdateSettingsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ParentDashboardUiState(
    val overview: AdventureOverview? = null,
    val educationalLevels: List<LevelSummary> = emptyList(),
    val recentAttempts: List<LevelAttemptRecord> = emptyList(),
    val totalAttemptsCount: Int = 0,
    val settings: AppSettings = AppSettings(),
    val isLoading: Boolean = true,
)

@HiltViewModel
class ParentDashboardViewModel @Inject constructor(
    observeAdventureOverviewUseCase: ObserveAdventureOverviewUseCase,
    observeAttemptHistoryUseCase: ObserveAttemptHistoryUseCase,
    observeSettingsUseCase: ObserveSettingsUseCase,
    private val updateSettingsUseCase: UpdateSettingsUseCase,
    private val resetAdventureProgressUseCase: ResetAdventureProgressUseCase,
    private val audioController: AdventureAudioController,
) : ViewModel() {

    val uiState: StateFlow<ParentDashboardUiState> = combine(
        observeAdventureOverviewUseCase(),
        observeAttemptHistoryUseCase(),
        observeSettingsUseCase(),
    ) { overview, attempts, settings ->
        val educational = overview.levels.filter {
            it.category == LevelCategory.EDUCATION || it.category == LevelCategory.EDUCATION_HYBRID
        }
        ParentDashboardUiState(
            overview = overview,
            educationalLevels = educational,
            recentAttempts = attempts.take(10),
            totalAttemptsCount = attempts.size,
            settings = settings,
            isLoading = false,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ParentDashboardUiState(),
    )

    fun toggleVoice(enabled: Boolean) {
        viewModelScope.launch { updateSettingsUseCase.setVoiceEnabled(enabled) }
    }

    fun toggleMusic(enabled: Boolean) {
        viewModelScope.launch { updateSettingsUseCase.setMusicEnabled(enabled) }
    }

    fun toggleSfx(enabled: Boolean) {
        viewModelScope.launch { updateSettingsUseCase.setSfxEnabled(enabled) }
    }

    fun updateMusicVolume(volume: Float) {
        viewModelScope.launch { updateSettingsUseCase.setMusicVolume(volume) }
    }

    fun updateSfxVolume(volume: Float) {
        viewModelScope.launch { updateSettingsUseCase.setSfxVolume(volume) }
    }

    fun toggleDailyLimit(enabled: Boolean) {
        viewModelScope.launch { updateSettingsUseCase.setDailyLimitEnabled(enabled) }
    }

    fun updateDailyPlaytimeLimit(minutes: Int) {
        viewModelScope.launch { updateSettingsUseCase.setDailyPlaytimeLimitMinutes(minutes) }
    }

    fun resetTodayPlaytime() {
        viewModelScope.launch { updateSettingsUseCase.resetTodayPlaytime() }
    }

    fun testAudioSample() {
        audioController.playCorrectSound()
        audioController.speak("Audio settings are active and ready for KiddoQuest!")
    }

    fun resetAllProgress() {
        viewModelScope.launch { resetAdventureProgressUseCase() }
    }
}
