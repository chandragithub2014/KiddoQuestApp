package com.kidslearningadventure.core.database

import com.kidslearningadventure.core.common.LevelCategory
import com.kidslearningadventure.core.common.PassingRuleType
import com.kidslearningadventure.core.database.entity.AchievementEntity
import com.kidslearningadventure.core.database.entity.LevelConfigEntity
import com.kidslearningadventure.core.database.entity.PlayerProgressEntity

/**
 * Centrally configurable default definitions for all 12 levels, initial player unlock state,
 * and offline achievements.
 */
object DefaultDatabaseSeed {

    fun defaultLevelConfigs(): List<LevelConfigEntity> = listOf(
        LevelConfigEntity(
            levelNumber = 1,
            title = "Target Shooting",
            subtitle = "Hit 20 falling targets!",
            category = LevelCategory.ARCADE_GAME.name,
            passingRuleType = PassingRuleType.MINIMUM_SCORE.name,
            totalItems = 20,
            passingThreshold = 20,
            targetScore = 20,
            isUnlockedByDefault = true,
        ),
        LevelConfigEntity(
            levelNumber = 2,
            title = "Missing Number",
            subtitle = "Find 12 of 15 missing numbers",
            category = LevelCategory.EDUCATION.name,
            passingRuleType = PassingRuleType.MINIMUM_SCORE.name,
            totalItems = 15,
            passingThreshold = 12,
            targetScore = 15,
            isUnlockedByDefault = false,
        ),
        LevelConfigEntity(
            levelNumber = 3,
            title = "Color Block Match",
            subtitle = "Match 4+ blocks to reach 500 pts",
            category = LevelCategory.PUZZLE_HYBRID.name,
            passingRuleType = PassingRuleType.MINIMUM_SCORE.name,
            totalItems = 500,
            passingThreshold = 500,
            targetScore = 500,
            isUnlockedByDefault = false,
        ),
        LevelConfigEntity(
            levelNumber = 4,
            title = "Greater or Less",
            subtitle = "Compare numbers: 18 of 20 correct",
            category = LevelCategory.EDUCATION.name,
            passingRuleType = PassingRuleType.MINIMUM_SCORE.name,
            totalItems = 20,
            passingThreshold = 18,
            targetScore = 20,
            isUnlockedByDefault = false,
        ),
        LevelConfigEntity(
            levelNumber = 5,
            title = "Car Racing",
            subtitle = "Finish in the Top 3!",
            category = LevelCategory.RACING_GAME.name,
            passingRuleType = PassingRuleType.MAX_FINISH_POSITION.name,
            totalItems = 3,
            passingThreshold = 3,
            targetScore = 1,
            isUnlockedByDefault = false,
        ),
        LevelConfigEntity(
            levelNumber = 6,
            title = "Count the Objects",
            subtitle = "Count all 15 scenes accurately",
            category = LevelCategory.EDUCATION.name,
            passingRuleType = PassingRuleType.MINIMUM_SCORE.name,
            totalItems = 15,
            passingThreshold = 15,
            targetScore = 15,
            isUnlockedByDefault = false,
        ),
        LevelConfigEntity(
            levelNumber = 7,
            title = "Balloon Shooting",
            subtitle = "Pop 15 floating balloons!",
            category = LevelCategory.ARCADE_GAME.name,
            passingRuleType = PassingRuleType.MINIMUM_SCORE.name,
            totalItems = 15,
            passingThreshold = 15,
            targetScore = 15,
            isUnlockedByDefault = false,
        ),
        LevelConfigEntity(
            levelNumber = 8,
            title = "Picture Spelling",
            subtitle = "Spell 14 of 15 words right",
            category = LevelCategory.EDUCATION.name,
            passingRuleType = PassingRuleType.MINIMUM_SCORE.name,
            totalItems = 15,
            passingThreshold = 14,
            targetScore = 15,
            isUnlockedByDefault = false,
        ),
        LevelConfigEntity(
            levelNumber = 9,
            title = "Bike Racing",
            subtitle = "Finish in the Top 3!",
            category = LevelCategory.RACING_GAME.name,
            passingRuleType = PassingRuleType.MAX_FINISH_POSITION.name,
            totalItems = 3,
            passingThreshold = 3,
            targetScore = 1,
            isUnlockedByDefault = false,
        ),
        LevelConfigEntity(
            levelNumber = 10,
            title = "Sight Word Hero",
            subtitle = "Spot 18 of 20 English words",
            category = LevelCategory.EDUCATION_HYBRID.name,
            passingRuleType = PassingRuleType.MINIMUM_SCORE.name,
            totalItems = 20,
            passingThreshold = 18,
            targetScore = 20,
            isUnlockedByDefault = false,
        ),
        LevelConfigEntity(
            levelNumber = 11,
            title = "Coloring Adventure",
            subtitle = "Paint all picture areas with the right colors!",
            category = LevelCategory.EDUCATION_HYBRID.name,
            passingRuleType = PassingRuleType.MINIMUM_SCORE.name,
            totalItems = 6,
            passingThreshold = 6,
            targetScore = 6,
            isUnlockedByDefault = false,
        ),
        LevelConfigEntity(
            levelNumber = 12,
            title = "Number Sequence",
            subtitle = "Count by 5s and 10s: 12 of 15 right",
            category = LevelCategory.EDUCATION.name,
            passingRuleType = PassingRuleType.MINIMUM_SCORE.name,
            totalItems = 15,
            passingThreshold = 12,
            targetScore = 15,
            isUnlockedByDefault = false,
        ),
    )

    fun initialPlayerProgress(): List<PlayerProgressEntity> =
        defaultLevelConfigs().map { config ->
            PlayerProgressEntity(
                levelNumber = config.levelNumber,
                isUnlocked = config.isUnlockedByDefault,
                isCompleted = false,
                highestScore = 0,
                starsEarned = 0,
                attemptsCount = 0,
                lastPlayedEpochMillis = 0L,
            )
        }

    fun defaultAchievements(): List<AchievementEntity> = listOf(
        AchievementEntity(
            achievementId = "first_adventure",
            title = "First Star",
            description = "Complete Level 1 Target Shooting.",
            iconKey = "star",
            isUnlocked = false,
            unlockedAtEpochMillis = null,
        ),
        AchievementEntity(
            achievementId = "number_explorer",
            title = "Number Explorer",
            description = "Pass Missing Number and Greater or Less.",
            iconKey = "numbers",
            isUnlocked = false,
            unlockedAtEpochMillis = null,
        ),
        AchievementEntity(
            achievementId = "speed_racer",
            title = "Speed Racer",
            description = "Reach the Top 3 in Car and Bike Racing.",
            iconKey = "trophy",
            isUnlocked = false,
            unlockedAtEpochMillis = null,
        ),
        AchievementEntity(
            achievementId = "word_champion",
            title = "Word Champion",
            description = "Master Picture Spelling and Sight Words.",
            iconKey = "book",
            isUnlocked = false,
            unlockedAtEpochMillis = null,
        ),
        AchievementEntity(
            achievementId = "creative_artist",
            title = "Creative Artist",
            description = "Complete a guided painting in Coloring Adventure!",
            iconKey = "palette",
            isUnlocked = false,
            unlockedAtEpochMillis = null,
        ),
        AchievementEntity(
            achievementId = "sequence_master",
            title = "Sequence Master",
            description = "Master counting by 5s and 10s in Number Sequence!",
            iconKey = "sequence",
            isUnlocked = false,
            unlockedAtEpochMillis = null,
        ),
        AchievementEntity(
            achievementId = "grand_adventure",
            title = "Adventure Legend",
            description = "Complete all 12 levels in KiddoQuest!",
            iconKey = "crown",
            isUnlocked = false,
            unlockedAtEpochMillis = null,
        ),
    )
}
