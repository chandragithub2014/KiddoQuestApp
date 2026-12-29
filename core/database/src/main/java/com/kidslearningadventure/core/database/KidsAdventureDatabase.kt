package com.kidslearningadventure.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.room.withTransaction
import androidx.sqlite.db.SupportSQLiteDatabase
import com.kidslearningadventure.core.database.dao.AchievementDao
import com.kidslearningadventure.core.database.dao.ColoringArtworkDao
import com.kidslearningadventure.core.database.dao.LevelAttemptDao
import com.kidslearningadventure.core.database.dao.LevelConfigDao
import com.kidslearningadventure.core.database.dao.PlayerProgressDao
import com.kidslearningadventure.core.database.dao.QuestionHistoryDao
import com.kidslearningadventure.core.database.dao.ScoreRecordDao
import com.kidslearningadventure.core.database.entity.AchievementEntity
import com.kidslearningadventure.core.database.entity.ColoringArtworkEntity
import com.kidslearningadventure.core.database.entity.LevelAttemptEntity
import com.kidslearningadventure.core.database.entity.LevelConfigEntity
import com.kidslearningadventure.core.database.entity.PlayerProgressEntity
import com.kidslearningadventure.core.database.entity.QuestionHistoryEntity
import com.kidslearningadventure.core.database.entity.ScoreRecordEntity
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Inject
import javax.inject.Singleton

@Database(
    entities = [
        LevelConfigEntity::class,
        PlayerProgressEntity::class,
        LevelAttemptEntity::class,
        QuestionHistoryEntity::class,
        AchievementEntity::class,
        ScoreRecordEntity::class,
        ColoringArtworkEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
abstract class KidsAdventureDatabase : RoomDatabase() {
    abstract fun levelConfigDao(): LevelConfigDao
    abstract fun playerProgressDao(): PlayerProgressDao
    abstract fun levelAttemptDao(): LevelAttemptDao
    abstract fun questionHistoryDao(): QuestionHistoryDao
    abstract fun achievementDao(): AchievementDao
    abstract fun scoreRecordDao(): ScoreRecordDao
    abstract fun coloringArtworkDao(): ColoringArtworkDao

    companion object {
        const val DATABASE_NAME = "kids_learning_adventure.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `coloring_artworks` (
                        `sceneId` TEXT NOT NULL,
                        `sceneTitle` TEXT NOT NULL,
                        `isCompleted` INTEGER NOT NULL,
                        `serializedState` TEXT NOT NULL,
                        `savedImagePath` TEXT,
                        `completedAtEpochMillis` INTEGER,
                        `updatedAtEpochMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`sceneId`)
                    )
                    """.trimIndent(),
                )
            }
        }
    }
}

/**
 * Executes multi-DAO Room writes atomically so progress, unlocks, and attempts stay consistent.
 */
@Singleton
class AdventureTransactionRunner @Inject constructor(
    private val database: KidsAdventureDatabase,
) {
    suspend fun <T> runInTransaction(block: suspend () -> T): T =
        database.withTransaction { block() }
}

/**
 * Ensures all default level definitions, initial progress rows, and achievements exist idempotently.
 * Safely inserts newly added levels/achievements on app upgrades without overwriting existing progress.
 */
@Singleton
class DatabaseSeeder @Inject constructor(
    private val levelConfigDao: LevelConfigDao,
    private val playerProgressDao: PlayerProgressDao,
    private val achievementDao: AchievementDao,
) {
    suspend fun ensureSeeded() {
        val defaultConfigs = DefaultDatabaseSeed.defaultLevelConfigs()
        val existingConfigIds = levelConfigDao.getAllConfigs().map { it.levelNumber }.toSet()
        val missingConfigs = defaultConfigs.filter { it.levelNumber !in existingConfigIds }
        if (missingConfigs.isNotEmpty()) {
            levelConfigDao.upsertAll(missingConfigs)
        }

        val defaultProgress = DefaultDatabaseSeed.initialPlayerProgress()
        val existingProgress = playerProgressDao.getAllProgress()
        val existingProgressIds = existingProgress.map { it.levelNumber }.toSet()
        val missingProgress = defaultProgress.filter { it.levelNumber !in existingProgressIds }
        if (missingProgress.isNotEmpty()) {
            // If player already completed Level 10 or Level 11 before upgrading, unlock the next new level seamlessly
            val level10Completed = existingProgress.any { it.levelNumber == 10 && it.isCompleted }
            val level11Completed = existingProgress.any { it.levelNumber == 11 && it.isCompleted }
            val adjustedMissing = missingProgress.map { row ->
                when {
                    row.levelNumber == 11 && level10Completed -> row.copy(isUnlocked = true)
                    row.levelNumber == 12 && level11Completed -> row.copy(isUnlocked = true)
                    else -> row
                }
            }
            playerProgressDao.upsertAll(adjustedMissing)
        }

        val defaultAchievements = DefaultDatabaseSeed.defaultAchievements()
        val existingAchievementIds = achievementDao.getAllAchievements().map { it.achievementId }.toSet()
        val missingAchievements = defaultAchievements.filter { it.achievementId !in existingAchievementIds }
        if (missingAchievements.isNotEmpty()) {
            achievementDao.upsertAll(missingAchievements)
        }
    }
}

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideKidsAdventureDatabase(
        @ApplicationContext context: Context,
    ): KidsAdventureDatabase = Room.databaseBuilder(
        context,
        KidsAdventureDatabase::class.java,
        KidsAdventureDatabase.DATABASE_NAME,
    )
        .addMigrations(KidsAdventureDatabase.MIGRATION_1_2)
        .build()

    @Provides
    fun provideLevelConfigDao(database: KidsAdventureDatabase): LevelConfigDao =
        database.levelConfigDao()

    @Provides
    fun providePlayerProgressDao(database: KidsAdventureDatabase): PlayerProgressDao =
        database.playerProgressDao()

    @Provides
    fun provideLevelAttemptDao(database: KidsAdventureDatabase): LevelAttemptDao =
        database.levelAttemptDao()

    @Provides
    fun provideQuestionHistoryDao(database: KidsAdventureDatabase): QuestionHistoryDao =
        database.questionHistoryDao()

    @Provides
    fun provideAchievementDao(database: KidsAdventureDatabase): AchievementDao =
        database.achievementDao()

    @Provides
    fun provideScoreRecordDao(database: KidsAdventureDatabase): ScoreRecordDao =
        database.scoreRecordDao()

    @Provides
    fun provideColoringArtworkDao(database: KidsAdventureDatabase): ColoringArtworkDao =
        database.coloringArtworkDao()
}
