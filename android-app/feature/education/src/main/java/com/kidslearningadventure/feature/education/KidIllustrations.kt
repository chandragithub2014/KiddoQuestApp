package com.kidslearningadventure.feature.education

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kidslearningadventure.domain.generator.CountingObjectType
import com.kidslearningadventure.domain.generator.SpellingArtworkKey
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Renders a crisp, colorful, offline cartoon illustration for Level 6 (Count the Objects).
 */
@Composable
fun CountingObjectIllustration(
    type: CountingObjectType,
    modifier: Modifier = Modifier,
    size: Dp = 52.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        when (type) {
            CountingObjectType.FLOWER -> drawFlower()
            CountingObjectType.DOG -> drawDog()
            CountingObjectType.CAT -> drawCat()
            CountingObjectType.APPLE -> drawApple()
            CountingObjectType.BIRD -> drawBird()
            CountingObjectType.SUN -> drawSun()
            CountingObjectType.CAR -> drawCar()
            CountingObjectType.STAR -> drawStar(Color(0xFFFFC107), Color(0xFFD99400))
        }
    }
}

/**
 * Renders a large, recognizable, 100% offline cartoon illustration for Level 8 (Image-Based Spelling).
 */
@Composable
fun SpellingWordIllustration(
    artworkKey: SpellingArtworkKey,
    modifier: Modifier = Modifier,
    size: Dp = 136.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        when (artworkKey) {
            SpellingArtworkKey.APPLE -> drawApple()
            SpellingArtworkKey.CAT -> drawCat()
            SpellingArtworkKey.DOG -> drawDog()
            SpellingArtworkKey.SUN -> drawSun()
            SpellingArtworkKey.BALL -> drawBall()
            SpellingArtworkKey.FISH -> drawFish()
            SpellingArtworkKey.BOOK -> drawBook()
            SpellingArtworkKey.CAR -> drawCar()
            SpellingArtworkKey.BUS -> drawBus()
            SpellingArtworkKey.CUP -> drawCup()
            SpellingArtworkKey.HAT -> drawHat()
            SpellingArtworkKey.BED -> drawBed()
            SpellingArtworkKey.BEE -> drawBee()
            SpellingArtworkKey.BUG -> drawLadybug()
            SpellingArtworkKey.OWL -> drawOwl()
            SpellingArtworkKey.PIG -> drawPig()
            SpellingArtworkKey.COW -> drawCow()
            SpellingArtworkKey.HEN -> drawHen()
            SpellingArtworkKey.FOX -> drawFox()
            SpellingArtworkKey.STAR -> drawStar(Color(0xFFFFC107), Color(0xFFE09100))
            SpellingArtworkKey.MOON -> drawMoon()
            SpellingArtworkKey.TREE -> drawTree()
            SpellingArtworkKey.LEAF -> drawLeaf()
            SpellingArtworkKey.BOAT -> drawBoat()
            SpellingArtworkKey.CAKE -> drawCake()
            SpellingArtworkKey.KITE -> drawKite()
            SpellingArtworkKey.DUCK -> drawDuck()
            SpellingArtworkKey.FROG -> drawFrog()
            SpellingArtworkKey.DRUM -> drawDrum()
            SpellingArtworkKey.BELL -> drawBell()
        }
    }
}

private fun DrawScope.drawApple() {
    val w = size.width
    val h = size.height
    drawCircle(Color(0xFFE53935), radius = w * 0.28f, center = Offset(w * 0.40f, h * 0.56f))
    drawCircle(Color(0xFFE53935), radius = w * 0.28f, center = Offset(w * 0.60f, h * 0.56f))
    drawCircle(Color(0xFFFF8A80).copy(alpha = 0.5f), radius = w * 0.08f, center = Offset(w * 0.34f, h * 0.45f))
    drawLine(Color(0xFF6D4C41), Offset(w * 0.50f, h * 0.32f), Offset(w * 0.53f, h * 0.14f), strokeWidth = w * 0.07f, cap = StrokeCap.Round)
    drawOval(Color(0xFF43A047), topLeft = Offset(w * 0.53f, h * 0.14f), size = Size(w * 0.24f, h * 0.14f))
}

private fun DrawScope.drawFlower() {
    val w = size.width
    val h = size.height
    val cx = w * 0.5f
    val cy = h * 0.42f
    drawLine(Color(0xFF43A047), Offset(cx, cy), Offset(cx, h * 0.90f), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
    drawOval(Color(0xFF66BB6A), topLeft = Offset(cx, h * 0.66f), size = Size(w * 0.22f, h * 0.12f))
    for (i in 0 until 6) {
        val angle = i * (2.0 * PI / 6.0)
        val px = cx + (w * 0.20f * cos(angle)).toFloat()
        val py = cy + (h * 0.20f * sin(angle)).toFloat()
        drawCircle(Color(0xFFFF6E9C), radius = w * 0.14f, center = Offset(px, py))
    }
    drawCircle(Color(0xFFFFCA28), radius = w * 0.13f, center = Offset(cx, cy))
}

private fun DrawScope.drawCat() {
    val w = size.width
    val h = size.height
    val earL = Path().apply {
        moveTo(w * 0.22f, h * 0.44f); lineTo(w * 0.26f, h * 0.16f); lineTo(w * 0.46f, h * 0.34f); close()
    }
    val earR = Path().apply {
        moveTo(w * 0.78f, h * 0.44f); lineTo(w * 0.74f, h * 0.16f); lineTo(w * 0.54f, h * 0.34f); close()
    }
    drawPath(earL, Color(0xFFFF9800))
    drawPath(earR, Color(0xFFFF9800))
    drawCircle(Color(0xFFFFA726), radius = w * 0.32f, center = Offset(w * 0.50f, h * 0.54f))
    drawCircle(Color(0xFF1E2D42), radius = w * 0.05f, center = Offset(w * 0.38f, h * 0.50f))
    drawCircle(Color(0xFF1E2D42), radius = w * 0.05f, center = Offset(w * 0.62f, h * 0.50f))
    drawCircle(Color(0xFFFF6E9C), radius = w * 0.045f, center = Offset(w * 0.50f, h * 0.60f))
    drawLine(Color(0xFF5D4037), Offset(w * 0.12f, h * 0.58f), Offset(w * 0.30f, h * 0.60f), strokeWidth = w * 0.03f)
    drawLine(Color(0xFF5D4037), Offset(w * 0.70f, h * 0.60f), Offset(w * 0.88f, h * 0.58f), strokeWidth = w * 0.03f)
}

private fun DrawScope.drawDog() {
    val w = size.width
    val h = size.height
    drawOval(Color(0xFF6D4C41), topLeft = Offset(w * 0.08f, h * 0.26f), size = Size(w * 0.24f, h * 0.44f))
    drawOval(Color(0xFF6D4C41), topLeft = Offset(w * 0.68f, h * 0.26f), size = Size(w * 0.24f, h * 0.44f))
    drawCircle(Color(0xFFA1887F), radius = w * 0.32f, center = Offset(w * 0.50f, h * 0.52f))
    drawOval(Color(0xFFD7CCC8), topLeft = Offset(w * 0.34f, h * 0.52f), size = Size(w * 0.32f, h * 0.24f))
    drawCircle(Color(0xFF1E2D42), radius = w * 0.05f, center = Offset(w * 0.38f, h * 0.45f))
    drawCircle(Color(0xFF1E2D42), radius = w * 0.05f, center = Offset(w * 0.62f, h * 0.45f))
    drawOval(Color(0xFF1E2D42), topLeft = Offset(w * 0.43f, h * 0.54f), size = Size(w * 0.14f, h * 0.09f))
    drawOval(Color(0xFFFF6B5B), topLeft = Offset(w * 0.45f, h * 0.66f), size = Size(w * 0.10f, h * 0.12f))
}

private fun DrawScope.drawSun() {
    val w = size.width
    val h = size.height
    val cx = w * 0.5f
    val cy = h * 0.5f
    for (i in 0 until 10) {
        val angle = i * (2.0 * PI / 10.0)
        val start = Offset(cx + (w * 0.28f * cos(angle)).toFloat(), cy + (h * 0.28f * sin(angle)).toFloat())
        val end = Offset(cx + (w * 0.43f * cos(angle)).toFloat(), cy + (h * 0.43f * sin(angle)).toFloat())
        drawLine(Color(0xFFFFA000), start, end, strokeWidth = w * 0.07f, cap = StrokeCap.Round)
    }
    drawCircle(Color(0xFFFFCA28), radius = w * 0.25f, center = Offset(cx, cy))
    drawCircle(Color(0xFF1E2D42), radius = w * 0.035f, center = Offset(w * 0.42f, h * 0.46f))
    drawCircle(Color(0xFF1E2D42), radius = w * 0.035f, center = Offset(w * 0.58f, h * 0.46f))
}

private fun DrawScope.drawBird() {
    val w = size.width
    val h = size.height
    drawOval(Color(0xFF29B6F6), topLeft = Offset(w * 0.18f, h * 0.34f), size = Size(w * 0.58f, h * 0.42f))
    drawCircle(Color(0xFF29B6F6), radius = w * 0.18f, center = Offset(w * 0.66f, h * 0.38f))
    drawOval(Color(0xFF0288D1), topLeft = Offset(w * 0.30f, h * 0.46f), size = Size(w * 0.28f, h * 0.18f))
    val beak = Path().apply {
        moveTo(w * 0.80f, h * 0.34f); lineTo(w * 0.94f, h * 0.40f); lineTo(w * 0.80f, h * 0.45f); close()
    }
    drawPath(beak, Color(0xFFFFA000))
    drawCircle(Color(0xFF1E2D42), radius = w * 0.04f, center = Offset(w * 0.70f, h * 0.36f))
}

private fun DrawScope.drawCar() {
    val w = size.width
    val h = size.height
    drawRoundRect(Color(0xFFEF5350), Offset(w * 0.10f, h * 0.48f), Size(w * 0.80f, h * 0.26f), CornerRadius(w * 0.10f, w * 0.10f))
    drawRoundRect(Color(0xFFEF5350), Offset(w * 0.24f, h * 0.28f), Size(w * 0.50f, h * 0.24f), CornerRadius(w * 0.10f, w * 0.10f))
    drawRoundRect(Color(0xFFB3E5FC), Offset(w * 0.30f, h * 0.33f), Size(w * 0.38f, h * 0.14f), CornerRadius(w * 0.05f, w * 0.05f))
    drawCircle(Color(0xFF263238), radius = w * 0.12f, center = Offset(w * 0.28f, h * 0.74f))
    drawCircle(Color(0xFF263238), radius = w * 0.12f, center = Offset(w * 0.72f, h * 0.74f))
    drawCircle(Color(0xFFCFD8DC), radius = w * 0.05f, center = Offset(w * 0.28f, h * 0.74f))
    drawCircle(Color(0xFFCFD8DC), radius = w * 0.05f, center = Offset(w * 0.72f, h * 0.74f))
}

private fun DrawScope.drawStar(fill: Color, border: Color) {
    val w = size.width
    val h = size.height
    val cx = w * 0.5f
    val cy = h * 0.52f
    val outer = w * 0.42f
    val inner = w * 0.19f
    val path = Path()
    for (i in 0 until 10) {
        val r = if (i % 2 == 0) outer else inner
        val angle = -PI / 2.0 + i * (PI / 5.0)
        val x = cx + (r * cos(angle)).toFloat()
        val y = cy + (r * sin(angle)).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, fill)
    drawPath(path, border, style = Stroke(width = w * 0.04f))
}

private fun DrawScope.drawBall() {
    val w = size.width
    val h = size.height
    drawCircle(Color(0xFFFF7043), radius = w * 0.38f, center = Offset(w * 0.5f, h * 0.5f))
    drawArc(Color(0xFFFFCA28), -60f, 120f, true, Offset(w * 0.12f, h * 0.12f), Size(w * 0.76f, h * 0.76f))
    drawArc(Color(0xFF29B6F6), 120f, 120f, true, Offset(w * 0.12f, h * 0.12f), Size(w * 0.76f, h * 0.76f))
    drawCircle(Color.White, radius = w * 0.09f, center = Offset(w * 0.5f, h * 0.5f))
}

private fun DrawScope.drawFish() {
    val w = size.width
    val h = size.height
    val tail = Path().apply {
        moveTo(w * 0.28f, h * 0.50f); lineTo(w * 0.08f, h * 0.30f); lineTo(w * 0.08f, h * 0.70f); close()
    }
    drawPath(tail, Color(0xFFFF8F00))
    drawOval(Color(0xFFFFB300), topLeft = Offset(w * 0.24f, h * 0.28f), size = Size(w * 0.64f, h * 0.44f))
    drawCircle(Color.White, radius = w * 0.07f, center = Offset(w * 0.72f, h * 0.44f))
    drawCircle(Color(0xFF1E2D42), radius = w * 0.035f, center = Offset(w * 0.73f, h * 0.44f))
}

private fun DrawScope.drawBook() {
    val w = size.width
    val h = size.height
    drawRoundRect(Color(0xFF5C6BC0), Offset(w * 0.16f, h * 0.16f), Size(w * 0.68f, h * 0.68f), CornerRadius(w * 0.08f, w * 0.08f))
    drawRoundRect(Color(0xFFFFFDF7), Offset(w * 0.25f, h * 0.22f), Size(w * 0.52f, h * 0.56f), CornerRadius(w * 0.04f, w * 0.04f))
    drawLine(Color(0xFF3949AB), Offset(w * 0.34f, h * 0.36f), Offset(w * 0.68f, h * 0.36f), strokeWidth = w * 0.045f, cap = StrokeCap.Round)
    drawLine(Color(0xFF3949AB), Offset(w * 0.34f, h * 0.50f), Offset(w * 0.62f, h * 0.50f), strokeWidth = w * 0.045f, cap = StrokeCap.Round)
    drawLine(Color(0xFFFFCA28), Offset(w * 0.34f, h * 0.64f), Offset(w * 0.56f, h * 0.64f), strokeWidth = w * 0.045f, cap = StrokeCap.Round)
}

private fun DrawScope.drawBus() {
    val w = size.width
    val h = size.height
    drawRoundRect(Color(0xFFFFCA28), Offset(w * 0.10f, h * 0.28f), Size(w * 0.80f, h * 0.46f), CornerRadius(w * 0.09f, w * 0.09f))
    drawRoundRect(Color(0xFFB3E5FC), Offset(w * 0.18f, h * 0.35f), Size(w * 0.18f, h * 0.18f), CornerRadius(6f, 6f))
    drawRoundRect(Color(0xFFB3E5FC), Offset(w * 0.41f, h * 0.35f), Size(w * 0.18f, h * 0.18f), CornerRadius(6f, 6f))
    drawRoundRect(Color(0xFFB3E5FC), Offset(w * 0.64f, h * 0.35f), Size(w * 0.18f, h * 0.18f), CornerRadius(6f, 6f))
    drawCircle(Color(0xFF263238), radius = w * 0.11f, center = Offset(w * 0.28f, h * 0.74f))
    drawCircle(Color(0xFF263238), radius = w * 0.11f, center = Offset(w * 0.72f, h * 0.74f))
}

private fun DrawScope.drawCup() {
    val w = size.width
    val h = size.height
    drawCircle(Color(0xFF26A69A), radius = w * 0.14f, center = Offset(w * 0.74f, h * 0.52f), style = Stroke(width = w * 0.08f))
    drawRoundRect(Color(0xFF4DB6AC), Offset(w * 0.22f, h * 0.30f), Size(w * 0.48f, h * 0.48f), CornerRadius(w * 0.10f, w * 0.10f))
    drawOval(Color(0xFFFFF8E1), topLeft = Offset(w * 0.24f, h * 0.26f), size = Size(w * 0.44f, h * 0.12f))
}

private fun DrawScope.drawHat() {
    val w = size.width
    val h = size.height
    drawOval(Color(0xFF8E24AA), topLeft = Offset(w * 0.08f, h * 0.58f), size = Size(w * 0.84f, h * 0.20f))
    drawRoundRect(Color(0xFFAB47BC), Offset(w * 0.24f, h * 0.26f), Size(w * 0.52f, h * 0.40f), CornerRadius(w * 0.14f, w * 0.14f))
    drawRect(Color(0xFFFFCA28), Offset(w * 0.24f, h * 0.54f), Size(w * 0.52f, h * 0.09f))
}

private fun DrawScope.drawBed() {
    val w = size.width
    val h = size.height
    drawRoundRect(Color(0xFF8D6E63), Offset(w * 0.12f, h * 0.28f), Size(w * 0.12f, h * 0.54f), CornerRadius(8f, 8f))
    drawRoundRect(Color(0xFF8D6E63), Offset(w * 0.78f, h * 0.46f), Size(w * 0.10f, h * 0.36f), CornerRadius(8f, 8f))
    drawRoundRect(Color(0xFFFFFDF7), Offset(w * 0.24f, h * 0.42f), Size(w * 0.20f, h * 0.14f), CornerRadius(12f, 12f))
    drawRoundRect(Color(0xFF42A5F5), Offset(w * 0.22f, h * 0.52f), Size(w * 0.58f, h * 0.22f), CornerRadius(10f, 10f))
}

private fun DrawScope.drawBee() {
    val w = size.width
    val h = size.height
    drawOval(Color(0xFFE1F5FE), topLeft = Offset(w * 0.34f, h * 0.16f), size = Size(w * 0.22f, h * 0.26f))
    drawOval(Color(0xFFE1F5FE), topLeft = Offset(w * 0.50f, h * 0.16f), size = Size(w * 0.22f, h * 0.26f))
    drawOval(Color(0xFFFFD54F), topLeft = Offset(w * 0.20f, h * 0.36f), size = Size(w * 0.62f, h * 0.40f))
    drawRect(Color(0xFF212121), Offset(w * 0.36f, h * 0.38f), Size(w * 0.08f, h * 0.36f))
    drawRect(Color(0xFF212121), Offset(w * 0.52f, h * 0.38f), Size(w * 0.08f, h * 0.36f))
    drawCircle(Color(0xFF212121), radius = w * 0.04f, center = Offset(w * 0.72f, h * 0.52f))
}

private fun DrawScope.drawLadybug() {
    val w = size.width
    val h = size.height
    drawCircle(Color(0xFF212121), radius = w * 0.16f, center = Offset(w * 0.50f, h * 0.28f))
    drawCircle(Color(0xFFE53935), radius = w * 0.30f, center = Offset(w * 0.50f, h * 0.58f))
    drawLine(Color(0xFF212121), Offset(w * 0.50f, h * 0.30f), Offset(w * 0.50f, h * 0.86f), strokeWidth = w * 0.04f)
    drawCircle(Color(0xFF212121), radius = w * 0.055f, center = Offset(w * 0.36f, h * 0.50f))
    drawCircle(Color(0xFF212121), radius = w * 0.055f, center = Offset(w * 0.64f, h * 0.50f))
    drawCircle(Color(0xFF212121), radius = w * 0.055f, center = Offset(w * 0.38f, h * 0.68f))
    drawCircle(Color(0xFF212121), radius = w * 0.055f, center = Offset(w * 0.62f, h * 0.68f))
}

private fun DrawScope.drawOwl() {
    val w = size.width
    val h = size.height
    drawOval(Color(0xFF8D6E63), topLeft = Offset(w * 0.18f, h * 0.18f), size = Size(w * 0.64f, h * 0.68f))
    drawOval(Color(0xFFD7CCC8), topLeft = Offset(w * 0.30f, h * 0.48f), size = Size(w * 0.40f, h * 0.34f))
    drawCircle(Color.White, radius = w * 0.13f, center = Offset(w * 0.38f, h * 0.38f))
    drawCircle(Color.White, radius = w * 0.13f, center = Offset(w * 0.62f, h * 0.38f))
    drawCircle(Color(0xFF1E2D42), radius = w * 0.06f, center = Offset(w * 0.38f, h * 0.38f))
    drawCircle(Color(0xFF1E2D42), radius = w * 0.06f, center = Offset(w * 0.62f, h * 0.38f))
    val beak = Path().apply {
        moveTo(w * 0.45f, h * 0.46f); lineTo(w * 0.55f, h * 0.46f); lineTo(w * 0.50f, h * 0.56f); close()
    }
    drawPath(beak, Color(0xFFFFCA28))
}

private fun DrawScope.drawPig() {
    val w = size.width
    val h = size.height
    drawCircle(Color(0xFFF48FB1), radius = w * 0.14f, center = Offset(w * 0.25f, h * 0.28f))
    drawCircle(Color(0xFFF48FB1), radius = w * 0.14f, center = Offset(w * 0.75f, h * 0.28f))
    drawCircle(Color(0xFFF8BBD0), radius = w * 0.34f, center = Offset(w * 0.50f, h * 0.54f))
    drawOval(Color(0xFFF06292), topLeft = Offset(w * 0.35f, h * 0.54f), size = Size(w * 0.30f, h * 0.19f))
    drawCircle(Color(0xFF1E2D42), radius = w * 0.045f, center = Offset(w * 0.38f, h * 0.44f))
    drawCircle(Color(0xFF1E2D42), radius = w * 0.045f, center = Offset(w * 0.62f, h * 0.44f))
    drawCircle(Color(0xFF880E4F), radius = w * 0.03f, center = Offset(w * 0.44f, h * 0.63f))
    drawCircle(Color(0xFF880E4F), radius = w * 0.03f, center = Offset(w * 0.56f, h * 0.63f))
}

private fun DrawScope.drawCow() {
    val w = size.width
    val h = size.height
    drawOval(Color(0xFF37474F), topLeft = Offset(w * 0.10f, h * 0.30f), size = Size(w * 0.20f, h * 0.14f))
    drawOval(Color(0xFF37474F), topLeft = Offset(w * 0.70f, h * 0.30f), size = Size(w * 0.20f, h * 0.14f))
    drawCircle(Color(0xFFFFFDF7), radius = w * 0.32f, center = Offset(w * 0.50f, h * 0.50f))
    drawCircle(Color(0xFF37474F), radius = w * 0.11f, center = Offset(w * 0.36f, h * 0.36f))
    drawOval(Color(0xFFF8BBD0), topLeft = Offset(w * 0.28f, h * 0.56f), size = Size(w * 0.44f, h * 0.24f))
    drawCircle(Color(0xFF1E2D42), radius = w * 0.045f, center = Offset(w * 0.39f, h * 0.45f))
    drawCircle(Color(0xFF1E2D42), radius = w * 0.045f, center = Offset(w * 0.61f, h * 0.45f))
}

private fun DrawScope.drawHen() {
    val w = size.width
    val h = size.height
    drawCircle(Color(0xFFE53935), radius = w * 0.08f, center = Offset(w * 0.48f, h * 0.20f))
    drawCircle(Color(0xFFE53935), radius = w * 0.07f, center = Offset(w * 0.58f, h * 0.22f))
    drawOval(Color(0xFFFFF3E0), topLeft = Offset(w * 0.20f, h * 0.38f), size = Size(w * 0.58f, h * 0.42f))
    drawCircle(Color(0xFFFFF3E0), radius = w * 0.18f, center = Offset(w * 0.56f, h * 0.38f))
    val beak = Path().apply {
        moveTo(w * 0.72f, h * 0.35f); lineTo(w * 0.86f, h * 0.41f); lineTo(w * 0.72f, h * 0.46f); close()
    }
    drawPath(beak, Color(0xFFFFA000))
    drawCircle(Color(0xFF1E2D42), radius = w * 0.04f, center = Offset(w * 0.62f, h * 0.36f))
}

private fun DrawScope.drawFox() {
    val w = size.width
    val h = size.height
    val face = Path().apply {
        moveTo(w * 0.16f, h * 0.44f); lineTo(w * 0.24f, h * 0.16f); lineTo(w * 0.44f, h * 0.34f)
        lineTo(w * 0.56f, h * 0.34f); lineTo(w * 0.76f, h * 0.16f); lineTo(w * 0.84f, h * 0.44f)
        lineTo(w * 0.50f, h * 0.82f); close()
    }
    drawPath(face, Color(0xFFFF7043))
    val chin = Path().apply {
        moveTo(w * 0.30f, h * 0.58f); lineTo(w * 0.70f, h * 0.58f); lineTo(w * 0.50f, h * 0.82f); close()
    }
    drawPath(chin, Color(0xFFFFFDF7))
    drawCircle(Color(0xFF1E2D42), radius = w * 0.045f, center = Offset(w * 0.38f, h * 0.50f))
    drawCircle(Color(0xFF1E2D42), radius = w * 0.045f, center = Offset(w * 0.62f, h * 0.50f))
    drawCircle(Color(0xFF1E2D42), radius = w * 0.05f, center = Offset(w * 0.50f, h * 0.76f))
}

private fun DrawScope.drawMoon() {
    val w = size.width
    val h = size.height
    drawCircle(Color(0xFFFFD54F), radius = w * 0.34f, center = Offset(w * 0.50f, h * 0.50f))
    drawCircle(Color(0xFFFFFDF7), radius = w * 0.28f, center = Offset(w * 0.64f, h * 0.44f))
}

private fun DrawScope.drawTree() {
    val w = size.width
    val h = size.height
    drawRoundRect(Color(0xFF795548), Offset(w * 0.42f, h * 0.54f), Size(w * 0.16f, h * 0.34f), CornerRadius(6f, 6f))
    drawCircle(Color(0xFF43A047), radius = w * 0.24f, center = Offset(w * 0.50f, h * 0.34f))
    drawCircle(Color(0xFF66BB6A), radius = w * 0.20f, center = Offset(w * 0.34f, h * 0.46f))
    drawCircle(Color(0xFF66BB6A), radius = w * 0.20f, center = Offset(w * 0.66f, h * 0.46f))
}

private fun DrawScope.drawLeaf() {
    val w = size.width
    val h = size.height
    val leaf = Path().apply {
        moveTo(w * 0.20f, h * 0.78f)
        quadraticTo(w * 0.16f, h * 0.22f, w * 0.82f, h * 0.20f)
        quadraticTo(w * 0.78f, h * 0.78f, w * 0.20f, h * 0.78f)
        close()
    }
    drawPath(leaf, Color(0xFF4CAF50))
    drawLine(Color(0xFF1B5E20), Offset(w * 0.16f, h * 0.82f), Offset(w * 0.74f, h * 0.28f), strokeWidth = w * 0.05f, cap = StrokeCap.Round)
}

private fun DrawScope.drawBoat() {
    val w = size.width
    val h = size.height
    val sail = Path().apply {
        moveTo(w * 0.50f, h * 0.16f); lineTo(w * 0.78f, h * 0.54f); lineTo(w * 0.50f, h * 0.54f); close()
    }
    drawPath(sail, Color(0xFFFF7043))
    drawLine(Color(0xFF5D4037), Offset(w * 0.48f, h * 0.16f), Offset(w * 0.48f, h * 0.60f), strokeWidth = w * 0.05f)
    val hull = Path().apply {
        moveTo(w * 0.14f, h * 0.60f); lineTo(w * 0.86f, h * 0.60f); lineTo(w * 0.74f, h * 0.82f); lineTo(w * 0.26f, h * 0.82f); close()
    }
    drawPath(hull, Color(0xFF1E88E5))
}

private fun DrawScope.drawCake() {
    val w = size.width
    val h = size.height
    drawRoundRect(Color(0xFFF48FB1), Offset(w * 0.18f, h * 0.44f), Size(w * 0.64f, h * 0.38f), CornerRadius(14f, 14f))
    drawRoundRect(Color(0xFFFFF8E1), Offset(w * 0.18f, h * 0.42f), Size(w * 0.64f, h * 0.14f), CornerRadius(12f, 12f))
    drawRect(Color(0xFF42A5F5), Offset(w * 0.46f, h * 0.24f), Size(w * 0.08f, h * 0.20f))
    drawCircle(Color(0xFFFFCA28), radius = w * 0.06f, center = Offset(w * 0.50f, h * 0.19f))
}

private fun DrawScope.drawKite() {
    val w = size.width
    val h = size.height
    val diamond = Path().apply {
        moveTo(w * 0.50f, h * 0.12f); lineTo(w * 0.78f, h * 0.42f); lineTo(w * 0.50f, h * 0.72f); lineTo(w * 0.22f, h * 0.42f); close()
    }
    drawPath(diamond, Color(0xFFAB47BC))
    drawLine(Color.White, Offset(w * 0.50f, h * 0.12f), Offset(w * 0.50f, h * 0.72f), strokeWidth = w * 0.035f)
    drawLine(Color.White, Offset(w * 0.22f, h * 0.42f), Offset(w * 0.78f, h * 0.42f), strokeWidth = w * 0.035f)
    drawLine(Color(0xFFFF7043), Offset(w * 0.50f, h * 0.72f), Offset(w * 0.64f, h * 0.92f), strokeWidth = w * 0.04f, cap = StrokeCap.Round)
}

private fun DrawScope.drawDuck() {
    val w = size.width
    val h = size.height
    drawOval(Color(0xFFFFD54F), topLeft = Offset(w * 0.16f, h * 0.46f), size = Size(w * 0.62f, h * 0.34f))
    drawCircle(Color(0xFFFFD54F), radius = w * 0.20f, center = Offset(w * 0.62f, h * 0.36f))
    drawOval(Color(0xFFFF8F00), topLeft = Offset(w * 0.74f, h * 0.34f), size = Size(w * 0.18f, h * 0.10f))
    drawCircle(Color(0xFF1E2D42), radius = w * 0.04f, center = Offset(w * 0.66f, h * 0.33f))
}

private fun DrawScope.drawFrog() {
    val w = size.width
    val h = size.height
    drawCircle(Color(0xFF66BB6A), radius = w * 0.14f, center = Offset(w * 0.34f, h * 0.28f))
    drawCircle(Color(0xFF66BB6A), radius = w * 0.14f, center = Offset(w * 0.66f, h * 0.28f))
    drawCircle(Color.White, radius = w * 0.09f, center = Offset(w * 0.34f, h * 0.28f))
    drawCircle(Color.White, radius = w * 0.09f, center = Offset(w * 0.66f, h * 0.28f))
    drawCircle(Color(0xFF1E2D42), radius = w * 0.045f, center = Offset(w * 0.34f, h * 0.28f))
    drawCircle(Color(0xFF1E2D42), radius = w * 0.045f, center = Offset(w * 0.66f, h * 0.28f))
    drawOval(Color(0xFF43A047), topLeft = Offset(w * 0.16f, h * 0.34f), size = Size(w * 0.68f, h * 0.46f))
    drawOval(Color(0xFFA5D6A7), topLeft = Offset(w * 0.28f, h * 0.52f), size = Size(w * 0.44f, h * 0.22f))
}

private fun DrawScope.drawDrum() {
    val w = size.width
    val h = size.height
    drawRoundRect(Color(0xFFEF5350), Offset(w * 0.18f, h * 0.34f), Size(w * 0.64f, h * 0.46f), CornerRadius(14f, 14f))
    drawOval(Color(0xFFFFF8E1), topLeft = Offset(w * 0.18f, h * 0.26f), size = Size(w * 0.64f, h * 0.18f))
    drawLine(Color(0xFF8D6E63), Offset(w * 0.22f, h * 0.14f), Offset(w * 0.56f, h * 0.34f), strokeWidth = w * 0.05f, cap = StrokeCap.Round)
    drawLine(Color(0xFF8D6E63), Offset(w * 0.78f, h * 0.14f), Offset(w * 0.44f, h * 0.34f), strokeWidth = w * 0.05f, cap = StrokeCap.Round)
}

private fun DrawScope.drawBell() {
    val w = size.width
    val h = size.height
    drawCircle(Color(0xFFD99400), radius = w * 0.09f, center = Offset(w * 0.50f, h * 0.80f))
    val bell = Path().apply {
        moveTo(w * 0.50f, h * 0.16f)
        quadraticTo(w * 0.76f, h * 0.22f, w * 0.82f, h * 0.74f)
        lineTo(w * 0.18f, h * 0.74f)
        quadraticTo(w * 0.24f, h * 0.22f, w * 0.50f, h * 0.16f)
        close()
    }
    drawPath(bell, Color(0xFFFFCA28))
}
