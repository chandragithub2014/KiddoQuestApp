package com.kidslearningadventure.feature.arcade

import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/**
 * Pure Kotlin physics and state engine for Level 7 – Balloon Shooting.
 * Balloons float upwards while the child moves the bottom shooter horizontally
 * and fires darts upward to burst 15 balloons.
 */
class BalloonShootingSimulation(
    val balloonGoal: Int = 15,
    val totalDurationSeconds: Float = 75f,
    private val random: Random = Random.Default,
) {
    data class FloatingBalloon(
        val id: Int,
        var x: Float,
        var y: Float,
        val baseX: Float,
        val radiusX: Float,
        val radiusY: Float,
        val riseSpeed: Float,
        val driftAmplitude: Float,
        val driftSpeed: Float,
        val colorIndex: Int,
        var age: Float = 0f,
    )

    data class Dart(
        var x: Float,
        var y: Float,
        val vy: Float = -1.45f,
        val radius: Float = 0.025f,
    )

    data class PopEvent(
        val x: Float,
        val y: Float,
        val colorIndex: Int,
    )

    data class Snapshot(
        val burstCount: Int,
        val balloonGoal: Int,
        val remainingSeconds: Int,
        val elapsedSeconds: Int,
        val isFinished: Boolean,
        val didWin: Boolean,
    )

    val balloons = mutableListOf<FloatingBalloon>()
    val darts = mutableListOf<Dart>()

    var shooterX: Float = 0.5f
        private set
    val shooterY: Float = 0.80f

    var burstCount: Int = 0
        private set
    var elapsedSeconds: Float = 0f
        private set
    var isFinished: Boolean = false
        private set

    private var moveDirection: Int = 0 // -1 left, 0 stop, +1 right
    private var nextBalloonId = 1
    private var spawnAccumulator = 0.5f
    private var fireCooldown = 0f

    @Synchronized
    fun reset() {
        balloons.clear()
        darts.clear()
        shooterX = 0.5f
        moveDirection = 0
        burstCount = 0
        elapsedSeconds = 0f
        isFinished = false
        spawnAccumulator = 0.5f
        fireCooldown = 0f
    }

    @Synchronized
    fun setShooterNormalizedX(normX: Float) {
        if (isFinished) return
        shooterX = normX.coerceIn(0.10f, 0.90f)
    }

    @Synchronized
    fun setMoveDirection(direction: Int) {
        moveDirection = direction.coerceIn(-1, 1)
    }

    @Synchronized
    fun nudgeShooter(deltaX: Float) {
        if (isFinished) return
        shooterX = (shooterX + deltaX).coerceIn(0.10f, 0.90f)
    }

    @Synchronized
    fun fireDart(): Boolean {
        if (isFinished || fireCooldown > 0f) return false
        fireCooldown = 0.18f
        darts.add(Dart(x = shooterX, y = shooterY - 0.05f))
        return true
    }

    @Synchronized
    fun step(dtSeconds: Float): List<PopEvent> {
        if (isFinished) return emptyList()

        elapsedSeconds += dtSeconds
        if (elapsedSeconds >= totalDurationSeconds) {
            elapsedSeconds = totalDurationSeconds
            isFinished = true
            return emptyList()
        }

        if (fireCooldown > 0f) {
            fireCooldown = (fireCooldown - dtSeconds).coerceAtLeast(0f)
        }

        // Smooth horizontal shooter movement from held Left/Right buttons
        if (moveDirection != 0) {
            shooterX = (shooterX + moveDirection * 0.72f * dtSeconds).coerceIn(0.10f, 0.90f)
        }

        // Spawn upward-floating balloons
        spawnAccumulator += dtSeconds
        val spawnInterval = if (balloons.size < 4) 0.55f else 1.0f
        if (spawnAccumulator >= spawnInterval && balloons.size < 7) {
            spawnAccumulator = 0f
            spawnBalloon()
        }

        // Float balloons upwards with gentle breeze sway
        val bIter = balloons.iterator()
        while (bIter.hasNext()) {
            val b = bIter.next()
            b.age += dtSeconds
            b.y -= b.riseSpeed * dtSeconds
            b.x = (b.baseX + sin((b.age * b.driftSpeed).toDouble()).toFloat() * b.driftAmplitude)
                .coerceIn(0.10f, 0.90f)
            if (b.y < -0.10f) {
                bIter.remove()
            }
        }

        // Move darts upward and pop colliding balloons
        val pops = mutableListOf<PopEvent>()
        val dIter = darts.iterator()
        while (dIter.hasNext()) {
            val dart = dIter.next()
            dart.y += dart.vy * dtSeconds
            if (dart.y < -0.05f) {
                dIter.remove()
                continue
            }

            var hit = false
            val balloonIter = balloons.iterator()
            while (balloonIter.hasNext()) {
                val b = balloonIter.next()
                val dist = hypot((dart.x - b.x).toDouble(), (dart.y - b.y).toDouble()).toFloat()
                if (dist <= maxOf(b.radiusX, b.radiusY) + dart.radius * 1.4f) {
                    balloonIter.remove()
                    hit = true
                    burstCount++
                    pops.add(PopEvent(b.x, b.y, b.colorIndex))
                    if (burstCount >= balloonGoal) {
                        isFinished = true
                    }
                    break
                }
            }
            if (hit) {
                dIter.remove()
            }
        }

        return pops
    }

    @Synchronized
    fun snapshot(): Snapshot = Snapshot(
        burstCount = burstCount,
        balloonGoal = balloonGoal,
        remainingSeconds = (totalDurationSeconds - elapsedSeconds).toInt().coerceAtLeast(0),
        elapsedSeconds = elapsedSeconds.toInt().coerceAtLeast(1),
        isFinished = isFinished,
        didWin = burstCount >= balloonGoal,
    )

    private fun spawnBalloon() {
        val baseX = 0.14f + random.nextFloat() * 0.72f
        val rx = 0.062f + random.nextFloat() * 0.014f
        balloons.add(
            FloatingBalloon(
                id = nextBalloonId++,
                x = baseX,
                y = 0.86f,
                baseX = baseX,
                radiusX = rx,
                radiusY = rx * 1.18f,
                riseSpeed = 0.14f + random.nextFloat() * 0.08f,
                driftAmplitude = 0.03f + random.nextFloat() * 0.03f,
                driftSpeed = 1.4f + random.nextFloat() * 1.3f,
                colorIndex = random.nextInt(6),
            ),
        )
    }
}
