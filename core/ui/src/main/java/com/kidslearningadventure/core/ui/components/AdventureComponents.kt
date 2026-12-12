package com.kidslearningadventure.core.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kidslearningadventure.core.ui.theme.AdventureColors

/**
 * Animated sunlit sky and rolling meadow hill backdrop shared across application screens.
 */
@Composable
fun AdventureSkyBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "sky_clouds")
    val cloudDrift by infiniteTransition.animateFloat(
        initialValue = -18f,
        targetValue = 18f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "cloud_drift",
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        AdventureColors.SkyTop,
                        AdventureColors.SkyMid,
                        AdventureColors.SkyBottom,
                    ),
                ),
            ),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Warm glowing sun
            drawCircle(
                color = AdventureColors.SunGold.copy(alpha = 0.25f),
                radius = w * 0.22f,
                center = Offset(w * 0.86f, h * 0.11f),
            )
            drawCircle(
                color = AdventureColors.SunGold,
                radius = w * 0.13f,
                center = Offset(w * 0.86f, h * 0.11f),
            )

            // Fluffy cartoon clouds
            drawCloud(
                center = Offset(w * 0.22f + cloudDrift, h * 0.14f),
                scale = w * 0.0011f,
            )
            drawCloud(
                center = Offset(w * 0.72f - cloudDrift * 0.7f, h * 0.23f),
                scale = w * 0.00085f,
            )

            // Back rolling hill
            val backHill = Path().apply {
                moveTo(0f, h * 0.84f)
                quadraticTo(w * 0.30f, h * 0.74f, w * 0.65f, h * 0.83f)
                quadraticTo(w * 0.85f, h * 0.88f, w, h * 0.81f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(backHill, color = AdventureColors.MeadowLight)

            // Front meadow hill
            val frontHill = Path().apply {
                moveTo(0f, h * 0.90f)
                quadraticTo(w * 0.42f, h * 0.82f, w, h * 0.91f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(frontHill, color = AdventureColors.MeadowMid)
        }

        content()
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawCloud(
    center: Offset,
    scale: Float,
) {
    val cloudColor = Color.White.copy(alpha = 0.88f)
    drawCircle(cloudColor, radius = 34f * scale, center = center + Offset(-36f * scale, 8f * scale))
    drawCircle(cloudColor, radius = 44f * scale, center = center + Offset(0f, -6f * scale))
    drawCircle(cloudColor, radius = 32f * scale, center = center + Offset(38f * scale, 10f * scale))
    drawRoundRect(
        color = cloudColor,
        topLeft = center + Offset(-52f * scale, 4f * scale),
        size = Size(106f * scale, 38f * scale),
        cornerRadius = CornerRadius(24f * scale, 24f * scale),
    )
}

/**
 * Large, tactile 3D-beveled button tailored for children aged 4+.
 */
@Composable
fun Chunky3DButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    containerColor: Color = AdventureColors.LeafGreen,
    shadowColor: Color = AdventureColors.LeafGreenShadow,
    contentColor: Color = Color.White,
    enabled: Boolean = true,
    height: Dp = 68.dp,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressOffset by animateDpAsState(
        targetValue = if (isPressed && enabled) 5.dp else 0.dp,
        label = "button_press_offset",
    )

    val actualFaceColor = if (enabled) containerColor else AdventureColors.LockedGray
    val actualShadowColor = if (enabled) shadowColor else AdventureColors.LockedGrayShadow
    val shape = RoundedCornerShape(24.dp)

    Box(
        modifier = modifier
            .height(height + 6.dp)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            ),
    ) {
        // 3D bottom ledge
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .align(Alignment.BottomCenter)
                .clip(shape)
                .background(actualShadowColor),
        )

        // Button top face
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .offset(y = pressOffset)
                .clip(shape)
                .background(actualFaceColor)
                .padding(horizontal = 20.dp),
            contentAlignment = Alignment.Center,
        ) {
            // Subtle glossy top highlight
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .align(Alignment.TopCenter)
                    .padding(top = 5.dp, start = 14.dp, end = 14.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.White.copy(alpha = 0.24f)),
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(30.dp),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                }
                Column(horizontalAlignment = Alignment.Start) {
                    Text(
                        text = text,
                        style = MaterialTheme.typography.labelLarge,
                        color = contentColor,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = contentColor.copy(alpha = 0.92f),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Rounded kid-friendly surface card with soft border and generous padding.
 */
@Composable
fun KidCard(
    modifier: Modifier = Modifier,
    containerColor: Color = AdventureColors.CreamCard,
    borderColor: Color = AdventureColors.CardBorder,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(26.dp),
        color = containerColor,
        border = BorderStroke(2.dp, borderColor),
        shadowElevation = 4.dp,
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content,
        )
    }
}

/**
 * Friendly animated explorer owl mascot drawn natively via Compose Canvas.
 */
@Composable
fun AdventureMascot(
    modifier: Modifier = Modifier,
    size: Dp = 128.dp,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "mascot_bob")
    val bobOffset by infiniteTransition.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "mascot_bob_y",
    )

    Canvas(
        modifier = modifier
            .size(size)
            .offset(y = bobOffset.dp),
    ) {
        val w = this.size.width
        val h = this.size.height

        // Explorer backpack straps / wings
        drawOval(
            color = AdventureColors.OceanBlueShadow,
            topLeft = Offset(w * 0.06f, h * 0.36f),
            size = Size(w * 0.24f, h * 0.42f),
        )
        drawOval(
            color = AdventureColors.OceanBlueShadow,
            topLeft = Offset(w * 0.70f, h * 0.36f),
            size = Size(w * 0.24f, h * 0.42f),
        )

        // Round friendly owl body
        drawOval(
            color = AdventureColors.OceanBlue,
            topLeft = Offset(w * 0.14f, h * 0.18f),
            size = Size(w * 0.72f, h * 0.72f),
        )

        // Cream belly
        drawOval(
            color = AdventureColors.CreamCard,
            topLeft = Offset(w * 0.26f, h * 0.48f),
            size = Size(w * 0.48f, h * 0.38f),
        )

        // Little explorer cap
        drawArc(
            color = AdventureColors.BerryCoral,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset(w * 0.24f, h * 0.07f),
            size = Size(w * 0.52f, h * 0.30f),
        )
        drawCircle(
            color = AdventureColors.SunGold,
            radius = w * 0.06f,
            center = Offset(w * 0.50f, h * 0.09f),
        )

        // Big expressive eyes
        drawCircle(Color.White, radius = w * 0.14f, center = Offset(w * 0.37f, h * 0.41f))
        drawCircle(Color.White, radius = w * 0.14f, center = Offset(w * 0.63f, h * 0.41f))
        drawCircle(AdventureColors.InkDark, radius = w * 0.07f, center = Offset(w * 0.39f, h * 0.41f))
        drawCircle(AdventureColors.InkDark, radius = w * 0.07f, center = Offset(w * 0.61f, h * 0.41f))
        drawCircle(Color.White, radius = w * 0.025f, center = Offset(w * 0.41f, h * 0.39f))
        drawCircle(Color.White, radius = w * 0.025f, center = Offset(w * 0.63f, h * 0.39f))

        // Happy beak
        val beak = Path().apply {
            moveTo(w * 0.45f, h * 0.48f)
            lineTo(w * 0.55f, h * 0.48f)
            lineTo(w * 0.50f, h * 0.58f)
            close()
        }
        drawPath(beak, color = AdventureColors.SunGold)

        // Cute feet
        drawRoundRect(
            color = AdventureColors.Tangerine,
            topLeft = Offset(w * 0.30f, h * 0.86f),
            size = Size(w * 0.16f, h * 0.09f),
            cornerRadius = CornerRadius(12f, 12f),
        )
        drawRoundRect(
            color = AdventureColors.Tangerine,
            topLeft = Offset(w * 0.54f, h * 0.86f),
            size = Size(w * 0.16f, h * 0.09f),
            cornerRadius = CornerRadius(12f, 12f),
        )
    }
}

/**
 * Compact star badge showing stars earned out of maximum stars.
 */
@Composable
fun StarCounterBadge(
    starsEarned: Int,
    maxStars: Int,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = AdventureColors.CreamCard,
        border = BorderStroke(2.dp, AdventureColors.SunGold),
        shadowElevation = 3.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Star,
                contentDescription = "Stars earned",
                tint = AdventureColors.StarYellow,
                modifier = Modifier.size(26.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "$starsEarned / $maxStars",
                style = MaterialTheme.typography.titleMedium,
                color = AdventureColors.InkDark,
                fontWeight = FontWeight.ExtraBold,
            )
        }
    }
}

/**
 * Simple child-friendly top bar with a large circular back button.
 */
@Composable
fun AdventureTopBar(
    title: String,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            onClick = onBackClick,
            shape = CircleShape,
            color = AdventureColors.CreamCard,
            border = BorderStroke(2.dp, AdventureColors.CardBorder),
            shadowElevation = 4.dp,
            modifier = Modifier.size(52.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = AdventureColors.InkDark,
                    modifier = Modifier.size(28.dp),
                )
            }
        }
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = AdventureColors.InkDark,
            fontWeight = FontWeight.ExtraBold,
        )
    }
}
