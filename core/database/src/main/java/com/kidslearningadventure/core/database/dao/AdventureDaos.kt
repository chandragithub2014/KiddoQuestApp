package com.kidslearningadventure.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import com.kidslearningadventure.core.database.entity.AchievementEntity
import com.kidslearningadventure.core.database.entity.ColoringArtworkEntity
import com.kidslearningadventure.core.database.entity.LevelAttemptEntity
import com.kidslearningadventure.core.database.entity.LevelConfigEntity
import com.kidslearningadventure.core.database.entity.PlayerProgressEntity
import com.kidslearningadventure.core.database.entity.QuestionHistoryEntity
import com.kidslearningadventure.core.database.entity.ScoreRecordEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface LevelConfigDao {
    @Query("SELECT * FROM level_configs ORDER BY levelNumber ASC")
    fun observeAllConfigs(): Flow<List<LevelConfigEntity>>

    @Query("SELECT * FROM level_configs ORDER BY levelNumber ASC")
    suspend fun getAllConfigs(): List<LevelConfigEntity>

    @Query("SELECT * FROM level_configs WHERE levelNumber = :levelNumber LIMIT 1")
    suspend fun getConfig(levelNumber: Int): LevelConfigEntity?

    @Query("SELECT COUNT(*) FROM level_configs")
    suspend fun countConfigs(): Int

    @Upsert
    suspend fun upsertAll(configs: List<LevelConfigEntity>)
}

@Dao
interface PlayerProgressDao {
    @Query("SELECT * FROM player_progress ORDER BY levelNumber ASC")
    fun observeAllProgress(): Flow<List<PlayerProgressEntity>>

    @Query("SELECT * FROM player_progress ORDER BY levelNumber ASC")
    suspend fun getAllProgress(): List<PlayerProgressEntity>

    @Query("SELECT * FROM player_progress WHERE levelNumber = :levelNumber LIMIT 1")
    suspend fun getProgress(levelNumber: Int): PlayerProgressEntity?

    @Query("SELECT COUNT(*) FROM player_progress")
    suspend fun countProgress(): Int

    @Upsert
    suspend fun upsert(progress: PlayerProgressEntity)

    @Upsert
    suspend fun upsertAll(progressList: List<PlayerProgressEntity>)

    @Query("DELETE FROM player_progress")
    suspend fun clearAll()
}

@Dao
interface LevelAttemptDao {
    @Query("SELECT * FROM level_attempts WHERE levelNumber = :levelNumber ORDER BY completedAtEpochMillis DESC")
    fun observeAttemptsForLevel(levelNumber: Int): Flow<List<LevelAttemptEntity>>

    @Query("SELECT * FROM level_attempts ORDER BY completedAtEpochMillis DESC")
    fun observeAllAttempts(): Flow<List<LevelAttemptEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttempt(attempt: LevelAttemptEntity): Long

    @Query("DELETE FROM level_attempts")
    suspend fun clearAll()
}

@Dao
interface QuestionHistoryDao {
    @Query("SELECT questionKey FROM question_history WHERE levelNumber = :levelNumber ORDER BY askedAtEpochMillis DESC LIMIT :limit")
    suspend fun getRecentQuestionKeys(levelNumber: Int, limit: Int): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(entries: List<QuestionHistoryEntity>)

    @Query("DELETE FROM question_history WHERE levelNumber = :levelNumber")
    suspend fun clearForLevel(levelNumber: Int)

    @Query("DELETE FROM question_history")
    suspend fun clearAll()
}

@Dao
interface AchievementDao {
    @Query("SELECT * FROM achievements ORDER BY achievementId ASC")
    fun observeAllAchievements(): Flow<List<AchievementEntity>>

    @Query("SELECT * FROM achievements ORDER BY achievementId ASC")
    suspend fun getAllAchievements(): List<AchievementEntity>

    @Query("SELECT COUNT(*) FROM achievements")
    suspend fun countAchievements(): Int

    @Upsert
    suspend fun upsertAll(achievements: List<AchievementEntity>)

    @Upsert
    suspend fun upsert(achievement: AchievementEntity)

    @Query(
        "UPDATE achievements SET isUnlocked = 1, unlockedAtEpochMillis = :unlockedAtEpochMillis " +
            "WHERE achievementId IN (:achievementIds) AND isUnlocked = 0",
    )
    suspend fun unlockAchievements(
        achievementIds: List<String>,
        unlockedAtEpochMillis: Long,
    )

    @Query("UPDATE achievements SET isUnlocked = 0, unlockedAtEpochMillis = NULL")
    suspend fun resetAll()
}

@Dao
interface ScoreRecordDao {
    @Query("SELECT * FROM score_records ORDER BY recordedAtEpochMillis DESC")
    fun observeAllScores(): Flow<List<ScoreRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScore(record: ScoreRecordEntity): Long

    @Query("DELETE FROM score_records")
    suspend fun clearAll()
}

@Dao
interface ColoringArtworkDao {
    @Query("SELECT * FROM coloring_artworks ORDER BY updatedAtEpochMillis DESC")
    fun observeAllArtworks(): Flow<List<ColoringArtworkEntity>>

    @Query("SELECT * FROM coloring_artworks WHERE sceneId = :sceneId LIMIT 1")
    suspend fun getArtwork(sceneId: String): ColoringArtworkEntity?

    @Upsert
    suspend fun upsert(artwork: ColoringArtworkEntity)

    @Query("DELETE FROM coloring_artworks WHERE sceneId = :sceneId")
    suspend fun deleteBySceneId(sceneId: String)

    @Query("DELETE FROM coloring_artworks")
    suspend fun clearAll()
}
