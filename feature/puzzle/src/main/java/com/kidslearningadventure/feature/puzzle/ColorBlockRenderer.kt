package com.kidslearningadventure.feature.puzzle

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.view.MotionEvent
import com.kidslearningadventure.core.game.AdventureGameRenderer
import com.kidslearningadventure.core.game.ParticleBurstSystem

/**
 * Dedicated 60fps Android SurfaceView renderer for Level 3 – Color Block Matching.
 * Renders a bright storybook board, glossy 3D-beveled color blocks with distinct inner symbols,
 * landing-column highlight, and celebratory burst particles when 4+ blocks match.
 */
class ColorBlockRenderer(
    private val simulation: ColorBlockSimulation,
    private val onBlockLanded: () -> Unit,
    private val onBlocksMatched: () -> Unit,
    private val onStateTick: (ColorBlockSimulation.Snapshot) -> Unit,
) : AdventureGameRenderer {

    private val particles = ParticleBurstSystem()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val cellRect = RectF()
    private var bgShader: LinearGradient? = null

    private var boardLeft = 0f
    private var boardTop = 0f
    private var cellSize = 1f
    private var hudAccumulator = 0f

    private val blockFaceColors = intArrayOf(
        Color.parseColor("#FF5C58"), // Red
        Color.parseColor("#2B9CFF"), // Blue
        Color.parseColor("#FFCA28"), // Yellow
        Color.parseColor("#45C954"), // Green
    )

    private val blockShadowColors = intArrayOf(
        Color.parseColor("#C93430"),
        Color.parseColor("#146EC7"),
        Color.parseColor("#D69500"),
        Color.parseColor("#259234"),
    )

    override fun onViewportChanged(width: Int, height: Int) {
        val w = width.coerceAtLeast(1).toFloat()
        val h = height.coerceAtLeast(1).toFloat()
        bgShader = LinearGradient(
            0f,
            0f,
            0f,
            h,
            intArrayOf(
                Color.parseColor("#5ECBFF"),
                Color.parseColor("#B8EEFF"),
                Color.parseColor("#E9FAFF"),
            ),
            null,
            Shader.TileMode.CLAMP,
        )

        val usableTop = h * 0.14f
        val usableBottom = h * 0.80f
        val availW = w * 0.90f
        val availH = (usableBottom - usableTop).coerceAtLeast(100f)
        cellSize = minOf(availW / simulation.columns, availH / simulation.rows)
        val boardW = cellSize * simulation.columns
        val boardH = cellSize * simulation.rows
        boardLeft = (w - boardW) / 2f
        boardTop = usableTop + (availH - boardH) / 2f
    }

    override fun onTouch(action: Int, x: Float, y: Float): Boolean {
        if (action == MotionEvent.ACTION_DOWN) {
            val boardRight = boardLeft + cellSize * simulation.columns
            val boardBottom = boardTop + cellSize * simulation.rows
            if (x in boardLeft..boardRight && y in boardTop..boardBottom) {
                val tappedCol = ((x - boardLeft) / cellSize).toInt()
                if (simulation.moveToColumn(tappedCol)) {
                    onBlockLanded()
                }
                return true
            }
        }
        return false
    }

    override fun update(dtSeconds: Float) {
        val result = simulation.step(dtSeconds)
        handleStepResult(result)
        particles.update(dtSeconds)

        hudAccumulator += dtSeconds
        if (result.clearedCells.isNotEmpty() || result.blockLanded || hudAccumulator >= 0.18f || simulation.isFinished) {
            hudAccumulator = 0f
            onStateTick(simulation.snapshot())
        }
    }

    fun handleStepResult(result: ColorBlockSimulation.StepResult) {
        if (result.clearedCells.isNotEmpty()) {
            onBlocksMatched()
            result.clearedCells.forEach { cell ->
                val cx = boardLeft + (cell.col + 0.5f) * cellSize
                val cy = boardTop + (cell.row + 0.5f) * cellSize
                particles.emitBurst(
                    x = cx,
                    y = cy,
                    primaryColor = blockFaceColors[cell.colorIndex % blockFaceColors.size],
                    count = 10,
                )
            }
        } else if (result.blockLanded) {
            onBlockLanded()
        }
        if (result.clearedCells.isNotEmpty() || result.blockLanded || simulation.isFinished) {
            onStateTick(simulation.snapshot())
        }
    }

    override fun render(canvas: Canvas, width: Int, height: Int) {
        val w = width.toFloat()
        val h = height.toFloat()

        // Sky backdrop
        paint.style = Paint.Style.FILL
        paint.shader = bgShader
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.shader = null

        val boardW = cellSize * simulation.columns
        val boardH = cellSize * simulation.rows

        // Board outer frame
        paint.color = Color.parseColor("#1D4E89")
        cellRect.set(boardLeft - 14f, boardTop - 14f, boardLeft + boardW + 14f, boardTop + boardH + 14f)
        canvas.drawRoundRect(cellRect, 28f, 28f, paint)

        // Board inner surface
        paint.color = Color.parseColor("#F5FBFF")
        cellRect.set(boardLeft, boardTop, boardLeft + boardW, boardTop + boardH)
        canvas.drawRoundRect(cellRect, 20f, 20f, paint)

        // Subtle grid cells
        paint.color = Color.parseColor("#E3F0FA")
        for (r in 0 until simulation.rows) {
            for (c in 0 until simulation.columns) {
                val left = boardLeft + c * cellSize + 3f
                val top = boardTop + r * cellSize + 3f
                cellRect.set(left, top, left + cellSize - 6f, top + cellSize - 6f)
                canvas.drawRoundRect(cellRect, 12f, 12f, paint)
            }
        }

        // Thread-safe copy of grid and active block
        val gridCopy = Array(simulation.rows) { IntArray(simulation.columns) }
        val activeCopy: ColorBlockSimulation.FallingBlock?
        val landingRow: Int
        synchronized(simulation) {
            for (r in 0 until simulation.rows) {
                simulation.grid[r].copyInto(gridCopy[r])
            }
            activeCopy = simulation.activeBlock?.copy()
            landingRow = activeCopy?.let {
                simulation.findLandingRow(it.col, it.rowFloat.toInt().coerceAtLeast(0))
            } ?: -1
        }

        // Soft ghost guide showing where the falling block will land
        if (activeCopy != null && landingRow in 0 until simulation.rows) {
            val colLeft = boardLeft + activeCopy.col * cellSize + 4f
            paint.color = Color.argb(38, 43, 156, 255)
            canvas.drawRect(colLeft, boardTop, colLeft + cellSize - 8f, boardTop + (landingRow + 1) * cellSize, paint)

            // Ghost outline at landing cell
            val ghostTop = boardTop + landingRow * cellSize + 5f
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 4f
            paint.color = blockFaceColors[activeCopy.colorIndex % blockFaceColors.size]
            cellRect.set(colLeft + 2f, ghostTop, colLeft + cellSize - 10f, ghostTop + cellSize - 10f)
            canvas.drawRoundRect(cellRect, 14f, 14f, paint)
            paint.style = Paint.Style.FILL
        }

        // Settled blocks
        for (r in 0 until simulation.rows) {
            for (c in 0 until simulation.columns) {
                val colorIdx = gridCopy[r][c]
                if (colorIdx != ColorBlockSimulation.EMPTY) {
                    draw3DBlock(
                        canvas = canvas,
                        left = boardLeft + c * cellSize + 4f,
                        top = boardTop + r * cellSize + 4f,
                        size = cellSize - 8f,
                        colorIndex = colorIdx,
                    )
                }
            }
        }

        // Active falling block
        if (activeCopy != null) {
            draw3DBlock(
                canvas = canvas,
                left = boardLeft + activeCopy.col * cellSize + 4f,
                top = boardTop + activeCopy.rowFloat * cellSize + 4f,
                size = cellSize - 8f,
                colorIndex = activeCopy.colorIndex,
            )
        }

        particles.render(canvas)
    }

    private fun draw3DBlock(
        canvas: Canvas,
        left: Float,
        top: Float,
        size: Float,
        colorIndex: Int,
    ) {
        val safeIdx = colorIndex % blockFaceColors.size
        val corner = size * 0.24f

        // 3D shadow base
        paint.color = blockShadowColors[safeIdx]
        cellRect.set(left, top + size * 0.08f, left + size, top + size)
        canvas.drawRoundRect(cellRect, corner, corner, paint)

        // Main glossy face
        paint.color = blockFaceColors[safeIdx]
        cellRect.set(left, top, left + size, top + size * 0.90f)
        canvas.drawRoundRect(cellRect, corner, corner, paint)

        // Top sheen highlight
        paint.color = Color.argb(95, 255, 255, 255)
        cellRect.set(left + size * 0.14f, top + size * 0.10f, left + size * 0.86f, top + size * 0.28f)
        canvas.drawRoundRect(cellRect, corner * 0.6f, corner * 0.6f, paint)

        // Accessible inner shape emblem for each color
        val cx = left + size * 0.5f
        val cy = top + size * 0.50f
        val r = size * 0.16f
        paint.color = Color.argb(185, 255, 255, 255)
        when (safeIdx) {
            0 -> canvas.drawCircle(cx, cy, r, paint)
            1 -> canvas.drawRect(cx - r, cy - r, cx + r, cy + r, paint)
            2 -> {
                canvas.save()
                canvas.rotate(45f, cx, cy)
                canvas.drawRect(cx - r * 0.9f, cy - r * 0.9f, cx + r * 0.9f, cy + r * 0.9f, paint)
                canvas.restore()
            }
            else -> {
                canvas.drawCircle(cx - r * 0.45f, cy, r * 0.65f, paint)
                canvas.drawCircle(cx + r * 0.45f, cy, r * 0.65f, paint)
            }
        }
    }

    fun clearEffects() {
        particles.clear()
    }
}
