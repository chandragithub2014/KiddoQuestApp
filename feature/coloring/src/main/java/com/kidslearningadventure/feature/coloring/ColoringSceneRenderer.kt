package com.kidslearningadventure.feature.coloring

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF

/**
 * Shared native Android Canvas renderer that maintains strict separation between:
 *  1) Paper background
 *  2) Region fills & clipped finger brush strokes (per-region clipping prevents bleed)
 *  3) Subtle guided highlight hint for the active instruction
 *  4) Crisp black-and-white original outlines & decorative linework on top
 *
 * Reused by ColoringCanvasView (interactive), ReferencePreviewView (colored guide),
 * and ColoringArtworkExporter (local PNG persistence).
 */
object ColoringSceneRenderer {

    private val paperPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.FILL
    }

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private val outlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF1F2A38.toInt()
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private val decorativeFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val highlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFFB300.toInt()
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    fun buildRegionPath(
        shape: RegionShape,
        width: Float,
        height: Float,
    ): Path {
        val path = Path()
        appendShapeToPath(path, shape, width, height)
        return path
    }

    private fun appendShapeToPath(
        path: Path,
        shape: RegionShape,
        width: Float,
        height: Float,
    ) {
        when (shape) {
            is RegionShape.Rect -> {
                val rect = RectF(
                    shape.left * width,
                    shape.top * height,
                    shape.right * width,
                    shape.bottom * height,
                )
                val radius = shape.cornerRadius * minOf(width, height)
                path.addRoundRect(rect, radius, radius, Path.Direction.CW)
            }
            is RegionShape.Oval -> {
                val rect = RectF(
                    shape.left * width,
                    shape.top * height,
                    shape.right * width,
                    shape.bottom * height,
                )
                path.addOval(rect, Path.Direction.CW)
            }
            is RegionShape.Polygon -> {
                if (shape.points.size >= 3) {
                    val first = shape.points.first()
                    path.moveTo(first.x * width, first.y * height)
                    for (i in 1 until shape.points.size) {
                        val pt = shape.points[i]
                        path.lineTo(pt.x * width, pt.y * height)
                    }
                    path.close()
                }
            }
            is RegionShape.Compound -> {
                shape.shapes.forEach { child ->
                    appendShapeToPath(path, child, width, height)
                }
            }
        }
    }

    fun drawScene(
        canvas: Canvas,
        width: Float,
        height: Float,
        scene: ColoringScene,
        actions: List<ColoringAction>,
        activeStroke: ColoringAction.BrushStroke? = null,
        highlightedRegionId: String? = null,
        renderAsReferenceGuide: Boolean = false,
    ) {
        if (width <= 1f || height <= 1f) return

        // Layer 1: Crisp paper background
        canvas.drawRect(0f, 0f, width, height, paperPaint)

        val orderedRegions = scene.regions.sortedBy { it.zOrder }
        val regionPaths = orderedRegions.associate { region ->
            region.id to buildRegionPath(region.shape, width, height)
        }
        val actionsByRegion = if (renderAsReferenceGuide) {
            emptyMap()
        } else {
            actions.groupBy { it.regionId }
        }

        // Layer 2: Per-region fills and strictly clipped finger brush strokes
        val minDim = minOf(width, height)
        for (region in orderedRegions) {
            val clipPath = regionPaths.getValue(region.id)

            // Base white fill inside region so higher zOrder regions cleanly cover lower ones
            fillPaint.color = Color.WHITE
            canvas.drawPath(clipPath, fillPaint)

            if (renderAsReferenceGuide) {
                fillPaint.color = region.expectedColor.argb
                canvas.drawPath(clipPath, fillPaint)
            } else {
                canvas.save()
                canvas.clipPath(clipPath)

                val regionActions = actionsByRegion[region.id].orEmpty()
                for (action in regionActions) {
                    drawActionInsideClip(canvas, action, clipPath, width, height, minDim)
                }
                if (activeStroke != null && activeStroke.regionId == region.id) {
                    drawActionInsideClip(canvas, activeStroke, clipPath, width, height, minDim)
                }

                canvas.restore()
            }
        }

        // Layer 3: Subtle guided highlight halo on the current target area
        if (!renderAsReferenceGuide && highlightedRegionId != null) {
            regionPaths[highlightedRegionId]?.let { targetPath ->
                highlightPaint.strokeWidth = (minDim * 0.015f).coerceIn(5f, 12f)
                highlightPaint.pathEffect = DashPathEffect(floatArrayOf(18f, 12f), 0f)
                canvas.drawPath(targetPath, highlightPaint)
                highlightPaint.pathEffect = null
            }
        }

        // Layer 4: Crisp original black-and-white outlines & decorative linework (always on top)
        val outlineWidth = (minDim * 0.010f).coerceIn(4f, 9f)
        outlinePaint.strokeWidth = outlineWidth

        for (region in orderedRegions) {
            canvas.drawPath(regionPaths.getValue(region.id), outlinePaint)
        }

        val detailOutlineWidth = (outlineWidth * 0.78f).coerceAtLeast(3f)
        outlinePaint.strokeWidth = detailOutlineWidth
        for (detail in scene.decorativeOutlines) {
            when (detail) {
                is DecorativeOutline.Line -> {
                    canvas.drawLine(
                        detail.x1 * width,
                        detail.y1 * height,
                        detail.x2 * width,
                        detail.y2 * height,
                        outlinePaint,
                    )
                }
                is DecorativeOutline.RectOutline -> {
                    val rect = RectF(
                        detail.left * width,
                        detail.top * height,
                        detail.right * width,
                        detail.bottom * height,
                    )
                    val radius = detail.cornerRadius * minDim
                    detail.fillArgb?.let { fillArgb ->
                        decorativeFillPaint.color = fillArgb
                        canvas.drawRoundRect(rect, radius, radius, decorativeFillPaint)
                    }
                    canvas.drawRoundRect(rect, radius, radius, outlinePaint)
                }
                is DecorativeOutline.CircleOutline -> {
                    val cx = detail.cx * width
                    val cy = detail.cy * height
                    val r = detail.radius * minDim
                    detail.fillArgb?.let { fillArgb ->
                        decorativeFillPaint.color = fillArgb
                        canvas.drawCircle(cx, cy, r, decorativeFillPaint)
                    }
                    canvas.drawCircle(cx, cy, r, outlinePaint)
                }
            }
        }
    }

    private fun drawActionInsideClip(
        canvas: Canvas,
        action: ColoringAction,
        clipPath: Path,
        width: Float,
        height: Float,
        minDim: Float,
    ) {
        when (action) {
            is ColoringAction.ClearRegion -> {
                fillPaint.color = Color.WHITE
                canvas.drawPath(clipPath, fillPaint)
            }
            is ColoringAction.FillRegion -> {
                fillPaint.color = action.color.argb
                canvas.drawPath(clipPath, fillPaint)
            }
            is ColoringAction.BrushStroke -> {
                if (action.points.isEmpty()) return
                val paintColor = action.color?.argb ?: Color.WHITE
                val radiusPx = action.brushSize.normalizedRadius * minDim
                if (action.points.size == 1) {
                    fillPaint.color = paintColor
                    canvas.drawCircle(
                        action.points[0].x * width,
                        action.points[0].y * height,
                        radiusPx,
                        fillPaint,
                    )
                } else {
                    strokePaint.color = paintColor
                    strokePaint.strokeWidth = radiusPx * 2f
                    val strokePath = Path()
                    val first = action.points.first()
                    strokePath.moveTo(first.x * width, first.y * height)
                    for (i in 1 until action.points.size) {
                        val prev = action.points[i - 1]
                        val curr = action.points[i]
                        val midX = ((prev.x + curr.x) * 0.5f) * width
                        val midY = ((prev.y + curr.y) * 0.5f) * height
                        strokePath.quadTo(prev.x * width, prev.y * height, midX, midY)
                    }
                    val last = action.points.last()
                    strokePath.lineTo(last.x * width, last.y * height)
                    canvas.drawPath(strokePath, strokePaint)
                }
            }
        }
    }
}
