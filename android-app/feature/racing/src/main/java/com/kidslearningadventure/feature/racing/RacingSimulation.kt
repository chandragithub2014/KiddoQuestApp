package com.kidslearningadventure.feature.racing

import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

enum class RacingMode(
    val levelNumber: Int,
    val title: String,
    val voiceIntro: String,
) {
    CAR(
        levelNumber = 5,
        title = "Car Racing",
        voiceIntro = "Steer left and right, collect golden stars, and finish in the top three!",
    ),
    BIKE(
        levelNumber = 9,
        title = "Bike Racing",
        voiceIntro = "Steer your bike around cones, grab speed stars, and finish in the top three!",
    ),
}

/**
 * Pure Kotlin racing simulation shared by Level 5 (Car Racing) and Level 9 (Bike Racing).
 * Coordinates: laneX in [-0.82f, 0.82f], trackDistance in [0f, trackLengthMeters].
 */
class RacingSimulation(
    val mode: RacingMode,
    val trackLengthMeters: Float = 1000f,
    private val random: Random = Random.Default,
) {
    data class OpponentRacer(
        val id: Int,
        var laneX: Float,
        var distance: Float,
        val baseSpeed: Float,
        val colorIndex: Int,
        val weavePhase: Float,
    )

    enum class TrackItemKind {
        OBSTACLE,
        BOOST_STAR,
    }

    data class TrackItem(
        val id: Int,
        val laneX: Float,
        val distance: Float,
        val kind: TrackItemKind,
        var consumed: Boolean = false,
    )

    data class StepEvents(
        val collectedBoost: Boolean = false,
        val hitObstacle: Boolean = false,
    )

    data class Snapshot(
        val positionRank: Int,
        val totalRacers: Int,
        val progressFraction: Float,
        val isBoosted: Boolean,
        val elapsedSeconds: Int,
        val isFinished: Boolean,
        val finishPosition: Int?,
    )

    val opponents = mutableListOf<OpponentRacer>()
    val trackItems = mutableListOf<TrackItem>()

    var playerLaneX: Float = 0f
        private set
    var playerDistance: Float = 0f
        private set
    var playerSpeed: Float = BASE_SPEED
        private set
    var elapsedSeconds: Float = 0f
        private set
    var isFinished: Boolean = false
        private set
    var finishPosition: Int? = null
        private set

    private var steerDirection: Int = 0 // -1 left, 0 straight, +1 right
    private var boostTimer: Float = 0f
    private var slowTimer: Float = 0f

    init {
        reset()
    }

    @Synchronized
    fun reset() {
        opponents.clear()
        trackItems.clear()
        playerLaneX = 0f
        playerDistance = 0f
        playerSpeed = BASE_SPEED
        elapsedSeconds = 0f
        isFinished = false
        finishPosition = null
        steerDirection = 0
        boostTimer = 0f
        slowTimer = 0f

        // 4 friendly AI opponents with balanced kid-achievable speeds
        val opponentConfigs = listOf(
            Triple(-0.55f, 18f, 38.5f),
            Triple(0.55f, 26f, 41.0f),
            Triple(-0.22f, 34f, 43.2f),
            Triple(0.24f, 42f, 46.2f),
        )
        opponentConfigs.forEachIndexed { idx, (lane, startDist, speed) ->
            opponents.add(
                OpponentRacer(
                    id = idx + 1,
                    laneX = lane,
                    distance = startDist,
                    baseSpeed = speed,
                    colorIndex = idx,
                    weavePhase = idx * 1.4f,
                ),
            )
        }

        // Populate friendly spaced obstacles and golden speed-boost stars along the track
        var dist = 95f
        var itemId = 1
        val lanes = listOf(-0.60f, 0f, 0.60f)
        while (dist < trackLengthMeters - 65f) {
            val isBoost = itemId % 2 == 1
            val lane = lanes[random.nextInt(lanes.size)]
            trackItems.add(
                TrackItem(
                    id = itemId++,
                    laneX = lane,
                    distance = dist,
                    kind = if (isBoost) TrackItemKind.BOOST_STAR else TrackItemKind.OBSTACLE,
                ),
            )
            dist += if (isBoost) 58f else 72f
        }
    }

    @Synchronized
    fun setSteerDirection(direction: Int) {
        steerDirection = direction.coerceIn(-1, 1)
    }

    @Synchronized
    fun setPlayerLaneFromNormalizedTouch(normalizedScreenX: Float) {
        if (isFinished) return
        val mapped = ((normalizedScreenX - 0.5f) * 2.1f).coerceIn(-MAX_LANE_X, MAX_LANE_X)
        playerLaneX = mapped
    }

    @Synchronized
    fun step(dtSeconds: Float): StepEvents {
        if (isFinished) return StepEvents()

        elapsedSeconds += dtSeconds

        // Steering
        if (steerDirection != 0) {
            playerLaneX = (playerLaneX + steerDirection * 1.55f * dtSeconds)
                .coerceIn(-MAX_LANE_X, MAX_LANE_X)
        }

        // Speed state (boost vs brief gentle slowdown vs cruise)
        if (boostTimer > 0f) {
            boostTimer = (boostTimer - dtSeconds).coerceAtLeast(0f)
        }
        if (slowTimer > 0f) {
            slowTimer = (slowTimer - dtSeconds).coerceAtLeast(0f)
        }

        val targetSpeed = when {
            slowTimer > 0f -> SLOW_SPEED
            boostTimer > 0f -> BOOST_SPEED
            else -> BASE_SPEED
        }
        playerSpeed += (targetSpeed - playerSpeed) * (dtSeconds * 6f).coerceAtMost(1f)
        playerDistance += playerSpeed * dtSeconds

        // Advance computer-controlled opponents
        for (opp in opponents) {
            val waveSpeed = opp.baseSpeed + sin((elapsedSeconds * 1.1f + opp.weavePhase).toDouble()).toFloat() * 1.8f
            opp.distance += waveSpeed * dtSeconds
            opp.laneX = (opp.laneX + sin((elapsedSeconds * 0.9f + opp.weavePhase).toDouble()).toFloat() * 0.16f * dtSeconds)
                .coerceIn(-0.68f, 0.68f)
        }

        // Check boost stars & obstacle cones near the player
        var collectedBoost = false
        var hitObstacle = false
        for (item in trackItems) {
            if (item.consumed) continue
            val dz = item.distance - playerDistance
            if (dz in -6f..8f && abs(item.laneX - playerLaneX) < 0.28f) {
                item.consumed = true
                when (item.kind) {
                    TrackItemKind.BOOST_STAR -> {
                        boostTimer = 2.1f
                        slowTimer = 0f
                        collectedBoost = true
                    }
                    TrackItemKind.OBSTACLE -> {
                        slowTimer = 0.65f
                        boostTimer = 0f
                        hitObstacle = true
                    }
                }
            }
        }

        if (playerDistance >= trackLengthMeters) {
            playerDistance = trackLengthMeters
            isFinished = true
            finishPosition = computeCurrentRank()
        }

        return StepEvents(
            collectedBoost = collectedBoost,
            hitObstacle = hitObstacle,
        )
    }

    @Synchronized
    fun computeCurrentRank(): Int {
        val ahead = opponents.count { it.distance > playerDistance }
        return (ahead + 1).coerceIn(1, opponents.size + 1)
    }

    @Synchronized
    fun snapshot(): Snapshot = Snapshot(
        positionRank = finishPosition ?: computeCurrentRank(),
        totalRacers = opponents.size + 1,
        progressFraction = (playerDistance / trackLengthMeters).coerceIn(0f, 1f),
        isBoosted = boostTimer > 0f,
        elapsedSeconds = elapsedSeconds.toInt().coerceAtLeast(1),
        isFinished = isFinished,
        finishPosition = finishPosition,
    )

    companion object {
        const val MAX_LANE_X = 0.80f
        const val BASE_SPEED = 44.0f
        const val BOOST_SPEED = 62.0f
        const val SLOW_SPEED = 26.0f
    }
}
