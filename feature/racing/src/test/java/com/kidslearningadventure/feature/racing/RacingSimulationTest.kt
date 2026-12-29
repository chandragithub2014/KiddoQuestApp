package com.kidslearningadventure.feature.racing

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class RacingSimulationTest {

    @Test
    fun `countdown ticks 3 2 1 go before racing begins`() {
        val sim = RacingSimulation(mode = RacingMode.CAR, random = Random(11))
        assertEquals(RacePhase.COUNTDOWN, sim.phase)

        val seenTicks = mutableListOf<Int>()
        repeat(80) {
            val events = sim.step(0.05f)
            events.countdownTick?.let(seenTicks::add)
        }

        assertEquals(listOf(3, 2, 1, 0), seenTicks)
        assertEquals(RacePhase.RACING, sim.phase)
        assertTrue(sim.playerDistance > 0f)
    }

    @Test
    fun `steering stays within track lanes for both car and bike modes`() {
        for (mode in RacingMode.entries) {
            val sim = RacingSimulation(mode = mode, random = Random(7))
            sim.reset(startWithCountdown = false)

            sim.setSteerDirection(-1)
            repeat(50) { sim.step(0.05f) }
            assertTrue(sim.playerLaneX >= -RacingSimulation.MAX_LANE_X)

            sim.setSteerDirection(1)
            repeat(100) { sim.step(0.05f) }
            assertTrue(sim.playerLaneX <= RacingSimulation.MAX_LANE_X)
        }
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
        assertEquals(RacePhase.FINISHED, snap.phase)
        assertNotNull(snap.finishPosition)
        assertTrue(snap.finishPosition!! in 1..5)
        assertEquals(1f, snap.progressFraction, 0.001f)
        assertEquals(4, snap.rivalMarkers.size)
    }

    @Test
    fun `bike race completes and awards boost speed when collecting boost star`() {
        val sim = RacingSimulation(mode = RacingMode.BIKE, trackLengthMeters = 450f, random = Random(33))
        val firstBoost = sim.trackItems.first { it.kind == RacingSimulation.TrackItemKind.BOOST_STAR }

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
        assertTrue(sim.boostsCollected >= 1)
        assertTrue(sim.isFinished)
        assertTrue(sim.finishPosition in 1..5)
    }

    @Test
    fun `track contains coins speed pads and jump ramps and stays smooth on curves`() {
        val sim = RacingSimulation(mode = RacingMode.BIKE, trackLengthMeters = 1000f, random = Random(42))
        val kinds = sim.trackItems.map { it.kind }.toSet()

        assertTrue(RacingSimulation.TrackItemKind.BOOST_STAR in kinds)
        assertTrue(RacingSimulation.TrackItemKind.COIN in kinds)
        assertTrue(RacingSimulation.TrackItemKind.SPEED_PAD in kinds)
        assertTrue(RacingSimulation.TrackItemKind.JUMP_RAMP in kinds)
        assertTrue(RacingSimulation.TrackItemKind.OBSTACLE in kinds)

        // Straight start and finish sightlines
        assertEquals(0f, sim.roadCurveAt(0f), 0.0001f)
        assertEquals(0f, sim.roadCurveAt(990f), 0.0001f)

        // Reset clears counters cleanly
        sim.reset(startWithCountdown = true)
        assertEquals(0, sim.coinsCollected)
        assertEquals(0, sim.boostsCollected)
        assertEquals(RacePhase.COUNTDOWN, sim.phase)
        assertFalse(sim.isFinished)
    }
}
