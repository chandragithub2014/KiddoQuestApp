package com.kidslearningadventure.feature.coloring

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ColoringEngineTest {

    private val sunnyHouse = ColoringSceneCatalog.sceneById("sunny_house")

    @Test
    fun `sunny house catalog matches expected guided instructions and colors`() {
        assertEquals(6, sunnyHouse.regions.size)
        val byId = sunnyHouse.regions.associateBy { it.id }

        assertEquals(ColoringColor.RED, byId.getValue("roof").expectedColor)
        assertEquals(ColoringColor.YELLOW, byId.getValue("house_walls").expectedColor)
        assertEquals(ColoringColor.BROWN, byId.getValue("door").expectedColor)
        assertEquals(ColoringColor.GREEN, byId.getValue("tree_leaves").expectedColor)
        assertEquals(ColoringColor.YELLOW, byId.getValue("sun").expectedColor)
        assertEquals(ColoringColor.GREEN, byId.getValue("grass").expectedColor)
    }

    @Test
    fun `hitTestRegion respects zOrder when door overlaps house walls`() {
        // Center of door (x = 0.36, y = 0.67) is inside both house_walls and door; door has higher zOrder
        val doorHit = ColoringEngine.hitTestRegion(sunnyHouse, 0.36f, 0.67f)
        assertNotNull(doorHit)
        assertEquals("door", doorHit?.id)

        // Left wall area outside door (x = 0.22, y = 0.67) resolves to house_walls
        val wallHit = ColoringEngine.hitTestRegion(sunnyHouse, 0.22f, 0.67f)
        assertNotNull(wallHit)
        assertEquals("house_walls", wallHit?.id)

        // Roof peak area (x = 0.36, y = 0.34) resolves to roof
        val roofHit = ColoringEngine.hitTestRegion(sunnyHouse, 0.36f, 0.34f)
        assertNotNull(roofHit)
        assertEquals("roof", roofHit?.id)
    }

    @Test
    fun `scene completes only when all required regions have their expected colors`() {
        // Fill 5 of 6 regions correctly, and 1 region with the wrong color
        val wrongDoorActions = listOf(
            ColoringAction.FillRegion("roof", ColoringColor.RED),
            ColoringAction.FillRegion("house_walls", ColoringColor.YELLOW),
            ColoringAction.FillRegion("door", ColoringColor.BLUE), // Wrong color! Expected BROWN
            ColoringAction.FillRegion("tree_leaves", ColoringColor.GREEN),
            ColoringAction.FillRegion("sun", ColoringColor.YELLOW),
            ColoringAction.FillRegion("grass", ColoringColor.GREEN),
        )

        val wrongEval = ColoringEngine.evaluateScene(sunnyHouse, wrongDoorActions)
        assertEquals(RegionValidationStatus.WRONG_COLOR, wrongEval.getValue("door").status)
        assertFalse(ColoringEngine.isSceneComplete(sunnyHouse, wrongEval))

        // Child fixes the door to BROWN -> now all 6 regions are complete
        val fixedActions = wrongDoorActions + ColoringAction.FillRegion("door", ColoringColor.BROWN)
        val fixedEval = ColoringEngine.evaluateScene(sunnyHouse, fixedActions)
        assertEquals(RegionValidationStatus.COMPLETED, fixedEval.getValue("door").status)
        assertTrue(ColoringEngine.isSceneComplete(sunnyHouse, fixedEval))
    }

    @Test
    fun `brush strokes covering a region validate completion and eraser clears coverage`() {
        val door = sunnyHouse.regions.first { it.id == "door" }

        // Dense large brown brush stroke sweeping across the door bounds (0.30..0.42, 0.57..0.77)
        val sweepStroke = ColoringAction.BrushStroke(
            regionId = "door",
            color = ColoringColor.BROWN,
            brushSize = BrushSize.LARGE,
            points = listOf(
                NormalizedPoint(0.33f, 0.60f),
                NormalizedPoint(0.39f, 0.60f),
                NormalizedPoint(0.33f, 0.67f),
                NormalizedPoint(0.39f, 0.67f),
                NormalizedPoint(0.33f, 0.74f),
                NormalizedPoint(0.39f, 0.74f),
            ),
        )

        val painted = ColoringEngine.evaluateRegion(door, listOf(sweepStroke))
        assertEquals(RegionValidationStatus.COMPLETED, painted.status)
        assertTrue(painted.expectedCoverage >= ColoringEngine.REQUIRED_COVERAGE_THRESHOLD)

        // Erasing with matching eraser stroke drops coverage back to unpainted
        val eraseStroke = sweepStroke.copy(color = null)
        val erased = ColoringEngine.evaluateRegion(door, listOf(sweepStroke, eraseStroke))
        assertEquals(RegionValidationStatus.UNPAINTED, erased.status)

        // ClearRegion action also resets the region cleanly
        val cleared = ColoringEngine.evaluateRegion(door, listOf(sweepStroke, ColoringAction.ClearRegion("door")))
        assertEquals(RegionValidationStatus.UNPAINTED, cleared.status)
    }

    @Test
    fun `serializer encodes and decodes fills, brush strokes, and clears accurately`() {
        val original = listOf(
            ColoringAction.FillRegion("roof", ColoringColor.RED),
            ColoringAction.BrushStroke(
                regionId = "sun",
                color = ColoringColor.YELLOW,
                brushSize = BrushSize.LARGE,
                points = listOf(NormalizedPoint(0.80f, 0.16f), NormalizedPoint(0.82f, 0.18f)),
            ),
            ColoringAction.BrushStroke(
                regionId = "sun",
                color = null,
                brushSize = BrushSize.SMALL,
                points = listOf(NormalizedPoint(0.81f, 0.17f)),
            ),
            ColoringAction.ClearRegion("grass"),
        )

        val encoded = ColoringStateSerializer.encode(original)
        val decoded = ColoringStateSerializer.decode(encoded)

        assertEquals(original.size, decoded.size)
        assertEquals(original[0], decoded[0])
        assertEquals(original[3], decoded[3])

        val decodedBrush = decoded[1] as ColoringAction.BrushStroke
        assertEquals("sun", decodedBrush.regionId)
        assertEquals(ColoringColor.YELLOW, decodedBrush.color)
        assertEquals(BrushSize.LARGE, decodedBrush.brushSize)
        assertEquals(2, decodedBrush.points.size)

        val decodedEraser = decoded[2] as ColoringAction.BrushStroke
        assertEquals(null, decodedEraser.color)
    }

    @Test
    fun `scene catalog provides multiple offline scenes and avoids repeating completed scenes`() {
        assertTrue(ColoringSceneCatalog.allScenes.size >= 6)

        val first = ColoringSceneCatalog.pickNextScene(completedSceneIds = emptySet())
        assertEquals("sunny_house", first.id)

        val second = ColoringSceneCatalog.pickNextScene(
            completedSceneIds = setOf("sunny_house"),
            lastPlayedSceneId = "sunny_house",
        )
        assertFalse(second.id == "sunny_house")

        val allIds = ColoringSceneCatalog.allScenes.map { it.id }.toSet()
        val rotated = ColoringSceneCatalog.pickNextScene(
            completedSceneIds = allIds,
            lastPlayedSceneId = "sunny_house",
        )
        assertFalse(rotated.id == "sunny_house")
    }
}
