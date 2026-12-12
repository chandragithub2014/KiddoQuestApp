package com.kidslearningadventure.feature.parental

import com.kidslearningadventure.domain.model.AppSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ParentalChallengeGeneratorTest {

    @Test
    fun `generated challenges always have four distinct positive options including the exact answer`() {
        val random = Random(42)
        repeat(60) {
            val challenge = ParentalChallengeGenerator.generate(random)
            assertEquals(4, challenge.options.size)
            assertEquals(4, challenge.options.toSet().size)
            assertTrue(challenge.options.all { it > 0 })
            assertTrue(challenge.correctAnswer in challenge.options)
            assertTrue(challenge.questionText.startsWith("What is "))
            assertTrue(challenge.questionText.endsWith("?"))
        }
    }

    @Test
    fun `generated challenge text matches the exact mathematical result`() {
        val random = Random(99)
        repeat(40) {
            val challenge = ParentalChallengeGenerator.generate(random)
            val body = challenge.questionText
                .removePrefix("What is ")
                .removeSuffix("?")
                .trim()

            val expected = if ("×" in body) {
                val (a, b) = body.split("×").map { it.trim().toInt() }
                a * b
            } else {
                val (a, b) = body.split("+").map { it.trim().toInt() }
                a + b
            }

            assertEquals(expected, challenge.correctAnswer)
        }
    }

    @Test
    fun `daily playtime limit triggers only when enabled and today playtime reaches limit`() {
        val underLimit = AppSettings(
            dailyPlaytimeLimitMinutes = 20,
            isDailyLimitEnabled = true,
            todayPlaytimeSeconds = 1199L,
        )
        assertFalse(underLimit.isDailyPlaytimeLimitReached)
        assertEquals(1L, underLimit.remainingDailySeconds)

        val atLimit = AppSettings(
            dailyPlaytimeLimitMinutes = 20,
            isDailyLimitEnabled = true,
            todayPlaytimeSeconds = 1200L,
        )
        assertTrue(atLimit.isDailyPlaytimeLimitReached)
        assertEquals(0L, atLimit.remainingDailySeconds)

        val limitDisabled = AppSettings(
            dailyPlaytimeLimitMinutes = 20,
            isDailyLimitEnabled = false,
            todayPlaytimeSeconds = 5000L,
        )
        assertFalse(limitDisabled.isDailyPlaytimeLimitReached)
    }
}
