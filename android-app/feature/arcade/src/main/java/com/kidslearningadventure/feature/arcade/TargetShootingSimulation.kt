package com.kidslearningadventure.feature.arcade

import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/**
 * Pure Kotlin physics and state engine for Level 1 – Target Shooting.
 * Operates in normalized world coordinates (width = 1f, height = 1f) so it scales
 * cleanly to every Android phone/tablet screen and is directly unit-testable.
 */
class TargetShootingSimulation(
    val targetGoal: Int = 20,
    val totalDurationSeconds: Float = 75f,
    private val random: Random = Random.Default,
) {
    data class FallingTarget(
        val id: Int,
        var x: Float,
        var y: Float,
        val baseX: Float,
        val radius: Float,
        val fallSpeed: Float,
        val swayAmplitude: Float,
        val swaySpeed: Float,
        val colorIndex: Int,
        var age: Float = 0f,
    )

    data class StarProjectile(
        var x: Float,
        var y: Float,
        val vx: Float,
        val vy: Float,
        val radius: Float = 0.026f,
    )

    data class HitEvent(
        val x: Float,
        val y: Float,
        val colorIndex: Int,
    )

    data class Snapshot(
        val hits: Int,
        val targetGoal: Int,
        val remainingSeconds: Int,
        val elapsedSeconds: Int,
        val isFinished: Boolean,
        val didWin: Boolean,
    )

    val targets = mutableListOf<FallingTarget>()
    val projectiles = mutableListOf<StarProjectile>()

    var hits: Int = 0
        private set
    var elapsedSeconds: Float = 0f
        private set
    var launcherAimX: Float = 0.5f
        private set
    var isFinished: Boolean = false
        private set

    private var nextTargetId = 1
    private var spawnAccumulator = 0.6f

    @Synchronized
    fun reset() {
        targets.clear()
        projectiles.clear()
        hits = 0
        elapsedSeconds = 0f
        launcherAimX = 0.5f
        isFinished = false
        spawnAccumulator = 0.6f
    }

    @Synchronized
    fun fireAt(normX: Float, normY: Float): List<HitEvent> {
        if (isFinished) return emptyList()
        val clampedX = normX.coerceIn(0.05f, 0.95f)
        val clampedY = normY.coerceIn(0.05f, 0.88f)
        launcherAimX = clampedX

        val startX = 0.5f
        val startY = 0.90f
        val dx = clampedX - startX
        val dy = clampedY - startY
        val dist = hypot(dx.toDouble(), dy.toDouble()).toFloat().coerceAtLeast(0.001f)
        val speed = 1.65f

        projectiles.add(
            StarProjectile(
                x = startX,
                y = startY,
                vx = (dx / dist) * speed,
                vy = (dy / dist) * speed,
            ),
        )

        // Kid-friendly direct-tap assist: if the child tapped directly on a target, register immediately
        val instantHits = mutableListOf<HitEvent>()
        val iter = targets.iterator()
        while (iter.hasNext()) {
            val t = iter.next()
            val tapDist = hypot((clampedX - t.x).toDouble(), (clampedY - t.y).toDouble()).toFloat()
            if (tapDist <= t.radius * 1.35f) {
                iter.remove()
                hits++
                instantHits.add(HitEvent(t.x, t.y, t.colorIndex))
                if (hits >= targetGoal) {
                    isFinished = true
                }
                break
            }
        }
        return instantHits
    }

    @Synchronized
    fun step(dtSeconds: Float): List<HitEvent> {
        if (isFinished) return emptyList()

        elapsedSeconds += dtSeconds
        if (elapsedSeconds >= totalDurationSeconds) {
            elapsedSeconds = totalDurationSeconds
            isFinished = true
            return emptyList()
        }

        // Spawn gentle falling targets (keep 3–5 targets visible for steady fun)
        spawnAccumulator += dtSeconds
        val spawnInterval = if (targets.size < 3) 0.55f else 1.05f
        if (spawnAccumulator >= spawnInterval && targets.size < 6) {
            spawnAccumulator = 0f
            spawnTarget()
        }

        // Move targets downward with gentle sway
        val targetIter = targets.iterator()
        while (targetIter.hasNext()) {
            val t = targetIter.next()
            t.age += dtSeconds
            t.y += t.fallSpeed * dtSeconds
            t.x = (t.baseX + sin((t.age * t.swaySpeed).toDouble()).toFloat() * t.swayAmplitude)
                .coerceIn(0.11f, 0.89f)
            if (t.y > 0.94f) {
                targetIter.remove()
            }
        }

        // Move projectiles and detect collisions
        val hitEvents = mutableListOf<HitEvent>()
        val projIter = projectiles.iterator()
        while (projIter.hasNext()) {
            val p = projIter.next()
            p.x += p.vx * dtSeconds
            p.y += p.vy * dtSeconds

            if (p.x < -0.05f || p.x > 1.05f || p.y < -0.05f || p.y > 1.05f) {
                projIter.remove()
                continue
            }

            var collided = false
            val tIter = targets.iterator()
            while (tIter.hasNext()) {
                val t = tIter.next()
                val d = hypot((p.x - t.x).toDouble(), (p.y - t.y).toDouble()).toFloat()
                if (d <= t.radius + p.radius * 1.4f) {
                    tIter.remove()
                    collided = true
                    hits++
                    hitEvents.add(HitEvent(t.x, t.y, t.colorIndex))
                    if (hits >= targetGoal) {
                        isFinished = true
                    }
                    break
                }
            }
            if (collided) {
                projIter.remove()
            }
        }

        return hitEvents
    }

    @Synchronized
    fun snapshot(): Snapshot = Snapshot(
        hits = hits,
        targetGoal = targetGoal,
        remainingSeconds = (totalDurationSeconds - elapsedSeconds).toInt().coerceAtLeast(0),
        elapsedSeconds = elapsedSeconds.toInt().coerceAtLeast(1),
        isFinished = isFinished,
        didWin = hits >= targetGoal,
    )

    private fun spawnTarget() {
        val baseX = 0.14f + random.nextFloat() * 0.72f
        targets.add(
            FallingTarget(
                id = nextTargetId++,
                x = baseX,
                y = -0.06f,
                baseX = baseX,
                radius = 0.072f + random.nextFloat() * 0.015f,
                fallSpeed = 0.15f + random.nextFloat() * 0.09f,
                swayAmplitude = 0.025f + random.nextFloat() * 0.03f,
                swaySpeed = 1.6f + random.nextFloat() * 1.4f,
                colorIndex = random.nextInt(5),
            ),
        )
    }
}
