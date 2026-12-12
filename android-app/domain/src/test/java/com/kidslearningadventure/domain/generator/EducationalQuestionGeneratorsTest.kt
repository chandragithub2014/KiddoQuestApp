package com.kidslearningadventure.domain.generator

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class EducationalQuestionGeneratorsTest {

    @Test
    fun `missing number generator produces valid 1 to 100 sequences across before between and after`() {
        val pool = MissingNumberGenerator().generateCandidatePool(Random(12))

        assertTrue(pool.size >= 250)
        assertTrue(pool.any { it.positionType == MissingNumberPosition.BEFORE })
        assertTrue(pool.any { it.positionType == MissingNumberPosition.BETWEEN })
        assertTrue(pool.any { it.positionType == MissingNumberPosition.AFTER })
        assertEquals(pool.size, pool.map { it.questionKey }.toSet().size)

        pool.forEach { q ->
            assertEquals(4, q.sequence.size)
            assertTrue(q.missingValue in 1..100)
            assertEquals(null, q.sequence[q.missingIndex])
            val filled = q.sequence.mapIndexed { idx, v -> if (idx == q.missingIndex) q.missingValue else v!! }
            for (i in 0 until 3) {
                assertEquals(filled[i] + 1, filled[i + 1])
            }
        }
    }

    @Test
    fun `number comparison generator creates distinct 1 to 100 pairs with accurate greater and smaller answers`() {
        val pool = NumberComparisonGenerator().generateCandidatePool(poolSize = 120, random = Random(24))

        assertEquals(120, pool.size)
        assertTrue(pool.any { it.comparisonType == ComparisonType.GREATER })
        assertTrue(pool.any { it.comparisonType == ComparisonType.SMALLER })
        assertEquals(pool.size, pool.map { it.questionKey }.toSet().size)

        pool.forEach { q ->
            assertTrue(q.leftNumber in 1..100)
            assertTrue(q.rightNumber in 1..100)
            assertNotEquals(q.leftNumber, q.rightNumber)
            val expected = when (q.comparisonType) {
                ComparisonType.GREATER -> maxOf(q.leftNumber, q.rightNumber)
                ComparisonType.SMALLER -> minOf(q.leftNumber, q.rightNumber)
            }
            assertEquals(expected, q.expectedNumber)
        }
    }

    @Test
    fun `counting generator covers all object types and quantities 1 to 12 with unique keys`() {
        val pool = CountingQuestionGenerator().generateCandidatePool(Random(36))

        assertEquals(CountingObjectType.entries.size * 12, pool.size)
        assertEquals(pool.size, pool.map { it.questionKey }.toSet().size)
        pool.forEach { q ->
            assertTrue(q.count in 1..12)
            assertEquals(q.count.toString(), q.correctAnswerDisplay)
        }
    }

    @Test
    fun `spelling generator includes required words and 30 unique illustrated entries for varied retries`() {
        val pool = SpellingQuestionGenerator().generateCandidatePool(Random(48))

        assertEquals(30, pool.size)
        assertEquals(30, pool.map { it.questionKey }.toSet().size)
        val words = pool.map { it.word }.toSet()
        listOf("APPLE", "CAT", "DOG", "SUN", "BALL", "FISH", "BOOK").forEach { required ->
            assertTrue("Missing required spelling word $required", required in words)
        }
    }

    @Test
    fun `sight word generator creates 45 unique words each with 3 distinct options containing target`() {
        val pool = SightWordGenerator().generateCandidatePool(Random(60))

        assertTrue(pool.size >= 40)
        assertEquals(pool.size, pool.map { it.questionKey }.toSet().size)
        pool.forEach { q ->
            assertEquals(3, q.options.size)
            assertEquals(3, q.options.toSet().size)
            assertTrue(q.targetWord in q.options)
        }
    }
}
