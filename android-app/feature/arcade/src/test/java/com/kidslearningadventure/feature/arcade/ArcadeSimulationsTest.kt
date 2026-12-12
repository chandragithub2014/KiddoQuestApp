package com.kidslearningadventure.feature.arcade

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ArcadeSimulationsTest {

    @Test
    fun `target shooting spawns targets registers 20 hits and finishes with win`() {
        val sim = TargetShootingSimulation(targetGoal = 20, totalDurationSeconds = 75f, random = Random(11))

        var safetySteps = 0
        while (!sim.isFinished && safetySteps < 2000) {
            safetySteps++
            sim.step(0.05f)
            val target = sim.targets.firstOrNull { it.y in 0.05f..0.85f }
            if (target != null) {
                sim.fireAt(target.x, target.y)
            }
        }

        val snap = sim.snapshot()
        assertTrue(snap.isFinished)
        assertTrue(snap.didWin)
        assertEquals(20, snap.hits)
    }

    @Test
    fun `target shooting finishes as loss when timer expires below 20 hits`() {
        val sim = TargetShootingSimulation(targetGoal = 20, totalDurationSeconds = 5f, random = Random(15))
        repeat(110) { sim.step(0.05f) }

        val snap = sim.snapshot()
        assertTrue(snap.isFinished)
        assertFalse(snap.didWin)
        assertEquals(0, snap.remainingSeconds)
    }

    @Test
    fun `balloon shooting moves shooter within bounds and pops 15 upward floating balloons`() {
        val sim = BalloonShootingSimulation(balloonGoal = 15, totalDurationSeconds = 75f, random = Random(22))

        sim.setShooterNormalizedX(-1f)
        assertEquals(0.10f, sim.shooterX, 0.001f)
        sim.setShooterNormalizedX(2f)
        assertEquals(0.90f, sim.shooterX, 0.001f)

        var steps = 0
        while (!sim.isFinished && steps < 3000) {
            steps++
            val balloon = sim.balloons.firstOrNull { it.y in 0.10f..0.78f }
            if (balloon != null) {
                sim.setShooterNormalizedX(balloon.x)
                sim.fireDart()
            }
            sim.step(0.04f)
        }

        val snap = sim.snapshot()
        assertTrue(snap.isFinished)
        assertTrue(snap.didWin)
        assertEquals(15, snap.burstCount)
    }
}
