package com.kidslearningadventure.feature.arcade

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.view.MotionEvent
import com.kidslearningadventure.core.game.AdventureGameRenderer
import com.kidslearningadventure.core.game.ParticleBurstSystem

/**
 * Dedicated Android Canvas renderer for Level 1 – Target Shooting.
 * Draws a bright daylight meadow sky, glossy 3D ringed bullseye targets,
 * star-bolt launcher, projectiles, and burst particle effects at 60fps.
 */
class TargetShootingRenderer(
    private val simulation: TargetShootingSimulation,
    private val onTargetHit: () -> Unit,
    private val onShotFired: () -> Unit,
    private val onStateTick: (TargetShootingSimulation.Snapshot) -> Unit,
) : AdventureGameRenderer {

    private val particles = ParticleBurstSystem()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var skyShader: LinearGradient? = null
    private var viewportW = 1
    private var viewportH = 1
    private var hudNotifyAccumulator = 0f

    private val targetColors = intArrayOf(
        Color.parseColor("#FF6B5B"), // Berry Coral
        Color.parseColor("#2B9CFF"), // Ocean Blue
        Color.parseColor("#8F6BFF"), // Grape Purple
        Color.parseColor("#FF9538"), // Tangerine
        Color.parseColor("#45C954"), // Leaf Green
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
                Color.parseColor("#4CC3FF"),
                Color.parseColor("#9AE6FF"),
                Color.parseColor("#E8FAFF"),
            ),
            null,
            Shader.TileMode.CLAMP,
        )
    }

    override fun onTouch(action: Int, x: Float, y: Float): Boolean {
        if (action == MotionEvent.ACTION_DOWN) {
            val normX = x / viewportW.toFloat()
            val normY = y / viewportH.toFloat()
            onShotFired()
            val hits = simulation.fireAt(normX, normY)
            hits.forEach { hit ->
                particles.emitBurst(
                    x = hit.x * viewportW,
                    y = hit.y * viewportH,
                    primaryColor = targetColors[hit.colorIndex % targetColors.size],
                )
                onTargetHit()
            }
            onStateTick(simulation.snapshot())
            return true
        }
        return false
    }

    override fun update(dtSeconds: Float) {
        val hits = simulation.step(dtSeconds)
        hits.forEach { hit ->
            particles.emitBurst(
                x = hit.x * viewportW,
                y = hit.y * viewportH,
                primaryColor = targetColors[hit.colorIndex % targetColors.size],
            )
            onTargetHit()
        }
        particles.update(dtSeconds)

        hudNotifyAccumulator += dtSeconds
        if (hits.isNotEmpty() || hudNotifyAccumulator >= 0.15f || simulation.isFinished) {
            hudNotifyAccumulator = 0f
            onStateTick(simulation.snapshot())
        }
    }

    override fun render(canvas: Canvas, width: Int, height: Int) {
        val w = width.toFloat()
        val h = height.toFloat()

        // Sky backdrop
        paint.shader = skyShader
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.shader = null

        // Decorative clouds
        paint.color = Color.argb(215, 255, 255, 255)
        canvas.drawCircle(w * 0.20f, h * 0.16f, w * 0.08f, paint)
        canvas.drawCircle(w * 0.28f, h * 0.15f, w * 0.10f, paint)
        canvas.drawCircle(w * 0.36f, h * 0.17f, w * 0.07f, paint)

        canvas.drawCircle(w * 0.72f, h * 0.22f, w * 0.07f, paint)
        canvas.drawCircle(w * 0.80f, h * 0.21f, w * 0.09f, paint)

        // Rolling meadow hill at bottom
        paint.color = Color.parseColor("#66D96B")
        canvas.drawOval(-w * 0.2f, h * 0.84f, w * 1.2f, h * 1.15f, paint)
        paint.color = Color.parseColor("#3EC451")
        canvas.drawOval(-w * 0.1f, h * 0.89f, w * 1.1f, h * 1.18f, paint)

        // Targets (thread-safe snapshot copy)
        val targetsCopy: List<TargetShootingSimulation.FallingTarget>
        val projectilesCopy: List<TargetShootingSimulation.StarProjectile>
        val aimX: Float
        synchronized(simulation) {
            targetsCopy = simulation.targets.map { it.copy() }
            projectilesCopy = simulation.projectiles.map { it.copy() }
            aimX = simulation.launcherAimX
        }

        val minDim = minOf(w, h)
        for (target in targetsCopy) {
            val cx = target.x * w
            val cy = target.y * h
            val r = target.radius * minDim
            val outerColor = targetColors[target.colorIndex % targetColors.size]

            // Soft 3D drop shadow
            paint.color = Color.argb(55, 20, 40, 70)
            canvas.drawCircle(cx + 5f, cy + 8f, r, paint)

            // Outer bullseye ring
            paint.color = outerColor
            canvas.drawCircle(cx, cy, r, paint)

            // Crisp white middle ring
            paint.color = Color.WHITE
            canvas.drawCircle(cx, cy, r * 0.68f, paint)

            // Inner color ring
            paint.color = outerColor
            canvas.drawCircle(cx, cy, r * 0.42f, paint)

            // Golden bullseye center
            paint.color = Color.parseColor("#FFCA28")
            canvas.drawCircle(cx, cy, r * 0.20f, paint)

            // Glossy 3D highlight
            paint.color = Color.argb(120, 255, 255, 255)
            canvas.drawCircle(cx - r * 0.30f, cy - r * 0.30f, r * 0.18f, paint)
        }

        // Glowing star-bolt projectiles
        for (proj in projectilesCopy) {
            val px = proj.x * w
            val py = proj.y * h
            val pr = proj.radius * minDim
            paint.color = Color.argb(110, 255, 202, 40)
            canvas.drawCircle(px, py, pr * 1.55f, paint)
            paint.color = Color.parseColor("#FFCA28")
            canvas.drawCircle(px, py, pr, paint)
            paint.color = Color.WHITE
            canvas.drawCircle(px, py, pr * 0.45f, paint)
        }

        // Cute bottom star-cannon launcher
        val baseX = w * 0.5f
        val baseY = h * 0.90f
        val barrelTipX = baseX + (aimX - 0.5f) * w * 0.22f
        val barrelTipY = baseY - h * 0.065f

        paint.color = Color.parseColor("#146EC7")
        paint.strokeWidth = minDim * 0.06f
        paint.strokeCap = Paint.Cap.ROUND
        canvas.drawLine(baseX, baseY, barrelTipX, barrelTipY, paint)

        paint.color = Color.parseColor("#2B9CFF")
        canvas.drawCircle(baseX, baseY + 8f, minDim * 0.08f, paint)
        paint.color = Color.parseColor("#FFCA28")
        canvas.drawCircle(baseX, baseY + 8f, minDim * 0.036f, paint)

        // Burst particles
        particles.render(canvas)
    }

    fun clearEffects() {
        particles.clear()
    }
}
