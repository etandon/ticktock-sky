package com.ticktocksky.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

/**
 * Calm, zero-anxiety Days-Practiced Firefly Jar (E8-lite).
 * Adds 1 glowing golden firefly per distinct calendar day played; never resets, zero nags.
 */
@Composable
fun FireflyDayJarCard(
    practicedDaysCount: Int,
    modifier: Modifier = Modifier
) {
    val dayWord = if (practicedDaysCount == 1) "day" else "days"
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF18274A))
            .semantics {
                contentDescription = "Firefly Day Jar: $practicedDaysCount $dayWord played. Fireflies never disappear."
            }
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Canvas(modifier = Modifier.size(width = 56.dp, height = 64.dp)) {
            val w = size.width
            val h = size.height

            // Cozy wooden jar lid
            drawRoundRect(
                color = Color(0xFFB57A42),
                topLeft = Offset(w * 0.22f, h * 0.04f),
                size = Size(w * 0.56f, h * 0.14f),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )
            // Glass jar body
            drawRoundRect(
                color = Color(0xFF233966),
                topLeft = Offset(w * 0.10f, h * 0.18f),
                size = Size(w * 0.80f, h * 0.78f),
                cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
            )
            drawRoundRect(
                color = Color(0xFF8AB4F8).copy(alpha = 0.55f),
                topLeft = Offset(w * 0.10f, h * 0.18f),
                size = Size(w * 0.80f, h * 0.78f),
                cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
                style = Stroke(width = 2.dp.toPx())
            )
            // Glass highlight reflection
            drawLine(
                color = Color.White.copy(alpha = 0.30f),
                start = Offset(w * 0.22f, h * 0.28f),
                end = Offset(w * 0.22f, h * 0.74f),
                strokeWidth = 2.dp.toPx()
            )

            // Glowing fireflies inside the jar (deterministic golden-angle spiral layout!)
            val visibleCount = practicedDaysCount.coerceIn(0, 24)
            for (i in 0 until visibleCount) {
                val angle = i * 2.39996f
                val radiusFrac = 0.12f + (i.toFloat() / 24f) * 0.25f
                val fx = w * 0.50f + cos(angle) * w * radiusFrac
                val fy = h * 0.58f + sin(angle) * h * radiusFrac * 0.85f
                drawCircle(
                    color = Color(0xFFFFE066).copy(alpha = 0.32f),
                    radius = 5.5f * density,
                    center = Offset(fx, fy)
                )
                drawCircle(
                    color = Color(0xFFFFF7B2),
                    radius = 2.3f * density,
                    center = Offset(fx, fy)
                )
            }
        }

        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Pip's Firefly Jar  •  $practicedDaysCount $dayWord",
                style = MaterialTheme.typography.titleMedium,
                color = Color(0xFFFFF4C2)
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = if (practicedDaysCount == 0) {
                    "Play on any day to catch a glowing firefly!"
                } else {
                    "Every day you play adds a firefly that stays forever!"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFD5E2FF)
            )
        }
    }
}
