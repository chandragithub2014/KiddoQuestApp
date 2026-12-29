package com.kidslearningadventure.domain.generator

import com.kidslearningadventure.domain.education.EducationalQuestion
import com.kidslearningadventure.domain.education.QuestionPoolSelector
import javax.inject.Inject
import kotlin.random.Random

// -----------------------------------------------------------------------------
// LEVEL 12 – Number Sequence Adventure (+5 and +10 counting forward, 1..100)
// -----------------------------------------------------------------------------

enum class SequenceMissingPattern {
    BEGINNING,
    MIDDLE,
    END,
    MULTIPLE,
}

data class NumberSequenceQuestion(
    override val questionKey: String,
    val step: Int,
    val fullSequence: List<Int>,
    val displaySequence: List<Int?>,
    val missingIndices: List<Int>,
    val expectedValues: Map<Int, Int>,
    val missingPattern: SequenceMissingPattern,
    override val promptText: String,
    override val spokenPrompt: String,
    val completedSpokenText: String,
    val hintMessage: String,
) : EducationalQuestion {
    override val correctAnswerDisplay: String
        get() {
            val answers = missingIndices.mapNotNull { expectedValues[it]?.toString() }
            return when (answers.size) {
                0 -> ""
                1 -> answers.first()
                2 -> "${answers[0]} and ${answers[1]}"
                else -> answers.joinToString(", ")
            }
        }
}

/**
 * Reusable, mathematically validated generator for forward skip-counting sequences (+5, +10).
 * Every generated sequence keeps all values strictly in 1..100 and ensures every consecutive
 * pair increases by exactly [step].
 */
class NumberSequenceGenerator @Inject constructor() {

    /**
     * Generates a single validated sequence question or throws [IllegalArgumentException]
     * if any number falls outside 1..100 or the increment is invalid.
     */
    fun createValidatedQuestion(
        step: Int,
        start: Int,
        length: Int,
        missingIndices: List<Int>,
    ): NumberSequenceQuestion {
        require(step > 0) { "Step must be positive, got $step" }
        require(length in 4..6) { "Sequence length must be between 4 and 6, got $length" }

        val fullSequence = List(length) { index -> start + (index * step) }
        require(fullSequence.all { it in MIN_VALUE..MAX_VALUE }) {
            "All sequence numbers must stay within $MIN_VALUE..$MAX_VALUE: $fullSequence"
        }

        val normalizedMissing = missingIndices
            .distinct()
            .filter { it in fullSequence.indices }
            .sorted()
        require(normalizedMissing.isNotEmpty()) { "At least one missing index is required" }

        val displaySequence = fullSequence.mapIndexed { index, value ->
            if (index in normalizedMissing) null else value
        }
        val expectedValues = normalizedMissing.associateWith { fullSequence[it] }

        val pattern = when {
            normalizedMissing.size > 1 -> SequenceMissingPattern.MULTIPLE
            normalizedMissing.first() == 0 -> SequenceMissingPattern.BEGINNING
            normalizedMissing.first() == fullSequence.lastIndex -> SequenceMissingPattern.END
            else -> SequenceMissingPattern.MIDDLE
        }

        val stepWord = numberToWord(step)
        val promptText = if (normalizedMissing.size == 1) {
            "Count forward by $step! Find the missing number."
        } else {
            "Count forward by $step! Find both missing numbers."
        }

        val spokenItems = displaySequence.joinToString(", ") { value ->
            value?.toString() ?: "blank"
        }
        val questionEnding = when (pattern) {
            SequenceMissingPattern.BEGINNING -> "What number comes first?"
            SequenceMissingPattern.END -> "What number comes next?"
            SequenceMissingPattern.MIDDLE -> "What number goes in the middle?"
            SequenceMissingPattern.MULTIPLE -> "What are the missing numbers?"
        }
        val spokenPrompt = "Count forward by $stepWord. $spokenItems. $questionEnding"

        val firstMissingIdx = normalizedMissing.first()
        val hintMessage = when {
            firstMissingIdx > 0 && displaySequence[firstMissingIdx - 1] != null -> {
                val prev = displaySequence[firstMissingIdx - 1]!!
                "Try counting $stepWord more from $prev."
            }
            firstMissingIdx < fullSequence.lastIndex && displaySequence[firstMissingIdx + 1] != null -> {
                val next = displaySequence[firstMissingIdx + 1]!!
                "Try counting $stepWord less than $next."
            }
            else -> "Each circle increases by $step."
        }

        val missingKey = normalizedMissing.joinToString("_")
        return NumberSequenceQuestion(
            questionKey = "L12_S${step}_L${length}_ST${start}_M$missingKey",
            step = step,
            fullSequence = fullSequence,
            displaySequence = displaySequence,
            missingIndices = normalizedMissing,
            expectedValues = expectedValues,
            missingPattern = pattern,
            promptText = promptText,
            spokenPrompt = spokenPrompt,
            completedSpokenText = fullSequence.joinToString(", "),
            hintMessage = hintMessage,
        )
    }

    /**
     * Builds a rich candidate pool for the configured increment ([step] = 5 or 10)
     * covering beginning, middle, end, and 2-missing-number patterns.
     */
    fun generateCandidatePoolForStep(
        step: Int,
        includeMultipleMissing: Boolean = true,
        random: Random = Random.Default,
    ): List<NumberSequenceQuestion> {
        require(step == STEP_FIVE || step == STEP_TEN) {
            "Supported steps are $STEP_FIVE and $STEP_TEN, got $step"
        }

        val pool = mutableListOf<NumberSequenceQuestion>()
        val configurations = buildList {
            if (step == STEP_FIVE) {
                // Multiples of 5, length 5: 5..25 up to 80..100
                for (start in 5..80 step 5) {
                    add(start to 5)
                }
            } else {
                // Multiples of 10, length 5: 10..50 up to 60..100
                for (start in 10..60 step 10) {
                    add(start to 5)
                }
                // Multiples of 10, length 6: 10..60 up to 50..100
                for (start in 10..50 step 10) {
                    add(start to 6)
                }
                // Ending-in-5 +10 sequences for rich variety: 5..45 up to 55..95
                for (start in 5..55 step 10) {
                    add(start to 5)
                }
            }
        }

        for ((start, length) in configurations) {
            val midIdx = length / 2
            val altMidIdx = if (length >= 6) 2 else 1

            // Single missing: beginning, middle, end
            pool.add(createValidatedQuestion(step, start, length, listOf(0)))
            pool.add(createValidatedQuestion(step, start, length, listOf(midIdx)))
            pool.add(createValidatedQuestion(step, start, length, listOf(length - 1)))

            if (includeMultipleMissing) {
                // Two missing numbers across varied non-trivial pairs
                val doublePairs = if (length == 6) {
                    listOf(listOf(1, 4), listOf(2, 5), listOf(0, 3))
                } else {
                    listOf(listOf(altMidIdx, length - 1), listOf(0, midIdx), listOf(1, 3))
                }
                doublePairs.forEach { pair ->
                    pool.add(createValidatedQuestion(step, start, length, pair))
                }
            }
        }

        return pool.distinctBy { it.questionKey }.shuffled(random)
    }

    /**
     * Generates the combined pool across both +5 and +10 increments.
     */
    fun generateCandidatePool(random: Random = Random.Default): List<NumberSequenceQuestion> =
        (generateCandidatePoolForStep(STEP_FIVE, includeMultipleMissing = true, random = random) +
            generateCandidatePoolForStep(STEP_TEN, includeMultipleMissing = true, random = random))
            .distinctBy { it.questionKey }
            .shuffled(random)

    /**
     * Selects a duplicate-free, history-aware session of [totalCount] questions that:
     * - Balances +5 and +10 sequences evenly.
     * - Starts with single missing numbers (first ~55% of questions).
     * - Gradually introduces two missing numbers (remaining ~45% of questions).
     * - Includes beginning, middle, and end single-missing positions.
     */
    fun selectProgressiveSessionQuestions(
        poolSelector: QuestionPoolSelector,
        recentQuestionKeys: List<String>,
        totalCount: Int = DEFAULT_QUESTION_COUNT,
        random: Random = Random.Default,
    ): List<NumberSequenceQuestion> {
        val fivePool = generateCandidatePoolForStep(STEP_FIVE, includeMultipleMissing = true, random = random)
        val tenPool = generateCandidatePoolForStep(STEP_TEN, includeMultipleMissing = true, random = random)

        val singleTarget = (totalCount + 1) / 2 // 8 out of 15
        val multiTarget = totalCount - singleTarget // 7 out of 15

        val fiveSingle = poolSelector.selectQuestions(
            candidatePool = fivePool.filter { it.missingIndices.size == 1 },
            count = (singleTarget + 1) / 2,
            recentQuestionKeys = recentQuestionKeys,
            random = random,
        )
        val tenSingle = poolSelector.selectQuestions(
            candidatePool = tenPool.filter { it.missingIndices.size == 1 },
            count = singleTarget - fiveSingle.size,
            recentQuestionKeys = recentQuestionKeys,
            random = random,
        )

        val fiveMulti = poolSelector.selectQuestions(
            candidatePool = fivePool.filter { it.missingIndices.size == 2 },
            count = (multiTarget + 1) / 2,
            recentQuestionKeys = recentQuestionKeys,
            random = random,
        )
        val tenMulti = poolSelector.selectQuestions(
            candidatePool = tenPool.filter { it.missingIndices.size == 2 },
            count = multiTarget - fiveMulti.size,
            recentQuestionKeys = recentQuestionKeys,
            random = random,
        )

        val singlePhase = interleave(fiveSingle, tenSingle)
        val multiPhase = interleave(fiveMulti, tenMulti)

        return (singlePhase + multiPhase)
            .distinctBy { it.questionKey }
            .take(totalCount)
    }

    private fun <T> interleave(first: List<T>, second: List<T>): List<T> = buildList {
        val maxLen = maxOf(first.size, second.size)
        for (i in 0 until maxLen) {
            if (i < first.size) add(first[i])
            if (i < second.size) add(second[i])
        }
    }

    private fun numberToWord(value: Int): String = when (value) {
        5 -> "five"
        10 -> "ten"
        else -> value.toString()
    }

    companion object {
        const val MIN_VALUE = 1
        const val MAX_VALUE = 100
        const val STEP_FIVE = 5
        const val STEP_TEN = 10
        const val DEFAULT_QUESTION_COUNT = 15
    }
}
