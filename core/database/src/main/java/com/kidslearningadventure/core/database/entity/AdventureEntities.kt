package com.kidslearningadventure.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 1. Central configuration for each of the ten levels, including passing criteria.
 */
@Entity(tableName = "level_configs")
data class LevelConfigEntity(
    @PrimaryKey
    val levelNumber: Int,
    val title: String,
    val subtitle: String,
    val category: String,
    val passingRuleType: String,
    val totalItems: Int,
    val passingThreshold: Int,
    val targetScore: Int,
    val isUnlockedByDefault: Boolean,
)

/**
 * 2. Persistent progress per level for unlocking, stars, high scores, and attempt counts.
 */
@Entity(tableName = "player_progress")
data class PlayerProgressEntity(
    @PrimaryKey
    val levelNumber: Int,
    val isUnlocked: Boolean,
    val isCompleted: Boolean,
    val highestScore: Int,
    val starsEarned: Int,
    val attemptsCount: Int,
    val lastPlayedEpochMillis: Long,
)

/**
 * 3. History of individual level attempts for parent reporting and retry tracking.
 */
@Entity(tableName = "level_attempts")
data class LevelAttemptEntity(
    @PrimaryKey(autoGenerate = true)
    val attemptId: Long = 0L,
    val levelNumber: Int,
    val score: Int,
    val maxScore: Int,
    val passed: Boolean,
    val starsAwarded: Int,
    val durationSeconds: Int,
    val completedAtEpochMillis: Long,
)

/**
 * 4. Tracks recently generated educational questions so pools are not repeated prematurely.
 */
@Entity(tableName = "question_history")
data class QuestionHistoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val levelNumber: Int,
    val questionKey: String,
    val answeredCorrectly: Boolean,
    val askedAtEpochMillis: Long,
)

/**
 * 5. Earned badges and milestones displayed on the Home screen and Rewards view.
 */
@Entity(tableName = "achievements")
data class AchievementEntity(
    @PrimaryKey
    val achievementId: String,
    val title: String,
    val description: String,
    val iconKey: String,
    val isUnlocked: Boolean,
    val unlockedAtEpochMillis: Long?,
)

/**
 * 6. Snapshot score records for historical educational/game scoring trends.
 */
@Entity(tableName = "score_records")
data class ScoreRecordEntity(
    @PrimaryKey(autoGenerate = true)
    val recordId: Long = 0L,
    val levelNumber: Int,
    val score: Int,
    val starsEarned: Int,
    val recordedAtEpochMillis: Long,
)

/**
 * 7. Persists in-progress coloring drafts and completed paintings locally for resume & gallery view.
 */
@Entity(tableName = "coloring_artworks")
data class ColoringArtworkEntity(
    @PrimaryKey
    val sceneId: String,
    val sceneTitle: String,
    val isCompleted: Boolean,
    val serializedState: String,
    val savedImagePath: String?,
    val completedAtEpochMillis: Long?,
    val updatedAtEpochMillis: Long,
)
