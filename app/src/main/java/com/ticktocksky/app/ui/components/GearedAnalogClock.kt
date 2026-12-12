package com.ticktocksky.app.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import android.view.HapticFeedbackConstants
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
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.ticktocksky.app.model.ClockMath
import com.ticktocksky.app.model.SkillStage
import com.ticktocksky.app.ui.theme.ClockPalette
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Centerpiece interactive geared analog clock built on pure Jetpack Compose Canvas.
 *
 * Honors all 4 panelist engineering contracts:
 * 1. Single-source continuous totalMinutes (0f..1440f) -> strictly coupled hourAngle & minuteAngle.
 * 2. Stage 1 (Hour Explorers) omits minute hand & :05..:55 badges completely, extending a subtle
 *    translucent rim-tether from the short Hour Arrow to a 56dp outer grab-puck.
 * 3. Gesture isolation: >= 56dp outer grab-puck hitboxes; drag travel > 12dp immediately captures
 *    drag and suppresses all marimba numeral taps.
 * 4. Continuous 60fps drag + bouncy spring settle + CLOCK_TICK haptics + Magic Peek X-Ray layer
 *    (Hour-Zone pizza slices, translucent hub gears, half/quarter arcs, 5-min jump arcs & badges).
 */
@Composable
fun GearedAnalogClock(
    totalMinutes: Float,
    stage: SkillStage,
    palette: ClockPalette,
    isDragging: Boolean,
    isInteractive: Boolean,
    magicPeekEnabled: Boolean,
    highlightHourZone: Int?,
    highlightMinuteArcTo: Int?,
    lastTappedNumber: Int?,
    numberTapCounter: Int,
    onDragStart: () -> Unit,
    onDragDelta: (deltaDegrees: Float, draggingHourHand: Boolean) -> Boolean,
    onDragEnd: () -> Unit,
    onNumberTapped: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current

    // Keep latest callbacks inside pointerInput without resetting ongoing touch gestures
    val currentTotalMinutes by rememberUpdatedState(totalMinutes)
    val currentStage by rememberUpdatedState(stage)
    val currentIsInteractive by rememberUpdatedState(isInteractive)
    val currentOnDragStart by rememberUpdatedState(onDragStart)
    val currentOnDragDelta by rememberUpdatedState(onDragDelta)
    val currentOnDragEnd by rememberUpdatedState(onDragEnd)
    val currentOnNumberTapped by rememberUpdatedState(onNumberTapped)

    // Smooth spring overshoot ONLY on release snap (zero latency during active drag!)
    val animatedSnapMinutes by animateFloatAsState(
        targetValue = totalMinutes,
        animationSpec = spring(
            dampingRatio = 0.58f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "clock_snap_spring"
    )
    // Avoid spring spinning 24h backwards when wrapping across midnight
    val wrapJump = kotlin.math.abs(animatedSnapMinutes - totalMinutes) > 120f
    val renderMinutes = if (isDragging || wrapJump) totalMinutes else animatedSnapMinutes

    val hourAngleDeg = ClockMath.hourAngleDegrees(renderMinutes)
    val minuteAngleDeg = ClockMath.minuteAngleDegrees(renderMinutes)
    val activeHourZone = ClockMath.continuousHourZone(renderMinutes)

    val magicPeekAlpha by animateFloatAsState(
        targetValue = if (magicPeekEnabled || highlightHourZone != null || highlightMinuteArcTo != null) 1f else 0f,
        animationSpec = tween(durationMillis = 280),
        label = "magic_peek_alpha"
    )

    val pulseTransition = rememberInfiniteTransition(label = "coaching_pulse")
    val coachPulse by pulseTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "coach_glow"
    )

    // Brief marimba tap ripple on numeral
    var pulsingNumber by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(numberTapCounter) {
        if (numberTapCounter > 0 && lastTappedNumber != null) {
            pulsingNumber = lastTappedNumber
            delay(360L)
            pulsingNumber = null
        }
    }

    val spokenDescription = "Analog clock showing ${
        ClockMath.spokenTime(renderMinutes, hourOnlyMode = !stage.showMinuteHand)
    }"

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .semantics { contentDescription = spokenDescription }
            .pointerInput(Unit) {
                val dragThresholdPx = 12f * density // Priya's strict 12dp gesture-isolation contract
                val minHitRadiusPx = 56f * density   // Minimum 56dp generous hit radius

                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val outerRadius = minOf(size.width, size.height) * 0.46f
                    val dialRadius = outerRadius * 0.80f
                    val puckOrbitRadius = outerRadius * 0.91f
                    val numeralRadius = dialRadius * 0.70f

                    val stageNow = currentStage
                    val minsNow = currentTotalMinutes
                    val hDeg = ClockMath.hourAngleDegrees(minsNow)
                    val mDeg = ClockMath.minuteAngleDegrees(minsNow)

                    val hourPuckPos = polarOffset(
                        cx, cy,
                        if (!stageNow.showMinuteHand) puckOrbitRadius else dialRadius * 0.54f,
                        hDeg
                    )
                    val minutePuckPos = polarOffset(cx, cy, puckOrbitRadius, mDeg)

                    val distToHourPuck = hypot(down.position.x - hourPuckPos.x, down.position.y - hourPuckPos.y)
                    val distToMinutePuck = hypot(down.position.x - minutePuckPos.x, down.position.y - minutePuckPos.y)
                    val distFromCenter = hypot(down.position.x - cx, down.position.y - cy)

                    // Decide which hand would be dragged if the finger moves > 12dp
                    val draggingHourHand = when {
                        !stageNow.showMinuteHand -> true
                        distToMinutePuck <= minHitRadiusPx -> false
                        distToHourPuck <= minHitRadiusPx && distToHourPuck < distToMinutePuck -> true
                        distFromCenter < dialRadius * 0.52f -> true
                        else -> false
                    }

                    var dragCaptured = false
                    var totalTravel = 0f
                    var lastPos = down.position
                    var prevAngle = angleDegreesFromTop(cx, cy, down.position)

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) {
                            if (dragCaptured) {
                                currentOnDragEnd()
                            } else {
                                // Strictly stationary tap (< 12dp travel): check marimba numerals 1..12!
                                val tappedHour = findTappedNumeral(
                                    touch = down.position,
                                    cx = cx,
                                    cy = cy,
                                    numeralRadius = numeralRadius,
                                    hitRadiusPx = 30f * density
                                )
                                if (tappedHour != null) {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    currentOnNumberTapped(tappedHour)
                                }
                            }
                            break
                        }

                        val stepDist = hypot(
                            change.position.x - lastPos.x,
                            change.position.y - lastPos.y
                        )
                        totalTravel += stepDist
                        lastPos = change.position

                        if (!dragCaptured && currentIsInteractive && totalTravel > dragThresholdPx) {
                            dragCaptured = true
                            currentOnDragStart()
                            prevAngle = angleDegreesFromTop(cx, cy, change.position)
                        }

                        if (dragCaptured && currentIsInteractive) {
                            change.consume()
                            val currAngle = angleDegreesFromTop(cx, cy, change.position)
                            val delta = ClockMath.shortestAngularDelta(prevAngle, currAngle)
                            prevAngle = currAngle
                            if (delta != 0f) {
                                val crossedSnap = currentOnDragDelta(delta, draggingHourHand)
                                if (crossedSnap) {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                }
                            }
                        }
                    }
                }
            }
    ) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val center = Offset(cx, cy)
        val outerRadius = minOf(size.width, size.height) * 0.46f
        val bezelRadius = outerRadius * 0.875f
        val dialRadius = outerRadius * 0.80f
        val puckOrbitRadius = outerRadius * 0.91f
        val numeralRadius = dialRadius * 0.70f

        // 1. Subtle soft drop shadow behind clock bezel
        drawCircle(
            color = Color.Black.copy(alpha = 0.22f),
            radius = bezelRadius + 4f * density,
            center = Offset(cx, cy + 5f * density)
        )

        // 2. Outer cozy wooden/brass bezel & inner rim
        drawCircle(color = palette.bezelOuter, radius = bezelRadius, center = center)
        drawCircle(color = palette.bezelInner, radius = bezelRadius * 0.955f, center = center)
        drawCircle(color = palette.dialSurface, radius = dialRadius, center = center)

        // 3. X-Ray "Magic Peek" Scaffolding Layer (Hour-Zone Pizza Slices, Half/Quarter guides, Hub Gears)
        if (magicPeekAlpha > 0.01f) {
            drawHourZoneSlices(
                center = center,
                dialRadius = dialRadius,
                activeHourZone = activeHourZone,
                highlightHourZone = highlightHourZone,
                alpha = magicPeekAlpha,
                coachPulse = coachPulse,
                palette = palette
            )

            if (stage.showHalfShading) {
                drawArc(
                    color = palette.minuteHand.copy(alpha = 0.14f * magicPeekAlpha),
                    startAngle = -90f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = Offset(cx - dialRadius * 0.96f, cy - dialRadius * 0.96f),
                    size = Size(dialRadius * 1.92f, dialRadius * 1.92f)
                )
            }

            if (stage.showQuarterGuides) {
                // Soft quarter-past (12->3) and quarter-to (9->12) visual cues
                drawArc(
                    color = palette.minuteHand.copy(alpha = 0.18f * magicPeekAlpha),
                    startAngle = -90f,
                    sweepAngle = 90f,
                    useCenter = false,
                    topLeft = Offset(cx - dialRadius * 0.91f, cy - dialRadius * 0.91f),
                    size = Size(dialRadius * 1.82f, dialRadius * 1.82f),
                    style = Stroke(width = 7f * density, cap = StrokeCap.Round)
                )
                drawArc(
                    color = palette.hourHand.copy(alpha = 0.16f * magicPeekAlpha),
                    startAngle = 180f,
                    sweepAngle = 90f,
                    useCenter = false,
                    topLeft = Offset(cx - dialRadius * 0.91f, cy - dialRadius * 0.91f),
                    size = Size(dialRadius * 1.82f, dialRadius * 1.82f),
                    style = Stroke(width = 7f * density, cap = StrokeCap.Round)
                )
            }

            // Translucent interlocking hub gears showing mechanical 12:1 gearing!
            if (stage.showMinuteHand) {
                drawTranslucentHubGears(
                    center = center,
                    dialRadius = dialRadius,
                    hourAngleDeg = hourAngleDeg,
                    minuteAngleDeg = minuteAngleDeg,
                    alpha = magicPeekAlpha,
                    gearColor = palette.gearTint
                )
            }

            // 5-Minute Jump Arcs in Stages 4–5 (strictly omitted in Stage 1!)
            if (stage.showMinuteBadges) {
                val targetArcMinutes = highlightMinuteArcTo ?: ClockMath.minute(renderMinutes)
                drawFiveMinuteJumpArcs(
                    center = center,
                    arcRadius = dialRadius * 0.93f,
                    upToMinutes = targetArcMinutes,
                    alpha = magicPeekAlpha * (if (highlightMinuteArcTo != null) coachPulse else 0.85f),
                    color = palette.minuteHand
                )
            }
        }

        // 4. Tick Marks (Stage 1 shows ONLY clean 12 hour dots; Stages 2–5 show full minute ticks)
        drawDialTicks(
            center = center,
            dialRadius = dialRadius,
            showMinuteTicks = stage.showMinuteHand,
            palette = palette
        )

        // 5. Outer :05..:55 Skip-Count Badges (Stages 4–5 ONLY; strictly omitted in Stage 1!)
        if (stage.showMinuteBadges && magicPeekAlpha > 0.05f) {
            drawOuterMinuteBadges(
                center = center,
                badgeOrbitRadius = bezelRadius * 0.975f,
                alpha = magicPeekAlpha,
                palette = palette
            )
        }

        // 6. Crisp High-Contrast Numerals 1..12 (with marimba tap pulse ring!)
        drawClockNumerals(
            center = center,
            numeralRadius = numeralRadius,
            dialRadius = dialRadius,
            pulsingNumber = pulsingNumber,
            activeHourZone = if (magicPeekAlpha > 0.2f) (highlightHourZone ?: activeHourZone) else null,
            palette = palette
        )

        // 7. Dual-Coded Colorblind-Safe Hands
        // 7a. Stage 1 Translucent Hour-Hand Rim-Tether -> Outer 56dp Grab-Puck
        if (!stage.showMinuteHand) {
            val tetherStart = polarOffset(cx, cy, dialRadius * 0.46f, hourAngleDeg)
            val tetherEnd = polarOffset(cx, cy, puckOrbitRadius, hourAngleDeg)
            drawLine(
                color = palette.hourHand.copy(alpha = 0.45f),
                start = tetherStart,
                end = tetherEnd,
                strokeWidth = 3.5f * density,
                cap = StrokeCap.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f * density, 8f * density))
            )
        }

        // 7b. Short, Chunky Rounded-Arrow HOUR Hand
        drawHourArrowHand(
            center = center,
            angleDeg = hourAngleDeg,
            length = dialRadius * 0.46f,
            color = palette.hourHand,
            dialSurface = palette.dialSurface
        )

        // 7c. Long, Sleek Star-Tipped MINUTE Hand (OMITTED completely in Stage 1!)
        if (stage.showMinuteHand) {
            drawMinuteStarHand(
                center = center,
                angleDeg = minuteAngleDeg,
                length = dialRadius * 0.62f,
                color = palette.minuteHand,
                dialSurface = palette.dialSurface
            )
        }

        // 8. Center golden cap pin
        drawCircle(color = palette.centerHub, radius = 11f * density, center = center)
        drawCircle(color = palette.dialSurface, radius = 4.5f * density, center = center)

        // 9. Oversized Outer Grab-Puck (56dp visual + touch target so fingers never obscure numerals!)
        if (isInteractive) {
            if (!stage.showMinuteHand) {
                // Stage 1: Outer Arrow Grab-Puck for Hour Hand
                val puckCenter = polarOffset(cx, cy, puckOrbitRadius, hourAngleDeg)
                drawOuterGrabPuck(
                    center = puckCenter,
                    color = palette.hourHand,
                    isStar = false,
                    isActiveDrag = isDragging
                )
            } else {
                // Stages 2–5: Outer Star Grab-Puck for geared Minute Hand
                val puckCenter = polarOffset(cx, cy, puckOrbitRadius, minuteAngleDeg)
                drawOuterGrabPuck(
                    center = puckCenter,
                    color = palette.minuteHand,
                    isStar = true,
                    isActiveDrag = isDragging
                )
            }
        }
    }
}

private fun DrawScope.drawHourZoneSlices(
    center: Offset,
    dialRadius: Float,
    activeHourZone: Int,
    highlightHourZone: Int?,
    alpha: Float,
    coachPulse: Float,
    palette: ClockPalette
) {
    val sliceRadius = dialRadius * 0.96f
    val topLeft = Offset(center.x - sliceRadius, center.y - sliceRadius)
    val arcSize = Size(sliceRadius * 2f, sliceRadius * 2f)

    for (hour in 1..12) {
        // Hour 12 owns [0°, 30°) from top -> Canvas startAngle = -90°
        // Hour h owns [(h % 12) * 30°, (h % 12 + 1) * 30°)
        val startAngle = -90f + (hour % 12) * 30f
        val isCoached = highlightHourZone == hour
        val isActive = activeHourZone == hour

        val sliceColor = when {
            isCoached -> palette.hourZoneHighlight.copy(alpha = (0.38f * coachPulse * alpha).coerceIn(0f, 0.55f))
            isActive -> palette.hourZoneHighlight.copy(alpha = 0.26f * alpha)
            hour % 2 == 0 -> palette.hourZoneTintBase.copy(alpha = 0.08f * alpha)
            else -> palette.hourZoneTintBase.copy(alpha = 0.02f * alpha)
        }

        drawArc(
            color = sliceColor,
            startAngle = startAngle,
            sweepAngle = 30f,
            useCenter = true,
            topLeft = topLeft,
            size = arcSize
        )

        // Subtle pizza-slice divider lines so Hour-Zones are unmistakable!
        val dividerRad = Math.toRadians((startAngle).toDouble())
        drawLine(
            color = palette.tickMinor.copy(alpha = 0.25f * alpha),
            start = center,
            end = Offset(
                center.x + cos(dividerRad).toFloat() * sliceRadius,
                center.y + sin(dividerRad).toFloat() * sliceRadius
            ),
            strokeWidth = 1.2f * density
        )

        // Bold glowing outer boundary on active or coached hour-zone!
        if (isCoached || isActive) {
            drawArc(
                color = (if (isCoached) palette.hourHand else palette.hourZoneHighlight)
                    .copy(alpha = (if (isCoached) 0.9f * coachPulse else 0.7f) * alpha),
                startAngle = startAngle + 1f,
                sweepAngle = 28f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = (if (isCoached) 6f else 4f) * density, cap = StrokeCap.Round)
            )
        }
    }
}

private fun DrawScope.drawTranslucentHubGears(
    center: Offset,
    dialRadius: Float,
    hourAngleDeg: Float,
    minuteAngleDeg: Float,
    alpha: Float,
    gearColor: Color
) {
    // Central main gear rotating with hour hand
    drawGearWheel(
        center = center,
        radius = dialRadius * 0.24f,
        teeth = 12,
        rotationDeg = hourAngleDeg,
        color = gearColor.copy(alpha = 0.20f * alpha)
    )
    // Meshing pinion gear rotating in opposite direction with minute hand
    val pinionCenter = Offset(center.x + dialRadius * 0.26f, center.y + dialRadius * 0.16f)
    drawGearWheel(
        center = pinionCenter,
        radius = dialRadius * 0.12f,
        teeth = 8,
        rotationDeg = -minuteAngleDeg * 0.5f,
        color = gearColor.copy(alpha = 0.18f * alpha)
    )
}

private fun DrawScope.drawGearWheel(
    center: Offset,
    radius: Float,
    teeth: Int,
    rotationDeg: Float,
    color: Color
) {
    rotate(degrees = rotationDeg, pivot = center) {
        drawCircle(color = color, radius = radius * 0.82f, center = center, style = Stroke(width = 4.5f * density))
        for (i in 0 until teeth) {
            val angleRad = Math.toRadians((i * (360.0 / teeth)))
            val inner = Offset(
                center.x + cos(angleRad).toFloat() * radius * 0.80f,
                center.y + sin(angleRad).toFloat() * radius * 0.80f
            )
            val outer = Offset(
                center.x + cos(angleRad).toFloat() * radius,
                center.y + sin(angleRad).toFloat() * radius
            )
            drawLine(color = color, start = inner, end = outer, strokeWidth = 5f * density, cap = StrokeCap.Butt)
        }
    }
}

private fun DrawScope.drawFiveMinuteJumpArcs(
    center: Offset,
    arcRadius: Float,
    upToMinutes: Int,
    alpha: Float,
    color: Color
) {
    val hops = (upToMinutes / 5).coerceIn(0, 11)
    val topLeft = Offset(center.x - arcRadius, center.y - arcRadius)
    val arcSize = Size(arcRadius * 2f, arcRadius * 2f)
    for (hop in 0 until hops) {
        val start = -90f + hop * 30f + 4f
        drawArc(
            color = color.copy(alpha = 0.72f * alpha),
            startAngle = start,
            sweepAngle = 22f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = 4.5f * density, cap = StrokeCap.Round)
        )
    }
}

private fun DrawScope.drawDialTicks(
    center: Offset,
    dialRadius: Float,
    showMinuteTicks: Boolean,
    palette: ClockPalette
) {
    val tickOuter = dialRadius * 0.955f
    for (i in 0 until 60) {
        val isHourTick = i % 5 == 0
        if (!isHourTick && !showMinuteTicks) continue

        val deg = i * 6f
        val start = polarOffset(
            center.x, center.y,
            if (isHourTick) dialRadius * 0.895f else dialRadius * 0.92f,
            deg
        )
        val end = polarOffset(center.x, center.y, tickOuter, deg)
        drawLine(
            color = if (isHourTick) palette.tickMajor else palette.tickMinor,
            start = start,
            end = end,
            strokeWidth = (if (isHourTick) 3.2f else 1.5f) * density,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawOuterMinuteBadges(
    center: Offset,
    badgeOrbitRadius: Float,
    alpha: Float,
    palette: ClockPalette
) {
    val paint = Paint().apply {
        isAntiAlias = true
        color = palette.minuteBadgeInk.copy(alpha = alpha).toArgb()
        textAlign = Paint.Align.CENTER
        textSize = 10.5f * density
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val textYOffset = -(paint.descent() + paint.ascent()) / 2f

    for (h in 1..12) {
        val mins = if (h == 12) 0 else h * 5
        val deg = (h % 12) * 30f
        val pos = polarOffset(center.x, center.y, badgeOrbitRadius, deg)

        drawCircle(
            color = palette.minuteBadgeBg.copy(alpha = 0.92f * alpha),
            radius = 12f * density,
            center = pos
        )
        drawContext.canvas.nativeCanvas.drawText(
            ":${mins.toString().padStart(2, '0')}",
            pos.x,
            pos.y + textYOffset,
            paint
        )
    }
}

private fun DrawScope.drawClockNumerals(
    center: Offset,
    numeralRadius: Float,
    dialRadius: Float,
    pulsingNumber: Int?,
    activeHourZone: Int?,
    palette: ClockPalette
) {
    val baseSize = (dialRadius * 0.195f).coerceIn(18f * density, 28f * density)
    val paint = Paint().apply {
        isAntiAlias = true
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    for (hour in 1..12) {
        val deg = (hour % 12) * 30f
        val pos = polarOffset(center.x, center.y, numeralRadius, deg)
        val isPulsing = pulsingNumber == hour
        val isZoneActive = activeHourZone == hour

        if (isPulsing) {
            drawCircle(
                color = palette.hourZoneHighlight.copy(alpha = 0.45f),
                radius = 22f * density,
                center = pos
            )
        } else if (isZoneActive) {
            drawCircle(
                color = palette.hourZoneHighlight.copy(alpha = 0.22f),
                radius = 17f * density,
                center = pos
            )
        }

        paint.color = palette.numeralInk.toArgb()
        paint.textSize = if (isPulsing) baseSize * 1.24f else baseSize
        val yOffset = -(paint.descent() + paint.ascent()) / 2f

        drawContext.canvas.nativeCanvas.drawText(
            hour.toString(),
            pos.x,
            pos.y + yOffset,
            paint
        )
    }
}

private fun DrawScope.drawHourArrowHand(
    center: Offset,
    angleDeg: Float,
    length: Float,
    color: Color,
    dialSurface: Color
) {
    rotate(degrees = angleDeg, pivot = center) {
        val shaftWidth = 11.5f * density
        val shaftTop = center.y - length * 0.78f
        // Chunky rounded shaft
        drawLine(
            color = color,
            start = Offset(center.x, center.y + 10f * density),
            end = Offset(center.x, shaftTop),
            strokeWidth = shaftWidth,
            cap = StrokeCap.Round
        )
        // Unmistakable rounded Arrowhead (colorblind-safe shape cue!)
        val arrowHead = Path().apply {
            moveTo(center.x, center.y - length - 4f * density)
            lineTo(center.x + 12f * density, shaftTop + 5f * density)
            lineTo(center.x - 12f * density, shaftTop + 5f * density)
            close()
        }
        drawPath(arrowHead, color = color)
        drawPath(
            arrowHead,
            color = color,
            style = Stroke(width = 3f * density, join = StrokeJoin.Round)
        )
        // Subtle inner light groove for tactile wood/toy feel
        drawLine(
            color = dialSurface.copy(alpha = 0.35f),
            start = Offset(center.x, center.y - 12f * density),
            end = Offset(center.x, shaftTop + 4f * density),
            strokeWidth = 2.6f * density,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawMinuteStarHand(
    center: Offset,
    angleDeg: Float,
    length: Float,
    color: Color,
    dialSurface: Color
) {
    rotate(degrees = angleDeg, pivot = center) {
        val tipY = center.y - length
        // Long sleek minute shaft
        drawLine(
            color = color,
            start = Offset(center.x, center.y + 14f * density),
            end = Offset(center.x, tipY),
            strokeWidth = 6.5f * density,
            cap = StrokeCap.Round
        )
        // Crisp 5-point Star icon near tip (colorblind-safe dual shape coding!)
        drawFivePointStar(
            center = Offset(center.x, tipY - 2f * density),
            outerRadius = 11f * density,
            innerRadius = 4.8f * density,
            fillColor = color,
            innerDotColor = dialSurface
        )
    }
}

private fun DrawScope.drawOuterGrabPuck(
    center: Offset,
    color: Color,
    isStar: Boolean,
    isActiveDrag: Boolean
) {
    val visualRadius = (if (isActiveDrag) 22f else 19f) * density
    // Glowing outer halo
    drawCircle(
        color = color.copy(alpha = if (isActiveDrag) 0.34f else 0.22f),
        radius = visualRadius + 6f * density,
        center = center
    )
    // Solid tactile grab puck
    drawCircle(color = color, radius = visualRadius, center = center)
    drawCircle(
        color = Color.White.copy(alpha = 0.92f),
        radius = visualRadius,
        center = center,
        style = Stroke(width = 2.8f * density)
    )

    if (isStar) {
        drawFivePointStar(
            center = center,
            outerRadius = 9.5f * density,
            innerRadius = 4.2f * density,
            fillColor = Color.White,
            innerDotColor = color
        )
    } else {
        // Bold touch-grip concentric dot + arrow emblem for Stage 1 Hour Puck
        drawCircle(color = Color.White, radius = 6.5f * density, center = center)
        drawCircle(color = color, radius = 2.8f * density, center = center)
    }
}

private fun DrawScope.drawFivePointStar(
    center: Offset,
    outerRadius: Float,
    innerRadius: Float,
    fillColor: Color,
    innerDotColor: Color
) {
    val path = Path()
    for (i in 0 until 10) {
        val r = if (i % 2 == 0) outerRadius else innerRadius
        val angle = Math.toRadians((-90.0 + i * 36.0))
        val x = center.x + cos(angle).toFloat() * r
        val y = center.y + sin(angle).toFloat() * r
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, color = fillColor)
    drawCircle(color = innerDotColor, radius = innerRadius * 0.42f, center = center)
}

private fun polarOffset(cx: Float, cy: Float, radius: Float, degreesFromTop: Float): Offset {
    val rad = Math.toRadians((degreesFromTop - 90f).toDouble())
    return Offset(
        x = cx + cos(rad).toFloat() * radius,
        y = cy + sin(rad).toFloat() * radius
    )
}

private fun angleDegreesFromTop(cx: Float, cy: Float, pos: Offset): Float {
    val rad = atan2((pos.y - cy).toDouble(), (pos.x - cx).toDouble())
    val degFromRight = Math.toDegrees(rad).toFloat()
    return (degFromRight + 90f + 360f) % 360f
}

private fun findTappedNumeral(
    touch: Offset,
    cx: Float,
    cy: Float,
    numeralRadius: Float,
    hitRadiusPx: Float
): Int? {
    var bestHour: Int? = null
    var bestDist = hitRadiusPx
    for (hour in 1..12) {
        val pos = polarOffset(cx, cy, numeralRadius, (hour % 12) * 30f)
        val dist = hypot(touch.x - pos.x, touch.y - pos.y)
        if (dist < bestDist) {
            bestDist = dist
            bestHour = hour
        }
    }
    return bestHour
}
