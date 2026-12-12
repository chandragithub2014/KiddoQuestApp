package com.kidslearningadventure.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.withTransaction
import com.kidslearningadventure.core.database.dao.AchievementDao
import com.kidslearningadventure.core.database.dao.LevelAttemptDao
import com.kidslearningadventure.core.database.dao.LevelConfigDao
import com.kidslearningadventure.core.database.dao.PlayerProgressDao
import com.kidslearningadventure.core.database.dao.QuestionHistoryDao
import com.kidslearningadventure.core.database.dao.ScoreRecordDao
import com.kidslearningadventure.core.database.entity.AchievementEntity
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
    ],
    version = 1,
    exportSchema = false,
)
abstract class KidsAdventureDatabase : RoomDatabase() {
    abstract fun levelConfigDao(): LevelConfigDao
    abstract fun playerProgressDao(): PlayerProgressDao
    abstract fun levelAttemptDao(): LevelAttemptDao
    abstract fun questionHistoryDao(): QuestionHistoryDao
    abstract fun achievementDao(): AchievementDao
    abstract fun scoreRecordDao(): ScoreRecordDao

    companion object {
        const val DATABASE_NAME = "kids_learning_adventure.db"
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
 * Ensures initial level definitions, Level 1 unlock state, and achievements exist idempotently.
 */
@Singleton
class DatabaseSeeder @Inject constructor(
    private val levelConfigDao: LevelConfigDao,
    private val playerProgressDao: PlayerProgressDao,
    private val achievementDao: AchievementDao,
) {
    suspend fun ensureSeeded() {
        if (levelConfigDao.countConfigs() == 0) {
            levelConfigDao.upsertAll(DefaultDatabaseSeed.defaultLevelConfigs())
        }
        if (playerProgressDao.countProgress() == 0) {
            playerProgressDao.upsertAll(DefaultDatabaseSeed.initialPlayerProgress())
        }
        if (achievementDao.countAchievements() == 0) {
            achievementDao.upsertAll(DefaultDatabaseSeed.defaultAchievements())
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
    ).build()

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
}
