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
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Dedicated 60fps pseudo-3D curving track renderer shared by Level 5 (Car Racing - Grand Prix)
 * and Level 9 (Bike Racing - Sunset Park Trail), featuring layered parallax scenery,
 * distinct track props, depth-sorted entities, vehicle leaning, jump physics, and boost juice.
 */
class RacingRenderer(
    private val simulation: RacingSimulation,
    private val onEvent: (RacingSimulation.StepEvents) -> Unit,
    private val onStateTick: (RacingSimulation.Snapshot) -> Unit,
) : AdventureGameRenderer {

    private val particles = ParticleBurstSystem()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val path = Path()
    private val rect = RectF()
    private var skyShader: LinearGradient? = null
    private var groundShader: LinearGradient? = null

    private var viewportW = 1
    private var viewportH = 1
    private var hudAccumulator = 0f

    @Volatile
    private var playerBodyColor: Int = Color.parseColor("#FF4B4B")

    @Volatile
    private var isPreRacePreview: Boolean = true

    private var previewTime = 0f

    private val rivalColors = intArrayOf(
        Color.parseColor("#2B9CFF"),
        Color.parseColor("#45C954"),
        Color.parseColor("#8F6BFF"),
        Color.parseColor("#FF9538"),
    )

    private sealed class DrawableTrackEntity(val distance: Float) {
        class Item(val item: RacingSimulation.TrackItem) : DrawableTrackEntity(item.distance)
        class Rival(val rival: RacingSimulation.OpponentRacer) : DrawableTrackEntity(rival.distance)
    }

    fun setPlayerColor(colorInt: Int) {
        playerBodyColor = colorInt
    }

    fun setPreRacePreview(preview: Boolean) {
        isPreRacePreview = preview
    }

    fun clearEffects() {
        particles.clear()
    }

    override fun onViewportChanged(width: Int, height: Int) {
        viewportW = width.coerceAtLeast(1)
        viewportH = height.coerceAtLeast(1)
        val isCar = simulation.mode == RacingMode.CAR

        val skyPalette = if (isCar) {
            intArrayOf(
                Color.parseColor("#2CA8FF"),
                Color.parseColor("#7DD8FF"),
                Color.parseColor("#E3F8FF"),
            )
        } else {
            intArrayOf(
                Color.parseColor("#FF7E4F"),
                Color.parseColor("#FFC069"),
                Color.parseColor("#FFF2C2"),
            )
        }
        skyShader = LinearGradient(
            0f,
            0f,
            0f,
            viewportH * 0.38f,
            skyPalette,
            null,
            Shader.TileMode.CLAMP,
        )

        val groundPalette = if (isCar) {
            intArrayOf(
                Color.parseColor("#49BE57"),
                Color.parseColor("#63D966"),
            )
        } else {
            intArrayOf(
                Color.parseColor("#3E9E63"),
                Color.parseColor("#5EC278"),
            )
        }
        groundShader = LinearGradient(
            0f,
            viewportH * 0.36f,
            0f,
            viewportH.toFloat(),
            groundPalette,
            null,
            Shader.TileMode.CLAMP,
        )
    }

    override fun onTouch(action: Int, x: Float, y: Float): Boolean {
        if (isPreRacePreview) return false
        return when (action) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                val w = viewportW.toFloat()
                val h = viewportH.toFloat()
                val roadHalfW = minOf(w * 0.46f, h * 0.62f).coerceAtLeast(1f)
                val normalized = (((x - w * 0.5f) / (roadHalfW * 2.0f)) + 0.5f).coerceIn(0f, 1f)
                simulation.setTouchSteerTarget(normalized)
                true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                simulation.setTouchSteerTarget(null)
                true
            }
            else -> false
        }
    }

    override fun update(dtSeconds: Float) {
        previewTime += dtSeconds
        if (isPreRacePreview) {
            particles.update(dtSeconds)
            return
        }

        val events = simulation.step(dtSeconds)
        val px = viewportW * 0.5f + simulation.playerLaneX * viewportW * 0.34f
        val py = viewportH * 0.74f

        if (events.collectedBoost) {
            particles.emitBurst(px, py - 10f, Color.parseColor("#FFCA28"), count = 16)
        }
        if (events.collectedCoin) {
            particles.emitBurst(px, py - 6f, Color.parseColor("#FFE066"), count = 8)
        }
        if (events.hitSpeedPad) {
            particles.emitBurst(px, py + 12f, Color.parseColor("#29E2FF"), count = 14)
        }
        if (events.startedJump) {
            particles.emitBurst(px, py + 18f, Color.parseColor("#FFFFFF"), count = 10)
        }
        if (events.hitObstacle) {
            particles.emitBurst(px, py + 8f, Color.parseColor("#FF6B5B"), count = 12)
        }
        if (events.bumpedRival) {
            particles.emitBurst(px, py, Color.parseColor("#FF9538"), count = 8)
        }
        if (events.finishedRace) {
            particles.emitBurst(viewportW * 0.35f, viewportH * 0.45f, Color.parseColor("#FFCA28"), count = 18)
            particles.emitBurst(viewportW * 0.65f, viewportH * 0.42f, Color.parseColor("#45C954"), count = 18)
        }

        val hasNotableEvent = events.countdownTick != null ||
            events.collectedBoost ||
            events.collectedCoin ||
            events.hitSpeedPad ||
            events.startedJump ||
            events.hitObstacle ||
            events.bumpedRival ||
            events.tookFirstPlace ||
            events.enteredFinalStretch ||
            events.finishedRace

        if (hasNotableEvent) {
            onEvent(events)
        }

        particles.update(dtSeconds)

        hudAccumulator += dtSeconds
        if (hasNotableEvent || hudAccumulator >= 0.08f || simulation.isFinished) {
            hudAccumulator = 0f
            onStateTick(simulation.snapshot())
        }
    }

    override fun render(canvas: Canvas, width: Int, height: Int) {
        val w = width.toFloat()
        val h = height.toFloat()
        val isLandscape = w > h
        val horizonY = h * 0.36f
        val playerScreenY = h * (if (isLandscape) 0.70f else 0.74f)
        val centerX = w * 0.5f
        val isCar = simulation.mode == RacingMode.CAR
        val baseScale = minOf(w, h) / 420f

        // Snapshot simulation state safely on the render thread
        val playerDist: Float
        val playerLane: Float
        val playerTilt: Float
        val playerJump: Float
        val boosted: Boolean
        val shake: Float
        val animTime: Float
        val opponentsCopy: List<RacingSimulation.OpponentRacer>
        val itemsCopy: List<RacingSimulation.TrackItem>
        synchronized(simulation) {
            playerDist = simulation.playerDistance
            playerLane = simulation.playerLaneX
            playerTilt = simulation.playerTilt
            playerJump = simulation.playerJumpHeight
            boosted = simulation.snapshot().isBoosted
            shake = simulation.screenShake
            animTime = if (isPreRacePreview) previewTime else simulation.totalAnimTime
            opponentsCopy = simulation.opponents.map { it.copy() }
            itemsCopy = simulation.trackItems.filter { !it.consumed }.map { it.copy() }
        }

        val curveNow = simulation.roadCurveAt(playerDist + 30f)

        // Soft decaying bump wobble
        canvas.save()
        if (shake > 0.001f) {
            val sx = sin((animTime * 68f).toDouble()).toFloat() * shake * 18f
            val sy = cos((animTime * 54f).toDouble()).toFloat() * shake * 10f
            canvas.translate(sx, sy)
        }

        // 1. Sky backdrop
        paint.style = Paint.Style.FILL
        paint.shader = skyShader
        canvas.drawRect(-20f, -20f, w + 20f, horizonY + 8f, paint)
        paint.shader = null

        // Sun & subtle glow halo
        val sunX = if (isCar) w * 0.80f - curveNow * w * 0.04f else w * 0.52f - curveNow * w * 0.05f
        val sunY = if (isCar) h * 0.14f else h * 0.28f
        val sunR = w * if (isCar) 0.075f else 0.115f
        paint.color = if (isCar) Color.argb(65, 255, 238, 120) else Color.argb(85, 255, 200, 90)
        canvas.drawCircle(sunX, sunY, sunR * 1.65f, paint)
        paint.color = if (isCar) Color.parseColor("#FFCA28") else Color.parseColor("#FFE082")
        canvas.drawCircle(sunX, sunY, sunR, paint)

        // Drifting clouds (parallax opposite to road bend)
        drawClouds(canvas, w, h, animTime, curveNow, isCar)

        // Distant mountains + rolling hills with parallax
        val hillShift = -curveNow * w * 0.12f
        if (isCar) {
            paint.color = Color.parseColor("#82C7E8")
            drawMountainRange(canvas, w, horizonY, hillShift * 0.5f, h * 0.11f)
            paint.color = Color.parseColor("#4BC05B")
            canvas.drawOval(-w * 0.20f + hillShift, horizonY - h * 0.075f, w * 0.65f + hillShift, horizonY + h * 0.09f, paint)
            paint.color = Color.parseColor("#39AA49")
            canvas.drawOval(w * 0.35f + hillShift, horizonY - h * 0.085f, w * 1.25f + hillShift, horizonY + h * 0.09f, paint)
        } else {
            paint.color = Color.parseColor("#A47194")
            drawMountainRange(canvas, w, horizonY, hillShift * 0.5f, h * 0.13f)
            paint.color = Color.parseColor("#4A9D6E")
            canvas.drawOval(-w * 0.22f + hillShift, horizonY - h * 0.07f, w * 0.65f + hillShift, horizonY + h * 0.09f, paint)
            paint.color = Color.parseColor("#367D5B")
            canvas.drawOval(w * 0.36f + hillShift, horizonY - h * 0.085f, w * 1.25f + hillShift, horizonY + h * 0.09f, paint)
        }

        // 2. Ground gradient below horizon
        paint.shader = groundShader
        canvas.drawRect(-20f, horizonY, w + 20f, h + 20f, paint)
        paint.shader = null

        // Road geometry helpers with gentle sweeping curvature and balanced landscape width
        val bottomHalfW = minOf(w * 0.46f, h * 0.62f)
        val topHalfW = bottomHalfW * 0.19f
        val viewHorizonMeters = 140f

        fun curveOffsetForNormZ(normFromPlayer: Float): Float {
            // normFromPlayer: 0 at bottom (player), 1 at horizon
            val sampleDist = playerDist + normFromPlayer * viewHorizonMeters
            val c = simulation.roadCurveAt(sampleDist)
            return c * normFromPlayer * normFromPlayer * bottomHalfW * 0.78f
        }

        fun roadCenterX(p: Float): Float {
            // p = 0 at horizon, 1 at bottom
            val normFromBottom = (1f - p).coerceIn(0f, 1f)
            return centerX + curveOffsetForNormZ(normFromBottom)
        }

        // 3. Alternating grass mowing bands & curbs + asphalt segments (back to front)
        val segments = 20
        val segMeters = 10f
        val scrollFrac = (playerDist % segMeters) / segMeters

        for (i in 0 until segments) {
            val t0 = ((i + scrollFrac) / segments).coerceIn(0f, 1f)
            val t1 = ((i + 1 + scrollFrac) / segments).coerceIn(0f, 1f)
            val p0 = t0 * t0
            val p1 = t1 * t1
            val y0 = horizonY + (h - horizonY) * p0
            val y1 = horizonY + (h - horizonY) * p1
            val cx0 = roadCenterX(p0)
            val cx1 = roadCenterX(p1)
            val hw0 = topHalfW + (bottomHalfW - topHalfW) * p0
            val hw1 = topHalfW + (bottomHalfW - topHalfW) * p1
            val curb0 = hw0 * 0.13f
            val curb1 = hw1 * 0.13f

            val bandIdx = i - (playerDist / segMeters).toInt()
            val isAlt = abs(bandIdx) % 2 == 0

            // Subtle mowing stripe on grass for speed sensation
            if (isAlt) {
                paint.color = if (isCar) Color.argb(38, 255, 255, 255) else Color.argb(34, 255, 238, 173)
                canvas.drawRect(-20f, y0, w + 20f, y1 + 1f, paint)
            }

            // Road surface slice
            paint.color = if (isCar) {
                if (isAlt) Color.parseColor("#455A64") else Color.parseColor("#3E515B")
            } else {
                if (isAlt) Color.parseColor("#5C6F78") else Color.parseColor("#52646D")
            }
            path.reset()
            path.moveTo(cx0 - hw0, y0)
            path.lineTo(cx0 + hw0, y0)
            path.lineTo(cx1 + hw1, y1 + 1f)
            path.lineTo(cx1 - hw1, y1 + 1f)
            path.close()
            canvas.drawPath(path, paint)

            // Outer alternating curbs
            paint.color = if (isCar) {
                if (isAlt) Color.parseColor("#FF5252") else Color.WHITE
            } else {
                if (isAlt) Color.parseColor("#FFCA28") else Color.WHITE
            }
            path.reset()
            path.moveTo(cx0 - hw0 - curb0, y0)
            path.lineTo(cx0 - hw0, y0)
            path.lineTo(cx1 - hw1, y1 + 1f)
            path.lineTo(cx1 - hw1 - curb1, y1 + 1f)
            path.close()
            canvas.drawPath(path, paint)

            path.reset()
            path.moveTo(cx0 + hw0, y0)
            path.lineTo(cx0 + hw0 + curb0, y0)
            path.lineTo(cx1 + hw1 + curb1, y1 + 1f)
            path.lineTo(cx1 + hw1, y1 + 1f)
            path.close()
            canvas.drawPath(path, paint)

            // Crisp dashed lane dividers
            if (isAlt) {
                paint.color = if (isCar) Color.argb(225, 255, 255, 255) else Color.argb(215, 255, 244, 196)
                val dashW0 = 2.5f + p0 * 8f
                val dashW1 = 2.5f + p1 * 8f
                for (laneFactor in listOf(-0.33f, 0.33f)) {
                    val x0 = cx0 + hw0 * laneFactor
                    val x1 = cx1 + hw1 * laneFactor
                    path.reset()
                    path.moveTo(x0 - dashW0 * 0.5f, y0)
                    path.lineTo(x0 + dashW0 * 0.5f, y0)
                    path.lineTo(x1 + dashW1 * 0.5f, y1 + 1f)
                    path.lineTo(x1 - dashW1 * 0.5f, y1 + 1f)
                    path.close()
                    canvas.drawPath(path, paint)
                }
            }

            // Roadside props tailored to Car Racing (Grand Prix) vs Bike Racing (Sunset Park Trail)
            if (i % 3 == 1) {
                val propScale = (0.34f + p1 * 1.15f)
                val leftEdge = cx1 - hw1 - curb1
                val rightEdge = cx1 + hw1 + curb1
                if (isCar) {
                    val treeR = w * 0.044f * propScale
                    drawTree(canvas, leftEdge - treeR * 1.6f, y1, treeR, isPine = false)
                    drawTree(canvas, rightEdge + treeR * 1.6f, y1, treeR, isPine = false)
                    if (abs(bandIdx) % 6 == 0) {
                        drawGrandstandFlag(canvas, leftEdge - treeR * 0.45f, y1, propScale, Color.parseColor("#FF5252"))
                        drawGrandstandFlag(canvas, rightEdge + treeR * 0.45f, y1, propScale, Color.parseColor("#2B9CFF"))
                    }
                } else {
                    val treeR = w * 0.042f * propScale
                    drawTree(canvas, leftEdge - treeR * 1.75f, y1, treeR, isPine = true)
                    drawTree(canvas, rightEdge + treeR * 1.75f, y1, treeR, isPine = true)
                    if (abs(bandIdx) % 6 == 0) {
                        drawParkLamp(canvas, leftEdge - w * 0.018f * propScale, y1, propScale)
                        drawParkLamp(canvas, rightEdge + w * 0.018f * propScale, y1, propScale)
                    } else {
                        drawWildflowers(canvas, leftEdge - w * 0.03f * propScale, y1, propScale)
                        drawWildflowers(canvas, rightEdge + w * 0.03f * propScale, y1, propScale)
                    }
                }
            }
        }

        // 4. Overhead Start/Finish Gantry Arch when starting or nearing the finish line
        val distToFinish = simulation.trackLengthMeters - playerDist
        if (distToFinish in -8f..viewHorizonMeters) {
            val depth = 1f - (distToFinish / viewHorizonMeters).coerceIn(0f, 1f)
            val p = depth * depth
            val fy = horizonY + (playerScreenY - horizonY) * p
            val fcx = roadCenterX(p)
            val fhw = topHalfW + (bottomHalfW - topHalfW) * p
            drawFinishArch(canvas, fcx, fy, fhw, p, isCar, isStart = false)
        } else if (playerDist < 42f && !isPreRacePreview) {
            val depth = (playerDist / 42f).coerceIn(0f, 1f)
            val p = (0.35f + depth * 0.65f)
            val sy = horizonY + (playerScreenY - horizonY) * p
            val scx = roadCenterX(p)
            val shw = topHalfW + (bottomHalfW - topHalfW) * p
            drawCheckeredStrip(canvas, scx, sy, shw, p)
        }

        // 5. Combined back-to-front depth-sorted items & opponents
        val drawList = ArrayList<DrawableTrackEntity>(itemsCopy.size + opponentsCopy.size)
        for (item in itemsCopy) {
            val relDist = item.distance - playerDist
            if (relDist in -6f..viewHorizonMeters) {
                drawList.add(DrawableTrackEntity.Item(item))
            }
        }
        for (opp in opponentsCopy) {
            val relDist = opp.distance - playerDist
            if (relDist in -10f..viewHorizonMeters) {
                drawList.add(DrawableTrackEntity.Rival(opp))
            }
        }
        drawList.sortByDescending { it.distance }

        for (entry in drawList) {
            val relDist = entry.distance - playerDist
            val depth = 1f - (relDist / viewHorizonMeters).coerceIn(-0.15f, 1f)
            val p = (depth * depth).coerceIn(0.02f, 1.15f)
            val sy = horizonY + (playerScreenY - horizonY) * p
            val scx = roadCenterX(p)
            val roadHalfW = topHalfW + (bottomHalfW - topHalfW) * p
            val scale = (0.26f + p * 0.90f) * baseScale

            when (entry) {
                is DrawableTrackEntity.Item -> {
                    val sx = scx + entry.item.laneX * roadHalfW * 0.85f
                    when (entry.item.kind) {
                        RacingSimulation.TrackItemKind.BOOST_STAR ->
                            drawBoostStar(canvas, sx, sy, 25f * scale, animTime + entry.item.id)
                        RacingSimulation.TrackItemKind.COIN ->
                            drawSpinningCoin(canvas, sx, sy - 6f * scale, 16f * scale, animTime + entry.item.id * 0.7f)
                        RacingSimulation.TrackItemKind.SPEED_PAD ->
                            drawSpeedPad(canvas, sx, sy, 34f * scale, 18f * scale, animTime)
                        RacingSimulation.TrackItemKind.JUMP_RAMP ->
                            drawJumpRamp(canvas, sx, sy, 36f * scale, 22f * scale, isCar)
                        RacingSimulation.TrackItemKind.OBSTACLE ->
                            drawObstacle(canvas, sx, sy, 24f * scale, isCar)
                    }
                }
                is DrawableTrackEntity.Rival -> {
                    val opp = entry.rival
                    val sx = scx + opp.laneX * roadHalfW * 0.85f
                    val bodyColor = rivalColors[opp.colorIndex % rivalColors.size]
                    val bob = sin((animTime * 11f + opp.id * 1.7f).toDouble()).toFloat() * 1.8f * scale
                    if (isCar) {
                        drawRaceCar(canvas, sx, sy + bob, scale * 0.96f, bodyColor, opp.tilt, isBoosted = false, jumpHeight = 0f, animTime = animTime)
                    } else {
                        drawRaceBike(canvas, sx, sy + bob, scale * 0.96f, bodyColor, opp.tilt, isBoosted = false, jumpHeight = 0f, animTime = animTime)
                    }
                }
            }
        }

        // 6. Player Vehicle with tilt, subtle bounce, jump lift & boost flames
        val playerP = ((playerScreenY - horizonY) / (h - horizonY)).coerceIn(0f, 1f)
        val playerRoadHalfW = topHalfW + (bottomHalfW - topHalfW) * playerP
        val playerX = roadCenterX(playerP) + playerLane * playerRoadHalfW * 0.85f
        val playerScale = 1.15f * baseScale
        val engineBob = if (isPreRacePreview) {
            sin((animTime * 8f).toDouble()).toFloat() * 1.2f
        } else {
            sin((animTime * 16f).toDouble()).toFloat() * (if (boosted) 2.5f else 1.4f)
        }

        if (isCar) {
            drawRaceCar(
                canvas = canvas,
                cx = playerX,
                cy = playerScreenY + engineBob,
                scale = playerScale,
                bodyColor = playerBodyColor,
                tilt = playerTilt,
                isBoosted = boosted,
                jumpHeight = playerJump,
                animTime = animTime,
            )
        } else {
            drawRaceBike(
                canvas = canvas,
                cx = playerX,
                cy = playerScreenY + engineBob,
                scale = playerScale,
                jerseyColor = playerBodyColor,
                tilt = playerTilt,
                isBoosted = boosted,
                jumpHeight = playerJump,
                animTime = animTime,
            )
        }

        // 7. Speed lines along edges during turbo boost
        if (boosted && !isPreRacePreview) {
            drawBoostSpeedLines(canvas, w, h, animTime)
        }

        // 8. Particle bursts
        particles.render(canvas)

        canvas.restore()
    }

    private fun drawClouds(canvas: Canvas, w: Float, h: Float, time: Float, curveNow: Float, isCar: Boolean) {
        paint.color = if (isCar) Color.argb(225, 255, 255, 255) else Color.argb(190, 255, 240, 214)
        val drift = (time * 9f) % (w + 260f)
        val parallax = -curveNow * w * 0.08f
        val clouds = listOf(
            Triple(0.18f, 0.12f, 1.0f),
            Triple(0.55f, 0.09f, 0.85f),
            Triple(0.84f, 0.18f, 1.1f),
        )
        for ((bx, by, sc) in clouds) {
            val cx = ((bx * w + drift + parallax) % (w + 260f)) - 130f
            val cy = by * h
            val r = w * 0.045f * sc
            canvas.drawCircle(cx, cy, r, paint)
            canvas.drawCircle(cx - r * 0.9f, cy + r * 0.25f, r * 0.72f, paint)
            canvas.drawCircle(cx + r * 0.9f, cy + r * 0.20f, r * 0.76f, paint)
        }
    }

    private fun drawMountainRange(canvas: Canvas, w: Float, horizonY: Float, shift: Float, peakH: Float) {
        path.reset()
        path.moveTo(-w * 0.25f + shift, horizonY + 4f)
        path.lineTo(w * 0.04f + shift, horizonY - peakH * 0.85f)
        path.lineTo(w * 0.28f + shift, horizonY - peakH * 0.35f)
        path.lineTo(w * 0.52f + shift, horizonY - peakH)
        path.lineTo(w * 0.78f + shift, horizonY - peakH * 0.42f)
        path.lineTo(w * 1.02f + shift, horizonY - peakH * 0.78f)
        path.lineTo(w * 1.30f + shift, horizonY + 4f)
        path.close()
        canvas.drawPath(path, paint)
    }

    private fun drawTree(canvas: Canvas, cx: Float, bottomY: Float, radius: Float, isPine: Boolean) {
        paint.color = Color.parseColor("#6D4C41")
        canvas.drawRect(cx - radius * 0.24f, bottomY - radius * 1.15f, cx + radius * 0.24f, bottomY, paint)
        if (isPine) {
            paint.color = Color.parseColor("#1F6B4E")
            path.reset()
            path.moveTo(cx, bottomY - radius * 3.1f)
            path.lineTo(cx + radius * 1.05f, bottomY - radius * 0.85f)
            path.lineTo(cx - radius * 1.05f, bottomY - radius * 0.85f)
            path.close()
            canvas.drawPath(path, paint)
            paint.color = Color.parseColor("#2E8B63")
            path.reset()
            path.moveTo(cx, bottomY - radius * 3.3f)
            path.lineTo(cx + radius * 0.76f, bottomY - radius * 1.65f)
            path.lineTo(cx - radius * 0.76f, bottomY - radius * 1.65f)
            path.close()
            canvas.drawPath(path, paint)
        } else {
            paint.color = Color.parseColor("#2E7D32")
            canvas.drawCircle(cx, bottomY - radius * 1.4f, radius, paint)
            paint.color = Color.parseColor("#43A047")
            canvas.drawCircle(cx - radius * 0.22f, bottomY - radius * 1.58f, radius * 0.65f, paint)
        }
    }

    private fun drawGrandstandFlag(canvas: Canvas, cx: Float, bottomY: Float, scale: Float, flagColor: Int) {
        val poleH = 44f * scale
        strokePaint.color = Color.parseColor("#ECEFF1")
        strokePaint.strokeWidth = 3f * scale
        canvas.drawLine(cx, bottomY, cx, bottomY - poleH, strokePaint)
        paint.color = flagColor
        path.reset()
        path.moveTo(cx, bottomY - poleH)
        path.lineTo(cx + 22f * scale, bottomY - poleH + 6f * scale)
        path.lineTo(cx, bottomY - poleH + 14f * scale)
        path.close()
        canvas.drawPath(path, paint)
    }

    private fun drawParkLamp(canvas: Canvas, cx: Float, bottomY: Float, scale: Float) {
        val poleH = 48f * scale
        strokePaint.color = Color.parseColor("#37474F")
        strokePaint.strokeWidth = 3.2f * scale
        canvas.drawLine(cx, bottomY, cx, bottomY - poleH, strokePaint)
        paint.color = Color.argb(90, 255, 224, 130)
        canvas.drawCircle(cx, bottomY - poleH, 11f * scale, paint)
        paint.color = Color.parseColor("#FFF59D")
        canvas.drawCircle(cx, bottomY - poleH, 5.5f * scale, paint)
    }

    private fun drawWildflowers(canvas: Canvas, cx: Float, y: Float, scale: Float) {
        val r = 3.5f * scale
        paint.color = Color.parseColor("#FFEB3B")
        canvas.drawCircle(cx - r * 1.6f, y - r, r, paint)
        paint.color = Color.parseColor("#FF80AB")
        canvas.drawCircle(cx, y - r * 1.4f, r, paint)
        paint.color = Color.WHITE
        canvas.drawCircle(cx + r * 1.6f, y - r * 0.8f, r, paint)
    }

    private fun drawCheckeredStrip(canvas: Canvas, cx: Float, y: Float, halfW: Float, p: Float) {
        val sqCount = 8
        val sqW = (halfW * 2f) / sqCount
        val sqH = 7f + p * 14f
        for (row in 0..1) {
            for (col in 0 until sqCount) {
                paint.color = if ((row + col) % 2 == 0) Color.WHITE else Color.parseColor("#212121")
                canvas.drawRect(
                    cx - halfW + col * sqW,
                    y + row * sqH * 0.7f,
                    cx - halfW + (col + 1) * sqW,
                    y + (row + 1) * sqH * 0.7f,
                    paint,
                )
            }
        }
    }

    private fun drawFinishArch(canvas: Canvas, cx: Float, y: Float, halfW: Float, p: Float, isCar: Boolean, isStart: Boolean) {
        drawCheckeredStrip(canvas, cx, y, halfW, p)
        val pillarW = (6f + p * 16f)
        val archH = 26f + p * 96f
        paint.color = if (isCar) Color.parseColor("#FF5252") else Color.parseColor("#8D6E63")
        canvas.drawRect(cx - halfW - pillarW, y - archH, cx - halfW, y + 4f, paint)
        canvas.drawRect(cx + halfW, y - archH, cx + halfW + pillarW, y + 4f, paint)

        // Overhead banner bar
        val bannerH = 12f + p * 32f
        val leftX = cx - halfW - pillarW * 1.15f
        val rightX = cx + halfW + pillarW * 1.15f
        paint.color = if (isStart) Color.parseColor("#212121") else Color.WHITE
        canvas.drawRect(leftX, y - archH, rightX, y - archH + bannerH, paint)

        // Checkered banner pattern across top arch
        val cols = 10
        val cw = (rightX - leftX) / cols
        for (i in 0 until cols) {
            paint.color = if (i % 2 == 0) Color.parseColor("#212121") else Color.WHITE
            canvas.drawRect(leftX + i * cw, y - archH, leftX + (i + 1) * cw, y - archH + bannerH * 0.55f, paint)
            paint.color = if (i % 2 == 0) Color.WHITE else Color.parseColor("#212121")
            canvas.drawRect(leftX + i * cw, y - archH + bannerH * 0.55f, leftX + (i + 1) * cw, y - archH + bannerH, paint)
        }
    }

    private fun drawBoostStar(canvas: Canvas, cx: Float, cy: Float, radius: Float, phase: Float) {
        val pulse = 1f + sin((phase * 6f).toDouble()).toFloat() * 0.12f
        val r = radius * pulse
        val floatY = cy - abs(sin((phase * 4f).toDouble()).toFloat()) * radius * 0.25f

        paint.color = Color.argb(95, 255, 202, 40)
        canvas.drawCircle(cx, floatY, r * 1.38f, paint)

        canvas.save()
        canvas.translate(cx, floatY)
        canvas.rotate(phase * 70f)

        path.reset()
        val points = 5
        for (i in 0 until points * 2) {
            val rad = if (i % 2 == 0) r else r * 0.46f
            val angle = (i * PI / points) - PI / 2.0
            val px = (cos(angle) * rad).toFloat()
            val py = (sin(angle) * rad).toFloat()
            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        path.close()

        paint.color = Color.parseColor("#FFB300")
        canvas.drawPath(path, paint)

        paint.color = Color.parseColor("#FFE57F")
        canvas.drawCircle(0f, 0f, r * 0.28f, paint)
        canvas.restore()
    }

    private fun drawSpinningCoin(canvas: Canvas, cx: Float, cy: Float, radius: Float, phase: Float) {
        val widthFactor = abs(cos((phase * 4.5f).toDouble())).toFloat().coerceAtLeast(0.26f)
        val bobY = cy - abs(sin((phase * 3.5f).toDouble()).toFloat()) * radius * 0.35f

        paint.color = Color.argb(65, 15, 23, 42)
        canvas.drawOval(cx - radius * 0.7f, cy + radius * 0.7f, cx + radius * 0.7f, cy + radius * 1.05f, paint)

        paint.color = Color.parseColor("#F59E0B")
        canvas.drawOval(cx - radius * widthFactor, bobY - radius, cx + radius * widthFactor, bobY + radius, paint)
        paint.color = Color.parseColor("#FFD54F")
        canvas.drawOval(cx - radius * widthFactor * 0.72f, bobY - radius * 0.72f, cx + radius * widthFactor * 0.72f, bobY + radius * 0.72f, paint)
    }

    private fun drawSpeedPad(canvas: Canvas, cx: Float, cy: Float, halfW: Float, halfH: Float, time: Float) {
        paint.color = Color.parseColor("#00ACC1")
        path.reset()
        path.moveTo(cx - halfW * 0.78f, cy - halfH)
        path.lineTo(cx + halfW * 0.78f, cy - halfH)
        path.lineTo(cx + halfW, cy + halfH)
        path.lineTo(cx - halfW, cy + halfH)
        path.close()
        canvas.drawPath(path, paint)

        // Scrolling neon chevron arrows
        val shift = ((time * 3.5f) % 1f)
        strokePaint.color = Color.parseColor("#E0F7FA")
        strokePaint.strokeWidth = (halfH * 0.24f).coerceAtLeast(2.5f)
        for (i in 0..1) {
            val cyArrow = cy + halfH * 0.65f - ((i * 0.5f + shift) % 1f) * halfH * 1.45f
            val aw = halfW * 0.48f
            path.reset()
            path.moveTo(cx - aw, cyArrow + halfH * 0.25f)
            path.lineTo(cx, cyArrow - halfH * 0.22f)
            path.lineTo(cx + aw, cyArrow + halfH * 0.25f)
            canvas.drawPath(path, strokePaint)
        }
    }

    private fun drawJumpRamp(canvas: Canvas, cx: Float, cy: Float, halfW: Float, height: Float, isCar: Boolean) {
        paint.color = if (isCar) Color.parseColor("#8F6BFF") else Color.parseColor("#FF9538")
        path.reset()
        path.moveTo(cx - halfW * 0.78f, cy - height * 0.6f)
        path.lineTo(cx + halfW * 0.78f, cy - height * 0.6f)
        path.lineTo(cx + halfW, cy + height * 0.45f)
        path.lineTo(cx - halfW, cy + height * 0.45f)
        path.close()
        canvas.drawPath(path, paint)

        paint.color = Color.WHITE
        path.reset()
        path.moveTo(cx, cy - height * 0.45f)
        path.lineTo(cx + halfW * 0.42f, cy + height * 0.10f)
        path.lineTo(cx - halfW * 0.42f, cy + height * 0.10f)
        path.close()
        canvas.drawPath(path, paint)
    }

    private fun drawObstacle(canvas: Canvas, cx: Float, cy: Float, size: Float, isCar: Boolean) {
        // Ground shadow
        paint.color = Color.argb(75, 15, 23, 42)
        canvas.drawOval(cx - size * 0.9f, cy + size * 0.22f, cx + size * 0.9f, cy + size * 0.56f, paint)

        if (isCar) {
            // Bright orange racing traffic cone
            paint.color = Color.parseColor("#FF6D00")
            path.reset()
            path.moveTo(cx, cy - size * 1.25f)
            path.lineTo(cx + size * 0.85f, cy + size * 0.4f)
            path.lineTo(cx - size * 0.85f, cy + size * 0.4f)
            path.close()
            canvas.drawPath(path, paint)

            paint.color = Color.WHITE
            canvas.drawRect(cx - size * 0.44f, cy - size * 0.35f, cx + size * 0.44f, cy - size * 0.08f, paint)
        } else {
            // Striped trail cone / hazard marker
            paint.color = Color.parseColor("#E65100")
            rect.set(cx - size * 0.85f, cy - size * 0.55f, cx + size * 0.85f, cy + size * 0.35f)
            canvas.drawRoundRect(rect, size * 0.2f, size * 0.2f, paint)
            paint.color = Color.parseColor("#FFF59D")
            canvas.drawRect(cx - size * 0.55f, cy - size * 0.50f, cx - size * 0.18f, cy + size * 0.30f, paint)
            canvas.drawRect(cx + size * 0.18f, cy - size * 0.50f, cx + size * 0.55f, cy + size * 0.30f, paint)
        }
    }

    private fun drawBoostSpeedLines(canvas: Canvas, w: Float, h: Float, time: Float) {
        strokePaint.color = Color.argb(145, 255, 255, 255)
        strokePaint.strokeWidth = 4f
        val count = 8
        for (i in 0 until count) {
            val side = if (i % 2 == 0) -1f else 1f
            val x = w * 0.5f + side * (w * (0.34f + (i % 3) * 0.055f))
            val startY = ((time * 900f + i * 170f) % (h + 120f)) - 100f
            canvas.drawLine(x, startY, x + side * 14f, startY + 75f, strokePaint)
        }
    }

    private fun drawRaceCar(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        scale: Float,
        bodyColor: Int,
        tilt: Float,
        isBoosted: Boolean,
        jumpHeight: Float,
        animTime: Float,
    ) {
        val halfW = 36f * scale
        val halfH = 26f * scale
        val liftY = jumpHeight * 56f * scale
        val shadowScale = 1f - jumpHeight * 0.32f

        // Ground shadow stays on asphalt while car hops
        paint.color = Color.argb((85 * shadowScale).toInt().coerceIn(30, 90), 15, 23, 42)
        canvas.drawOval(
            cx - halfW * 1.08f * shadowScale,
            cy + halfH * 0.45f,
            cx + halfW * 1.08f * shadowScale,
            cy + halfH * 1.15f,
            paint,
        )

        canvas.save()
        canvas.translate(cx, cy - liftY)
        canvas.rotate(tilt * 10f)

        // Boost exhaust flames
        if (isBoosted) {
            val flicker = 0.85f + sin((animTime * 42f).toDouble()).toFloat() * 0.25f
            paint.color = Color.parseColor("#FF6D00")
            canvas.drawCircle(-halfW * 0.36f, halfH * 0.96f, 11f * scale * flicker, paint)
            canvas.drawCircle(halfW * 0.36f, halfH * 0.96f, 11f * scale * flicker, paint)
            paint.color = Color.parseColor("#FFEE58")
            canvas.drawCircle(-halfW * 0.36f, halfH * 0.90f, 6.5f * scale * flicker, paint)
            canvas.drawCircle(halfW * 0.36f, halfH * 0.90f, 6.5f * scale * flicker, paint)
        }

        // Rear tires
        paint.color = Color.parseColor("#212121")
        rect.set(-halfW * 1.10f, -halfH * 0.22f, -halfW * 0.72f, halfH * 0.86f)
        canvas.drawRoundRect(rect, 8f * scale, 8f * scale, paint)
        rect.set(halfW * 0.72f, -halfH * 0.22f, halfW * 1.10f, halfH * 0.86f)
        canvas.drawRoundRect(rect, 8f * scale, 8f * scale, paint)

        // Lower glossy body
        paint.color = bodyColor
        rect.set(-halfW, -halfH * 0.55f, halfW, halfH * 0.76f)
        canvas.drawRoundRect(rect, 16f * scale, 16f * scale, paint)

        // Roof cabin + sky-tinted rear glass
        rect.set(-halfW * 0.68f, -halfH * 1.24f, halfW * 0.68f, -halfH * 0.14f)
        canvas.drawRoundRect(rect, 14f * scale, 14f * scale, paint)
        paint.color = Color.parseColor("#B3E5FC")
        rect.set(-halfW * 0.52f, -halfH * 1.05f, halfW * 0.52f, -halfH * 0.42f)
        canvas.drawRoundRect(rect, 9f * scale, 9f * scale, paint)

        // Center white racing stripe
        paint.color = Color.WHITE
        canvas.drawRect(-5f * scale, -halfH * 0.48f, 5f * scale, halfH * 0.74f, paint)

        // Sporty rear spoiler wing
        paint.color = Color.parseColor("#263238")
        rect.set(-halfW * 0.96f, -halfH * 0.78f, halfW * 0.96f, -halfH * 0.52f)
        canvas.drawRoundRect(rect, 5f * scale, 5f * scale, paint)

        // Taillights & dual exhaust tips
        paint.color = Color.parseColor("#FFEB3B")
        canvas.drawCircle(-halfW * 0.62f, halfH * 0.30f, 6.2f * scale, paint)
        canvas.drawCircle(halfW * 0.62f, halfH * 0.30f, 6.2f * scale, paint)
        paint.color = Color.parseColor("#37474F")
        canvas.drawCircle(-halfW * 0.36f, halfH * 0.74f, 4.5f * scale, paint)
        canvas.drawCircle(halfW * 0.36f, halfH * 0.74f, 4.5f * scale, paint)

        canvas.restore()
    }

    private fun drawRaceBike(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        scale: Float,
        jerseyColor: Int,
        tilt: Float,
        isBoosted: Boolean,
        jumpHeight: Float,
        animTime: Float,
    ) {
        val liftY = jumpHeight * 64f * scale
        val shadowScale = 1f - jumpHeight * 0.38f

        // Ground shadow stays grounded during jumps
        paint.color = Color.argb((80 * shadowScale).toInt().coerceIn(28, 84), 15, 23, 42)
        canvas.drawOval(
            cx - 24f * scale * shadowScale,
            cy + 16f * scale,
            cx + 24f * scale * shadowScale,
            cy + 32f * scale,
            paint,
        )

        canvas.save()
        canvas.translate(cx, cy - liftY)
        canvas.rotate(tilt * 16f)

        if (isBoosted) {
            val flicker = 0.85f + sin((animTime * 44f).toDouble()).toFloat() * 0.25f
            paint.color = Color.parseColor("#FF6D00")
            canvas.drawCircle(0f, 29f * scale, 14f * scale * flicker, paint)
            paint.color = Color.parseColor("#FFEE58")
            canvas.drawCircle(0f, 27f * scale, 8.5f * scale * flicker, paint)
        }

        // Rear tire with subtle spinning tread mark
        paint.color = Color.parseColor("#263238")
        rect.set(-9.5f * scale, -6f * scale, 9.5f * scale, 28f * scale)
        canvas.drawRoundRect(rect, 9f * scale, 9f * scale, paint)
        val treadY = ((animTime * 48f) % 22f) - 4f
        paint.color = Color.parseColor("#546E7A")
        canvas.drawRect(-6f * scale, treadY * scale, 6f * scale, (treadY + 4f) * scale, paint)

        // Handlebars
        strokePaint.color = Color.parseColor("#37474F")
        strokePaint.strokeWidth = 6f * scale
        canvas.drawLine(-24f * scale, -22f * scale, 24f * scale, -22f * scale, strokePaint)

        // Rider jersey & trailing scarf ribbon
        paint.color = jerseyColor
        rect.set(-17f * scale, -26f * scale, 17f * scale, 4f * scale)
        canvas.drawRoundRect(rect, 12f * scale, 12f * scale, paint)
        paint.color = Color.WHITE
        canvas.drawRect(-4f * scale, -24f * scale, 4f * scale, 2f * scale, paint)

        val scarfWave = sin((animTime * 18f).toDouble()).toFloat() * 6f * scale
        strokePaint.color = Color.parseColor("#FFCA28")
        strokePaint.strokeWidth = 5f * scale
        canvas.drawLine(0f, -26f * scale, scarfWave - tilt * 14f * scale, -12f * scale, strokePaint)

        // Glossy safety helmet + highlight
        paint.color = Color.parseColor("#FFCA28")
        canvas.drawCircle(0f, -38f * scale, 14f * scale, paint)
        paint.color = Color.WHITE
        canvas.drawCircle(-4.5f * scale, -42.5f * scale, 4f * scale, paint)

        canvas.restore()
    }
}
