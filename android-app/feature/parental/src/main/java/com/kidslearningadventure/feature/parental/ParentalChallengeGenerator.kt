package com.kidslearningadventure.feature.parental

import kotlin.random.Random

data class ParentalChallenge(
    val questionText: String,
    val correctAnswer: Int,
    val options: List<Int>,
)

/**
 * Generates randomized adult-level arithmetic verification challenges so children aged 4–7
 * cannot bypass Parent Settings by memorizing a fixed check.
 */
object ParentalChallengeGenerator {

    fun generate(random: Random = Random.Default): ParentalChallenge {
        val useMultiplication = random.nextBoolean()
        val questionText: String
        val correctAnswer: Int

        if (useMultiplication) {
            val a = random.nextInt(4, 10)
            val b = random.nextInt(4, 10)
            correctAnswer = a * b
            questionText = "What is $a × $b?"
        } else {
            val a = random.nextInt(14, 42)
            val b = random.nextInt(13, 35)
            correctAnswer = a + b
            questionText = "What is $a + $b?"
        }

        val options = linkedSetOf(correctAnswer)
        val offsets = listOf(-6, -4, -3, -2, -1, 1, 2, 3, 4, 6, 8, -8).shuffled(random)
        for (offset in offsets) {
            if (options.size >= 4) break
            val candidate = correctAnswer + offset
            if (candidate > 0) {
                options.add(candidate)
            }
        }
        var fallback = correctAnswer + 5
        while (options.size < 4) {
            options.add(fallback)
            fallback += 2
        }

        return ParentalChallenge(
            questionText = questionText,
            correctAnswer = correctAnswer,
            options = options.toList().shuffled(random),
        )
    }
}
