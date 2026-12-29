package com.kidslearningadventure.feature.racing

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

enum class RacingMode(
    val levelNumber: Int,
    val title: String,
    val subtitle: String,
    val voiceIntro: String,
) {
    CAR(
        levelNumber = 5,
        title = "Car Racing",
        subtitle = "Grand Prix Track",
        voiceIntro = "Pick your car color, dodge cones, grab golden stars and speed pads, and finish in the top three!",
    ),
    BIKE(
        levelNumber = 9,
        title = "Bike Racing",
        subtitle = "Sunset Park Trail",
        voiceIntro = "Pick your bike color, jump ramps, grab coins and speed stars, and finish in the top three!",
    ),
}

enum class RacePhase {
    COUNTDOWN,
    RACING,
    FINISHED,
}

/**
 * Pure Kotlin racing simulation shared by Level 5 (Car Racing) and Level 9 (Bike Racing).
 * Coordinates: laneX in [-0.80f, 0.80f], trackDistance in [0f, trackLengthMeters].
 */
class RacingSimulation(
    val mode: RacingMode,
    val trackLengthMeters: Float = 1000f,
    private val random: Random = Random.Default,
) {
    data class OpponentRacer(
        val id: Int,
        val name: String,
        var laneX: Float,
        var distance: Float,
        val baseSpeed: Float,
        val colorIndex: Int,
        val weavePhase: Float,
        var tilt: Float = 0f,
        var hitFlash: Float = 0f,
    )

    enum class TrackItemKind {
        OBSTACLE,
        BOOST_STAR,
        COIN,
        SPEED_PAD,
        JUMP_RAMP,
    }

    data class TrackItem(
        val id: Int,
        val laneX: Float,
        val distance: Float,
        val kind: TrackItemKind,
        var consumed: Boolean = false,
    )

    data class StepEvents(
        val countdownTick: Int? = null, // 3, 2, 1, or 0 for GO!
        val collectedBoost: Boolean = false,
        val collectedCoin: Boolean = false,
        val hitSpeedPad: Boolean = false,
        val startedJump: Boolean = false,
        val hitObstacle: Boolean = false,
        val bumpedRival: Boolean = false,
        val tookFirstPlace: Boolean = false,
        val enteredFinalStretch: Boolean = false,
        val finishedRace: Boolean = false,
    )

    data class RivalMarker(
        val progress: Float,
        val colorIndex: Int,
    )

    data class Snapshot(
        val phase: RacePhase,
        val countdownNumber: Int, // 3, 2, 1, or 0 when GO! / racing
        val positionRank: Int,
        val totalRacers: Int,
        val progressFraction: Float,
        val isBoosted: Boolean,
        val isAirborne: Boolean,
        val speedKmh: Int,
        val coinsCollected: Int,
        val boostsCollected: Int,
        val elapsedSeconds: Int,
        val isFinished: Boolean,
        val finishPosition: Int?,
        val rivalMarkers: List<RivalMarker>,
    )

    val opponents = mutableListOf<OpponentRacer>()
    val trackItems = mutableListOf<TrackItem>()

    var phase: RacePhase = RacePhase.COUNTDOWN
        private set
    var playerLaneX: Float = 0f
        private set
    var playerDistance: Float = 0f
        private set
    var playerSpeed: Float = 0f
        private set
    var playerTilt: Float = 0f
        private set
    var playerJumpHeight: Float = 0f
        private set
    var screenShake: Float = 0f
        private set
    var elapsedSeconds: Float = 0f
        private set
    var totalAnimTime: Float = 0f
        private set
    var coinsCollected: Int = 0
        private set
    var boostsCollected: Int = 0
        private set
    var isFinished: Boolean = false
        private set
    var finishPosition: Int? = null
        private set

    private var steerDirection: Int = 0 // -1 left, 0 straight, +1 right
    private var touchSteerTargetX: Float? = null
    private var countdownRemaining: Float = COUNTDOWN_SECONDS
    private var lastCountdownTick: Int = 4
    private var boostTimer: Float = 0f
    private var slowTimer: Float = 0f
    private var jumpTimer: Float = 0f
    private var bumpCooldown: Float = 0f
    private var firstPlaceAnnounced: Boolean = false
    private var finalStretchAnnounced: Boolean = false
    private var previousRank: Int = 5

    init {
        reset()
    }

    @Synchronized
    fun reset(startWithCountdown: Boolean = true) {
        opponents.clear()
        trackItems.clear()
        playerLaneX = 0f
        playerDistance = 0f
        playerSpeed = if (startWithCountdown) 0f else BASE_SPEED
        playerTilt = 0f
        playerJumpHeight = 0f
        screenShake = 0f
        elapsedSeconds = 0f
        coinsCollected = 0
        boostsCollected = 0
        isFinished = false
        finishPosition = null
        steerDirection = 0
        touchSteerTargetX = null
        boostTimer = 0f
        slowTimer = 0f
        jumpTimer = 0f
        bumpCooldown = 0f
        firstPlaceAnnounced = false
        finalStretchAnnounced = false

        if (startWithCountdown) {
            phase = RacePhase.COUNTDOWN
            countdownRemaining = COUNTDOWN_SECONDS
            lastCountdownTick = 4
        } else {
            phase = RacePhase.RACING
            countdownRemaining = 0f
            lastCountdownTick = 0
        }

        // 4 friendly AI opponents with balanced, exciting kid-achievable pacing
        val opponentConfigs = if (mode == RacingMode.CAR) {
            listOf(
                Triple(-0.56f, 16f, 38.0f),
                Triple(0.56f, 24f, 40.5f),
                Triple(-0.22f, 32f, 42.6f),
                Triple(0.24f, 40f, 45.2f),
            )
        } else {
            listOf(
                Triple(-0.54f, 14f, 38.4f),
                Triple(0.54f, 22f, 40.8f),
                Triple(-0.20f, 30f, 43.0f),
                Triple(0.22f, 38f, 45.6f),
            )
        }
        val rivalNames = if (mode == RacingMode.CAR) {
            listOf("Zoomy", "Sunny", "Pip", "Dash")
        } else {
            listOf("Breezy", "Sparky", "Tilly", "Zip")
        }

        opponentConfigs.forEachIndexed { idx, (lane, startDist, speed) ->
            opponents.add(
                OpponentRacer(
                    id = idx + 1,
                    name = rivalNames[idx],
                    laneX = lane,
                    distance = startDist,
                    baseSpeed = speed,
                    colorIndex = idx,
                    weavePhase = idx * 1.45f,
                ),
            )
        }
        previousRank = computeCurrentRank()

        populateTrackItems()
    }

    private fun populateTrackItems() {
        val lanes = listOf(-0.60f, 0f, 0.60f)
        var itemId = 1
        var dist = 82f
        var patternIndex = 0
        val finishSafeZone = trackLengthMeters - 70f

        while (dist < finishSafeZone) {
            val laneIdx = random.nextInt(lanes.size)
            val lane = lanes[laneIdx]

            when (patternIndex % 5) {
                0 -> {
                    // Always place an inviting golden boost star early
                    trackItems.add(TrackItem(itemId++, lane, dist, TrackItemKind.BOOST_STAR))
                    dist += 52f
                }
                1 -> {
                    // Friendly obstacle cone with a coin arc guiding around it
                    trackItems.add(TrackItem(itemId++, lane, dist, TrackItemKind.OBSTACLE))
                    val safeLane = lanes[(laneIdx + 1) % lanes.size]
                    trackItems.add(TrackItem(itemId++, safeLane, dist - 8f, TrackItemKind.COIN))
                    trackItems.add(TrackItem(itemId++, safeLane, dist + 8f, TrackItemKind.COIN))
                    dist += 62f
                }
                2 -> {
                    // Trail of 3 collectible coins curving smoothly across two lanes
                    val nextLane = lanes[(laneIdx + 1) % lanes.size]
                    trackItems.add(TrackItem(itemId++, lane, dist, TrackItemKind.COIN))
                    trackItems.add(TrackItem(itemId++, (lane + nextLane) * 0.5f, dist + 14f, TrackItemKind.COIN))
                    trackItems.add(TrackItem(itemId++, nextLane, dist + 28f, TrackItemKind.COIN))
                    dist += 66f
                }
                3 -> {
                    // Road speed pad + bonus obstacle on another lane
                    trackItems.add(TrackItem(itemId++, lane, dist, TrackItemKind.SPEED_PAD))
                    val otherLane = lanes[(laneIdx + 2) % lanes.size]
                    trackItems.add(TrackItem(itemId++, otherLane, dist + 12f, TrackItemKind.OBSTACLE))
                    dist += 64f
                }
                else -> {
                    // Jump ramp (bike trail loves ramps; cars also get a fun hop!) or boost star
                    val kind = if (mode == RacingMode.BIKE || patternIndex % 2 == 1) {
                        TrackItemKind.JUMP_RAMP
                    } else {
                        TrackItemKind.BOOST_STAR
                    }
                    trackItems.add(TrackItem(itemId++, lane, dist, kind))
                    if (kind == TrackItemKind.JUMP_RAMP) {
                        // Reward jump with a cone placed right behind the ramp that gets hopped over
                        trackItems.add(TrackItem(itemId++, lane, dist + 18f, TrackItemKind.OBSTACLE))
                    }
                    dist += 66f
                }
            }
            patternIndex++
        }
    }

    /**
     * Deterministic gentle pseudo-3D road curvature at any distance along the track.
     * Flattens out near the starting grid and the finish arch for clear sightlines.
     */
    fun roadCurveAt(distance: Float): Float {
        if (distance < 55f || distance > trackLengthMeters - 85f) return 0f
        val startFade = ((distance - 55f) / 70f).coerceIn(0f, 1f)
        val endFade = ((trackLengthMeters - 85f - distance) / 70f).coerceIn(0f, 1f)
        val envelope = startFade * endFade
        val waveA = sin((distance * 0.0115f).toDouble()).toFloat()
        val waveB = sin((distance * 0.0052f + 1.1f).toDouble()).toFloat()
        val strength = if (mode == RacingMode.BIKE) 0.52f else 0.42f
        return (waveA * 0.72f + waveB * 0.28f) * strength * envelope
    }

    @Synchronized
    fun setSteerDirection(direction: Int) {
        steerDirection = direction.coerceIn(-1, 1)
        if (direction != 0) {
            touchSteerTargetX = null
        }
    }

    /**
     * Direct lane snap kept for deterministic unit testing and instant lane positioning.
     */
    @Synchronized
    fun setPlayerLaneFromNormalizedTouch(normalizedScreenX: Float) {
        if (isFinished) return
        val mapped = ((normalizedScreenX - 0.5f) * 2.1f).coerceIn(-MAX_LANE_X, MAX_LANE_X)
        playerLaneX = mapped
        touchSteerTargetX = null
    }

    /**
     * Smooth touch-drag target steering used by the live canvas renderer so vehicles glide naturally.
     */
    @Synchronized
    fun setTouchSteerTarget(normalizedScreenX: Float?) {
        if (isFinished || normalizedScreenX == null) {
            touchSteerTargetX = null
            return
        }
        touchSteerTargetX = ((normalizedScreenX - 0.5f) * 2.1f).coerceIn(-MAX_LANE_X, MAX_LANE_X)
    }

    @Synchronized
    fun step(dtSeconds: Float): StepEvents {
        val dt = dtSeconds.coerceIn(0.001f, 0.08f)
        totalAnimTime += dt
        if (screenShake > 0f) {
            screenShake = (screenShake - dt * 1.4f).coerceAtLeast(0f)
        }

        if (isFinished) {
            playerSpeed = (playerSpeed - dt * 22f).coerceAtLeast(0f)
            playerTilt += (0f - playerTilt) * (dt * 8f).coerceAtMost(1f)
            playerJumpHeight = 0f
            return StepEvents()
        }

        // Countdown phase before the engines launch
        if (phase == RacePhase.COUNTDOWN) {
            countdownRemaining = (countdownRemaining - dt).coerceAtLeast(0f)
            val tick = when {
                countdownRemaining > 1.85f -> 3
                countdownRemaining > 1.00f -> 2
                countdownRemaining > 0.18f -> 1
                else -> 0
            }
            var emittedTick: Int? = null
            if (tick < lastCountdownTick) {
                lastCountdownTick = tick
                emittedTick = tick
            }
            // Allow gentle lane pre-positioning tilt while waiting on the grid
            val previewTilt = steerDirection * 0.3f
            playerTilt += (previewTilt - playerTilt) * (dt * 8f).coerceAtMost(1f)

            if (countdownRemaining <= 0f) {
                phase = RacePhase.RACING
                playerSpeed = BASE_SPEED * 0.35f
            }
            return StepEvents(countdownTick = emittedTick)
        }

        elapsedSeconds += dt
        if (bumpCooldown > 0f) {
            bumpCooldown = (bumpCooldown - dt).coerceAtLeast(0f)
        }

        // Smooth lateral steering (supports both chunky arrow buttons and drag-anywhere steering)
        val oldLane = playerLaneX
        val targetTouch = touchSteerTargetX
        if (steerDirection != 0) {
            playerLaneX = (playerLaneX + steerDirection * 1.65f * dt)
                .coerceIn(-MAX_LANE_X, MAX_LANE_X)
        } else if (targetTouch != null) {
            val delta = targetTouch - playerLaneX
            val maxStep = 2.65f * dt
            playerLaneX = (playerLaneX + delta.coerceIn(-maxStep, maxStep))
                .coerceIn(-MAX_LANE_X, MAX_LANE_X)
        }

        val lateralVelocity = (playerLaneX - oldLane) / dt
        val desiredTilt = (lateralVelocity * 0.55f).coerceIn(-1f, 1f)
        playerTilt += (desiredTilt - playerTilt) * (dt * 11f).coerceAtMost(1f)

        // Timers: boost, gentle slowdown, and jump arc
        if (boostTimer > 0f) {
            boostTimer = (boostTimer - dt).coerceAtLeast(0f)
        }
        if (slowTimer > 0f) {
            slowTimer = (slowTimer - dt).coerceAtLeast(0f)
        }
        if (jumpTimer > 0f) {
            jumpTimer = (jumpTimer - dt).coerceAtLeast(0f)
            val norm = 1f - (jumpTimer / JUMP_DURATION)
            playerJumpHeight = sin((norm * PI).toDouble()).toFloat().coerceAtLeast(0f)
        } else {
            playerJumpHeight = 0f
        }

        val isAirborne = jumpTimer > 0f
        val targetSpeed = when {
            slowTimer > 0f && !isAirborne -> SLOW_SPEED
            boostTimer > 0f -> BOOST_SPEED
            isAirborne -> BASE_SPEED + 9f
            else -> BASE_SPEED
        }
        playerSpeed += (targetSpeed - playerSpeed) * (dt * 6.5f).coerceAtMost(1f)
        playerDistance += playerSpeed * dt

        // Advance friendly AI opponents with subtle rubber-banding so races stay close and exciting
        for (opp in opponents) {
            val gapToPlayer = playerDistance - opp.distance
            val rubberBand = (gapToPlayer * 0.032f).coerceIn(-3.6f, 4.2f)
            val waveSpeed = opp.baseSpeed + rubberBand +
                sin((elapsedSeconds * 1.15f + opp.weavePhase).toDouble()).toFloat() * 1.8f
            opp.distance += waveSpeed.coerceAtLeast(28f) * dt

            val oldOppLane = opp.laneX
            opp.laneX = (opp.laneX + sin((elapsedSeconds * 0.92f + opp.weavePhase).toDouble()).toFloat() * 0.18f * dt)
                .coerceIn(-0.68f, 0.68f)
            val oppLatVel = (opp.laneX - oldOppLane) / dt
            opp.tilt += ((oppLatVel * 0.7f).coerceIn(-0.8f, 0.8f) - opp.tilt) * (dt * 8f).coerceAtMost(1f)

            if (opp.hitFlash > 0f) {
                opp.hitFlash = (opp.hitFlash - dt * 3f).coerceAtLeast(0f)
            }
        }

        // Gentle bumper nudge if player rubs alongside a rival (no harsh crashes)
        var bumpedRival = false
        if (!isAirborne && bumpCooldown <= 0f) {
            for (opp in opponents) {
                val dz = opp.distance - playerDistance
                val dx = playerLaneX - opp.laneX
                if (abs(dz) < 6.5f && abs(dx) < 0.24f) {
                    val pushDir = if (dx >= 0f) 1f else -1f
                    playerLaneX = (playerLaneX + pushDir * 0.12f).coerceIn(-MAX_LANE_X, MAX_LANE_X)
                    opp.laneX = (opp.laneX - pushDir * 0.10f).coerceIn(-0.68f, 0.68f)
                    opp.hitFlash = 1f
                    screenShake = 0.22f
                    bumpCooldown = 0.45f
                    bumpedRival = true
                    break
                }
            }
        }

        // Check collectibles, boost pads, ramps, and obstacles near the player
        var collectedBoost = false
        var collectedCoin = false
        var hitSpeedPad = false
        var startedJump = false
        var hitObstacle = false

        for (item in trackItems) {
            if (item.consumed) continue
            val dz = item.distance - playerDistance
            if (dz in -6f..9f && abs(item.laneX - playerLaneX) < 0.29f) {
                when (item.kind) {
                    TrackItemKind.BOOST_STAR -> {
                        item.consumed = true
                        boostTimer = 2.2f
                        slowTimer = 0f
                        boostsCollected++
                        collectedBoost = true
                    }
                    TrackItemKind.COIN -> {
                        item.consumed = true
                        coinsCollected++
                        boostTimer = maxOf(boostTimer, 0.45f)
                        collectedCoin = true
                    }
                    TrackItemKind.SPEED_PAD -> {
                        item.consumed = true
                        boostTimer = maxOf(boostTimer, 1.55f)
                        slowTimer = 0f
                        hitSpeedPad = true
                    }
                    TrackItemKind.JUMP_RAMP -> {
                        item.consumed = true
                        jumpTimer = JUMP_DURATION
                        slowTimer = 0f
                        boostTimer = maxOf(boostTimer, 0.85f)
                        startedJump = true
                    }
                    TrackItemKind.OBSTACLE -> {
                        // Jumping cleanly over a cone awards no slowdown!
                        if (!isAirborne) {
                            item.consumed = true
                            slowTimer = 0.60f
                            boostTimer = 0f
                            screenShake = 0.35f
                            hitObstacle = true
                        }
                    }
                }
            }
        }

        // Cheer milestones (only once per race)
        val currentRank = computeCurrentRank()
        val tookFirstPlace = currentRank == 1 && previousRank > 1 && !firstPlaceAnnounced && playerDistance > 90f
        if (tookFirstPlace) {
            firstPlaceAnnounced = true
        }
        previousRank = currentRank

        val progress = (playerDistance / trackLengthMeters).coerceIn(0f, 1f)
        val enteredFinalStretch = progress >= 0.75f && !finalStretchAnnounced
        if (enteredFinalStretch) {
            finalStretchAnnounced = true
        }

        var finishedRace = false
        if (playerDistance >= trackLengthMeters) {
            playerDistance = trackLengthMeters
            isFinished = true
            phase = RacePhase.FINISHED
            finishPosition = computeCurrentRank()
            finishedRace = true
        }

        return StepEvents(
            collectedBoost = collectedBoost,
            collectedCoin = collectedCoin,
            hitSpeedPad = hitSpeedPad,
            startedJump = startedJump,
            hitObstacle = hitObstacle,
            bumpedRival = bumpedRival,
            tookFirstPlace = tookFirstPlace,
            enteredFinalStretch = enteredFinalStretch,
            finishedRace = finishedRace,
        )
    }

    @Synchronized
    fun computeCurrentRank(): Int {
        val ahead = opponents.count { it.distance > playerDistance }
        return (ahead + 1).coerceIn(1, opponents.size + 1)
    }

    @Synchronized
    fun snapshot(): Snapshot = Snapshot(
        phase = phase,
        countdownNumber = when {
            phase != RacePhase.COUNTDOWN -> 0
            countdownRemaining > 1.85f -> 3
            countdownRemaining > 1.00f -> 2
            countdownRemaining > 0.18f -> 1
            else -> 0
        },
        positionRank = finishPosition ?: computeCurrentRank(),
        totalRacers = opponents.size + 1,
        progressFraction = (playerDistance / trackLengthMeters).coerceIn(0f, 1f),
        isBoosted = boostTimer > 0f,
        isAirborne = jumpTimer > 0f,
        speedKmh = (playerSpeed * 2.15f).toInt().coerceAtLeast(0),
        coinsCollected = coinsCollected,
        boostsCollected = boostsCollected,
        elapsedSeconds = elapsedSeconds.toInt().coerceAtLeast(1),
        isFinished = isFinished,
        finishPosition = finishPosition,
        rivalMarkers = opponents.map {
            RivalMarker(
                progress = (it.distance / trackLengthMeters).coerceIn(0f, 1f),
                colorIndex = it.colorIndex,
            )
        },
    )

    companion object {
        const val MAX_LANE_X = 0.80f
        const val BASE_SPEED = 44.0f
        const val BOOST_SPEED = 63.0f
        const val SLOW_SPEED = 27.0f
        const val COUNTDOWN_SECONDS = 2.65f
        const val JUMP_DURATION = 0.85f
    }
}
