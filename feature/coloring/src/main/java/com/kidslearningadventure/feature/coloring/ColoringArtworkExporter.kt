package com.kidslearningadventure.feature.coloring

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import java.io.File
import java.io.FileOutputStream

/**
 * Renders and saves completed paintings locally to app-private storage as PNG files
 * so children and parents can revisit completed artworks offline in the Rewards gallery.
 */
object ColoringArtworkExporter {

    private const val EXPORT_SIZE_PX = 768

    fun savePaintingToPng(
        context: Context,
        scene: ColoringScene,
        actions: List<ColoringAction>,
    ): String? = runCatching {
        val dir = File(context.filesDir, "colorings")
        if (!dir.exists()) {
            dir.mkdirs()
        }
        val outputFile = File(dir, "${scene.id}.png")
        val bitmap = Bitmap.createBitmap(EXPORT_SIZE_PX, EXPORT_SIZE_PX, Bitmap.Config.ARGB_8888)
        try {
            val canvas = Canvas(bitmap)
            ColoringSceneRenderer.drawScene(
                canvas = canvas,
                width = EXPORT_SIZE_PX.toFloat(),
                height = EXPORT_SIZE_PX.toFloat(),
                scene = scene,
                actions = actions,
                activeStroke = null,
                highlightedRegionId = null,
                renderAsReferenceGuide = false,
            )
            FileOutputStream(outputFile).use { stream ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 92, stream)
            }
        } finally {
            bitmap.recycle()
        }
        outputFile.absolutePath
    }.getOrNull()
}
