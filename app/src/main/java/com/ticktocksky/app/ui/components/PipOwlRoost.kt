package com.ticktocksky.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.ticktocksky.app.model.ClockMath
import com.ticktocksky.app.model.PipHat
import com.ticktocksky.app.model.PipMood
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class PipRoostSize(val widthDp: Int, val heightDp: Int) {
    COMPACT(136, 70),
    STANDARD(176, 94),
    LARGE(204, 110)
}

/**
 * Pure procedural Compose Canvas companion: Pip the Owl, perched cleanly on a cozy wooden roost
 * ABOVE the clock dial so Pip never overlaps or competes with hand-length discrimination.
 */
@Composable
fun PipOwlRoost(
    totalMinutes: Float,
    hat: PipHat,
    isCelebrating: Boolean,
    wiggleCounter: Int,
    onTapPip: () -> Unit,
    roostSize: PipRoostSize = PipRoostSize.STANDARD,
    modifier: Modifier = Modifier
) {
    val mood = ClockMath.pipMoodForTime(totalMinutes, isCelebrating)
    val hourAngleRad = Math.toRadians(ClockMath.hourAngleDegrees(totalMinutes).toDouble())

    val infiniteTransition = rememberInfiniteTransition(label = "pip_idle")
    val breathe by infiniteTransition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pip_breathe"
    )
    val sparklePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pip_celebrate_sparkle"
    )

    var isWiggling by remember { mutableStateOf(false) }
    LaunchedEffect(wiggleCounter) {
        if (wiggleCounter > 0) {
            isWiggling = true
            delay(480L)
            isWiggling = false
        }
    }

    val hopOffset by animateFloatAsState(
        targetValue = when {
            isCelebrating -> -10f
            isWiggling -> -6f
            else -> 0f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "pip_hop"
    )

    val wingLift by animateFloatAsState(
        targetValue = when {
            isCelebrating -> 32f
            isWiggling -> 22f
            mood == PipMood.WAKING -> 18f
            else -> 0f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "pip_wings"
    )

    val interactionSource = remember { MutableInteractionSource() }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .width(roostSize.widthDp.dp)
            .height(roostSize.heightDp.dp)
            .semantics { contentDescription = "Pip the Owl. Tap to say hello!" }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onTapPip
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val baseY = size.height * 0.78f
            val scale = density * (size.height / (94f * density)).coerceIn(0.68f, 1.22f)
            val bobY = (breathe * 1.8f + hopOffset) * scale

            // 1. Cozy wooden treehouse branch + soft undershadow + warm sunlight highlight
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.14f),
                topLeft = Offset(cx - 62f * scale, baseY + 7f * scale),
                size = Size(124f * scale, 9f * scale),
                cornerRadius = CornerRadius(5f * scale, 5f * scale)
            )
            drawRoundRect(
                color = Color(0xFF7B4A27),
                topLeft = Offset(cx - 64f * scale, baseY + 4f * scale),
                size = Size(128f * scale, 10f * scale),
                cornerRadius = CornerRadius(5f * scale, 5f * scale)
            )
            drawRoundRect(
                color = Color(0xFF9C663D),
                topLeft = Offset(cx - 60f * scale, baseY + 5f * scale),
                size = Size(120f * scale, 3.2f * scale),
                cornerRadius = CornerRadius(2f * scale, 2f * scale)
            )
            // Left & right cozy green leaves on branch
            drawOval(
                color = Color(0xFF4CAF50),
                topLeft = Offset(cx - 72f * scale, baseY - 2f * scale),
                size = Size(18f * scale, 10f * scale)
            )
            drawOval(
                color = Color(0xFF66BB6A),
                topLeft = Offset(cx + 54f * scale, baseY - 3f * scale),
                size = Size(18f * scale, 10f * scale)
            )

            // 2. Celebration sparkle confetti burst around roost
            if (isCelebrating) {
                val confettiColors = listOf(
                    Color(0xFFFFD166),
                    Color(0xFFFF6B6B),
                    Color(0xFF4ECDC4),
                    Color(0xFFA78BFA),
                    Color(0xFFFF9F1C)
                )
                for (i in 0 until 10) {
                    val angle = (-170.0 + i * 19.0) * PI / 180.0
                    val dist = (42f + 14f * sparklePhase) * scale
                    val px = cx + cos(angle).toFloat() * dist
                    val py = (baseY - 24f * scale) + sin(angle).toFloat() * dist
                    drawCircle(
                        color = confettiColors[i % confettiColors.size],
                        radius = (3.4f + (i % 2) * 1.2f) * scale,
                        center = Offset(px, py)
                    )
                }
            }

            val bodyCx = cx
            val bodyCy = baseY - 23f * scale + bobY

            // 3. Cute little orange feet gripping the branch
            drawCircle(Color(0xFFF49D37), radius = 3.5f * scale, center = Offset(bodyCx - 9f * scale, baseY + 3f * scale))
            drawCircle(Color(0xFFF49D37), radius = 3.5f * scale, center = Offset(bodyCx + 9f * scale, baseY + 3f * scale))

            // 4. Left & Right animated wings
            rotate(degrees = -(10f + wingLift + breathe * 2f), pivot = Offset(bodyCx - 20f * scale, bodyCy)) {
                drawOval(
                    color = Color(0xFF8A5434),
                    topLeft = Offset(bodyCx - 31f * scale, bodyCy - 9f * scale),
                    size = Size(15f * scale, 26f * scale)
                )
            }
            rotate(degrees = (10f + wingLift + breathe * 2f), pivot = Offset(bodyCx + 20f * scale, bodyCy)) {
                drawOval(
                    color = Color(0xFF8A5434),
                    topLeft = Offset(bodyCx + 16f * scale, bodyCy - 9f * scale),
                    size = Size(15f * scale, 26f * scale)
                )
            }

            // 5. Owl ear tufts
            val leftEar = Path().apply {
                moveTo(bodyCx - 20f * scale, bodyCy - 20f * scale)
                lineTo(bodyCx - 24f * scale, bodyCy - 33f * scale)
                lineTo(bodyCx - 10f * scale, bodyCy - 26f * scale)
                close()
            }
            val rightEar = Path().apply {
                moveTo(bodyCx + 20f * scale, bodyCy - 20f * scale)
                lineTo(bodyCx + 24f * scale, bodyCy - 33f * scale)
                lineTo(bodyCx + 10f * scale, bodyCy - 26f * scale)
                close()
            }
            drawPath(leftEar, Color(0xFF9E623F))
            drawPath(rightEar, Color(0xFF9E623F))

            // 6. Plump Owl Body & Cream Belly
            drawOval(
                color = Color(0xFFA86A45),
                topLeft = Offset(bodyCx - 24f * scale, bodyCy - 27f * scale),
                size = Size(48f * scale, 51f * scale)
            )
            drawOval(
                color = Color(0xFFFFF1DA),
                topLeft = Offset(bodyCx - 15f * scale, bodyCy - 4f * scale),
                size = Size(30f * scale, 25f * scale)
            )
            // Soft belly feather V-marks
            val featherColor = Color(0xFFD5A982)
            for (row in 0..1) {
                val fy = bodyCy + (5f + row * 7f) * scale
                for (col in -1..1) {
                    val fx = bodyCx + col * 7f * scale
                    drawArc(
                        color = featherColor,
                        startAngle = 20f,
                        sweepAngle = 140f,
                        useCenter = false,
                        topLeft = Offset(fx - 3f * scale, fy - 2f * scale),
                        size = Size(6f * scale, 4f * scale),
                        style = Stroke(width = 1.4f * scale, cap = StrokeCap.Round)
                    )
                }
            }

            // 7. Expressive Owl Eyes (track hand angle slightly, sleep at night, happy crescents on win!)
            val eyeY = bodyCy - 12f * scale
            val leftEyeX = bodyCx - 9.5f * scale
            val rightEyeX = bodyCx + 9.5f * scale
            val eyeR = 8.5f * scale

            // White eye rings
            drawCircle(Color(0xFFFFFCF5), radius = eyeR, center = Offset(leftEyeX, eyeY))
            drawCircle(Color(0xFFFFFCF5), radius = eyeR, center = Offset(rightEyeX, eyeY))

            when (mood) {
                PipMood.SLEEPY -> {
                    // Cozy closed sleeping arcs + floating sleepy dot cues
                    for (ex in listOf(leftEyeX, rightEyeX)) {
                        drawArc(
                            color = Color(0xFF2B2118),
                            startAngle = 15f,
                            sweepAngle = 150f,
                            useCenter = false,
                            topLeft = Offset(ex - 5f * scale, eyeY - 3f * scale),
                            size = Size(10f * scale, 7f * scale),
                            style = Stroke(width = 2.2f * scale, cap = StrokeCap.Round)
                        )
                    }
                    // Tiny dreamy sleep bubbles drifting up
                    val drift = (breathe + 1f) * 3f * scale
                    drawCircle(Color(0xFFFFF8DC).copy(alpha = 0.75f), 2.5f * scale, Offset(bodyCx + 32f * scale, bodyCy - 20f * scale - drift))
                    drawCircle(Color(0xFFFFF8DC).copy(alpha = 0.55f), 3.6f * scale, Offset(bodyCx + 38f * scale, bodyCy - 29f * scale - drift))
                }
                PipMood.CELEBRATING -> {
                    // Joyful smiling crescent eyes!
                    for (ex in listOf(leftEyeX, rightEyeX)) {
                        drawArc(
                            color = Color(0xFF2B2118),
                            startAngle = 195f,
                            sweepAngle = 150f,
                            useCenter = false,
                            topLeft = Offset(ex - 5f * scale, eyeY - 3f * scale),
                            size = Size(10f * scale, 7f * scale),
                            style = Stroke(width = 2.4f * scale, cap = StrokeCap.Round)
                        )
                    }
                    // Rosy happy cheeks
                    drawCircle(Color(0xFFFF8FA3).copy(alpha = 0.55f), 4f * scale, Offset(leftEyeX - 5f * scale, eyeY + 6f * scale))
                    drawCircle(Color(0xFFFF8FA3).copy(alpha = 0.55f), 4f * scale, Offset(rightEyeX + 5f * scale, eyeY + 6f * scale))
                }
                else -> {
                    // Pupils subtly looking toward where the clock hand points!
                    val lookX = (sin(hourAngleRad).toFloat() * 1.8f) * scale
                    val lookY = (0.8f - cos(hourAngleRad).toFloat() * 1.1f) * scale
                    for (ex in listOf(leftEyeX, rightEyeX)) {
                        drawCircle(Color(0xFF1F2433), radius = 4.6f * scale, center = Offset(ex + lookX, eyeY + lookY))
                        drawCircle(Color.White, radius = 1.7f * scale, center = Offset(ex + lookX - 1.5f * scale, eyeY + lookY - 1.5f * scale))
                    }
                    if (mood == PipMood.PLAYFUL || isWiggling) {
                        drawCircle(Color(0xFFFF9AA2).copy(alpha = 0.45f), 3.5f * scale, Offset(leftEyeX - 5f * scale, eyeY + 6f * scale))
                        drawCircle(Color(0xFFFF9AA2).copy(alpha = 0.45f), 3.5f * scale, Offset(rightEyeX + 5f * scale, eyeY + 6f * scale))
                    }
                }
            }

            // 8. Cute orange diamond beak
            val beak = Path().apply {
                moveTo(bodyCx, bodyCy - 8.5f * scale)
                lineTo(bodyCx + 4.5f * scale, bodyCy - 4f * scale)
                lineTo(bodyCx, bodyCy + 1.5f * scale)
                lineTo(bodyCx - 4.5f * scale, bodyCy - 4f * scale)
                close()
            }
            drawPath(beak, Color(0xFFF6A024))

            // 9. Procedural Hat perched atop Pip's head!
            drawPipHat(hat = hat, headCx = bodyCx, headTopY = bodyCy - 24f * scale, scale = scale)
        }
    }
}

internal fun DrawScope.drawPipHat(hat: PipHat, headCx: Float, headTopY: Float, scale: Float) {
    when (hat) {
        PipHat.NONE -> Unit

        PipHat.NIGHTCAP -> {
            val cap = Path().apply {
                moveTo(headCx - 16f * scale, headTopY + 3f * scale)
                quadraticTo(headCx - 4f * scale, headTopY - 22f * scale, headCx + 22f * scale, headTopY - 11f * scale)
                quadraticTo(headCx + 8f * scale, headTopY - 3f * scale, headCx + 15f * scale, headTopY + 3f * scale)
                close()
            }
            drawPath(cap, Color(0xFF3949AB))
            // Fuzzy brim
            drawRoundRect(
                color = Color(0xFFFFF8E1),
                topLeft = Offset(headCx - 18f * scale, headTopY),
                size = Size(36f * scale, 6f * scale),
                cornerRadius = CornerRadius(3f * scale, 3f * scale)
            )
            // Dangling golden pom-pom
            drawCircle(Color(0xFFFFD54F), radius = 4.2f * scale, center = Offset(headCx + 23f * scale, headTopY - 10f * scale))
        }

        PipHat.CHEF -> {
            drawCircle(Color.White, radius = 9f * scale, center = Offset(headCx - 8f * scale, headTopY - 9f * scale))
            drawCircle(Color.White, radius = 10.5f * scale, center = Offset(headCx, headTopY - 12f * scale))
            drawCircle(Color.White, radius = 9f * scale, center = Offset(headCx + 8f * scale, headTopY - 9f * scale))
            drawRoundRect(
                color = Color(0xFFF3F6FA),
                topLeft = Offset(headCx - 14f * scale, headTopY - 5f * scale),
                size = Size(28f * scale, 9f * scale),
                cornerRadius = CornerRadius(3f * scale, 3f * scale)
            )
            drawLine(
                color = Color(0xFFE05A2B),
                start = Offset(headCx - 13f * scale, headTopY + 1f * scale),
                end = Offset(headCx + 13f * scale, headTopY + 1f * scale),
                strokeWidth = 2f * scale
            )
        }

        PipHat.CONDUCTOR -> {
            drawRoundRect(
                color = Color(0xFF234B8A),
                topLeft = Offset(headCx - 15f * scale, headTopY - 13f * scale),
                size = Size(30f * scale, 15f * scale),
                cornerRadius = CornerRadius(5f * scale, 5f * scale)
            )
            // Visor brim
            drawRoundRect(
                color = Color(0xFF152C54),
                topLeft = Offset(headCx - 18f * scale, headTopY),
                size = Size(36f * scale, 4.5f * scale),
                cornerRadius = CornerRadius(2.5f * scale, 2.5f * scale)
            )
            // Gold train badge
            drawCircle(Color(0xFFFFD166), radius = 3.5f * scale, center = Offset(headCx, headTopY - 6f * scale))
        }

        PipHat.WIZARD -> {
            val cone = Path().apply {
                moveTo(headCx - 15f * scale, headTopY + 1f * scale)
                lineTo(headCx + 2f * scale, headTopY - 24f * scale)
                lineTo(headCx + 15f * scale, headTopY + 1f * scale)
                close()
            }
            drawPath(cone, Color(0xFF5E35B1))
            drawOval(
                color = Color(0xFF4527A0),
                topLeft = Offset(headCx - 21f * scale, headTopY - 2f * scale),
                size = Size(42f * scale, 7f * scale)
            )
            // Tiny golden stars on hat
            drawCircle(Color(0xFFFFD54F), radius = 2.2f * scale, center = Offset(headCx - 3f * scale, headTopY - 8f * scale))
            drawCircle(Color(0xFFFFD54F), radius = 1.8f * scale, center = Offset(headCx + 4f * scale, headTopY - 14f * scale))
        }

        PipHat.ASTRONAUT -> {
            // Shiny space bubble helmet around Pip's head
            drawCircle(
                color = Color(0xFF90E0EF).copy(alpha = 0.25f),
                radius = 27f * scale,
                center = Offset(headCx, headTopY + 14f * scale)
            )
            drawCircle(
                color = Color(0xFFE0FBFC).copy(alpha = 0.85f),
                radius = 27f * scale,
                center = Offset(headCx, headTopY + 14f * scale),
                style = Stroke(width = 2.4f * scale)
            )
            // Helmet visor reflection glint
            drawArc(
                color = Color.White.copy(alpha = 0.85f),
                startAngle = 210f,
                sweepAngle = 50f,
                useCenter = false,
                topLeft = Offset(headCx - 21f * scale, headTopY - 7f * scale),
                size = Size(42f * scale, 42f * scale),
                style = Stroke(width = 3f * scale, cap = StrokeCap.Round)
            )
        }

        PipHat.CROWN -> {
            val crown = Path().apply {
                moveTo(headCx - 14f * scale, headTopY + 2f * scale)
                lineTo(headCx - 16f * scale, headTopY - 12f * scale)
                lineTo(headCx - 6f * scale, headTopY - 5f * scale)
                lineTo(headCx, headTopY - 16f * scale)
                lineTo(headCx + 6f * scale, headTopY - 5f * scale)
                lineTo(headCx + 16f * scale, headTopY - 12f * scale)
                lineTo(headCx + 14f * scale, headTopY + 2f * scale)
                close()
            }
            drawPath(crown, Color(0xFFFFC300))
            drawPath(crown, Color(0xFFB57A00), style = Stroke(width = 1.5f * scale))
            drawCircle(Color(0xFFE63946), radius = 2.2f * scale, center = Offset(headCx, headTopY - 4f * scale))
            drawCircle(Color(0xFF00B4D8), radius = 1.8f * scale, center = Offset(headCx - 8f * scale, headTopY - 3f * scale))
            drawCircle(Color(0xFF00B4D8), radius = 1.8f * scale, center = Offset(headCx + 8f * scale, headTopY - 3f * scale))
        }
    }
}
