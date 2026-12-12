package com.kidslearningadventure.feature.arcade

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.view.MotionEvent
import com.kidslearningadventure.core.game.AdventureGameRenderer
import com.kidslearningadventure.core.game.ParticleBurstSystem

/**
 * Dedicated Android Canvas renderer for Level 7 – Balloon Shooting.
 * Renders glossy upward-floating balloons with curly strings, a horizontally movable
 * cartoon shooter at the bottom, star-darts, and festive pop bursts.
 */
class BalloonShootingRenderer(
    private val simulation: BalloonShootingSimulation,
    private val onBalloonPopped: () -> Unit,
    private val onDartFired: () -> Unit,
    private val onStateTick: (BalloonShootingSimulation.Snapshot) -> Unit,
) : AdventureGameRenderer {

    private val particles = ParticleBurstSystem()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val stringPath = Path()
    private var skyShader: LinearGradient? = null
    private var viewportW = 1
    private var viewportH = 1
    private var hudNotifyAccumulator = 0f

    private val balloonColors = intArrayOf(
        Color.parseColor("#FF5252"),
        Color.parseColor("#29B6F6"),
        Color.parseColor("#FFCA28"),
        Color.parseColor("#66BB6A"),
        Color.parseColor("#AB47BC"),
        Color.parseColor("#FF9538"),
    )

    override fun onViewportChanged(width: Int, height: Int) {
        viewportW = width.coerceAtLeast(1)
        viewportH = height.coerceAtLeast(1)
        skyShader = LinearGradient(
            0f,
            0f,
            0f,
            viewportH.toFloat(),
            intArrayOf(
                Color.parseColor("#61C9FF"),
                Color.parseColor("#B4EEFF"),
                Color.parseColor("#FFF8E7"),
            ),
            null,
            Shader.TileMode.CLAMP,
        )
    }

    override fun onTouch(action: Int, x: Float, y: Float): Boolean {
        val normX = x / viewportW.toFloat()
        return when (action) {
            MotionEvent.ACTION_DOWN -> {
                simulation.setShooterNormalizedX(normX)
                if (simulation.fireDart()) {
                    onDartFired()
                }
                true
            }
            MotionEvent.ACTION_MOVE -> {
                simulation.setShooterNormalizedX(normX)
                true
            }
            else -> false
        }
    }

    override fun update(dtSeconds: Float) {
        val pops = simulation.step(dtSeconds)
        pops.forEach { pop ->
            particles.emitBurst(
                x = pop.x * viewportW,
                y = pop.y * viewportH,
                primaryColor = balloonColors[pop.colorIndex % balloonColors.size],
                count = 16,
            )
            onBalloonPopped()
        }
        particles.update(dtSeconds)

        hudNotifyAccumulator += dtSeconds
        if (pops.isNotEmpty() || hudNotifyAccumulator >= 0.15f || simulation.isFinished) {
            hudNotifyAccumulator = 0f
            onStateTick(simulation.snapshot())
        }
    }

    override fun render(canvas: Canvas, width: Int, height: Int) {
        val w = width.toFloat()
        val h = height.toFloat()
        val minDim = minOf(w, h)

        // Bright festival sky
        paint.style = Paint.Style.FILL
        paint.shader = skyShader
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.shader = null

        // Decorative clouds
        paint.color = Color.argb(210, 255, 255, 255)
        canvas.drawCircle(w * 0.18f, h * 0.18f, w * 0.08f, paint)
        canvas.drawCircle(w * 0.27f, h * 0.17f, w * 0.095f, paint)
        canvas.drawCircle(w * 0.78f, h * 0.24f, w * 0.08f, paint)
        canvas.drawCircle(w * 0.86f, h * 0.23f, w * 0.07f, paint)

        // Soft festival hill platform under shooter
        paint.color = Color.parseColor("#66D96B")
        canvas.drawRect(0f, h * 0.82f, w, h, paint)

        val balloonsCopy: List<BalloonShootingSimulation.FloatingBalloon>
        val dartsCopy: List<BalloonShootingSimulation.Dart>
        val shooterXNorm: Float
        val shooterYNorm: Float
        synchronized(simulation) {
            balloonsCopy = simulation.balloons.map { it.copy() }
            dartsCopy = simulation.darts.map { it.copy() }
            shooterXNorm = simulation.shooterX
            shooterYNorm = simulation.shooterY
        }

        // Render floating balloons
        for (b in balloonsCopy) {
            val cx = b.x * w
            val cy = b.y * h
            val rx = b.radiusX * minDim
            val ry = b.radiusY * minDim
            val color = balloonColors[b.colorIndex % balloonColors.size]

            // Wavy string below balloon
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 4f
            paint.color = Color.parseColor("#607D8B")
            stringPath.reset()
            stringPath.moveTo(cx, cy + ry)
            stringPath.quadTo(cx - 12f, cy + ry + 26f, cx + 6f, cy + ry + 52f)
            canvas.drawPath(stringPath, paint)

            // Balloon body
            paint.style = Paint.Style.FILL
            paint.color = color
            canvas.drawOval(cx - rx, cy - ry, cx + rx, cy + ry, paint)

            // Balloon knot
            canvas.drawCircle(cx, cy + ry + 4f, rx * 0.16f, paint)

            // 3D glossy highlight sheen
            paint.color = Color.argb(125, 255, 255, 255)
            canvas.drawOval(
                cx - rx * 0.52f,
                cy - ry * 0.56f,
                cx - rx * 0.14f,
                cy - ry * 0.10f,
                paint,
            )
        }

        // Render upward darts
        for (dart in dartsCopy) {
            val dx = dart.x * w
            val dy = dart.y * h
            val dr = dart.radius * minDim
            paint.style = Paint.Style.FILL
            paint.color = Color.parseColor("#FFCA28")
            canvas.drawRoundRect(dx - dr * 0.45f, dy - dr * 1.4f, dx + dr * 0.45f, dy + dr * 1.2f, dr, dr, paint)
            paint.color = Color.parseColor("#FF5252")
            canvas.drawCircle(dx, dy - dr * 1.3f, dr * 0.55f, paint)
        }

        // Render horizontally movable bottom shooter
        val sx = shooterXNorm * w
        val sy = shooterYNorm * h
        val baseHalfW = minDim * 0.085f

        // Vertical cannon nozzle
        paint.style = Paint.Style.FILL
        paint.color = Color.parseColor("#146EC7")
        canvas.drawRoundRect(
            sx - minDim * 0.028f,
            sy - minDim * 0.105f,
            sx + minDim * 0.028f,
            sy,
            14f,
            14f,
            paint,
        )

        // Shooter dome body
        paint.color = Color.parseColor("#2B9CFF")
        canvas.drawRoundRect(
            sx - baseHalfW,
            sy - minDim * 0.045f,
            sx + baseHalfW,
            sy + minDim * 0.045f,
            24f,
            24f,
            paint,
        )

        // Cute wheels
        paint.color = Color.parseColor("#263238")
        canvas.drawCircle(sx - baseHalfW * 0.58f, sy + minDim * 0.052f, minDim * 0.024f, paint)
        canvas.drawCircle(sx + baseHalfW * 0.58f, sy + minDim * 0.052f, minDim * 0.024f, paint)
        paint.color = Color.parseColor("#FFCA28")
        canvas.drawCircle(sx, sy, minDim * 0.024f, paint)

        // Pop burst particles
        particles.render(canvas)
    }

    fun clearEffects() {
        particles.clear()
    }
}
