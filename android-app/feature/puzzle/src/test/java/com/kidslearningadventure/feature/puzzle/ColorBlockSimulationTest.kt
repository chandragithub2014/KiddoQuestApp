package com.kidslearningadventure.feature.puzzle

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ColorBlockSimulationTest {

    @Test
    fun `horizontal match of four same-color blocks clears cells collapses blocks above and awards points`() {
        val sim = ColorBlockSimulation(targetScore = 500, random = Random(5))
        // Place 4 red blocks (color 0) on bottom row + 1 blue block (color 1) directly above col 2
        sim.grid[9][0] = 0
        sim.grid[9][1] = 0
        sim.grid[9][2] = 0
        sim.grid[9][3] = 0
        sim.grid[8][2] = 1

        val (cleared, points) = sim.resolveAllMatches()

        assertEquals(4, cleared.size)
        assertTrue(points >= 125)
        assertEquals(points, sim.score)
        assertEquals(ColorBlockSimulation.EMPTY, sim.grid[9][0])
        assertEquals(ColorBlockSimulation.EMPTY, sim.grid[9][1])
        // Blue block from row 8 col 2 must fall into row 9 col 2
        assertEquals(1, sim.grid[9][2])
        assertEquals(ColorBlockSimulation.EMPTY, sim.grid[8][2])
    }

    @Test
    fun `vertical match of four blocks clears column and finishes level when target score reached`() {
        val sim = ColorBlockSimulation(targetScore = 125, random = Random(9))
        sim.grid[9][4] = 2
        sim.grid[8][4] = 2
        sim.grid[7][4] = 2
        sim.grid[6][4] = 2

        val (cleared, points) = sim.resolveAllMatches()

        assertEquals(4, cleared.size)
        assertTrue(points >= 125)
        assertTrue(sim.isFinished)
        assertTrue(sim.snapshot().didWin)
        for (r in 6..9) {
            assertEquals(ColorBlockSimulation.EMPTY, sim.grid[r][4])
        }
    }

    @Test
    fun `horizontal movement stays safely clamped within board columns`() {
        val sim = ColorBlockSimulation(columns = 6, rows = 10, random = Random(12))
        repeat(10) { sim.moveLeft() }
        assertEquals(0, sim.activeBlock?.col)
        assertFalse(sim.moveLeft())

        repeat(10) { sim.moveRight() }
        assertEquals(5, sim.activeBlock?.col)
        assertFalse(sim.moveRight())
    }
}
