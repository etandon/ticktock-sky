package com.ticktocksky.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ticktocksky.app.model.ChimePack
import com.ticktocksky.app.model.ClockTheme
import com.ticktocksky.app.model.DialStyle
import com.ticktocksky.app.model.PipHat
import com.ticktocksky.app.ui.icons.AppIcons
import com.ticktocksky.app.ui.theme.ClockPalettes
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ToyboxSheet(
    totalStars: Int,
    practicedDaysCount: Int,
    selectedHat: PipHat,
    selectedTheme: ClockTheme,
    selectedDialStyle: DialStyle,
    selectedChimePack: ChimePack,
    lockedItemNotice: String?,
    onSelectHat: (PipHat) -> Unit,
    onSelectTheme: (ClockTheme) -> Unit,
    onSelectDialStyle: (DialStyle) -> Unit,
    onSelectChimePack: (ChimePack) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val nextUnlockStars = listOf(
        PipHat.entries.map { it.starsRequired },
        ClockTheme.entries.map { it.starsRequired },
        DialStyle.entries.map { it.starsRequired },
        ChimePack.entries.map { it.starsRequired }
    ).flatten().filter { it > totalStars }.minOrNull()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFFFFFDF6)
    ) {
        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 32.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Pip's Hat & Clocksmith Box",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color(0xFF1C2A44)
                        )
                        Text(
                            text = if (nextUnlockStars != null) {
                                val delta = nextUnlockStars - totalStars
                                "Next reward in $delta ${if (delta == 1) "star" else "stars"}!"
                            } else {
                                "Every single reward unlocked!"
                            },
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = Color(0xFF0A6C7A)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color(0xFFFFF0C2)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = AppIcons.Star,
                                contentDescription = "Stars",
                                tint = Color(0xFFC47A00),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "$totalStars",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color(0xFF5A3700)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                // E8-lite: Calm Days-Practiced Firefly Jar
                FireflyDayJarCard(practicedDaysCount = practicedDaysCount)

                AnimatedVisibility(visible = lockedItemNotice != null) {
                    lockedItemNotice?.let { notice ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFFFFF3D9),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp)
                        ) {
                            Text(
                                text = "⭐ $notice",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color(0xFF4A2E00),
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(18.dp))

                // Section 1: Pip's Hats with miniature procedural Canvas hat previews (UX-6!)
                Text(
                    text = "Pip's Hats",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color(0xFF1C2A44)
                )
                Spacer(Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    PipHat.entries.forEach { hat ->
                        ToyboxVisualCard(
                            title = hat.displayName,
                            unlocked = totalStars >= hat.starsRequired,
                            selected = selectedHat == hat,
                            starsRequired = hat.starsRequired,
                            preview = { MiniPipHatPreview(hat = hat) },
                            onClick = { onSelectHat(hat) }
                        )
                    }
                }

                Spacer(Modifier.height(22.dp))

                // Section 2: High-Contrast Clock Color Themes
                Text(
                    text = "High-Contrast Clock Colors",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color(0xFF1C2A44)
                )
                Spacer(Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ClockTheme.entries.forEach { theme ->
                        val pal = ClockPalettes.forTheme(theme)
                        ToyboxVisualCard(
                            title = theme.displayName,
                            unlocked = totalStars >= theme.starsRequired,
                            selected = selectedTheme == theme,
                            starsRequired = theme.starsRequired,
                            preview = {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(pal.bezelOuter)
                                        .padding(3.dp)
                                        .clip(CircleShape)
                                        .background(pal.dialSurface)
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Box(Modifier.size(6.dp).clip(CircleShape).background(pal.hourHand))
                                        Box(Modifier.size(6.dp).clip(CircleShape).background(pal.minuteHand))
                                    }
                                }
                            },
                            onClick = { onSelectTheme(theme) }
                        )
                    }
                }

                Spacer(Modifier.height(22.dp))

                // Section 3 (E3 + UX-6): Real-World Wall Clocks with miniature Canvas dial previews!
                Text(
                    text = "Real-World Wall Clocks",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color(0xFF1C2A44)
                )
                Text(
                    text = "Practice reading classroom, minimalist & Roman wall clocks!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFF4A5A75)
                )
                Spacer(Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val activePalette = ClockPalettes.forTheme(selectedTheme)
                    DialStyle.entries.forEach { style ->
                        ToyboxVisualCard(
                            title = style.displayName,
                            unlocked = totalStars >= style.starsRequired,
                            selected = selectedDialStyle == style,
                            starsRequired = style.starsRequired,
                            preview = {
                                MiniDialStylePreview(
                                    style = style,
                                    bezelColor = activePalette.bezelOuter,
                                    dialColor = activePalette.dialSurface,
                                    inkColor = activePalette.numeralInk,
                                    hourColor = if (style.monochromeHands) activePalette.numeralInk else activePalette.hourHand,
                                    minuteColor = if (style.monochromeHands) activePalette.numeralInk else activePalette.minuteHand
                                )
                            },
                            onClick = { onSelectDialStyle(style) }
                        )
                    }
                }

                Spacer(Modifier.height(22.dp))

                // Section 4: Synthesized Musical Chime Packs
                Text(
                    text = "Musical Chime Sounds",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color(0xFF1C2A44)
                )
                Spacer(Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ChimePack.entries.forEach { pack ->
                        val unlocked = totalStars >= pack.starsRequired
                        ToyboxVisualCard(
                            title = pack.displayName,
                            unlocked = unlocked,
                            selected = selectedChimePack == pack,
                            starsRequired = pack.starsRequired,
                            preview = {
                                Icon(
                                    imageVector = AppIcons.MusicNote,
                                    contentDescription = null,
                                    tint = if (unlocked) Color(0xFF0A6C7A) else Color(ClockPalettes.TOYBOX_LOCKED_INK_ARGB),
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            onClick = { onSelectChimePack(pack) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniPipHatPreview(hat: PipHat) {
    Canvas(modifier = Modifier.size(30.dp)) {
        val cx = size.width / 2f
        val cy = size.height * 0.64f
        val s = size.width / 64f
        // Cozy mini Pip head silhouette wearing the exact procedural hat!
        drawCircle(Color(0xFFA86A45), radius = 14f * s, center = Offset(cx, cy))
        drawCircle(Color(0xFFFFFCF5), radius = 4.2f * s, center = Offset(cx - 5f * s, cy - 1f * s))
        drawCircle(Color(0xFFFFFCF5), radius = 4.2f * s, center = Offset(cx + 5f * s, cy - 1f * s))
        drawCircle(Color(0xFF1F2433), radius = 2.1f * s, center = Offset(cx - 5f * s, cy - 1f * s))
        drawCircle(Color(0xFF1F2433), radius = 2.1f * s, center = Offset(cx + 5f * s, cy - 1f * s))
        drawPipHat(hat = hat, headCx = cx, headTopY = cy - 12f * s, scale = s * 0.68f)
    }
}

@Composable
private fun MiniDialStylePreview(
    style: DialStyle,
    bezelColor: Color,
    dialColor: Color,
    inkColor: Color,
    hourColor: Color,
    minuteColor: Color
) {
    Canvas(modifier = Modifier.size(30.dp)) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = size.minDimension / 2f
        drawCircle(bezelColor, radius = r, center = Offset(cx, cy))
        drawCircle(dialColor, radius = r * 0.80f, center = Offset(cx, cy))

        // Distinct marker ticks matching each real-world dial style
        val count = if (style == DialStyle.MINIMAL_12_3_6_9) 4 else 12
        val stepDeg = 360.0 / count
        for (i in 0 until count) {
            val rad = Math.toRadians(i * stepDeg - 90.0)
            val isCardinal = (i * stepDeg).toInt() % 90 == 0
            val innerR = r * if (style == DialStyle.ROMAN && isCardinal) 0.50f else 0.56f
            val outerR = r * 0.72f
            drawLine(
                color = inkColor,
                start = Offset(cx + cos(rad).toFloat() * innerR, cy + sin(rad).toFloat() * innerR),
                end = Offset(cx + cos(rad).toFloat() * outerR, cy + sin(rad).toFloat() * outerR),
                strokeWidth = (if (isCardinal) 1.8f else 1.0f) * density,
                cap = StrokeCap.Round
            )
        }
        // Mini 10:10 iconic hands
        drawLine(
            color = hourColor,
            start = Offset(cx, cy),
            end = Offset(cx - r * 0.34f, cy - r * 0.22f),
            strokeWidth = 2.2f * density,
            cap = StrokeCap.Round
        )
        drawLine(
            color = minuteColor,
            start = Offset(cx, cy),
            end = Offset(cx + r * 0.42f, cy - r * 0.28f),
            strokeWidth = 1.5f * density,
            cap = StrokeCap.Round
        )
        drawCircle(inkColor, radius = 1.6f * density, center = Offset(cx, cy))
        if (style == DialStyle.ROMAN) {
            drawCircle(inkColor.copy(alpha = 0.22f), radius = r * 0.48f, center = Offset(cx, cy), style = Stroke(width = 0.9f * density))
        }
    }
}

@Composable
private fun ToyboxVisualCard(
    title: String,
    unlocked: Boolean,
    selected: Boolean,
    starsRequired: Int,
    preview: @Composable () -> Unit,
    onClick: () -> Unit
) {
    val bg = when {
        selected -> Color(0xFFD2F3F7)
        unlocked -> Color(0xFFF5EFE4)
        else -> Color(ClockPalettes.TOYBOX_LOCKED_BG_ARGB)
    }
    val lockedInk = Color(ClockPalettes.TOYBOX_LOCKED_INK_ARGB)
    val borderColor = if (selected) Color(0xFF0A6C7A) else Color(0xFFD0C7B7)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(bg)
            .border(width = if (selected) 2.5.dp else 1.dp, color = borderColor, shape = RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .semantics {
                contentDescription = when {
                    selected -> "$title, selected"
                    unlocked -> "$title, unlocked"
                    else -> "$title, locked, requires $starsRequired stars"
                }
            }
            .padding(horizontal = 12.dp, vertical = 9.dp)
    ) {
        preview()
        Spacer(Modifier.width(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = if (unlocked) Color(0xFF1C2A44) else lockedInk
        )
        Spacer(Modifier.width(8.dp))
        if (selected) {
            Icon(
                imageVector = AppIcons.CheckCircle,
                contentDescription = "Selected",
                tint = Color(0xFF0A6C7A),
                modifier = Modifier.size(18.dp)
            )
        } else if (!unlocked) {
            Icon(
                imageVector = AppIcons.Lock,
                contentDescription = "Locked",
                tint = lockedInk,
                modifier = Modifier.size(14.dp)
            )
            Spacer(Modifier.width(3.dp))
            Text(
                text = "★$starsRequired",
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                color = lockedInk
            )
        }
    }
}
