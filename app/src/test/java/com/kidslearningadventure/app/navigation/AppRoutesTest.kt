package com.kidslearningadventure.app.navigation

import com.kidslearningadventure.domain.model.LevelEvaluationResult
import com.kidslearningadventure.domain.model.PassingRuleType
import org.junit.Assert.assertEquals
import org.junit.Test

class AppRoutesTest {

    @Test
    fun `levelPlay formats all 12 level routes and coloring replay cleanly`() {
        for (level in 1..12) {
            assertEquals("level/$level", AppRoutes.levelPlay(level))
        }
        assertEquals("coloring/sunny_house", AppRoutes.coloringReplay("sunny_house"))
    }

    @Test
    fun `levelResult serializes passing educational level with unlocked next level`() {
        val result = LevelEvaluationResult(
            levelNumber = 2,
            levelTitle = "Missing Number",
            passed = true,
            score = 14,
            maxScore = 15,
            finishPosition = null,
            passingRuleType = PassingRuleType.MINIMUM_SCORE,
            passingThreshold = 12,
            starsAwarded = 2,
            unlockedNextLevelNumber = 3,
            newlyUnlockedAchievementIds = emptyList(),
            isGrandAdventureComplete = false,
        )

        assertEquals(
            "level_result/2/true/14/15/2/3/-1/false",
            AppRoutes.levelResult(result),
        )
    }

    @Test
    fun `levelResult serializes racing level with finish position and grand completion flag`() {
        val raceResult = LevelEvaluationResult(
            levelNumber = 5,
            levelTitle = "Car Racing",
            passed = true,
            score = 1,
            maxScore = 3,
            finishPosition = 1,
            passingRuleType = PassingRuleType.MAX_FINISH_POSITION,
            passingThreshold = 3,
            starsAwarded = 3,
            unlockedNextLevelNumber = 6,
            newlyUnlockedAchievementIds = emptyList(),
            isGrandAdventureComplete = false,
        )

        assertEquals(
            "level_result/5/true/1/3/3/6/1/false",
            AppRoutes.levelResult(raceResult),
        )

        val grandResult = LevelEvaluationResult(
            levelNumber = 12,
            levelTitle = "Number Sequence",
            passed = true,
            score = 15,
            maxScore = 15,
            finishPosition = null,
            passingRuleType = PassingRuleType.MINIMUM_SCORE,
            passingThreshold = 12,
            starsAwarded = 3,
            unlockedNextLevelNumber = null,
            newlyUnlockedAchievementIds = listOf("sequence_master", "grand_adventure"),
            isGrandAdventureComplete = true,
        )

        assertEquals(
            "level_result/12/true/15/15/3/-1/-1/true",
            AppRoutes.levelResult(grandResult),
        )
    }
}
