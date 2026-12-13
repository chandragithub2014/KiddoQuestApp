package com.kidslearningadventure.data.repository

import com.kidslearningadventure.core.common.IoDispatcher
import com.kidslearningadventure.core.database.AdventureTransactionRunner
import com.kidslearningadventure.core.database.DatabaseSeeder
import com.kidslearningadventure.core.database.DefaultDatabaseSeed
import com.kidslearningadventure.core.database.dao.AchievementDao
import com.kidslearningadventure.core.database.dao.ColoringArtworkDao
import com.kidslearningadventure.core.database.dao.LevelAttemptDao
import com.kidslearningadventure.core.database.dao.LevelConfigDao
import com.kidslearningadventure.core.database.dao.PlayerProgressDao
import com.kidslearningadventure.core.database.dao.QuestionHistoryDao
import com.kidslearningadventure.core.database.dao.ScoreRecordDao
import com.kidslearningadventure.core.database.entity.LevelAttemptEntity
import com.kidslearningadventure.core.database.entity.LevelConfigEntity
import com.kidslearningadventure.core.database.entity.PlayerProgressEntity
import com.kidslearningadventure.core.database.entity.ScoreRecordEntity
import com.kidslearningadventure.core.datastore.UserPreferencesDataStore
import com.kidslearningadventure.domain.model.Achievement
import com.kidslearningadventure.domain.model.AppSettings
import com.kidslearningadventure.domain.model.LevelAttemptRecord
import com.kidslearningadventure.domain.model.LevelCategory
import com.kidslearningadventure.domain.model.LevelStatus
import com.kidslearningadventure.domain.model.LevelSummary
import com.kidslearningadventure.domain.model.PassingRuleType
import com.kidslearningadventure.domain.repository.AdventureRepository
import com.kidslearningadventure.domain.repository.SettingsRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AdventureRepositoryImpl @Inject constructor(
    private val transactionRunner: AdventureTransactionRunner,
    private val databaseSeeder: DatabaseSeeder,
    private val levelConfigDao: LevelConfigDao,
    private val playerProgressDao: PlayerProgressDao,
    private val levelAttemptDao: LevelAttemptDao,
    private val questionHistoryDao: QuestionHistoryDao,
    private val achievementDao: AchievementDao,
    private val scoreRecordDao: ScoreRecordDao,
    private val coloringArtworkDao: ColoringArtworkDao,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : AdventureRepository {

    override suspend fun ensureInitialized() = withContext(ioDispatcher) {
        databaseSeeder.ensureSeeded()
    }

    override fun observeLevels(): Flow<List<LevelSummary>> = combine(
        levelConfigDao.observeAllConfigs(),
        playerProgressDao.observeAllProgress(),
    ) { configs, progressList ->
        mapSequentialLevels(configs, progressList)
    }

    override fun observeAchievements(): Flow<List<Achievement>> =
        achievementDao.observeAllAchievements().map { entities ->
            entities.map { entity ->
                Achievement(
                    id = entity.achievementId,
                    title = entity.title,
                    description = entity.description,
                    iconKey = entity.iconKey,
                    isUnlocked = entity.isUnlocked,
                    unlockedAtEpochMillis = entity.unlockedAtEpochMillis,
                )
            }
        }

    override fun observeAllAttempts(): Flow<List<LevelAttemptRecord>> =
        levelAttemptDao.observeAllAttempts().map { entities ->
            entities.map { entity ->
                LevelAttemptRecord(
                    attemptId = entity.attemptId,
                    levelNumber = entity.levelNumber,
                    score = entity.score,
                    maxScore = entity.maxScore,
                    passed = entity.passed,
                    starsAwarded = entity.starsAwarded,
                    durationSeconds = entity.durationSeconds,
                    completedAtEpochMillis = entity.completedAtEpochMillis,
                )
            }
        }

    override suspend fun getAllLevels(): List<LevelSummary> = withContext(ioDispatcher) {
        mapSequentialLevels(
            configs = levelConfigDao.getAllConfigs(),
            progressList = playerProgressDao.getAllProgress(),
        )
    }

    override suspend fun getLevel(levelNumber: Int): LevelSummary? = withContext(ioDispatcher) {
        getAllLevels().firstOrNull { it.levelNumber == levelNumber }
    }

    override suspend fun getAchievements(): List<Achievement> = withContext(ioDispatcher) {
        achievementDao.getAllAchievements().map { entity ->
            Achievement(
                id = entity.achievementId,
                title = entity.title,
                description = entity.description,
                iconKey = entity.iconKey,
                isUnlocked = entity.isUnlocked,
                unlockedAtEpochMillis = entity.unlockedAtEpochMillis,
            )
        }
    }

    override suspend fun saveAttemptAndProgress(
        levelNumber: Int,
        score: Int,
        maxScore: Int,
        passed: Boolean,
        starsAwarded: Int,
        durationSeconds: Int,
        unlockNextLevelNumber: Int?,
        unlockedAchievementIds: List<String>,
        timestampEpochMillis: Long,
    ) = withContext(ioDispatcher) {
        transactionRunner.runInTransaction {
            val existing = playerProgressDao.getProgress(levelNumber) ?: PlayerProgressEntity(
                levelNumber = levelNumber,
                isUnlocked = true,
                isCompleted = false,
                highestScore = 0,
                starsEarned = 0,
                attemptsCount = 0,
                lastPlayedEpochMillis = 0L,
            )

            // Preserve completion, best score (or lowest rank for racing), and best star count on replays
            val config = levelConfigDao.getConfig(levelNumber)
            val isLowerBetter = config?.passingRuleType == PassingRuleType.MAX_FINISH_POSITION.name
            val bestScore = when {
                isLowerBetter && existing.highestScore > 0 && score > 0 -> minOf(existing.highestScore, score)
                isLowerBetter -> if (score > 0) score else existing.highestScore
                else -> maxOf(existing.highestScore, score)
            }

            val updatedCurrent = existing.copy(
                isUnlocked = true,
                isCompleted = existing.isCompleted || passed,
                highestScore = bestScore,
                starsEarned = maxOf(existing.starsEarned, starsAwarded),
                attemptsCount = existing.attemptsCount + 1,
                lastPlayedEpochMillis = timestampEpochMillis,
            )
            playerProgressDao.upsert(updatedCurrent)

            // Unlock subsequent level only when the attempt passed
            if (passed && unlockNextLevelNumber != null) {
                val nextExisting = playerProgressDao.getProgress(unlockNextLevelNumber)
                    ?: PlayerProgressEntity(
                        levelNumber = unlockNextLevelNumber,
                        isUnlocked = true,
                        isCompleted = false,
                        highestScore = 0,
                        starsEarned = 0,
                        attemptsCount = 0,
                        lastPlayedEpochMillis = 0L,
                    )
                if (!nextExisting.isUnlocked) {
                    playerProgressDao.upsert(nextExisting.copy(isUnlocked = true))
                }
            }

            levelAttemptDao.insertAttempt(
                LevelAttemptEntity(
                    levelNumber = levelNumber,
                    score = score,
                    maxScore = maxScore,
                    passed = passed,
                    starsAwarded = starsAwarded,
                    durationSeconds = durationSeconds,
                    completedAtEpochMillis = timestampEpochMillis,
                ),
            )

            scoreRecordDao.insertScore(
                ScoreRecordEntity(
                    levelNumber = levelNumber,
                    score = score,
                    starsEarned = starsAwarded,
                    recordedAtEpochMillis = timestampEpochMillis,
                ),
            )

            if (unlockedAchievementIds.isNotEmpty()) {
                achievementDao.unlockAchievements(
                    achievementIds = unlockedAchievementIds,
                    unlockedAtEpochMillis = timestampEpochMillis,
                )
            }
        }
    }

    override suspend fun resetAllProgress() = withContext(ioDispatcher) {
        transactionRunner.runInTransaction {
            playerProgressDao.clearAll()
            levelAttemptDao.clearAll()
            questionHistoryDao.clearAll()
            scoreRecordDao.clearAll()
            coloringArtworkDao.clearAll()
            achievementDao.resetAll()
            playerProgressDao.upsertAll(DefaultDatabaseSeed.initialPlayerProgress())
        }
    }

    private fun mapSequentialLevels(
        configs: List<LevelConfigEntity>,
        progressList: List<PlayerProgressEntity>,
    ): List<LevelSummary> {
        val progressByLevel = progressList.associateBy { it.levelNumber }
        var allPreviousCompleted = true

        return configs.sortedBy { it.levelNumber }.map { config ->
            val progress = progressByLevel[config.levelNumber]
            val status = when {
                !allPreviousCompleted -> LevelStatus.LOCKED
                progress?.isCompleted == true -> LevelStatus.COMPLETED
                else -> {
                    allPreviousCompleted = false
                    LevelStatus.UNLOCKED
                }
            }
            LevelSummary(
                levelNumber = config.levelNumber,
                title = config.title,
                subtitle = config.subtitle,
                category = runCatching { LevelCategory.valueOf(config.category) }
                    .getOrDefault(LevelCategory.EDUCATION),
                passingRuleType = runCatching { PassingRuleType.valueOf(config.passingRuleType) }
                    .getOrDefault(PassingRuleType.MINIMUM_SCORE),
                totalItems = config.totalItems,
                passingThreshold = config.passingThreshold,
                targetScore = config.targetScore,
                status = status,
                highestScore = progress?.highestScore ?: 0,
                starsEarned = progress?.starsEarned ?: 0,
                attemptsCount = progress?.attemptsCount ?: 0,
            )
        }
    }
}

@Singleton
class SettingsRepositoryImpl @Inject constructor(
    private val preferencesDataStore: UserPreferencesDataStore,
) : SettingsRepository {

    override fun observeSettings(): Flow<AppSettings> =
        preferencesDataStore.preferencesFlow.map { prefs ->
            AppSettings(
                isVoiceEnabled = prefs.isVoiceEnabled,
                isMusicEnabled = prefs.isMusicEnabled,
                isSfxEnabled = prefs.isSfxEnabled,
                musicVolume = prefs.musicVolume,
                sfxVolume = prefs.sfxVolume,
                dailyPlaytimeLimitMinutes = prefs.dailyPlaytimeLimitMinutes,
                isDailyLimitEnabled = prefs.isDailyLimitEnabled,
                totalPlaytimeSeconds = prefs.totalPlaytimeSeconds,
                todayPlaytimeSeconds = prefs.todayPlaytimeSeconds,
            )
        }

    override suspend fun setVoiceEnabled(enabled: Boolean) =
        preferencesDataStore.setVoiceEnabled(enabled)

    override suspend fun setMusicEnabled(enabled: Boolean) =
        preferencesDataStore.setMusicEnabled(enabled)

    override suspend fun setSfxEnabled(enabled: Boolean) =
        preferencesDataStore.setSfxEnabled(enabled)

    override suspend fun setMusicVolume(volume: Float) =
        preferencesDataStore.setMusicVolume(volume)

    override suspend fun setSfxVolume(volume: Float) =
        preferencesDataStore.setSfxVolume(volume)

    override suspend fun setDailyPlaytimeLimitMinutes(minutes: Int) =
        preferencesDataStore.setDailyPlaytimeLimitMinutes(minutes)

    override suspend fun setDailyLimitEnabled(enabled: Boolean) =
        preferencesDataStore.setDailyLimitEnabled(enabled)

    override suspend fun addPlaytimeSeconds(secondsToAdd: Long) =
        preferencesDataStore.addPlaytimeSeconds(secondsToAdd)

    override suspend fun resetTodayPlaytime() =
        preferencesDataStore.resetTodayPlaytime()

    override suspend fun resetPlaytime() =
        preferencesDataStore.resetPlaytime()
}

@Module
@InstallIn(SingletonComponent::class)
abstract class DataModule {

    @Binds
    @Singleton
    abstract fun bindAdventureRepository(
        impl: AdventureRepositoryImpl,
    ): AdventureRepository

    @Binds
    @Singleton
    abstract fun bindQuestionHistoryRepository(
        impl: QuestionHistoryRepositoryImpl,
    ): com.kidslearningadventure.domain.repository.QuestionHistoryRepository

    @Binds
    @Singleton
    abstract fun bindSettingsRepository(
        impl: SettingsRepositoryImpl,
    ): SettingsRepository

    @Binds
    @Singleton
    abstract fun bindColoringRepository(
        impl: ColoringRepositoryImpl,
    ): com.kidslearningadventure.domain.repository.ColoringRepository
}
