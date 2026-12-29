package com.kidslearningadventure.domain.generator

import com.kidslearningadventure.domain.education.QuestionPoolSelector
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class NumberSequenceGeneratorTest {

    private val generator = NumberSequenceGenerator()
    private val selector = QuestionPoolSelector()

    @Test
    fun `plus five and plus ten candidate pools produce only valid sequences within 1 to 100`() {
        val fivePool = generator.generateCandidatePoolForStep(NumberSequenceGenerator.STEP_FIVE, random = Random(42))
        val tenPool = generator.generateCandidatePoolForStep(NumberSequenceGenerator.STEP_TEN, random = Random(42))

        assertTrue("Expected rich +5 pool", fivePool.size >= 80)
        assertTrue("Expected rich +10 pool", tenPool.size >= 80)

        (fivePool + tenPool).forEach { question ->
            assertTrue(
                "All numbers must be in 1..100 for ${question.questionKey}: ${question.fullSequence}",
                question.fullSequence.all { it in 1..100 },
            )
            for (i in 0 until question.fullSequence.lastIndex) {
                val diff = question.fullSequence[i + 1] - question.fullSequence[i]
                assertEquals(
                    "Invalid step in ${question.questionKey}: ${question.fullSequence}",
                    question.step,
                    diff,
                )
            }
            assertEquals(question.fullSequence.size, question.displaySequence.size)
            assertTrue(question.missingIndices.isNotEmpty())
            question.missingIndices.forEach { idx ->
                assertEquals(null, question.displaySequence[idx])
                assertEquals(question.fullSequence[idx], question.expectedValues[idx])
            }
        }
    }

    @Test
    fun `createValidatedQuestion rejects sequences exceeding 100 or below 1`() {
        val overLimit = runCatching {
            generator.createValidatedQuestion(step = 10, start = 70, length = 5, missingIndices = listOf(2))
        }
        assertTrue("Sequence ending at 110 must be rejected", overLimit.isFailure)

        val underLimit = runCatching {
            generator.createValidatedQuestion(step = 5, start = 0, length = 5, missingIndices = listOf(0))
        }
        assertTrue("Sequence starting at 0 must be rejected", underLimit.isFailure)
    }

    @Test
    fun `candidate pool covers beginning, middle, end, and multiple missing positions`() {
        val pool = generator.generateCandidatePool(random = Random(7))
        val patterns = pool.map { it.missingPattern }.toSet()

        assertTrue(SequenceMissingPattern.BEGINNING in patterns)
        assertTrue(SequenceMissingPattern.MIDDLE in patterns)
        assertTrue(SequenceMissingPattern.END in patterns)
        assertTrue(SequenceMissingPattern.MULTIPLE in patterns)
    }

    @Test
    fun `progressive session selects 15 unique questions starting with single blanks then double blanks`() {
        val session = generator.selectProgressiveSessionQuestions(
            poolSelector = selector,
            recentQuestionKeys = emptyList(),
            totalCount = 15,
            random = Random(123),
        )

        assertEquals(15, session.size)
        assertEquals(15, session.map { it.questionKey }.distinct().size)

        // First 8 questions have 1 missing number; last 7 have 2 missing numbers
        assertTrue(session.take(8).all { it.missingIndices.size == 1 })
        assertTrue(session.drop(8).all { it.missingIndices.size == 2 })

        // Balanced mix of +5 and +10
        assertTrue(session.any { it.step == 5 })
        assertTrue(session.any { it.step == 10 })

        // Subsequent attempt avoids repeating the previous attempt's questions
        val usedKeys = session.map { it.questionKey }
        val nextSession = generator.selectProgressiveSessionQuestions(
            poolSelector = selector,
            recentQuestionKeys = usedKeys,
            totalCount = 15,
            random = Random(456),
        )
        assertEquals(15, nextSession.size)
        assertTrue(
            "Next session should use fresh questions instead of immediate repeats",
            nextSession.none { it.questionKey in usedKeys.toSet() },
        )
    }

    @Test
    fun `expected display matches example sequences`() {
        val ex1 = generator.createValidatedQuestion(step = 5, start = 5, length = 5, missingIndices = listOf(2))
        assertEquals(listOf(5, 10, null, 20, 25), ex1.displaySequence)
        assertEquals("15", ex1.correctAnswerDisplay)

        val ex2 = generator.createValidatedQuestion(step = 5, start = 10, length = 5, missingIndices = listOf(1, 4))
        assertEquals(listOf(10, null, 20, 25, null), ex2.displaySequence)
        assertEquals("15 and 30", ex2.correctAnswerDisplay)

        val ex3 = generator.createValidatedQuestion(step = 10, start = 10, length = 6, missingIndices = listOf(2, 5))
        assertEquals(listOf(10, 20, null, 40, 50, null), ex3.displaySequence)
        assertEquals("30 and 60", ex3.correctAnswerDisplay)
        assertFalse(ex3.hintMessage.isBlank())
    }
}
