package com.kidslearningadventure.feature.coloring

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/**
 * Pure Kotlin, reusable painting geometry, hit-testing, validation, and state serialization engine.
 * Designed for 100% offline use, fast coverage validation, and deterministic JUnit testing.
 */
object ColoringEngine {

    private const val SAMPLE_GRID_SIZE = 14
    const val REQUIRED_COVERAGE_THRESHOLD = 0.62f
    private const val MAX_WRONG_COLOR_TOLERANCE = 0.20f

    /**
     * Identifies the topmost paintable region containing normalized point (x, y),
     * respecting zOrder so overlapping elements (e.g. door over wall) resolve accurately.
     */
    fun hitTestRegion(
        scene: ColoringScene,
        x: Float,
        y: Float,
    ): PaintableRegion? = scene.regions
        .sortedByDescending { it.zOrder }
        .firstOrNull { region -> containsPoint(region.shape, x, y) }

    fun containsPoint(shape: RegionShape, x: Float, y: Float): Boolean = when (shape) {
        is RegionShape.Rect -> x in shape.left..shape.right && y in shape.top..shape.bottom
        is RegionShape.Oval -> {
            val rx = (shape.right - shape.left) * 0.5f
            val ry = (shape.bottom - shape.top) * 0.5f
            if (rx <= 0f || ry <= 0f) {
                false
            } else {
                val cx = (shape.left + shape.right) * 0.5f
                val cy = (shape.top + shape.bottom) * 0.5f
                val dx = (x - cx) / rx
                val dy = (y - cy) / ry
                (dx * dx + dy * dy) <= 1.0f
            }
        }
        is RegionShape.Polygon -> pointInPolygon(shape.points, x, y)
        is RegionShape.Compound -> shape.shapes.any { containsPoint(it, x, y) }
    }

    /**
     * Evaluates every paintable region in the scene against the current action stack.
     */
    fun evaluateScene(
        scene: ColoringScene,
        actions: List<ColoringAction>,
    ): Map<String, RegionValidationResult> {
        val actionsByRegion = actions.groupBy { it.regionId }
        return scene.regions.associate { region ->
            region.id to evaluateRegion(region, actionsByRegion[region.id].orEmpty())
        }
    }

    fun evaluateRegion(
        region: PaintableRegion,
        regionActions: List<ColoringAction>,
    ): RegionValidationResult {
        if (regionActions.isEmpty()) {
            return RegionValidationResult(
                regionId = region.id,
                status = RegionValidationStatus.UNPAINTED,
                expectedCoverage = 0f,
                wrongColorCoverage = 0f,
            )
        }

        // Fast path: if the most recent action is a fill or clear with no subsequent strokes
        val lastAction = regionActions.last()
        if (lastAction is ColoringAction.ClearRegion) {
            return RegionValidationResult(
                regionId = region.id,
                status = RegionValidationStatus.UNPAINTED,
                expectedCoverage = 0f,
                wrongColorCoverage = 0f,
            )
        }
        if (lastAction is ColoringAction.FillRegion) {
            val isCorrect = lastAction.color == region.expectedColor
            return RegionValidationResult(
                regionId = region.id,
                status = if (isCorrect) RegionValidationStatus.COMPLETED else RegionValidationStatus.WRONG_COLOR,
                expectedCoverage = if (isCorrect) 1f else 0f,
                wrongColorCoverage = if (isCorrect) 0f else 1f,
            )
        }

        val bounds = boundingBox(region.shape)
        val width = (bounds.right - bounds.left).coerceAtLeast(0.001f)
        val height = (bounds.bottom - bounds.top).coerceAtLeast(0.001f)

        var totalInside = 0
        var expectedCount = 0
        var wrongCount = 0

        for (gx in 0 until SAMPLE_GRID_SIZE) {
            val px = bounds.left + ((gx + 0.5f) / SAMPLE_GRID_SIZE) * width
            for (gy in 0 until SAMPLE_GRID_SIZE) {
                val py = bounds.top + ((gy + 0.5f) / SAMPLE_GRID_SIZE) * height
                if (!containsPoint(region.shape, px, py)) continue
                totalInside++

                var pixelColor: ColoringColor? = null
                for (action in regionActions) {
                    when (action) {
                        is ColoringAction.ClearRegion -> pixelColor = null
                        is ColoringAction.FillRegion -> pixelColor = action.color
                        is ColoringAction.BrushStroke -> {
                            val hitRadius = action.brushSize.normalizedRadius * 1.15f
                            if (isPointNearPolyline(px, py, action.points, hitRadius)) {
                                pixelColor = action.color
                            }
                        }
                    }
                }

                when {
                    pixelColor == null -> Unit
                    pixelColor == region.expectedColor -> expectedCount++
                    else -> wrongCount++
                }
            }
        }

        if (totalInside == 0) {
            return RegionValidationResult(region.id, RegionValidationStatus.UNPAINTED, 0f, 0f)
        }

        val expectedCov = expectedCount.toFloat() / totalInside.toFloat()
        val wrongCov = wrongCount.toFloat() / totalInside.toFloat()

        val status = when {
            expectedCov >= REQUIRED_COVERAGE_THRESHOLD && wrongCov <= MAX_WRONG_COLOR_TOLERANCE ->
                RegionValidationStatus.COMPLETED
            wrongCov >= 0.16f -> RegionValidationStatus.WRONG_COLOR
            expectedCov > 0.02f -> RegionValidationStatus.IN_PROGRESS
            else -> RegionValidationStatus.UNPAINTED
        }

        return RegionValidationResult(
            regionId = region.id,
            status = status,
            expectedCoverage = expectedCov,
            wrongColorCoverage = wrongCov,
        )
    }

    fun isSceneComplete(
        scene: ColoringScene,
        validationResults: Map<String, RegionValidationResult>,
    ): Boolean = scene.regions.isNotEmpty() && scene.regions.all { region ->
        validationResults[region.id]?.status == RegionValidationStatus.COMPLETED
    }

    private data class Bounds(
        val left: Float,
        val top: Float,
        val right: Float,
        val bottom: Float,
    )

    private fun boundingBox(shape: RegionShape): Bounds = when (shape) {
        is RegionShape.Rect -> Bounds(shape.left, shape.top, shape.right, shape.bottom)
        is RegionShape.Oval -> Bounds(shape.left, shape.top, shape.right, shape.bottom)
        is RegionShape.Polygon -> {
            if (shape.points.isEmpty()) {
                Bounds(0f, 0f, 0f, 0f)
            } else {
                Bounds(
                    left = shape.points.minOf { it.x },
                    top = shape.points.minOf { it.y },
                    right = shape.points.maxOf { it.x },
                    bottom = shape.points.maxOf { it.y },
                )
            }
        }
        is RegionShape.Compound -> {
            val childBounds = shape.shapes.map { boundingBox(it) }
            if (childBounds.isEmpty()) {
                Bounds(0f, 0f, 0f, 0f)
            } else {
                Bounds(
                    left = childBounds.minOf { it.left },
                    top = childBounds.minOf { it.top },
                    right = childBounds.maxOf { it.right },
                    bottom = childBounds.maxOf { it.bottom },
                )
            }
        }
    }

    private fun pointInPolygon(points: List<NormalizedPoint>, x: Float, y: Float): Boolean {
        if (points.size < 3) return false
        var inside = false
        var j = points.lastIndex
        for (i in points.indices) {
            val xi = points[i].x
            val yi = points[i].y
            val xj = points[j].x
            val yj = points[j].y
            val intersects = ((yi > y) != (yj > y)) &&
                (x < (xj - xi) * (y - yi) / ((yj - yi).takeIf { abs(it) > 1e-6f } ?: 1e-6f) + xi)
            if (intersects) inside = !inside
            j = i
        }
        return inside
    }

    private fun isPointNearPolyline(
        px: Float,
        py: Float,
        points: List<NormalizedPoint>,
        radius: Float,
    ): Boolean {
        if (points.isEmpty()) return false
        if (points.size == 1) {
            return hypot(px - points[0].x, py - points[0].y) <= radius
        }
        for (i in 0 until points.lastIndex) {
            if (distanceToSegment(px, py, points[i], points[i + 1]) <= radius) {
                return true
            }
        }
        return false
    }

    private fun distanceToSegment(
        px: Float,
        py: Float,
        a: NormalizedPoint,
        b: NormalizedPoint,
    ): Float {
        val dx = b.x - a.x
        val dy = b.y - a.y
        val lenSq = dx * dx + dy * dy
        if (lenSq <= 1e-7f) return hypot(px - a.x, py - a.y)
        val t = (((px - a.x) * dx + (py - a.y) * dy) / lenSq).coerceIn(0f, 1f)
        val projX = a.x + t * dx
        val projY = a.y + t * dy
        return hypot(px - projX, py - projY)
    }
}

/**
 * Compact, dependency-free serializer for persisting coloring action history in Room so
 * partially painted artworks restore seamlessly across app restarts.
 */
object ColoringStateSerializer {

    fun encode(actions: List<ColoringAction>): String = buildString {
        actions.forEachIndexed { index, action ->
            if (index > 0) append('\n')
            when (action) {
                is ColoringAction.FillRegion -> {
                    append("F|").append(action.regionId).append('|').append(action.color.name)
                }
                is ColoringAction.ClearRegion -> {
                    append("C|").append(action.regionId)
                }
                is ColoringAction.BrushStroke -> {
                    append("B|")
                        .append(action.regionId)
                        .append('|')
                        .append(action.color?.name ?: "ERASE")
                        .append('|')
                        .append(action.brushSize.name)
                        .append('|')
                    action.points.forEachIndexed { pIdx, pt ->
                        if (pIdx > 0) append(';')
                        append(formatCoord(pt.x)).append(',').append(formatCoord(pt.y))
                    }
                }
            }
        }
    }

    fun decode(raw: String): List<ColoringAction> {
        if (raw.isBlank()) return emptyList()
        return raw.lineSequence().mapNotNull { line ->
            val parts = line.split('|')
            if (parts.size < 2) return@mapNotNull null
            when (parts[0]) {
                "F" -> {
                    if (parts.size < 3) return@mapNotNull null
                    val color = runCatching { ColoringColor.valueOf(parts[2]) }.getOrNull()
                        ?: return@mapNotNull null
                    ColoringAction.FillRegion(regionId = parts[1], color = color)
                }
                "C" -> ColoringAction.ClearRegion(regionId = parts[1])
                "B" -> {
                    if (parts.size < 5) return@mapNotNull null
                    val color = if (parts[2] == "ERASE") {
                        null
                    } else {
                        runCatching { ColoringColor.valueOf(parts[2]) }.getOrNull() ?: return@mapNotNull null
                    }
                    val size = runCatching { BrushSize.valueOf(parts[3]) }.getOrDefault(BrushSize.MEDIUM)
                    val pts = parts[4].split(';').mapNotNull { pair ->
                        val coords = pair.split(',')
                        if (coords.size != 2) return@mapNotNull null
                        val x = coords[0].toFloatOrNull() ?: return@mapNotNull null
                        val y = coords[1].toFloatOrNull() ?: return@mapNotNull null
                        NormalizedPoint(max(0f, min(1f, x)), max(0f, min(1f, y)))
                    }
                    if (pts.isEmpty()) return@mapNotNull null
                    ColoringAction.BrushStroke(
                        regionId = parts[1],
                        color = color,
                        brushSize = size,
                        points = pts,
                    )
                }
                else -> null
            }
        }.toList()
    }

    private fun formatCoord(v: Float): String {
        val scaled = (v.coerceIn(0f, 1f) * 1000f).toInt()
        return (scaled / 1000f).toString()
    }
}
