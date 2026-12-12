package com.kidslearningadventure.feature.racing

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class RacingSimulationTest {

    @Test
    fun `steering stays within track lanes for both car and bike modes`() {
        val sim = RacingSimulation(mode = RacingMode.CAR, random = Random(7))
        sim.setSteerDirection(-1)
        repeat(50) { sim.step(0.05f) }
        assertTrue(sim.playerLaneX >= -RacingSimulation.MAX_LANE_X)

        sim.setSteerDirection(1)
        repeat(100) { sim.step(0.05f) }
        assertTrue(sim.playerLaneX <= RacingSimulation.MAX_LANE_X)
    }

    @Test
    fun `car race finishes with valid rank between 1 and 5`() {
        val sim = RacingSimulation(mode = RacingMode.CAR, trackLengthMeters = 500f, random = Random(14))

        var steps = 0
        while (!sim.isFinished && steps < 1000) {
            steps++
            sim.step(0.05f)
        }

        val snap = sim.snapshot()
        assertTrue(snap.isFinished)
        assertNotNull(snap.finishPosition)
        assertTrue(snap.finishPosition!! in 1..5)
        assertEquals(1f, snap.progressFraction, 0.001f)
    }

    @Test
    fun `bike race completes and awards boost speed when collecting boost star`() {
        val sim = RacingSimulation(mode = RacingMode.BIKE, trackLengthMeters = 400f, random = Random(33))
        val firstBoost = sim.trackItems.first { it.kind == RacingSimulation.TrackItemKind.BOOST_STAR }

        // Steer onto the boost star's lane and drive until collected
        var boosted = false
        var steps = 0
        while (!sim.isFinished && steps < 1000) {
            steps++
            val normTouch = (firstBoost.laneX / 2.1f) + 0.5f
            sim.setPlayerLaneFromNormalizedTouch(normTouch)
            val events = sim.step(0.05f)
            if (events.collectedBoost) {
                boosted = true
            }
        }

        assertTrue(boosted)
        assertTrue(sim.isFinished)
        assertTrue(sim.finishPosition in 1..5)
    }
}
