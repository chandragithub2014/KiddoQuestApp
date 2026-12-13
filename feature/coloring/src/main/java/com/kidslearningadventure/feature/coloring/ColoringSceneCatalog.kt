package com.kidslearningadventure.feature.coloring

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Local offline catalog of child-friendly guided coloring scenes, progressing from simple
 * 5-region illustrations to richer 7-region scenes covering houses, flowers, fruits,
 * animals, vehicles, and nature.
 */
object ColoringSceneCatalog {

    val allScenes: List<ColoringScene> = listOf(
        createSunnyHouseScene(),
        createHappyFlowerScene(),
        createFruitBasketScene(),
        createGardenButterflyScene(),
        createCityCarScene(),
        createOceanSailboatScene(),
    )

    fun sceneById(sceneId: String): ColoringScene =
        allScenes.firstOrNull { it.id == sceneId } ?: allScenes.first()

    /**
     * Picks the next uncompleted scene (or rotates cleanly through completed scenes)
     * so repeated plays don't immediately repeat the same illustration.
     */
    fun pickNextScene(
        completedSceneIds: Set<String>,
        lastPlayedSceneId: String? = null,
    ): ColoringScene {
        val uncompleted = allScenes.firstOrNull { it.id !in completedSceneIds && it.id != lastPlayedSceneId }
            ?: allScenes.firstOrNull { it.id !in completedSceneIds }
        if (uncompleted != null) return uncompleted

        val lastIdx = allScenes.indexOfFirst { it.id == lastPlayedSceneId }
        return if (lastIdx >= 0) {
            allScenes[(lastIdx + 1) % allScenes.size]
        } else {
            allScenes.first()
        }
    }

    /**
     * Scene 1 — Sunny House (6 paintable regions matching the core guided painting example).
     */
    private fun createSunnyHouseScene(): ColoringScene {
        val sunCx = 0.81f
        val sunCy = 0.17f
        val sunR = 0.095f
        val sunRays = (0 until 8).map { i ->
            val angle = i * (PI / 4.0)
            DecorativeOutline.Line(
                x1 = sunCx + (cos(angle) * (sunR + 0.02f)).toFloat(),
                y1 = sunCy + (sin(angle) * (sunR + 0.02f)).toFloat(),
                x2 = sunCx + (cos(angle) * (sunR + 0.055f)).toFloat(),
                y2 = sunCy + (sin(angle) * (sunR + 0.055f)).toFloat(),
            )
        }

        return ColoringScene(
            id = "sunny_house",
            title = "Sunny House",
            difficultyLabel = "Guided • 6 Areas",
            regions = listOf(
                PaintableRegion(
                    id = "roof",
                    displayName = "roof",
                    expectedColor = ColoringColor.RED,
                    instructionText = "Color the roof RED.",
                    shape = RegionShape.Polygon(
                        listOf(
                            NormalizedPoint(0.11f, 0.44f),
                            NormalizedPoint(0.36f, 0.20f),
                            NormalizedPoint(0.61f, 0.44f),
                        ),
                    ),
                    zOrder = 3,
                ),
                PaintableRegion(
                    id = "house_walls",
                    displayName = "house walls",
                    expectedColor = ColoringColor.YELLOW,
                    instructionText = "Color the house walls YELLOW.",
                    shape = RegionShape.Rect(0.16f, 0.44f, 0.56f, 0.77f, cornerRadius = 0.01f),
                    zOrder = 2,
                ),
                PaintableRegion(
                    id = "door",
                    displayName = "door",
                    expectedColor = ColoringColor.BROWN,
                    instructionText = "Color the door BROWN.",
                    shape = RegionShape.Rect(0.30f, 0.57f, 0.42f, 0.77f, cornerRadius = 0.015f),
                    zOrder = 4,
                ),
                PaintableRegion(
                    id = "tree_leaves",
                    displayName = "tree leaves",
                    expectedColor = ColoringColor.GREEN,
                    instructionText = "Color the tree leaves GREEN.",
                    shape = RegionShape.Compound(
                        listOf(
                            RegionShape.Oval(0.64f, 0.34f, 0.84f, 0.54f),
                            RegionShape.Oval(0.73f, 0.38f, 0.93f, 0.58f),
                            RegionShape.Oval(0.68f, 0.27f, 0.89f, 0.48f),
                        ),
                    ),
                    zOrder = 3,
                ),
                PaintableRegion(
                    id = "sun",
                    displayName = "sun",
                    expectedColor = ColoringColor.YELLOW,
                    instructionText = "Color the sun YELLOW.",
                    shape = RegionShape.Oval(sunCx - sunR, sunCy - sunR, sunCx + sunR, sunCy + sunR),
                    zOrder = 3,
                ),
                PaintableRegion(
                    id = "grass",
                    displayName = "grass",
                    expectedColor = ColoringColor.GREEN,
                    instructionText = "Color the grass GREEN.",
                    shape = RegionShape.Rect(0.03f, 0.77f, 0.97f, 0.95f, cornerRadius = 0.03f),
                    zOrder = 1,
                ),
            ),
            decorativeOutlines = sunRays + listOf(
                // Tree trunk
                DecorativeOutline.RectOutline(0.75f, 0.54f, 0.82f, 0.77f, cornerRadius = 0.01f, fillArgb = 0xFFD7CCC8.toInt()),
                // Left window
                DecorativeOutline.RectOutline(0.19f, 0.49f, 0.27f, 0.58f, cornerRadius = 0.01f, fillArgb = 0xFFE3F2FD.toInt()),
                DecorativeOutline.Line(0.23f, 0.49f, 0.23f, 0.58f),
                DecorativeOutline.Line(0.19f, 0.535f, 0.27f, 0.535f),
                // Right window
                DecorativeOutline.RectOutline(0.45f, 0.49f, 0.53f, 0.58f, cornerRadius = 0.01f, fillArgb = 0xFFE3F2FD.toInt()),
                DecorativeOutline.Line(0.49f, 0.49f, 0.49f, 0.58f),
                DecorativeOutline.Line(0.45f, 0.535f, 0.53f, 0.535f),
                // Doorknob
                DecorativeOutline.CircleOutline(0.395f, 0.675f, 0.011f, fillArgb = 0xFFFFCA28.toInt()),
            ),
        )
    }

    /**
     * Scene 2 — Happy Flower (5 simple regions).
     */
    private fun createHappyFlowerScene(): ColoringScene {
        val cx = 0.50f
        val cy = 0.34f
        val petals = (0 until 6).map { i ->
            val angle = i * (PI / 3.0)
            val px = cx + (cos(angle) * 0.145f).toFloat()
            val py = cy + (sin(angle) * 0.145f).toFloat()
            RegionShape.Oval(px - 0.085f, py - 0.085f, px + 0.085f, py + 0.085f)
        }

        return ColoringScene(
            id = "happy_flower",
            title = "Happy Flower",
            difficultyLabel = "Simple • 5 Areas",
            regions = listOf(
                PaintableRegion(
                    id = "petals",
                    displayName = "flower petals",
                    expectedColor = ColoringColor.PINK,
                    instructionText = "Color the flower petals PINK.",
                    shape = RegionShape.Compound(petals),
                    zOrder = 2,
                ),
                PaintableRegion(
                    id = "center",
                    displayName = "flower center",
                    expectedColor = ColoringColor.YELLOW,
                    instructionText = "Color the flower center YELLOW.",
                    shape = RegionShape.Oval(cx - 0.095f, cy - 0.095f, cx + 0.095f, cy + 0.095f),
                    zOrder = 4,
                ),
                PaintableRegion(
                    id = "stem",
                    displayName = "stem",
                    expectedColor = ColoringColor.GREEN,
                    instructionText = "Color the stem GREEN.",
                    shape = RegionShape.Rect(0.465f, 0.47f, 0.535f, 0.72f, cornerRadius = 0.01f),
                    zOrder = 1,
                ),
                PaintableRegion(
                    id = "leaves",
                    displayName = "leaves",
                    expectedColor = ColoringColor.GREEN,
                    instructionText = "Color the leaves GREEN.",
                    shape = RegionShape.Compound(
                        listOf(
                            RegionShape.Oval(0.28f, 0.54f, 0.47f, 0.65f),
                            RegionShape.Oval(0.53f, 0.54f, 0.72f, 0.65f),
                        ),
                    ),
                    zOrder = 2,
                ),
                PaintableRegion(
                    id = "pot",
                    displayName = "flower pot",
                    expectedColor = ColoringColor.ORANGE,
                    instructionText = "Color the flower pot ORANGE.",
                    shape = RegionShape.Polygon(
                        listOf(
                            NormalizedPoint(0.30f, 0.71f),
                            NormalizedPoint(0.70f, 0.71f),
                            NormalizedPoint(0.63f, 0.93f),
                            NormalizedPoint(0.37f, 0.93f),
                        ),
                    ),
                    zOrder = 3,
                ),
            ),
            decorativeOutlines = listOf(
                DecorativeOutline.CircleOutline(0.465f, 0.32f, 0.012f, fillArgb = 0xFF212121.toInt()),
                DecorativeOutline.CircleOutline(0.535f, 0.32f, 0.012f, fillArgb = 0xFF212121.toInt()),
                DecorativeOutline.RectOutline(0.27f, 0.68f, 0.73f, 0.73f, cornerRadius = 0.015f),
            ),
        )
    }

    /**
     * Scene 3 — Fruit Basket (5 simple fruit & basket regions).
     */
    private fun createFruitBasketScene(): ColoringScene = ColoringScene(
        id = "fruit_basket",
        title = "Fruit Basket",
        difficultyLabel = "Simple • 5 Areas",
        regions = listOf(
            PaintableRegion(
                id = "apple",
                displayName = "apple",
                expectedColor = ColoringColor.RED,
                instructionText = "Color the apple RED.",
                shape = RegionShape.Oval(0.16f, 0.34f, 0.44f, 0.64f),
                zOrder = 3,
            ),
            PaintableRegion(
                id = "apple_leaf",
                displayName = "apple leaf",
                expectedColor = ColoringColor.GREEN,
                instructionText = "Color the apple leaf GREEN.",
                shape = RegionShape.Oval(0.29f, 0.21f, 0.44f, 0.33f),
                zOrder = 4,
            ),
            PaintableRegion(
                id = "orange_fruit",
                displayName = "orange fruit",
                expectedColor = ColoringColor.ORANGE,
                instructionText = "Color the round orange fruit ORANGE.",
                shape = RegionShape.Oval(0.38f, 0.30f, 0.64f, 0.60f),
                zOrder = 2,
            ),
            PaintableRegion(
                id = "grapes",
                displayName = "grapes",
                expectedColor = ColoringColor.PURPLE,
                instructionText = "Color the grapes PURPLE.",
                shape = RegionShape.Compound(
                    listOf(
                        RegionShape.Oval(0.60f, 0.32f, 0.74f, 0.46f),
                        RegionShape.Oval(0.71f, 0.34f, 0.85f, 0.48f),
                        RegionShape.Oval(0.65f, 0.44f, 0.79f, 0.58f),
                        RegionShape.Oval(0.56f, 0.43f, 0.70f, 0.57f),
                    ),
                ),
                zOrder = 3,
            ),
            PaintableRegion(
                id = "basket",
                displayName = "basket",
                expectedColor = ColoringColor.BROWN,
                instructionText = "Color the basket BROWN.",
                shape = RegionShape.Polygon(
                    listOf(
                        NormalizedPoint(0.14f, 0.58f),
                        NormalizedPoint(0.86f, 0.58f),
                        NormalizedPoint(0.75f, 0.90f),
                        NormalizedPoint(0.25f, 0.90f),
                    ),
                ),
                zOrder = 4,
            ),
        ),
        decorativeOutlines = listOf(
            DecorativeOutline.Line(0.30f, 0.25f, 0.30f, 0.35f),
            DecorativeOutline.Line(0.20f, 0.68f, 0.80f, 0.68f),
            DecorativeOutline.Line(0.23f, 0.79f, 0.77f, 0.79f),
            DecorativeOutline.Line(0.38f, 0.58f, 0.40f, 0.90f),
            DecorativeOutline.Line(0.62f, 0.58f, 0.60f, 0.90f),
        ),
    )

    /**
     * Scene 4 — Garden Butterfly (6 paintable regions).
     */
    private fun createGardenButterflyScene(): ColoringScene = ColoringScene(
        id = "garden_butterfly",
        title = "Garden Butterfly",
        difficultyLabel = "Guided • 6 Areas",
        regions = listOf(
            PaintableRegion(
                id = "top_wings",
                displayName = "top wings",
                expectedColor = ColoringColor.ORANGE,
                instructionText = "Color the top wings ORANGE.",
                shape = RegionShape.Compound(
                    listOf(
                        RegionShape.Oval(0.10f, 0.22f, 0.46f, 0.52f),
                        RegionShape.Oval(0.54f, 0.22f, 0.90f, 0.52f),
                    ),
                ),
                zOrder = 2,
            ),
            PaintableRegion(
                id = "bottom_wings",
                displayName = "bottom wings",
                expectedColor = ColoringColor.PURPLE,
                instructionText = "Color the bottom wings PURPLE.",
                shape = RegionShape.Compound(
                    listOf(
                        RegionShape.Oval(0.18f, 0.49f, 0.47f, 0.74f),
                        RegionShape.Oval(0.53f, 0.49f, 0.82f, 0.74f),
                    ),
                ),
                zOrder = 2,
            ),
            PaintableRegion(
                id = "wing_spots",
                displayName = "wing spots",
                expectedColor = ColoringColor.YELLOW,
                instructionText = "Color the wing spots YELLOW.",
                shape = RegionShape.Compound(
                    listOf(
                        RegionShape.Oval(0.20f, 0.30f, 0.34f, 0.44f),
                        RegionShape.Oval(0.66f, 0.30f, 0.80f, 0.44f),
                    ),
                ),
                zOrder = 3,
            ),
            PaintableRegion(
                id = "body",
                displayName = "butterfly body",
                expectedColor = ColoringColor.BROWN,
                instructionText = "Color the butterfly body BROWN.",
                shape = RegionShape.Oval(0.44f, 0.24f, 0.56f, 0.74f),
                zOrder = 4,
            ),
            PaintableRegion(
                id = "sun",
                displayName = "sun",
                expectedColor = ColoringColor.YELLOW,
                instructionText = "Color the sun YELLOW.",
                shape = RegionShape.Oval(0.79f, 0.05f, 0.95f, 0.21f),
                zOrder = 2,
            ),
            PaintableRegion(
                id = "grass",
                displayName = "grass",
                expectedColor = ColoringColor.GREEN,
                instructionText = "Color the grass GREEN.",
                shape = RegionShape.Rect(0.03f, 0.80f, 0.97f, 0.95f, cornerRadius = 0.03f),
                zOrder = 1,
            ),
        ),
        decorativeOutlines = listOf(
            DecorativeOutline.Line(0.47f, 0.25f, 0.41f, 0.14f),
            DecorativeOutline.Line(0.53f, 0.25f, 0.59f, 0.14f),
            DecorativeOutline.CircleOutline(0.41f, 0.13f, 0.016f, fillArgb = 0xFF212121.toInt()),
            DecorativeOutline.CircleOutline(0.59f, 0.13f, 0.016f, fillArgb = 0xFF212121.toInt()),
        ),
    )

    /**
     * Scene 5 — City Car (6 vehicle & nature regions).
     */
    private fun createCityCarScene(): ColoringScene = ColoringScene(
        id = "city_car",
        title = "Speedy Car",
        difficultyLabel = "Guided • 6 Areas",
        regions = listOf(
            PaintableRegion(
                id = "car_body",
                displayName = "car body",
                expectedColor = ColoringColor.RED,
                instructionText = "Color the car body RED.",
                shape = RegionShape.Rect(0.11f, 0.49f, 0.89f, 0.72f, cornerRadius = 0.045f),
                zOrder = 2,
            ),
            PaintableRegion(
                id = "car_roof",
                displayName = "car top",
                expectedColor = ColoringColor.BLUE,
                instructionText = "Color the car top BLUE.",
                shape = RegionShape.Polygon(
                    listOf(
                        NormalizedPoint(0.24f, 0.49f),
                        NormalizedPoint(0.35f, 0.30f),
                        NormalizedPoint(0.66f, 0.30f),
                        NormalizedPoint(0.77f, 0.49f),
                    ),
                ),
                zOrder = 2,
            ),
            PaintableRegion(
                id = "headlight",
                displayName = "headlight",
                expectedColor = ColoringColor.YELLOW,
                instructionText = "Color the headlight YELLOW.",
                shape = RegionShape.Oval(0.79f, 0.54f, 0.88f, 0.64f),
                zOrder = 3,
            ),
            PaintableRegion(
                id = "wheels",
                displayName = "wheels",
                expectedColor = ColoringColor.BLACK,
                instructionText = "Color the wheels BLACK.",
                shape = RegionShape.Compound(
                    listOf(
                        RegionShape.Oval(0.19f, 0.63f, 0.37f, 0.81f),
                        RegionShape.Oval(0.63f, 0.63f, 0.81f, 0.81f),
                    ),
                ),
                zOrder = 4,
            ),
            PaintableRegion(
                id = "sun",
                displayName = "sun",
                expectedColor = ColoringColor.ORANGE,
                instructionText = "Color the sun ORANGE.",
                shape = RegionShape.Oval(0.78f, 0.06f, 0.94f, 0.22f),
                zOrder = 2,
            ),
            PaintableRegion(
                id = "road_grass",
                displayName = "grass",
                expectedColor = ColoringColor.GREEN,
                instructionText = "Color the grass GREEN.",
                shape = RegionShape.Rect(0.03f, 0.81f, 0.97f, 0.95f, cornerRadius = 0.025f),
                zOrder = 1,
            ),
        ),
        decorativeOutlines = listOf(
            DecorativeOutline.Line(0.50f, 0.31f, 0.50f, 0.72f),
            DecorativeOutline.CircleOutline(0.28f, 0.72f, 0.038f, fillArgb = 0xFFECEFF1.toInt()),
            DecorativeOutline.CircleOutline(0.72f, 0.72f, 0.038f, fillArgb = 0xFFECEFF1.toInt()),
        ),
    )

    /**
     * Scene 6 — Ocean Sailboat (7 detailed regions).
     */
    private fun createOceanSailboatScene(): ColoringScene = ColoringScene(
        id = "ocean_sailboat",
        title = "Ocean Sailboat",
        difficultyLabel = "Detailed • 7 Areas",
        regions = listOf(
            PaintableRegion(
                id = "big_sail",
                displayName = "big sail",
                expectedColor = ColoringColor.RED,
                instructionText = "Color the big sail RED.",
                shape = RegionShape.Polygon(
                    listOf(
                        NormalizedPoint(0.50f, 0.18f),
                        NormalizedPoint(0.50f, 0.57f),
                        NormalizedPoint(0.18f, 0.57f),
                    ),
                ),
                zOrder = 3,
            ),
            PaintableRegion(
                id = "small_sail",
                displayName = "small sail",
                expectedColor = ColoringColor.YELLOW,
                instructionText = "Color the small sail YELLOW.",
                shape = RegionShape.Polygon(
                    listOf(
                        NormalizedPoint(0.53f, 0.25f),
                        NormalizedPoint(0.79f, 0.57f),
                        NormalizedPoint(0.53f, 0.57f),
                    ),
                ),
                zOrder = 3,
            ),
            PaintableRegion(
                id = "flag",
                displayName = "flag",
                expectedColor = ColoringColor.PURPLE,
                instructionText = "Color the flag PURPLE.",
                shape = RegionShape.Polygon(
                    listOf(
                        NormalizedPoint(0.50f, 0.09f),
                        NormalizedPoint(0.66f, 0.14f),
                        NormalizedPoint(0.50f, 0.19f),
                    ),
                ),
                zOrder = 4,
            ),
            PaintableRegion(
                id = "hull",
                displayName = "boat hull",
                expectedColor = ColoringColor.BROWN,
                instructionText = "Color the boat hull BROWN.",
                shape = RegionShape.Polygon(
                    listOf(
                        NormalizedPoint(0.14f, 0.60f),
                        NormalizedPoint(0.84f, 0.60f),
                        NormalizedPoint(0.74f, 0.78f),
                        NormalizedPoint(0.24f, 0.78f),
                    ),
                ),
                zOrder = 3,
            ),
            PaintableRegion(
                id = "ocean",
                displayName = "ocean water",
                expectedColor = ColoringColor.BLUE,
                instructionText = "Color the ocean water BLUE.",
                shape = RegionShape.Rect(0.03f, 0.76f, 0.97f, 0.95f, cornerRadius = 0.025f),
                zOrder = 2,
            ),
            PaintableRegion(
                id = "sun",
                displayName = "sun",
                expectedColor = ColoringColor.ORANGE,
                instructionText = "Color the sun ORANGE.",
                shape = RegionShape.Oval(0.78f, 0.06f, 0.94f, 0.22f),
                zOrder = 2,
            ),
            PaintableRegion(
                id = "island",
                displayName = "island",
                expectedColor = ColoringColor.GREEN,
                instructionText = "Color the island GREEN.",
                shape = RegionShape.Oval(0.04f, 0.65f, 0.22f, 0.79f),
                zOrder = 1,
            ),
        ),
        decorativeOutlines = listOf(
            DecorativeOutline.Line(0.515f, 0.09f, 0.515f, 0.60f),
            DecorativeOutline.CircleOutline(0.36f, 0.69f, 0.028f, fillArgb = 0xFFE3F2FD.toInt()),
            DecorativeOutline.CircleOutline(0.50f, 0.69f, 0.028f, fillArgb = 0xFFE3F2FD.toInt()),
            DecorativeOutline.CircleOutline(0.64f, 0.69f, 0.028f, fillArgb = 0xFFE3F2FD.toInt()),
        ),
    )
}
