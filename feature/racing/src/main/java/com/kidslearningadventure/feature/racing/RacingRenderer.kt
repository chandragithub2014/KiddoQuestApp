package com.kidslearningadventure.feature.racing

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.view.MotionEvent
import com.kidslearningadventure.core.game.AdventureGameRenderer
import com.kidslearningadventure.core.game.ParticleBurstSystem

/**
 * Dedicated 60fps pseudo-3D perspective track renderer shared by Level 5 (Car Racing)
 * and Level 9 (Bike Racing) with distinct vehicle models and scenic environments.
 */
class RacingRenderer(
    private val simulation: RacingSimulation,
    private val onBoostCollected: () -> Unit,
    private val onObstacleBumped: () -> Unit,
    private val onStateTick: (RacingSimulation.Snapshot) -> Unit,
) : AdventureGameRenderer {

    private val particles = ParticleBurstSystem()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()
    private val rect = RectF()
    private var skyShader: LinearGradient? = null

    private var viewportW = 1
    private var viewportH = 1
    private var hudAccumulator = 0f

    private val rivalColors = intArrayOf(
        Color.parseColor("#2B9CFF"),
        Color.parseColor("#45C954"),
        Color.parseColor("#8F6BFF"),
        Color.parseColor("#FF9538"),
    )

    override fun onViewportChanged(width: Int, height: Int) {
        viewportW = width.coerceAtLeast(1)
        viewportH = height.coerceAtLeast(1)

        val skyPalette = if (simulation.mode == RacingMode.CAR) {
            intArrayOf(
                Color.parseColor("#38B6FF"),
                Color.parseColor("#8CE0FF"),
                Color.parseColor("#DFF7FF"),
            )
        } else {
            intArrayOf(
                Color.parseColor("#FF9E57"),
                Color.parseColor("#FFD275"),
                Color.parseColor("#FFF4C9"),
            )
        }
        skyShader = LinearGradient(
            0f,
            0f,
            0f,
            viewportH * 0.40f,
            skyPalette,
            null,
            Shader.TileMode.CLAMP,
        )
    }

    override fun onTouch(action: Int, x: Float, y: Float): Boolean {
        if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_MOVE) {
            simulation.setPlayerLaneFromNormalizedTouch(x / viewportW.toFloat())
            return true
        }
        return false
    }

    override fun update(dtSeconds: Float) {
        val events = simulation.step(dtSeconds)
        if (events.collectedBoost) {
            onBoostCollected()
            val px = viewportW * 0.5f + simulation.playerLaneX * viewportW * 0.34f
            particles.emitBurst(px, viewportH * 0.72f, Color.parseColor("#FFCA28"), count = 14)
        }
        if (events.hitObstacle) {
            onObstacleBumped()
            val px = viewportW * 0.5f + simulation.playerLaneX * viewportW * 0.34f
            particles.emitBurst(px, viewportH * 0.74f, Color.parseColor("#FF6B5B"), count = 10)
        }
        particles.update(dtSeconds)

        hudAccumulator += dtSeconds
        if (events.collectedBoost || events.hitObstacle || hudAccumulator >= 0.12f || simulation.isFinished) {
            hudAccumulator = 0f
            onStateTick(simulation.snapshot())
        }
    }

    override fun render(canvas: Canvas, width: Int, height: Int) {
        val w = width.toFloat()
        val h = height.toFloat()
        val horizonY = h * 0.36f
        val playerScreenY = h * 0.74f
        val isCar = simulation.mode == RacingMode.CAR

        // Sky
        paint.style = Paint.Style.FILL
        paint.shader = skyShader
        canvas.drawRect(0f, 0f, w, horizonY, paint)
        paint.shader = null

        // Sun & scenic hills on horizon
        paint.color = Color.parseColor("#FFCA28")
        canvas.drawCircle(w * 0.80f, h * 0.14f, w * 0.09f, paint)

        paint.color = if (isCar) Color.parseColor("#57C963") else Color.parseColor("#3BA86B")
        canvas.drawOval(-w * 0.15f, horizonY - h * 0.08f, w * 0.65f, horizonY + h * 0.09f, paint)
        paint.color = if (isCar) Color.parseColor("#3EB64E") else Color.parseColor("#2E8F5B")
        canvas.drawOval(w * 0.35f, horizonY - h * 0.09f, w * 1.15f, horizonY + h * 0.09f, paint)

        // Grass ground below horizon
        paint.color = if (isCar) Color.parseColor("#58CF60") else Color.parseColor("#4BC078")
        canvas.drawRect(0f, horizonY, w, h, paint)

        // Snapshot simulation state cleanly
        val playerDist: Float
        val playerLane: Float
        val boosted: Boolean
        val opponentsCopy: List<RacingSimulation.OpponentRacer>
        val itemsCopy: List<RacingSimulation.TrackItem>
        synchronized(simulation) {
            playerDist = simulation.playerDistance
            playerLane = simulation.playerLaneX
            boosted = simulation.snapshot().isBoosted
            opponentsCopy = simulation.opponents.map { it.copy() }
            itemsCopy = simulation.trackItems.filter { !it.consumed }.map { it.copy() }
        }

        // Pseudo-3D perspective road trapezoid
        val topHalfW = w * 0.09f
        val bottomHalfW = w * 0.47f
        val centerX = w * 0.5f

        // Outer alternating 3D curbs
        val curbSegments = 16
        val scrollOffset = (playerDist % 20f) / 20f
        for (i in 0 until curbSegments) {
            val t0 = ((i + scrollOffset) / curbSegments).coerceIn(0f, 1f)
            val t1 = ((i + 1 + scrollOffset) / curbSegments).coerceIn(0f, 1f)
            // Perspective curve: closer segments look larger
            val p0 = t0 * t0
            val p1 = t1 * t1
            val y0 = horizonY + (h - horizonY) * p0
            val y1 = horizonY + (h - horizonY) * p1
            val hw0 = topHalfW + (bottomHalfW - topHalfW) * p0
            val hw1 = topHalfW + (bottomHalfW - topHalfW) * p1
            val curb0 = hw0 * 0.14f
            val curb1 = hw1 * 0.14f

            val isAlt = ((i + (playerDist / 20f).toInt()) % 2 == 0)
            paint.color = if (isCar) {
                if (isAlt) Color.parseColor("#FF5252") else Color.WHITE
            } else {
                if (isAlt) Color.parseColor("#FFCA28") else Color.WHITE
            }

            // Left curb
            path.reset()
            path.moveTo(centerX - hw0 - curb0, y0)
            path.lineTo(centerX - hw0, y0)
            path.lineTo(centerX - hw1, y1)
            path.lineTo(centerX - hw1 - curb1, y1)
            path.close()
            canvas.drawPath(path, paint)

            // Right curb
            path.reset()
            path.moveTo(centerX + hw0, y0)
            path.lineTo(centerX + hw0 + curb0, y0)
            path.lineTo(centerX + hw1 + curb1, y1)
            path.lineTo(centerX + hw1, y1)
            path.close()
            canvas.drawPath(path, paint)

            // Roadside trees rushing by for speed sensation
            if (i % 3 == 0) {
                val treeScale = (0.35f + p1 * 1.15f)
                val treeR = w * 0.045f * treeScale
                val leftTreeX = centerX - hw1 - curb1 - treeR * 1.7f
                val rightTreeX = centerX + hw1 + curb1 + treeR * 1.7f
                drawTree(canvas, leftTreeX, y1, treeR)
                drawTree(canvas, rightTreeX, y1, treeR)
            }
        }

        // Asphalt / Parkway surface
        paint.color = if (isCar) Color.parseColor("#455A64") else Color.parseColor("#546E7A")
        path.reset()
        path.moveTo(centerX - topHalfW, horizonY)
        path.lineTo(centerX + topHalfW, horizonY)
        path.lineTo(centerX + bottomHalfW, h)
        path.lineTo(centerX - bottomHalfW, h)
        path.close()
        canvas.drawPath(path, paint)

        // Perspective dashed lane dividers
        paint.color = Color.argb(215, 255, 255, 255)
        for (i in 0 until 12) {
            val t = ((i + scrollOffset) / 12f).coerceIn(0f, 1f)
            val tNext = (t + 0.045f).coerceAtMost(1f)
            val p0 = t * t
            val p1 = tNext * tNext
            val y0 = horizonY + (h - horizonY) * p0
            val y1 = horizonY + (h - horizonY) * p1
            val hw0 = topHalfW + (bottomHalfW - topHalfW) * p0
            val hw1 = topHalfW + (bottomHalfW - topHalfW) * p1
            val dashW0 = 3f + p0 * 8f
            val dashW1 = 3f + p1 * 8f

            for (laneFactor in listOf(-0.33f, 0.33f)) {
                val x0 = centerX + hw0 * laneFactor
                val x1 = centerX + hw1 * laneFactor
                path.reset()
                path.moveTo(x0 - dashW0 * 0.5f, y0)
                path.lineTo(x0 + dashW0 * 0.5f, y0)
                path.lineTo(x1 + dashW1 * 0.5f, y1)
                path.lineTo(x1 - dashW1 * 0.5f, y1)
                path.close()
                canvas.drawPath(path, paint)
            }
        }

        // Checkered Finish Line Banner when approaching end of race
        val distToFinish = simulation.trackLengthMeters - playerDist
        if (distToFinish in -10f..140f) {
            val depth = 1f - (distToFinish / 140f).coerceIn(0f, 1f)
            val p = depth * depth
            val fy = horizonY + (playerScreenY - horizonY) * p
            val fhw = topHalfW + (bottomHalfW - topHalfW) * p
            val sqCount = 8
            val sqW = (fhw * 2f) / sqCount
            val sqH = 8f + p * 18f
            for (s in 0 until sqCount) {
                paint.color = if (s % 2 == 0) Color.WHITE else Color.BLACK
                canvas.drawRect(centerX - fhw + s * sqW, fy, centerX - fhw + (s + 1) * sqW, fy + sqH, paint)
            }
        }

        // Draw approaching track items (sorted back-to-front)
        val viewHorizonMeters = 135f
        itemsCopy
            .filter { it.distance - playerDist in -5f..viewHorizonMeters }
            .sortedByDescending { it.distance }
            .forEach { item ->
                val relDist = item.distance - playerDist
                val depth = 1f - (relDist / viewHorizonMeters).coerceIn(0f, 1f)
                val p = depth * depth
                val sy = horizonY + (playerScreenY - horizonY) * p
                val roadHalfW = topHalfW + (bottomHalfW - topHalfW) * p
                val sx = centerX + item.laneX * roadHalfW * 0.85f
                val scale = (0.28f + p * 0.90f) * (w / 420f)

                if (item.kind == RacingSimulation.TrackItemKind.BOOST_STAR) {
                    drawBoostStar(canvas, sx, sy, 26f * scale)
                } else {
                    drawConeObstacle(canvas, sx, sy, 24f * scale)
                }
            }

        // Draw AI Opponent Cars or Bikes (sorted back-to-front)
        opponentsCopy
            .filter { it.distance - playerDist in -12f..viewHorizonMeters }
            .sortedByDescending { it.distance }
            .forEach { opp ->
                val relDist = opp.distance - playerDist
                val depth = 1f - (relDist / viewHorizonMeters).coerceIn(-0.15f, 1f)
                val p = (depth * depth).coerceIn(0.02f, 1.15f)
                val sy = horizonY + (playerScreenY - horizonY) * p
                val roadHalfW = topHalfW + (bottomHalfW - topHalfW) * p
                val sx = centerX + opp.laneX * roadHalfW * 0.85f
                val scale = (0.26f + p * 0.85f) * (w / 420f)
                val bodyColor = rivalColors[opp.colorIndex % rivalColors.size]
                if (isCar) {
                    drawRaceCar(canvas, sx, sy, scale, bodyColor, isBoosted = false)
                } else {
                    drawRaceBike(canvas, sx, sy, scale, bodyColor, isBoosted = false)
                }
            }

        // Draw Player Vehicle
        val playerRoadHalfW = topHalfW + (bottomHalfW - topHalfW) * ((playerScreenY - horizonY) / (h - horizonY))
        val playerX = centerX + playerLane * playerRoadHalfW * 0.85f
        val playerScale = 1.12f * (w / 420f)
        val playerColor = if (isCar) Color.parseColor("#FF4B4B") else Color.parseColor("#FF5252")

        if (isCar) {
            drawRaceCar(canvas, playerX, playerScreenY, playerScale, playerColor, isBoosted = boosted)
        } else {
            drawRaceBike(canvas, playerX, playerScreenY, playerScale, playerColor, isBoosted = boosted)
        }

        particles.render(canvas)
    }

    private fun drawTree(canvas: Canvas, cx: Float, bottomY: Float, radius: Float) {
        paint.color = Color.parseColor("#6D4C41")
        canvas.drawRect(cx - radius * 0.25f, bottomY - radius * 1.1f, cx + radius * 0.25f, bottomY, paint)
        paint.color = Color.parseColor("#2E7D32")
        canvas.drawCircle(cx, bottomY - radius * 1.4f, radius, paint)
        paint.color = Color.parseColor("#43A047")
        canvas.drawCircle(cx - radius * 0.25f, bottomY - radius * 1.55f, radius * 0.65f, paint)
    }

    private fun drawBoostStar(canvas: Canvas, cx: Float, cy: Float, radius: Float) {
        paint.color = Color.argb(95, 255, 202, 40)
        canvas.drawCircle(cx, cy, radius * 1.4f, paint)
        paint.color = Color.parseColor("#FFCA28")
        canvas.drawCircle(cx, cy, radius, paint)
        paint.color = Color.WHITE
        canvas.drawCircle(cx, cy, radius * 0.45f, paint)
    }

    private fun drawConeObstacle(canvas: Canvas, cx: Float, cy: Float, size: Float) {
        paint.color = Color.parseColor("#FF6D00")
        path.reset()
        path.moveTo(cx, cy - size * 1.2f)
        path.lineTo(cx + size * 0.85f, cy + size * 0.4f)
        path.lineTo(cx - size * 0.85f, cy + size * 0.4f)
        path.close()
        canvas.drawPath(path, paint)

        paint.color = Color.WHITE
        canvas.drawRect(cx - size * 0.44f, cy - size * 0.35f, cx + size * 0.44f, cy - size * 0.08f, paint)
    }

    private fun drawRaceCar(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        scale: Float,
        bodyColor: Int,
        isBoosted: Boolean,
    ) {
        val halfW = 36f * scale
        val halfH = 26f * scale

        // Ground shadow
        paint.color = Color.argb(80, 15, 23, 42)
        canvas.drawOval(cx - halfW * 1.05f, cy + halfH * 0.45f, cx + halfW * 1.05f, cy + halfH * 1.15f, paint)

        // Boost flames
        if (isBoosted) {
            paint.color = Color.parseColor("#FFCA28")
            canvas.drawCircle(cx - halfW * 0.35f, cy + halfH * 0.95f, 10f * scale, paint)
            canvas.drawCircle(cx + halfW * 0.35f, cy + halfH * 0.95f, 10f * scale, paint)
        }

        // Tires
        paint.color = Color.parseColor("#212121")
        rect.set(cx - halfW * 1.08f, cy - halfH * 0.25f, cx - halfW * 0.72f, cy + halfH * 0.85f)
        canvas.drawRoundRect(rect, 8f * scale, 8f * scale, paint)
        rect.set(cx + halfW * 0.72f, cy - halfH * 0.25f, cx + halfW * 1.08f, cy + halfH * 0.85f)
        canvas.drawRoundRect(rect, 8f * scale, 8f * scale, paint)

        // Lower glossy body
        paint.color = bodyColor
        rect.set(cx - halfW, cy - halfH * 0.55f, cx + halfW, cy + halfH * 0.75f)
        canvas.drawRoundRect(rect, 16f * scale, 16f * scale, paint)

        // Roof cabin + rear window
        rect.set(cx - halfW * 0.68f, cy - halfH * 1.25f, cx + halfW * 0.68f, cy - halfH * 0.15f)
        canvas.drawRoundRect(rect, 14f * scale, 14f * scale, paint)
        paint.color = Color.parseColor("#B3E5FC")
        rect.set(cx - halfW * 0.52f, cy - halfH * 1.05f, cx + halfW * 0.52f, cy - halfH * 0.40f)
        canvas.drawRoundRect(rect, 9f * scale, 9f * scale, paint)

        // Racing stripe & taillights
        paint.color = Color.WHITE
        canvas.drawRect(cx - 5f * scale, cy - halfH * 0.45f, cx + 5f * scale, cy + halfH * 0.72f, paint)
        paint.color = Color.parseColor("#FFEB3B")
        canvas.drawCircle(cx - halfW * 0.62f, cy + halfH * 0.30f, 6f * scale, paint)
        canvas.drawCircle(cx + halfW * 0.62f, cy + halfH * 0.30f, 6f * scale, paint)
    }

    private fun drawRaceBike(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        scale: Float,
        jerseyColor: Int,
        isBoosted: Boolean,
    ) {
        // Ground shadow
        paint.color = Color.argb(75, 15, 23, 42)
        canvas.drawOval(cx - 24f * scale, cy + 16f * scale, cx + 24f * scale, cy + 32f * scale, paint)

        if (isBoosted) {
            paint.color = Color.parseColor("#FFCA28")
            canvas.drawCircle(cx, cy + 26f * scale, 13f * scale, paint)
        }

        // Rear wheel
        paint.color = Color.parseColor("#263238")
        rect.set(cx - 9f * scale, cy - 6f * scale, cx + 9f * scale, cy + 28f * scale)
        canvas.drawRoundRect(rect, 9f * scale, 9f * scale, paint)

        // Handlebars
        paint.color = Color.parseColor("#37474F")
        paint.strokeWidth = 6f * scale
        paint.strokeCap = Paint.Cap.ROUND
        canvas.drawLine(cx - 24f * scale, cy - 22f * scale, cx + 24f * scale, cy - 22f * scale, paint)

        // Rider jersey & seat
        paint.color = jerseyColor
        rect.set(cx - 17f * scale, cy - 26f * scale, cx + 17f * scale, cy + 4f * scale)
        canvas.drawRoundRect(rect, 12f * scale, 12f * scale, paint)

        // Bright safety helmet
        paint.color = Color.parseColor("#FFCA28")
        canvas.drawCircle(cx, cy - 38f * scale, 14f * scale, paint)
        paint.color = Color.WHITE
        canvas.drawCircle(cx - 4f * scale, cy - 42f * scale, 4f * scale, paint)
    }

    fun clearEffects() {
        particles.clear()
    }
}
