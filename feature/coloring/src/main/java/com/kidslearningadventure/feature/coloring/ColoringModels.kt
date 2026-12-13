package com.kidslearningadventure.feature.coloring

/**
 * Bright, child-friendly, easily distinguishable painting palette.
 */
enum class ColoringColor(
    val displayName: String,
    val argb: Int,
) {
    RED("Red", 0xFFE53935.toInt()),
    BLUE("Blue", 0xFF1E88E5.toInt()),
    GREEN("Green", 0xFF43A047.toInt()),
    YELLOW("Yellow", 0xFFFDD835.toInt()),
    ORANGE("Orange", 0xFFFB8C00.toInt()),
    PURPLE("Purple", 0xFF8E24AA.toInt()),
    PINK("Pink", 0xFFEC407A.toInt()),
    BROWN("Brown", 0xFF795548.toInt()),
    BLACK("Black", 0xFF212121.toInt()),
    WHITE("White", 0xFFFFFFFF.toInt()),
}

enum class PaintingTool {
    FILL,
    BRUSH,
    ERASER,
}

enum class BrushSize(
    val label: String,
    val normalizedRadius: Float,
) {
    SMALL("Small", 0.024f),
    MEDIUM("Medium", 0.044f),
    LARGE("Large", 0.068f),
}

data class NormalizedPoint(
    val x: Float,
    val y: Float,
)

/**
 * Resolution-independent geometric region definitions in normalized [0f..1f] coordinates.
 */
sealed interface RegionShape {
    data class Rect(
        val left: Float,
        val top: Float,
        val right: Float,
        val bottom: Float,
        val cornerRadius: Float = 0f,
    ) : RegionShape

    data class Oval(
        val left: Float,
        val top: Float,
        val right: Float,
        val bottom: Float,
    ) : RegionShape

    data class Polygon(
        val points: List<NormalizedPoint>,
    ) : RegionShape

    data class Compound(
        val shapes: List<RegionShape>,
    ) : RegionShape
}

/**
 * Decorative line details drawn crisply on top of the outline layer (non-paintable accents
 * such as window crossbars, sun rays, door knobs, or wheel hubcaps).
 */
sealed interface DecorativeOutline {
    data class Line(
        val x1: Float,
        val y1: Float,
        val x2: Float,
        val y2: Float,
    ) : DecorativeOutline

    data class RectOutline(
        val left: Float,
        val top: Float,
        val right: Float,
        val bottom: Float,
        val cornerRadius: Float = 0f,
        val fillArgb: Int? = null,
    ) : DecorativeOutline

    data class CircleOutline(
        val cx: Float,
        val cy: Float,
        val radius: Float,
        val fillArgb: Int? = null,
    ) : DecorativeOutline
}

data class PaintableRegion(
    val id: String,
    val displayName: String,
    val expectedColor: ColoringColor,
    val instructionText: String,
    val shape: RegionShape,
    val zOrder: Int,
)

data class ColoringScene(
    val id: String,
    val title: String,
    val difficultyLabel: String,
    val regions: List<PaintableRegion>,
    val decorativeOutlines: List<DecorativeOutline> = emptyList(),
)

sealed interface ColoringAction {
    val regionId: String

    data class FillRegion(
        override val regionId: String,
        val color: ColoringColor,
    ) : ColoringAction

    data class BrushStroke(
        override val regionId: String,
        val color: ColoringColor?, // null represents the eraser
        val brushSize: BrushSize,
        val points: List<NormalizedPoint>,
    ) : ColoringAction

    data class ClearRegion(
        override val regionId: String,
    ) : ColoringAction
}

enum class RegionValidationStatus {
    UNPAINTED,
    IN_PROGRESS,
    WRONG_COLOR,
    COMPLETED,
}

data class RegionValidationResult(
    val regionId: String,
    val status: RegionValidationStatus,
    val expectedCoverage: Float,
    val wrongColorCoverage: Float,
)
