package com.kidslearningadventure.domain.repository

import com.kidslearningadventure.domain.education.QuestionResult
import com.kidslearningadventure.domain.model.Achievement
import com.kidslearningadventure.domain.model.AppSettings
import com.kidslearningadventure.domain.model.LevelAttemptRecord
import com.kidslearningadventure.domain.model.LevelSummary
import com.kidslearningadventure.domain.model.SavedColoringArtwork
import kotlinx.coroutines.flow.Flow

interface AdventureRepository {
    suspend fun ensureInitialized()
    fun observeLevels(): Flow<List<LevelSummary>>
    fun observeAchievements(): Flow<List<Achievement>>
    fun observeAllAttempts(): Flow<List<LevelAttemptRecord>>
    suspend fun getAllLevels(): List<LevelSummary>
    suspend fun getLevel(levelNumber: Int): LevelSummary?
    suspend fun getAchievements(): List<Achievement>
    suspend fun saveAttemptAndProgress(
        levelNumber: Int,
        score: Int,
        maxScore: Int,
        passed: Boolean,
        starsAwarded: Int,
        durationSeconds: Int,
        unlockNextLevelNumber: Int?,
        unlockedAchievementIds: List<String>,
        timestampEpochMillis: Long,
    )
    suspend fun resetAllProgress()
}

interface QuestionHistoryRepository {
    suspend fun getRecentQuestionKeys(levelNumber: Int, limit: Int): List<String>
    suspend fun recordAskedQuestions(
        levelNumber: Int,
        results: List<QuestionResult>,
        timestampEpochMillis: Long,
    )
    suspend fun clearHistoryForLevel(levelNumber: Int)
}

interface SettingsRepository {
    fun observeSettings(): Flow<AppSettings>
    suspend fun setVoiceEnabled(enabled: Boolean)
    suspend fun setMusicEnabled(enabled: Boolean)
    suspend fun setSfxEnabled(enabled: Boolean)
    suspend fun setMusicVolume(volume: Float)
    suspend fun setSfxVolume(volume: Float)
    suspend fun setDailyPlaytimeLimitMinutes(minutes: Int)
    suspend fun setDailyLimitEnabled(enabled: Boolean)
    suspend fun addPlaytimeSeconds(secondsToAdd: Long)
    suspend fun resetTodayPlaytime()
    suspend fun resetPlaytime()
}

interface ColoringRepository {
    fun observeAllArtworks(): Flow<List<SavedColoringArtwork>>
    suspend fun getArtwork(sceneId: String): SavedColoringArtwork?
    suspend fun saveArtwork(artwork: SavedColoringArtwork)
    suspend fun deleteArtwork(sceneId: String)
}
