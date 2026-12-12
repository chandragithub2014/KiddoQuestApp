package com.kidslearningadventure.feature.puzzle

import kotlin.random.Random

/**
 * Pure Kotlin grid physics, collision, and 4+ horizontal/vertical color matching engine
 * for Level 3 – Color Block Matching.
 */
class ColorBlockSimulation(
    val columns: Int = 6,
    val rows: Int = 10,
    var targetScore: Int = 500,
    private val colorCount: Int = 4,
    private val random: Random = Random.Default,
) {
    data class FallingBlock(
        var col: Int,
        var rowFloat: Float,
        val colorIndex: Int,
    ) {
        val currentRow: Int get() = rowFloat.toInt()
    }

    data class ClearedCell(
        val col: Int,
        val row: Int,
        val colorIndex: Int,
    )

    data class StepResult(
        val clearedCells: List<ClearedCell> = emptyList(),
        val pointsEarned: Int = 0,
        val blockLanded: Boolean = false,
    )

    data class Snapshot(
        val score: Int,
        val targetScore: Int,
        val nextColorIndex: Int,
        val elapsedSeconds: Int,
        val isFinished: Boolean,
        val didWin: Boolean,
    )

    /** Grid indexed as grid[row][col], where -1 means empty and 0..3 represent block colors. */
    val grid: Array<IntArray> = Array(rows) { IntArray(columns) { EMPTY } }

    var activeBlock: FallingBlock? = null
        private set
    var nextColorIndex: Int = random.nextInt(colorCount)
        private set
    var score: Int = 0
        private set
    var elapsedSeconds: Float = 0f
        private set
    var isFinished: Boolean = false
        private set

    private var fallSpeedRowsPerSecond: Float = 1.85f

    init {
        spawnNextBlock()
    }

    @Synchronized
    fun configureTargetScore(newTargetScore: Int) {
        if (newTargetScore > 0) {
            targetScore = newTargetScore
        }
    }

    @Synchronized
    fun reset() {
        for (r in 0 until rows) {
            for (c in 0 until columns) {
                grid[r][c] = EMPTY
            }
        }
        score = 0
        elapsedSeconds = 0f
        isFinished = false
        nextColorIndex = random.nextInt(colorCount)
        activeBlock = null
        spawnNextBlock()
    }

    @Synchronized
    fun moveLeft(): Boolean {
        if (isFinished) return false
        val block = activeBlock ?: return false
        val targetCol = block.col - 1
        if (targetCol < 0) return false
        val checkRow = block.rowFloat.toInt().coerceIn(0, rows - 1)
        val nextCheckRow = (block.rowFloat + 0.85f).toInt().coerceIn(0, rows - 1)
        if (grid[checkRow][targetCol] == EMPTY && grid[nextCheckRow][targetCol] == EMPTY) {
            block.col = targetCol
            return true
        }
        return false
    }

    @Synchronized
    fun moveRight(): Boolean {
        if (isFinished) return false
        val block = activeBlock ?: return false
        val targetCol = block.col + 1
        if (targetCol >= columns) return false
        val checkRow = block.rowFloat.toInt().coerceIn(0, rows - 1)
        val nextCheckRow = (block.rowFloat + 0.85f).toInt().coerceIn(0, rows - 1)
        if (grid[checkRow][targetCol] == EMPTY && grid[nextCheckRow][targetCol] == EMPTY) {
            block.col = targetCol
            return true
        }
        return false
    }

    @Synchronized
    fun moveToColumn(targetCol: Int): Boolean {
        if (isFinished) return false
        val clamped = targetCol.coerceIn(0, columns - 1)
        val block = activeBlock ?: return false
        if (clamped == block.col) return false
        val step = if (clamped > block.col) 1 else -1
        var moved = false
        while (block.col != clamped) {
            val ok = if (step > 0) moveRight() else moveLeft()
            if (!ok) break
            moved = true
        }
        return moved
    }

    @Synchronized
    fun hardDrop(): StepResult {
        if (isFinished) return StepResult()
        val block = activeBlock ?: return StepResult()
        val landingRow = findLandingRow(block.col, block.rowFloat.toInt().coerceAtLeast(0))
        block.rowFloat = landingRow.toFloat()
        return lockActiveBlockAndResolve(block, landingRow)
    }

    @Synchronized
    fun step(dtSeconds: Float): StepResult {
        if (isFinished) return StepResult()
        elapsedSeconds += dtSeconds

        val block = activeBlock ?: run {
            spawnNextBlock()
            return StepResult()
        }

        val nextRowFloat = block.rowFloat + fallSpeedRowsPerSecond * dtSeconds
        val landingRow = findLandingRow(block.col, block.rowFloat.toInt().coerceAtLeast(0))

        return if (nextRowFloat >= landingRow.toFloat()) {
            block.rowFloat = landingRow.toFloat()
            lockActiveBlockAndResolve(block, landingRow)
        } else {
            block.rowFloat = nextRowFloat
            StepResult()
        }
    }

    /**
     * Finds all horizontal and vertical runs of 4 or more blocks of the same color,
     * removes them, applies column gravity, and repeats for cascades.
     */
    @Synchronized
    fun resolveAllMatches(): Pair<List<ClearedCell>, Int> {
        val allCleared = mutableListOf<ClearedCell>()
        var totalPoints = 0
        var cascadeLevel = 0

        while (true) {
            val matchedCoords = findFourOrMoreMatches()
            if (matchedCoords.isEmpty()) break

            cascadeLevel++
            for ((r, c) in matchedCoords) {
                val color = grid[r][c]
                if (color != EMPTY) {
                    allCleared.add(ClearedCell(col = c, row = r, colorIndex = color))
                    grid[r][c] = EMPTY
                }
            }

            // Award generous kid-friendly points: 125 pts for 4 blocks + 40 per extra + cascade bonus
            val extraBlocks = (matchedCoords.size - 4).coerceAtLeast(0)
            val basePoints = 125 + extraBlocks * 40
            val cascadeBonus = if (cascadeLevel > 1) (cascadeLevel - 1) * 60 else 0
            totalPoints += basePoints + cascadeBonus

            applyGravity()
        }

        if (totalPoints > 0) {
            score += totalPoints
            if (score >= targetScore) {
                isFinished = true
            }
        }
        return allCleared to totalPoints
    }

    @Synchronized
    fun findLandingRow(col: Int, fromRow: Int): Int {
        var r = fromRow.coerceIn(0, rows - 1)
        while (r + 1 < rows && grid[r + 1][col] == EMPTY) {
            r++
        }
        return r
    }

    @Synchronized
    fun snapshot(): Snapshot = Snapshot(
        score = score,
        targetScore = targetScore,
        nextColorIndex = nextColorIndex,
        elapsedSeconds = elapsedSeconds.toInt().coerceAtLeast(1),
        isFinished = isFinished,
        didWin = score >= targetScore,
    )

    private fun lockActiveBlockAndResolve(block: FallingBlock, row: Int): StepResult {
        if (row in 0 until rows && block.col in 0 until columns) {
            grid[row][block.col] = block.colorIndex
        }
        activeBlock = null

        val (cleared, points) = resolveAllMatches()

        if (!isFinished) {
            spawnNextBlock()
        }
        return StepResult(
            clearedCells = cleared,
            pointsEarned = points,
            blockLanded = true,
        )
    }

    private fun spawnNextBlock() {
        val preferredCol = columns / 2
        val spawnCol = if (grid[0][preferredCol] == EMPTY) {
            preferredCol
        } else {
            (0 until columns).firstOrNull { grid[0][it] == EMPTY }
        }

        if (spawnCol == null) {
            // Board is completely filled at top row
            isFinished = true
            activeBlock = null
            return
        }

        val colorToSpawn = nextColorIndex
        nextColorIndex = random.nextInt(colorCount)
        activeBlock = FallingBlock(
            col = spawnCol,
            rowFloat = 0f,
            colorIndex = colorToSpawn,
        )
    }

    private fun findFourOrMoreMatches(): Set<Pair<Int, Int>> {
        val matched = mutableSetOf<Pair<Int, Int>>()

        // Horizontal runs of >= 4
        for (r in 0 until rows) {
            var c = 0
            while (c < columns) {
                val color = grid[r][c]
                if (color == EMPTY) {
                    c++
                    continue
                }
                var end = c + 1
                while (end < columns && grid[r][end] == color) {
                    end++
                }
                if (end - c >= 4) {
                    for (k in c until end) {
                        matched.add(r to k)
                    }
                }
                c = end
            }
        }

        // Vertical runs of >= 4
        for (c in 0 until columns) {
            var r = 0
            while (r < rows) {
                val color = grid[r][c]
                if (color == EMPTY) {
                    r++
                    continue
                }
                var end = r + 1
                while (end < rows && grid[end][c] == color) {
                    end++
                }
                if (end - r >= 4) {
                    for (k in r until end) {
                        matched.add(k to c)
                    }
                }
                r = end
            }
        }

        return matched
    }

    private fun applyGravity() {
        for (c in 0 until columns) {
            var writeRow = rows - 1
            for (readRow in rows - 1 downTo 0) {
                val value = grid[readRow][c]
                if (value != EMPTY) {
                    grid[writeRow][c] = value
                    if (writeRow != readRow) {
                        grid[readRow][c] = EMPTY
                    }
                    writeRow--
                }
            }
        }
    }

    companion object {
        const val EMPTY = -1
    }
}
