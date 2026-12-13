package com.kidslearningadventure.feature.coloring

import android.content.Context
import android.graphics.Canvas
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import kotlin.math.hypot

/**
 * Dedicated custom Android drawing component for responsive, lag-free finger painting
 * and accurate region paint-bucket fills. Prevents parent scroll interception during strokes.
 */
class ColoringCanvasView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {

    var scene: ColoringScene = ColoringSceneCatalog.allScenes.first()
        set(value) {
            if (field.id != value.id) {
                activeStroke = null
            }
            field = value
            invalidate()
        }

    var actions: List<ColoringAction> = emptyList()
        set(value) {
            field = value
            invalidate()
        }

    var selectedTool: PaintingTool = PaintingTool.FILL
    var selectedColor: ColoringColor = ColoringColor.RED
    var selectedBrushSize: BrushSize = BrushSize.MEDIUM
    var isReferencePreview: Boolean = false
        set(value) {
            field = value
            invalidate()
        }

    var highlightedRegionId: String? = null
        set(value) {
            if (field != value) {
                field = value
                invalidate()
            }
        }

    var isInteractionEnabled: Boolean = true
    var onActionCommitted: ((ColoringAction) -> Unit)? = null

    private var activeStroke: ColoringAction.BrushStroke? = null
    private var activePoints: MutableList<NormalizedPoint> = mutableListOf()
    private var downNormX: Float = 0f
    private var downNormY: Float = 0f
    private var totalDragDist: Float = 0f

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        ColoringSceneRenderer.drawScene(
            canvas = canvas,
            width = width.toFloat(),
            height = height.toFloat(),
            scene = scene,
            actions = actions,
            activeStroke = activeStroke,
            highlightedRegionId = highlightedRegionId,
            renderAsReferenceGuide = isReferencePreview,
        )
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (!isInteractionEnabled || isReferencePreview || width <= 0 || height <= 0) {
            return false
        }

        val nx = (event.x / width.toFloat()).coerceIn(0f, 1f)
        val ny = (event.y / height.toFloat()).coerceIn(0f, 1f)

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                parent?.requestDisallowInterceptTouchEvent(true)
                downNormX = nx
                downNormY = ny
                totalDragDist = 0f

                val hitRegion = ColoringEngine.hitTestRegion(scene, nx, ny) ?: return true

                when (selectedTool) {
                    PaintingTool.FILL -> {
                        onActionCommitted?.invoke(
                            ColoringAction.FillRegion(
                                regionId = hitRegion.id,
                                color = selectedColor,
                            ),
                        )
                    }
                    PaintingTool.BRUSH, PaintingTool.ERASER -> {
                        activePoints = mutableListOf(NormalizedPoint(nx, ny))
                        activeStroke = ColoringAction.BrushStroke(
                            regionId = hitRegion.id,
                            color = if (selectedTool == PaintingTool.ERASER) null else selectedColor,
                            brushSize = selectedBrushSize,
                            points = activePoints.toList(),
                        )
                        invalidate()
                    }
                }
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                val stroke = activeStroke ?: return true
                val last = activePoints.lastOrNull()
                val step = if (last == null) 1f else hypot(nx - last.x, ny - last.y)
                if (step >= 0.008f) {
                    totalDragDist += step
                    activePoints.add(NormalizedPoint(nx, ny))
                    activeStroke = stroke.copy(points = activePoints.toList())
                    invalidate()
                }
                return true
            }

            MotionEvent.ACTION_UP -> {
                parent?.requestDisallowInterceptTouchEvent(false)
                val stroke = activeStroke
                activeStroke = null
                if (stroke != null) {
                    if (selectedTool == PaintingTool.ERASER && totalDragDist < 0.018f) {
                        // Quick eraser tap clears the tapped region cleanly
                        onActionCommitted?.invoke(ColoringAction.ClearRegion(stroke.regionId))
                    } else {
                        onActionCommitted?.invoke(stroke)
                    }
                    invalidate()
                }
                performClick()
                return true
            }

            MotionEvent.ACTION_CANCEL -> {
                parent?.requestDisallowInterceptTouchEvent(false)
                activeStroke = null
                activePoints.clear()
                invalidate()
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }
}
