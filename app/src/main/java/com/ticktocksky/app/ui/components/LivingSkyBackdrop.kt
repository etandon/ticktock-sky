package com.ticktocksky.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.lerp
import com.ticktocksky.app.model.ClockMath
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Procedural 60fps living dawn-to-night sky driven continuously by [totalMinutes] (0f..1440f).
 * Renders smoothly interpolated sky gradients, arcing Sun & Moon, twinkling stars,
 * drifting clouds, fireflies, and storybook meadow hills with zero bitmap assets.
 */
@Composable
fun LivingSkyBackdrop(
    totalMinutes: Float,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "sky_ambient")
    val driftPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "cloud_drift"
    )
    val twinklePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "star_twinkle"
    )

    val norm = ClockMath.normalizeMinutes(totalMinutes)
    val hourFloat = norm / 60f // 0f..24f

    val skyColors = computeSkyColors(hourFloat)
    val nightStrength = computeNightStrength(hourFloat)
    val daylightStrength = 1f - nightStrength
    val backHillPath = remember { Path() }
    val frontHillPath = remember { Path() }
    val cloudPath = remember { Path() }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        // 1. Sky Gradient
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(skyColors.top, skyColors.mid, skyColors.bottom)
            ),
            size = size
        )

        // 2. Twinkling Starfield (fades in smoothly during twilight & night)
        if (nightStrength > 0.05f) {
            STAR_COORDS.forEachIndexed { idx, (sx, sy, radiusScale) ->
                val twinkle = 0.55f + 0.45f * sin(twinklePhase + idx * 1.15f)
                val alpha = (nightStrength * twinkle).coerceIn(0f, 1f)
                drawCircle(
                    color = Color(0xFFFFF7D6).copy(alpha = alpha),
                    radius = (1.8f + radiusScale * 2.2f) * density,
                    center = Offset(w * sx, h * sy)
                )
            }
        }

        // 3. Arcing Sun (5:30 AM .. 6:45 PM) — aspect-aware framing so sun sits in open sky!
        val isLandscapeCanvas = w > h
        if (hourFloat in 5.25f..19.0f) {
            val sunT = ((hourFloat - 5.25f) / (19.0f - 5.25f)).coerceIn(0f, 1f)
            val sunX = if (isLandscapeCanvas) w * (0.48f + sunT * 0.44f) else w * (0.12f + sunT * 0.76f)
            val arcY = sin(sunT * PI).toFloat()
            val sunY = if (isLandscapeCanvas) h * (0.36f - arcY * 0.20f) else h * (0.34f - arcY * 0.16f)
            val sunAlpha = (sin(sunT * PI).toFloat() * 1.6f).coerceIn(0f, 1f)

            // Warm outer glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFFE57F).copy(alpha = 0.55f * sunAlpha),
                        Color(0xFFFFCA3A).copy(alpha = 0.18f * sunAlpha),
                        Color.Transparent
                    ),
                    center = Offset(sunX, sunY),
                    radius = 58f * density
                ),
                radius = 58f * density,
                center = Offset(sunX, sunY)
            )
            // Sun core
            drawCircle(
                color = Color(0xFFFFD95A).copy(alpha = sunAlpha),
                radius = 22f * density,
                center = Offset(sunX, sunY)
            )
            drawCircle(
                color = Color(0xFFFFF4B8).copy(alpha = 0.9f * sunAlpha),
                radius = 15f * density,
                center = Offset(sunX, sunY)
            )
        }

        // 4. Arcing Crescent Moon (6:15 PM .. 6:15 AM)
        val moonProgress = when {
            hourFloat >= 18.25f -> (hourFloat - 18.25f) / 12.0f
            hourFloat <= 6.25f -> (hourFloat + 5.75f) / 12.0f
            else -> -1f
        }
        if (moonProgress in 0f..1f) {
            val moonX = if (isLandscapeCanvas) w * (0.50f + moonProgress * 0.40f) else w * (0.14f + moonProgress * 0.72f)
            val arcY = sin(moonProgress * PI).toFloat()
            val moonY = if (isLandscapeCanvas) h * (0.34f - arcY * 0.18f) else h * (0.32f - arcY * 0.15f)
            val moonAlpha = (sin(moonProgress * PI).toFloat() * 1.8f).coerceIn(0f, 1f)

            // Moon halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFEBF4FF).copy(alpha = 0.35f * moonAlpha),
                        Color.Transparent
                    ),
                    center = Offset(moonX, moonY),
                    radius = 44f * density
                ),
                radius = 44f * density,
                center = Offset(moonX, moonY)
            )
            // Crescent moon using overlapping sky-matched circle
            val moonRadius = 17f * density
            drawCircle(
                color = Color(0xFFFFF8DC).copy(alpha = moonAlpha),
                radius = moonRadius,
                center = Offset(moonX, moonY)
            )
            drawCircle(
                color = lerp(skyColors.top, skyColors.mid, 0.3f).copy(alpha = moonAlpha),
                radius = moonRadius * 0.86f,
                center = Offset(moonX + moonRadius * 0.42f, moonY - moonRadius * 0.14f)
            )
        }

        // 5. Soft Drifting Storybook Clouds
        val cloudColor = lerp(
            Color(0xFF3E4F82).copy(alpha = 0.28f),
            Color(0xFFFFFFFF).copy(alpha = 0.72f),
            daylightStrength
        )
        drawFluffyCloud(
            center = Offset(((w * 0.18f + driftPhase * w * 1.25f) % (w * 1.25f)) - w * 0.12f, h * 0.16f),
            scale = density * 0.95f,
            color = cloudColor,
            path = cloudPath
        )
        drawFluffyCloud(
            center = Offset(((w * 0.72f + driftPhase * w * 1.15f) % (w * 1.25f)) - w * 0.12f, h * 0.23f),
            scale = density * 0.75f,
            color = cloudColor.copy(alpha = cloudColor.alpha * 0.82f),
            path = cloudPath
        )

        // 6. Rolling Storybook Meadow Hills at bottom
        val backHillColor = lerp(Color(0xFF19363A), Color(0xFF68B66E), daylightStrength)
        val frontHillColor = lerp(Color(0xFF12292E), Color(0xFF4CA157), daylightStrength)

        backHillPath.reset()
        backHillPath.moveTo(0f, h * 0.84f)
        backHillPath.quadraticTo(w * 0.28f, h * 0.76f, w * 0.56f, h * 0.83f)
        backHillPath.quadraticTo(w * 0.82f, h * 0.89f, w, h * 0.80f)
        backHillPath.lineTo(w, h)
        backHillPath.lineTo(0f, h)
        backHillPath.close()
        drawPath(backHillPath, color = backHillColor)

        frontHillPath.reset()
        frontHillPath.moveTo(0f, h * 0.89f)
        frontHillPath.quadraticTo(w * 0.35f, h * 0.83f, w * 0.68f, h * 0.90f)
        frontHillPath.quadraticTo(w * 0.88f, h * 0.94f, w, h * 0.87f)
        frontHillPath.lineTo(w, h)
        frontHillPath.lineTo(0f, h)
        frontHillPath.close()
        drawPath(frontHillPath, color = frontHillColor)

        // 7. Gentle Floating Golden Fireflies at Dusk & Night
        if (nightStrength > 0.25f) {
            FIREFLY_COORDS.forEachIndexed { idx, (fx, fy) ->
                val bobX = cos(twinklePhase * 0.7f + idx * 1.9f) * 10f * density
                val bobY = sin(twinklePhase * 0.9f + idx * 1.3f) * 8f * density
                val pulse = 0.4f + 0.6f * sin(twinklePhase * 1.4f + idx * 2.1f)
                val center = Offset(w * fx + bobX, h * fy + bobY)
                drawCircle(
                    color = Color(0xFFFFE66D).copy(alpha = 0.28f * nightStrength * pulse),
                    radius = 9f * density,
                    center = center
                )
                drawCircle(
                    color = Color(0xFFFFF59D).copy(alpha = 0.9f * nightStrength * pulse),
                    radius = 2.6f * density,
                    center = center
                )
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawFluffyCloud(
    center: Offset,
    scale: Float,
    color: Color,
    path: Path
) {
    val x = center.x
    val y = center.y
    path.reset()
    path.moveTo(x - 30f * scale, y + 16f * scale)
    path.cubicTo(
        x - 42f * scale, y + 16f * scale,
        x - 44f * scale, y - 4f * scale,
        x - 26f * scale, y - 6f * scale
    )
    path.cubicTo(
        x - 24f * scale, y - 24f * scale,
        x + 4f * scale, y - 28f * scale,
        x + 12f * scale, y - 10f * scale
    )
    path.cubicTo(
        x + 28f * scale, y - 14f * scale,
        x + 42f * scale, y - 1f * scale,
        x + 34f * scale, y + 12f * scale
    )
    path.cubicTo(
        x + 32f * scale, y + 16f * scale,
        x + 24f * scale, y + 16f * scale,
        x + 18f * scale, y + 16f * scale
    )
    path.close()
    drawPath(path, color = color)
}

private data class SkyColors(
    val top: Color,
    val mid: Color,
    val bottom: Color
)

private val NIGHT_SKY = SkyColors(Color(0xFF0E173B), Color(0xFF1C2C5E), Color(0xFF2B3F75))
private val DAWN_SKY = SkyColors(Color(0xFF4F67B0), Color(0xFFF39C7B), Color(0xFFFFE1A8))
private val MORNING_SKY = SkyColors(Color(0xFF2A85DE), Color(0xFF6BC2FA), Color(0xFFD1EEFF))
private val AFTERNOON_SKY = SkyColors(Color(0xFF2179D4), Color(0xFF5EB8F5), Color(0xFFC2E7FF))
private val SUNSET_SKY = SkyColors(Color(0xFF443F85), Color(0xFFEC7A58), Color(0xFFFFCC7A))

private fun lerpSky(a: SkyColors, b: SkyColors, t: Float): SkyColors {
    val clamped = t.coerceIn(0f, 1f)
    return SkyColors(
        top = lerp(a.top, b.top, clamped),
        mid = lerp(a.mid, b.mid, clamped),
        bottom = lerp(a.bottom, b.bottom, clamped)
    )
}

private fun computeSkyColors(hourFloat: Float): SkyColors = when {
    hourFloat < 4.5f -> NIGHT_SKY
    hourFloat < 6.5f -> lerpSky(NIGHT_SKY, DAWN_SKY, (hourFloat - 4.5f) / 2.0f)
    hourFloat < 8.5f -> lerpSky(DAWN_SKY, MORNING_SKY, (hourFloat - 6.5f) / 2.0f)
    hourFloat < 15.5f -> lerpSky(MORNING_SKY, AFTERNOON_SKY, (hourFloat - 8.5f) / 7.0f)
    hourFloat < 18.25f -> lerpSky(AFTERNOON_SKY, SUNSET_SKY, (hourFloat - 15.5f) / 2.75f)
    hourFloat < 20.25f -> lerpSky(SUNSET_SKY, NIGHT_SKY, (hourFloat - 18.25f) / 2.0f)
    else -> NIGHT_SKY
}

private fun computeNightStrength(hourFloat: Float): Float = when {
    hourFloat < 5.0f -> 1f
    hourFloat < 7.25f -> 1f - (hourFloat - 5.0f) / 2.25f
    hourFloat < 17.75f -> 0f
    hourFloat < 20.0f -> (hourFloat - 17.75f) / 2.25f
    else -> 1f
}

private val STAR_COORDS = listOf(
    Triple(0.10f, 0.08f, 0.9f),
    Triple(0.22f, 0.14f, 0.6f),
    Triple(0.34f, 0.07f, 1.0f),
    Triple(0.47f, 0.12f, 0.5f),
    Triple(0.61f, 0.09f, 0.8f),
    Triple(0.75f, 0.06f, 1.0f),
    Triple(0.88f, 0.13f, 0.7f),
    Triple(0.15f, 0.24f, 0.5f),
    Triple(0.83f, 0.25f, 0.8f),
    Triple(0.92f, 0.20f, 0.5f),
    Triple(0.06f, 0.19f, 0.7f),
    Triple(0.54f, 0.20f, 0.6f)
)

private val FIREFLY_COORDS = listOf(
    Pair(0.14f, 0.82f),
    Pair(0.32f, 0.88f),
    Pair(0.76f, 0.85f),
    Pair(0.88f, 0.79f)
)
