package com.kidslearningadventure.core.database

import com.kidslearningadventure.core.common.PassingRuleType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DefaultDatabaseSeedTest {

    @Test
    fun `default level configs contain all 10 levels with required passing criteria`() {
        val configs = DefaultDatabaseSeed.defaultLevelConfigs()

        assertEquals(10, configs.size)
        assertEquals((1..10).toList(), configs.map { it.levelNumber })

        val byLevel = configs.associateBy { it.levelNumber }
        assertEquals(20, byLevel.getValue(1).passingThreshold)
        assertEquals(12, byLevel.getValue(2).passingThreshold)
        assertEquals(15, byLevel.getValue(2).totalItems)
        assertEquals(18, byLevel.getValue(4).passingThreshold)
        assertEquals(20, byLevel.getValue(4).totalItems)
        assertEquals(PassingRuleType.MAX_FINISH_POSITION.name, byLevel.getValue(5).passingRuleType)
        assertEquals(3, byLevel.getValue(5).passingThreshold)
        assertEquals(15, byLevel.getValue(6).passingThreshold)
        assertEquals(15, byLevel.getValue(7).passingThreshold)
        assertEquals(14, byLevel.getValue(8).passingThreshold)
        assertEquals(PassingRuleType.MAX_FINISH_POSITION.name, byLevel.getValue(9).passingRuleType)
        assertEquals(18, byLevel.getValue(10).passingThreshold)
    }

    @Test
    fun `initial player progress unlocks only level 1 by default`() {
        val initialProgress = DefaultDatabaseSeed.initialPlayerProgress()

        assertEquals(10, initialProgress.size)
        assertTrue(initialProgress.first { it.levelNumber == 1 }.isUnlocked)
        initialProgress.filter { it.levelNumber > 1 }.forEach { progress ->
            assertFalse("Level ${progress.levelNumber} should start locked", progress.isUnlocked)
            assertFalse(progress.isCompleted)
            assertEquals(0, progress.starsEarned)
        }
    }
}
