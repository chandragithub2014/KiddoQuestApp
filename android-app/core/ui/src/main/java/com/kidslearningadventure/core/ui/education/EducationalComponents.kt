package com.kidslearningadventure.core.ui.education

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kidslearningadventure.core.ui.components.Chunky3DButton
import com.kidslearningadventure.core.ui.components.KidCard
import com.kidslearningadventure.core.ui.theme.AdventureColors

/**
 * Displays live educational score alongside the passing target.
 */
@Composable
fun ScoreDisplay(
    score: Int,
    passingThreshold: Int,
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
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Star,
                contentDescription = "Score",
                tint = AdventureColors.StarYellow,
                modifier = Modifier.size(22.dp),
            )
            Text(
                text = "Score: $score",
                style = MaterialTheme.typography.titleMedium,
                color = AdventureColors.InkDark,
                fontWeight = FontWeight.ExtraBold,
            )
            Text(
                text = "(Goal $passingThreshold)",
                style = MaterialTheme.typography.bodyMedium,
                color = AdventureColors.InkMuted,
            )
        }
    }
}

/**
 * Animated kid-friendly question progress bar with current question index.
 */
@Composable
fun EducationalProgressIndicator(
    currentQuestionNumber: Int,
    totalQuestions: Int,
    modifier: Modifier = Modifier,
) {
    val safeTotal = totalQuestions.coerceAtLeast(1)
    val clampedCurrent = currentQuestionNumber.coerceIn(1, safeTotal)
    val animatedFraction by animateFloatAsState(
        targetValue = clampedCurrent.toFloat() / safeTotal.toFloat(),
        animationSpec = tween(durationMillis = 350),
        label = "question_progress",
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Question $clampedCurrent of $safeTotal",
                style = MaterialTheme.typography.titleMedium,
                color = AdventureColors.InkDark,
                fontWeight = FontWeight.ExtraBold,
            )
            Text(
                text = "${(animatedFraction * 100).toInt()}%",
                style = MaterialTheme.typography.bodyMedium,
                color = AdventureColors.OceanBlueShadow,
                fontWeight = FontWeight.Bold,
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color.White.copy(alpha = 0.85f)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedFraction.coerceIn(0.05f, 1f))
                    .height(14.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(AdventureColors.LeafGreen),
            )
        }
    }
}

/**
 * Interactive offline voice bar that displays the instruction and replays audio on tap.
 */
@Composable
fun VoiceInstruction(
    instructionText: String,
    onReplayAudio: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onReplayAudio,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = AdventureColors.CreamCard,
        border = BorderStroke(2.dp, AdventureColors.OceanBlue),
        shadowElevation = 3.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = CircleShape,
                color = AdventureColors.OceanBlue,
                modifier = Modifier.size(44.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = "Replay voice instruction",
                        tint = Color.White,
                        modifier = Modifier.size(26.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = instructionText,
                    style = MaterialTheme.typography.titleMedium,
                    color = AdventureColors.InkDark,
                )
                Text(
                    text = "Tap to hear again",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AdventureColors.OceanBlueShadow,
                )
            }
        }
    }
}

/**
 * Reusable question container card used across Levels 2, 4, 6, 8, and 10.
 */
@Composable
fun QuestionDisplay(
    modifier: Modifier = Modifier,
    headline: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    KidCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(18.dp),
    ) {
        if (!headline.isNullOrBlank()) {
            Text(
                text = headline,
                style = MaterialTheme.typography.headlineMedium,
                color = AdventureColors.InkDark,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(12.dp))
        }
        content()
    }
}

/**
 * Animated correct / incorrect answer feedback banner with a clear Next button.
 */
@Composable
fun AnswerFeedback(
    visible: Boolean,
    isCorrect: Boolean,
    headline: String,
    detailMessage: String,
    isLastQuestion: Boolean,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
        modifier = modifier.fillMaxWidth(),
    ) {
        val bgColor = if (isCorrect) Color(0xFFE1FBE4) else Color(0xFFFFEFE6)
        val borderColor = if (isCorrect) AdventureColors.LeafGreen else AdventureColors.Tangerine
        val accentColor = if (isCorrect) AdventureColors.LeafGreenShadow else AdventureColors.TangerineShadow

        Surface(
            shape = RoundedCornerShape(24.dp),
            color = bgColor,
            border = BorderStroke(2.5.dp, borderColor),
            shadowElevation = 5.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = if (isCorrect) Icons.Rounded.CheckCircle else Icons.Rounded.Lightbulb,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(34.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = headline,
                            style = MaterialTheme.typography.titleLarge,
                            color = AdventureColors.InkDark,
                        )
                        Text(
                            text = detailMessage,
                            style = MaterialTheme.typography.bodyLarge,
                            color = AdventureColors.InkMuted,
                        )
                    }
                }

                Chunky3DButton(
                    text = if (isLastQuestion) "See My Stars!" else "Next Question",
                    icon = Icons.AutoMirrored.Rounded.ArrowForward,
                    containerColor = if (isCorrect) AdventureColors.LeafGreen else AdventureColors.OceanBlue,
                    shadowColor = if (isCorrect) AdventureColors.LeafGreenShadow else AdventureColors.OceanBlueShadow,
                    onClick = onContinue,
                    modifier = Modifier.fillMaxWidth(),
                    height = 60.dp,
                )
            }
        }
    }
}

/**
 * Large touch-friendly numeric keypad for Missing Number (Level 2) and Count the Objects (Level 6).
 */
@Composable
fun NumberKeyboard(
    onDigitPress: (Int) -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    onSubmit: () -> Unit,
    submitEnabled: Boolean,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val rows = listOf(
        listOf(1, 2, 3),
        listOf(4, 5, 6),
        listOf(7, 8, 9),
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        rows.forEach { rowDigits ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                rowDigits.forEach { digit ->
                    KeypadButton(
                        label = "$digit",
                        enabled = enabled,
                        containerColor = AdventureColors.CreamCard,
                        borderColor = AdventureColors.OceanBlue,
                        contentColor = AdventureColors.InkDark,
                        onClick = { onDigitPress(digit) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            KeypadIconButton(
                icon = Icons.Rounded.Clear,
                contentDescription = "Clear",
                enabled = enabled,
                containerColor = Color(0xFFFFECEA),
                borderColor = AdventureColors.BerryCoral,
                tint = AdventureColors.BerryCoralShadow,
                onClick = onClear,
                modifier = Modifier.weight(1f),
            )
            KeypadButton(
                label = "0",
                enabled = enabled,
                containerColor = AdventureColors.CreamCard,
                borderColor = AdventureColors.OceanBlue,
                contentColor = AdventureColors.InkDark,
                onClick = { onDigitPress(0) },
                modifier = Modifier.weight(1f),
            )
            KeypadIconButton(
                icon = Icons.AutoMirrored.Rounded.Backspace,
                contentDescription = "Backspace",
                enabled = enabled,
                containerColor = Color(0xFFFFF4E3),
                borderColor = AdventureColors.Tangerine,
                tint = AdventureColors.TangerineShadow,
                onClick = onBackspace,
                modifier = Modifier.weight(1f),
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        Chunky3DButton(
            text = "Check Answer",
            icon = Icons.Rounded.Check,
            containerColor = AdventureColors.LeafGreen,
            shadowColor = AdventureColors.LeafGreenShadow,
            enabled = enabled && submitEnabled,
            onClick = onSubmit,
            modifier = Modifier.fillMaxWidth(),
            height = 62.dp,
        )
    }
}

/**
 * Kid-friendly alphabetical A–Z keyboard with large touch targets for Image-Based Spelling (Level 8).
 */
@Composable
fun AlphabetKeyboard(
    onLetterPress: (Char) -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    onSubmit: () -> Unit,
    submitEnabled: Boolean,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val letterRows = listOf(
        listOf('A', 'B', 'C', 'D', 'E', 'F', 'G'),
        listOf('H', 'I', 'J', 'K', 'L', 'M', 'N'),
        listOf('O', 'P', 'Q', 'R', 'S', 'T', 'U'),
        listOf('V', 'W', 'X', 'Y', 'Z'),
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        letterRows.forEachIndexed { rowIndex, rowChars ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                rowChars.forEach { char ->
                    KeypadButton(
                        label = char.toString(),
                        enabled = enabled,
                        containerColor = AdventureColors.CreamCard,
                        borderColor = AdventureColors.GrapePurple,
                        contentColor = AdventureColors.InkDark,
                        onClick = { onLetterPress(char) },
                        modifier = Modifier.weight(1f),
                        heightDp = 48,
                    )
                }

                if (rowIndex == 3) {
                    KeypadIconButton(
                        icon = Icons.AutoMirrored.Rounded.Backspace,
                        contentDescription = "Backspace",
                        enabled = enabled,
                        containerColor = Color(0xFFFFF4E3),
                        borderColor = AdventureColors.Tangerine,
                        tint = AdventureColors.TangerineShadow,
                        onClick = onBackspace,
                        modifier = Modifier.weight(1f),
                        heightDp = 48,
                    )
                    KeypadIconButton(
                        icon = Icons.Rounded.Clear,
                        contentDescription = "Clear",
                        enabled = enabled,
                        containerColor = Color(0xFFFFECEA),
                        borderColor = AdventureColors.BerryCoral,
                        tint = AdventureColors.BerryCoralShadow,
                        onClick = onClear,
                        modifier = Modifier.weight(1f),
                        heightDp = 48,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Chunky3DButton(
            text = "Check Spelling",
            icon = Icons.Rounded.Check,
            containerColor = AdventureColors.LeafGreen,
            shadowColor = AdventureColors.LeafGreenShadow,
            enabled = enabled && submitEnabled,
            onClick = onSubmit,
            modifier = Modifier.fillMaxWidth(),
            height = 60.dp,
        )
    }
}

@Composable
private fun KeypadButton(
    label: String,
    enabled: Boolean,
    containerColor: Color,
    borderColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    heightDp: Int = 56,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (enabled) containerColor else Color(0xFFEDF2F7),
        border = BorderStroke(2.dp, if (enabled) borderColor else AdventureColors.LockedGray),
        shadowElevation = if (enabled) 3.dp else 0.dp,
        modifier = modifier
            .height(heightDp.dp)
            .clickable(enabled = enabled, onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleLarge,
                color = if (enabled) contentColor else AdventureColors.InkMuted,
                fontWeight = FontWeight.ExtraBold,
            )
        }
    }
}

@Composable
private fun KeypadIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    enabled: Boolean,
    containerColor: Color,
    borderColor: Color,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    heightDp: Int = 56,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (enabled) containerColor else Color(0xFFEDF2F7),
        border = BorderStroke(2.dp, if (enabled) borderColor else AdventureColors.LockedGray),
        shadowElevation = if (enabled) 3.dp else 0.dp,
        modifier = modifier
            .height(heightDp.dp)
            .clickable(enabled = enabled, onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (enabled) tint else AdventureColors.InkMuted,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}
