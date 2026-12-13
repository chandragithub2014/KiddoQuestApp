package com.kidslearningadventure.domain.usecase

import com.kidslearningadventure.domain.model.AdventureOverview
import com.kidslearningadventure.domain.model.AppSettings
import com.kidslearningadventure.domain.model.LevelAttemptRecord
import com.kidslearningadventure.domain.model.LevelStatus
import com.kidslearningadventure.domain.model.SavedColoringArtwork
import com.kidslearningadventure.domain.repository.AdventureRepository
import com.kidslearningadventure.domain.repository.ColoringRepository
import com.kidslearningadventure.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject

class EnsureInitialDataUseCase @Inject constructor(
    private val adventureRepository: AdventureRepository,
) {
    suspend operator fun invoke() {
        adventureRepository.ensureInitialized()
    }
}

class ObserveAdventureOverviewUseCase @Inject constructor(
    private val adventureRepository: AdventureRepository,
) {
    operator fun invoke(): Flow<AdventureOverview> = combine(
        adventureRepository.observeLevels(),
        adventureRepository.observeAchievements(),
    ) { levels, achievements ->
        val totalStars = levels.sumOf { it.starsEarned }
        val completedCount = levels.count { it.status == LevelStatus.COMPLETED }
        val currentPlayable = levels.firstOrNull { it.status == LevelStatus.UNLOCKED }?.levelNumber
            ?: levels.lastOrNull { it.status == LevelStatus.COMPLETED }?.levelNumber
            ?: 1
        val hasStarted = levels.any { it.attemptsCount > 0 || it.status == LevelStatus.COMPLETED }

        AdventureOverview(
            levels = levels,
            achievements = achievements,
            totalStarsEarned = totalStars,
            maxPossibleStars = levels.size * 3,
            completedLevelsCount = completedCount,
            totalLevelsCount = levels.size,
            currentPlayableLevel = currentPlayable,
            hasStartedAdventure = hasStarted,
            unlockedAchievementsCount = achievements.count { it.isUnlocked },
        )
    }
}

class ObserveAttemptHistoryUseCase @Inject constructor(
    private val adventureRepository: AdventureRepository,
) {
    operator fun invoke(): Flow<List<LevelAttemptRecord>> = adventureRepository.observeAllAttempts()
}

class ObserveSettingsUseCase @Inject constructor(
    private val settingsRepository: SettingsRepository,
) {
    operator fun invoke(): Flow<AppSettings> = settingsRepository.observeSettings()
}

class UpdateSettingsUseCase @Inject constructor(
    private val settingsRepository: SettingsRepository,
) {
    suspend fun setVoiceEnabled(enabled: Boolean) = settingsRepository.setVoiceEnabled(enabled)
    suspend fun setMusicEnabled(enabled: Boolean) = settingsRepository.setMusicEnabled(enabled)
    suspend fun setSfxEnabled(enabled: Boolean) = settingsRepository.setSfxEnabled(enabled)
    suspend fun setMusicVolume(volume: Float) = settingsRepository.setMusicVolume(volume)
    suspend fun setSfxVolume(volume: Float) = settingsRepository.setSfxVolume(volume)
    suspend fun setDailyPlaytimeLimitMinutes(minutes: Int) =
        settingsRepository.setDailyPlaytimeLimitMinutes(minutes)
    suspend fun setDailyLimitEnabled(enabled: Boolean) =
        settingsRepository.setDailyLimitEnabled(enabled)
    suspend fun resetTodayPlaytime() = settingsRepository.resetTodayPlaytime()
}

class RecordPlaytimeTickUseCase @Inject constructor(
    private val settingsRepository: SettingsRepository,
) {
    suspend operator fun invoke(secondsToAdd: Long) {
        if (secondsToAdd > 0L) {
            settingsRepository.addPlaytimeSeconds(secondsToAdd)
        }
    }
}

class ResetAdventureProgressUseCase @Inject constructor(
    private val adventureRepository: AdventureRepository,
    private val settingsRepository: SettingsRepository,
) {
    suspend operator fun invoke() {
        adventureRepository.resetAllProgress()
        settingsRepository.resetPlaytime()
    }
}

class ObserveSavedArtworksUseCase @Inject constructor(
    private val coloringRepository: ColoringRepository,
) {
    operator fun invoke(): Flow<List<SavedColoringArtwork>> = coloringRepository.observeAllArtworks()
}
