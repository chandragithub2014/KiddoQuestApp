package com.kidslearningadventure.domain.education

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class QuestionPoolSelectorTest {

    private val selector = QuestionPoolSelector()

    private data class DummyQuestion(
        override val questionKey: String,
    ) : EducationalQuestion {
        override val promptText: String = "Prompt $questionKey"
        override val spokenPrompt: String = "Spoken $questionKey"
        override val correctAnswerDisplay: String = questionKey
    }

    @Test
    fun `selects requested count without duplicates and excludes recently asked questions`() {
        val pool = (1..30).map { DummyQuestion("q_$it") }
        val recent = (1..15).map { "q_$it" }

        val selected = selector.selectQuestions(
            candidatePool = pool,
            count = 15,
            recentQuestionKeys = recent,
            random = Random(42),
        )

        assertEquals(15, selected.size)
        assertEquals(15, selected.map { it.questionKey }.toSet().size)
        assertTrue(selected.none { it.questionKey in recent })
    }

    @Test
    fun `gracefully recycles oldest used questions when unseen pool is exhausted without intra-attempt duplicates`() {
        val pool = (1..20).map { DummyQuestion("q_$it") }
        // 15 recently used (newest first: q_15 down to q_1) -> only 5 unseen remain
        val recent = (15 downTo 1).map { "q_$it" }

        val selected = selector.selectQuestions(
            candidatePool = pool,
            count = 15,
            recentQuestionKeys = recent,
            random = Random(7),
        )

        assertEquals(15, selected.size)
        assertEquals(15, selected.map { it.questionKey }.toSet().size)
        val keys = selected.map { it.questionKey }.toSet()
        // All 5 unseen questions must be prioritized
        assertTrue((16..20).all { "q_$it" in keys })
    }

    @Test
    fun `deduplicates duplicate candidate keys in source pool`() {
        val pool = listOf(
            DummyQuestion("dup"),
            DummyQuestion("dup"),
            DummyQuestion("a"),
            DummyQuestion("b"),
        )

        val selected = selector.selectQuestions(
            candidatePool = pool,
            count = 5,
            recentQuestionKeys = emptyList(),
            random = Random(1),
        )

        assertEquals(3, selected.size)
        assertEquals(3, selected.map { it.questionKey }.toSet().size)
    }
}
