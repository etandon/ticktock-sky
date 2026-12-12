package com.ticktocksky.app.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.graphics.Brush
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
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import com.ticktocksky.app.model.ClockMath
import com.ticktocksky.app.model.DialStyle
import com.ticktocksky.app.model.SkillStage
import com.ticktocksky.app.ui.theme.ClockPalette
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private enum class ActiveDragHand {
    HOUR,
    MINUTE
}

/**
 * Centerpiece interactive geared analog clock built on pure Jetpack Compose Canvas.
 *
 * Sprint 1 (F-A2 + E2) hardening:
 * 1. Modular Animatable settle eliminates spring wrap-teleport glitches on midnight wraps & quest jumps.
 * 2. Dynamic outerRadius inset guarantees 28dp active drag halo NEVER clips on 360dp phones.
 * 3. Center dead-zone (18dp) prevents 180-degree (6h) hub singularities; fair overlap selection picks
 *    strictly closer puck; inner-hub drag highlights the Hour Hand instead of enlarging Minute Puck.
 * 4. Cached Paint/Typeface/Path and idle-gated coachPulse eliminate per-frame allocations & idle drain.
 * 5. Destination Rule arc (9 -> 12 -> next hour house) clarifies the "quarter to" misconception.
 * 6. TalkBack masks exact clock time when [maskReadAnswer] is true (unsolved READ_CLOCK puzzle).
 */
@Composable
fun GearedAnalogClock(
    totalMinutes: Float,
    stage: SkillStage,
    palette: ClockPalette,
    dialStyle: DialStyle = DialStyle.ARABIC,
    use24HourFormat: Boolean = false,
    isDragging: Boolean,
    isInteractive: Boolean,
    showFirstDragCue: Boolean = false,
    magicPeekEnabled: Boolean,
    highlightHourZone: Int?,
    highlightMinuteArcTo: Int?,
    highlightDestinationHour: Int? = null,
    elapsedStartMinutes: Float? = null,
    elapsedTargetDeltaMinutes: Int = 0,
    maskReadAnswer: Boolean = false,
    lastTappedNumber: Int?,
    numberTapCounter: Int,
    onDragStart: () -> Unit,
    onDragDelta: (deltaDegrees: Float, draggingHourHand: Boolean) -> Boolean,
    onDragEnd: () -> Unit,
    onNumberTapped: (Int) -> Unit,
    onAccessibilityStep: (forward: Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val view = LocalView.current

    val currentTotalMinutes by rememberUpdatedState(totalMinutes)
    val currentStage by rememberUpdatedState(stage)
    val currentIsInteractive by rememberUpdatedState(isInteractive)
    val currentOnDragStart by rememberUpdatedState(onDragStart)
    val currentOnDragDelta by rememberUpdatedState(onDragDelta)
    val currentOnDragEnd by rememberUpdatedState(onDragEnd)
    val currentOnNumberTapped by rememberUpdatedState(onNumberTapped)

    var activeDragHand by remember { mutableStateOf<ActiveDragHand?>(null) }

    // Modular Animatable settle: zero latency during drag, shortest-path spring on release,
    // clean snap on large quest jumps (> 90 min) so hands NEVER teleport backward!
    val animatedMinutes = remember { Animatable(totalMinutes) }
    LaunchedEffect(totalMinutes, isDragging) {
        if (isDragging) {
            animatedMinutes.snapTo(totalMinutes)
        } else {
            val delta = ClockMath.shortestMinuteDelta(animatedMinutes.value, totalMinutes)
            if (abs(delta) > 90f || abs(delta) < 0.05f) {
                animatedMinutes.snapTo(totalMinutes)
            } else {
                animatedMinutes.animateTo(
                    targetValue = animatedMinutes.value + delta,
                    animationSpec = spring(
                        dampingRatio = 0.58f,
                        stiffness = Spring.StiffnessMedium
                    )
                )
                animatedMinutes.snapTo(ClockMath.normalizeMinutes(animatedMinutes.value))
            }
        }
    }

    val isCoachingActive = highlightHourZone != null ||
        highlightMinuteArcTo != null ||
        highlightDestinationHour != null

    val magicPeekAlphaState = animateFloatAsState(
        targetValue = if (magicPeekEnabled || isCoachingActive) 1f else 0f,
        animationSpec = tween(durationMillis = 280),
        label = "magic_peek_alpha"
    )

    // Gate infinite coaching pulse ONLY while coaching highlights are active (0fps idle overhead!)
    val coachPulseValue = if (isCoachingActive) {
        val pulseTransition = rememberInfiniteTransition(label = "coaching_pulse")
        pulseTransition.animateFloat(
            initialValue = 0.58f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 650, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "coach_glow"
        ).value
    } else {
        1f
    }

    // UX-3: Calm one-time breathing discoverability cue around grab-puck; unmounts after first drag (0fps idle!)
    val firstDragCuePhase = if (showFirstDragCue && isInteractive && !isDragging) {
        val cueTransition = rememberInfiniteTransition(label = "first_drag_cue")
        cueTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "drag_cue_breathe"
        ).value
    } else {
        -1f
    }

    // Brief marimba tap ripple on numeral
    var pulsingNumber by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(numberTapCounter) {
        if (numberTapCounter > 0 && lastTappedNumber != null) {
            pulsingNumber = lastTappedNumber
            delay(360L)
            pulsingNumber = null
        }
    }

    // Cached Paint, Typeface & reusable Paths (zero per-frame allocations!)
    val boldTypeface = remember { Typeface.create(Typeface.DEFAULT, Typeface.BOLD) }
    val numeralPaint = remember(boldTypeface) {
        Paint().apply {
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
            typeface = boldTypeface
        }
    }
    val badgePaint = remember(boldTypeface) {
        Paint().apply {
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
            typeface = boldTypeface
        }
    }
    val reusableArrowPath = remember { Path() }
    val reusableStarPath = remember { Path() }

    val spokenDescription = if (maskReadAnswer) {
        "Analog clock puzzle. Look at the hands to tell Pip the time."
    } else {
        "Analog clock showing ${
            ClockMath.spokenTime(totalMinutes, hourOnlyMode = !stage.showMinuteHand)
        }"
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .aspectRatio(1f, matchHeightConstraintsFirst = false)
            .semantics {
                contentDescription = spokenDescription
                if (isInteractive && !maskReadAnswer) {
                    customActions = listOf(
                        CustomAccessibilityAction("Advance clock forward") {
                            onAccessibilityStep(true)
                            true
                        },
                        CustomAccessibilityAction("Rewind clock backward") {
                            onAccessibilityStep(false)
                            true
                        }
                    )
                }
            }
            .pointerInput(Unit) {
                val dragThresholdPx = 12f * density
                val minHitRadiusPx = 56f * density
                val centerDeadZonePx = 18f * density

                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val halfMin = minOf(size.width, size.height) / 2f
                    val puckHaloMargin = 29f * density
                    val puckOrbitRadius = (halfMin - puckHaloMargin).coerceAtLeast(halfMin * 0.72f)
                    val outerRadius = puckOrbitRadius / 0.91f
                    val dialRadius = outerRadius * 0.80f
                    val numeralRadius = dialRadius * 0.70f

                    val stageNow = currentStage
                    val minsNow = currentTotalMinutes
                    val hDeg = ClockMath.hourAngleDegrees(minsNow)
                    val mDeg = ClockMath.minuteAngleDegrees(minsNow)

                    val hourPuckPos = polarOffset(
                        cx, cy,
                        if (!stageNow.showMinuteHand) puckOrbitRadius else dialRadius * 0.46f,
                        hDeg
                    )
                    val minutePuckPos = polarOffset(cx, cy, puckOrbitRadius, mDeg)

                    val distToHourPuck = hypot(down.position.x - hourPuckPos.x, down.position.y - hourPuckPos.y)
                    val distToMinutePuck = hypot(down.position.x - minutePuckPos.x, down.position.y - minutePuckPos.y)
                    val distFromCenter = hypot(down.position.x - cx, down.position.y - cy)

                    // Fair overlap selection: when both pucks are within hit radius, pick strictly closer!
                    val draggingHourHand = when {
                        !stageNow.showMinuteHand -> true
                        distToMinutePuck <= minHitRadiusPx && distToHourPuck <= minHitRadiusPx ->
                            distToHourPuck < distToMinutePuck
                        distToMinutePuck <= minHitRadiusPx -> false
                        distToHourPuck <= minHitRadiusPx -> true
                        distFromCenter < dialRadius * 0.50f -> true
                        else -> false
                    }

                    var dragCaptured = false
                    var totalTravel = 0f
                    var lastPos = down.position
                    var inDeadZone = distFromCenter < centerDeadZonePx
                    var prevAngle = angleDegreesFromTop(cx, cy, down.position)

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) {
                            if (dragCaptured) {
                                activeDragHand = null
                                currentOnDragEnd()
                            } else {
                                // Strictly stationary tap (< 12dp travel): check marimba numerals 1..12
                                val tappedHour = findTappedNumeral(
                                    touch = down.position,
                                    cx = cx,
                                    cy = cy,
                                    numeralRadius = numeralRadius,
                                    hitRadiusPx = (dialRadius * 0.24f).coerceIn(22f * density, 32f * density)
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
                            activeDragHand = if (draggingHourHand) ActiveDragHand.HOUR else ActiveDragHand.MINUTE
                            currentOnDragStart()
                            val currentDist = hypot(change.position.x - cx, change.position.y - cy)
                            inDeadZone = currentDist < centerDeadZonePx
                            prevAngle = angleDegreesFromTop(cx, cy, change.position)
                        }

                        if (dragCaptured && currentIsInteractive) {
                            change.consume()
                            val currentDist = hypot(change.position.x - cx, change.position.y - cy)
                            if (currentDist < centerDeadZonePx) {
                                // Pause angle delta inside hub dead-zone so swiping across center never jumps 6h!
                                inDeadZone = true
                            } else {
                                val currAngle = angleDegreesFromTop(cx, cy, change.position)
                                if (inDeadZone) {
                                    // Smoothly re-anchor angle on leaving hub dead-zone
                                    inDeadZone = false
                                    prevAngle = currAngle
                                } else {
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
                    activeDragHand = null
                }
            }
    ) {
        val renderMinutes = ClockMath.normalizeMinutes(
            if (isDragging) totalMinutes else animatedMinutes.value
        )
        val hourAngleDeg = ClockMath.hourAngleDegrees(renderMinutes)
        val minuteAngleDeg = ClockMath.minuteAngleDegrees(renderMinutes)
        val activeHourZone = ClockMath.continuousHourZone(renderMinutes)
        val magicPeekAlpha = magicPeekAlphaState.value

        val cx = size.width / 2f
        val cy = size.height / 2f
        val center = Offset(cx, cy)
        val halfMin = minOf(size.width, size.height) / 2f
        val estDialRadius = halfMin * 0.72f
        val puckBaseRadius = (estDialRadius * 0.155f).coerceIn(15f * density, 26f * density)
        val puckHaloMargin = puckBaseRadius + 11f * density
        val puckOrbitRadius = (halfMin - puckHaloMargin).coerceAtLeast(halfMin * 0.72f)
        val outerRadius = puckOrbitRadius / 0.91f
        val bezelRadius = outerRadius * 0.875f
        val dialRadius = outerRadius * 0.80f
        val numeralRadius = dialRadius * 0.70f

        // 1. UX-2: Soft layered radial ambient shadow behind clock bezel
        val shadowRadius = bezelRadius + 12f * density
        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.78f to Color.Black.copy(alpha = 0.22f),
                    0.92f to Color.Black.copy(alpha = 0.09f),
                    1.0f to Color.Transparent
                ),
                center = Offset(cx, cy + 7f * density),
                radius = shadowRadius
            ),
            radius = shadowRadius,
            center = Offset(cx, cy + 7f * density)
        )

        // 2. UX-2: Sculpted top-lit wooden/brass bezel & recessed dial rim
        drawCircle(
            brush = Brush.verticalGradient(
                colors = listOf(palette.bezelInner, palette.bezelOuter),
                startY = cy - bezelRadius,
                endY = cy + bezelRadius
            ),
            radius = bezelRadius,
            center = center
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.22f),
            radius = bezelRadius - 1.5f * density,
            center = center,
            style = Stroke(width = 2.2f * density)
        )
        drawCircle(color = palette.bezelInner, radius = bezelRadius * 0.948f, center = center)
        drawCircle(color = palette.dialSurface, radius = dialRadius, center = center)
        // Subtle recessed inner rim depth
        drawCircle(
            color = Color.Black.copy(alpha = 0.08f),
            radius = dialRadius - 1.5f * density,
            center = center,
            style = Stroke(width = 3f * density)
        )

        // 3. X-Ray "Magic Peek" Scaffolding Layer
        if (magicPeekAlpha > 0.01f) {
            drawHourZoneSlices(
                center = center,
                dialRadius = dialRadius,
                activeHourZone = activeHourZone,
                highlightHourZone = highlightHourZone,
                alpha = magicPeekAlpha,
                coachPulse = coachPulseValue,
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
                drawArc(
                    color = palette.minuteHand.copy(alpha = 0.18f * magicPeekAlpha),
                    startAngle = -90f,
                    sweepAngle = 90f,
                    useCenter = false,
                    topLeft = Offset(cx - dialRadius * 0.91f, cy - dialRadius * 0.91f),
                    size = Size(dialRadius * 1.82f, dialRadius * 1.82f),
                    style = Stroke(width = (dialRadius * 0.055f).coerceIn(4f * density, 7f * density), cap = StrokeCap.Round)
                )
                drawArc(
                    color = palette.hourHand.copy(alpha = 0.16f * magicPeekAlpha),
                    startAngle = 180f,
                    sweepAngle = 90f,
                    useCenter = false,
                    topLeft = Offset(cx - dialRadius * 0.91f, cy - dialRadius * 0.91f),
                    size = Size(dialRadius * 1.82f, dialRadius * 1.82f),
                    style = Stroke(width = (dialRadius * 0.055f).coerceIn(4f * density, 7f * density), cap = StrokeCap.Round)
                )
            }

            // E2: Destination Rule Arc for "quarter to" (9 -> 12 + pulsing next hour house marker!)
            if (highlightDestinationHour != null) {
                val destArcRadius = dialRadius * 0.89f
                drawArc(
                    color = palette.hourZoneHighlight.copy(alpha = (0.85f * coachPulseValue * magicPeekAlpha).coerceIn(0f, 1f)),
                    startAngle = 180f,
                    sweepAngle = 90f,
                    useCenter = false,
                    topLeft = Offset(cx - destArcRadius, cy - destArcRadius),
                    size = Size(destArcRadius * 2f, destArcRadius * 2f),
                    style = Stroke(
                        width = (dialRadius * 0.06f).coerceIn(4.5f * density, 7.5f * density),
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f * density, 7f * density))
                    )
                )
                val destPos = polarOffset(cx, cy, numeralRadius, (highlightDestinationHour % 12) * 30f)
                drawCircle(
                    color = palette.minuteHand.copy(alpha = 0.28f * coachPulseValue * magicPeekAlpha),
                    radius = (dialRadius * 0.17f).coerceIn(14f * density, 22f * density),
                    center = destPos
                )
                drawCircle(
                    color = palette.minuteHand.copy(alpha = 0.85f * coachPulseValue * magicPeekAlpha),
                    radius = (dialRadius * 0.17f).coerceIn(14f * density, 22f * density),
                    center = destPos,
                    style = Stroke(width = 2.4f * density)
                )
            }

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

            if (stage.showMinuteBadges) {
                val targetArcMinutes = highlightMinuteArcTo ?: ClockMath.minute(renderMinutes)
                drawFiveMinuteJumpArcs(
                    center = center,
                    arcRadius = dialRadius * 0.93f,
                    upToMinutes = targetArcMinutes,
                    alpha = magicPeekAlpha * (if (highlightMinuteArcTo != null) coachPulseValue else 0.85f),
                    color = palette.minuteHand
                )
            }
        }

        // 3b. E4: Concrete Elapsed Time ("Time-Jump") Ghost Start-Hand & Swept Duration Wedge!
        if (elapsedStartMinutes != null && elapsedTargetDeltaMinutes > 0 && stage.showMinuteHand) {
            val startMinDeg = ClockMath.minuteAngleDegrees(elapsedStartMinutes)
            val sweepDeg = (elapsedTargetDeltaMinutes * 6f).coerceAtMost(359.5f)
            val wedgeRadius = dialRadius * 0.92f
            val wedgeTopLeft = Offset(cx - wedgeRadius, cy - wedgeRadius)
            val wedgeSize = Size(wedgeRadius * 2f, wedgeRadius * 2f)

            drawArc(
                color = palette.minuteHand.copy(alpha = 0.22f),
                startAngle = startMinDeg - 90f,
                sweepAngle = sweepDeg,
                useCenter = true,
                topLeft = wedgeTopLeft,
                size = wedgeSize
            )
            drawArc(
                color = palette.minuteHand.copy(alpha = 0.78f),
                startAngle = startMinDeg - 90f,
                sweepAngle = sweepDeg,
                useCenter = false,
                topLeft = wedgeTopLeft,
                size = wedgeSize,
                style = Stroke(
                    width = 5f * density,
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f * density, 6f * density))
                )
            )
            // Translucent ghost start minute hand showing where the Time-Jump began
            val ghostEnd = polarOffset(cx, cy, dialRadius * 0.60f, startMinDeg)
            drawLine(
                color = palette.minuteHand.copy(alpha = 0.42f),
                start = center,
                end = ghostEnd,
                strokeWidth = 5f * density,
                cap = StrokeCap.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f * density, 6f * density))
            )
        }

        // 4. Tick Marks
        drawDialTicks(
            center = center,
            dialRadius = dialRadius,
            showMinuteTicks = stage.showMinuteHand,
            palette = palette
        )

        // 5. Outer :05..:55 Skip-Count Badges (Stages 4–5 ONLY)
        if (stage.showMinuteBadges && magicPeekAlpha > 0.05f) {
            drawOuterMinuteBadges(
                center = center,
                badgeOrbitRadius = bezelRadius * 0.975f,
                dialRadius = dialRadius,
                alpha = magicPeekAlpha,
                palette = palette,
                paint = badgePaint
            )
        }

        // 5b. UX-2: Draw Stage 1 rim-tether strictly BEHIND numerals so it never occludes "8" or any digit!
        val effectiveHourColor = if (dialStyle.monochromeHands) palette.numeralInk else palette.hourHand
        val effectiveMinuteColor = if (dialStyle.monochromeHands) palette.numeralInk else palette.minuteHand

        if (!stage.showMinuteHand) {
            val tetherStart = polarOffset(cx, cy, dialRadius * 0.46f, hourAngleDeg)
            val tetherEnd = polarOffset(cx, cy, puckOrbitRadius, hourAngleDeg)
            drawLine(
                color = effectiveHourColor.copy(alpha = 0.36f),
                start = tetherStart,
                end = tetherEnd,
                strokeWidth = (dialRadius * 0.024f).coerceIn(3f * density, 5f * density),
                cap = StrokeCap.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f * density, 8f * density))
            )
        }

        // 6. Crisp High-Contrast Numerals 1..12 (supports Arabic, Classic, Minimal 12·3·6·9, Roman!)
        drawClockNumerals(
            center = center,
            numeralRadius = numeralRadius,
            dialRadius = dialRadius,
            dialStyle = dialStyle,
            pulsingNumber = pulsingNumber,
            activeHourZone = if (magicPeekAlpha > 0.2f) (highlightHourZone ?: activeHourZone) else null,
            palette = palette,
            paint = numeralPaint
        )

        // 6b. E7: Inner 13..24 hour bridge ring when 24-hour mode + X-Ray are active
        if (use24HourFormat && stage.showMinuteHand && magicPeekAlpha > 0.08f) {
            drawInner24HourRing(
                center = center,
                ringRadius = dialRadius * 0.48f,
                dialRadius = dialRadius,
                alpha = magicPeekAlpha,
                palette = palette,
                paint = badgePaint
            )
        }

        // 7. Dual-Coded Hands with soft drop shadows for tactile depth!
        val isDraggingHourInMultiHand = stage.showMinuteHand && isDragging && activeDragHand == ActiveDragHand.HOUR
        drawHourArrowHand(
            center = center,
            angleDeg = hourAngleDeg,
            length = dialRadius * 0.46f,
            dialRadius = dialRadius,
            color = effectiveHourColor,
            dialSurface = palette.dialSurface,
            highlightGlow = isDraggingHourInMultiHand,
            arrowPath = reusableArrowPath
        )

        if (stage.showMinuteHand) {
            drawMinuteStarHand(
                center = center,
                angleDeg = minuteAngleDeg,
                length = dialRadius * 0.62f,
                dialRadius = dialRadius,
                color = effectiveMinuteColor,
                dialSurface = palette.dialSurface,
                starPath = reusableStarPath
            )
        }

        // 8. Center golden cap pin (scales cleanly on tablets!)
        val hubRadius = (dialRadius * 0.09f).coerceIn(8f * density, 16f * density)
        drawCircle(color = Color.Black.copy(alpha = 0.16f), radius = hubRadius, center = Offset(cx, cy + 2f * density))
        drawCircle(color = palette.centerHub, radius = hubRadius, center = center)
        drawCircle(color = palette.dialSurface, radius = hubRadius * 0.42f, center = center)

        // 9. Oversized Outer Grab-Puck + UX-3 One-Time First-Drag Discoverability Cue
        if (isInteractive) {
            val puckCenter = if (!stage.showMinuteHand) {
                polarOffset(cx, cy, puckOrbitRadius, hourAngleDeg)
            } else {
                polarOffset(cx, cy, puckOrbitRadius, minuteAngleDeg)
            }
            val puckColor = if (!stage.showMinuteHand) effectiveHourColor else effectiveMinuteColor

            if (firstDragCuePhase >= 0f) {
                val cueRadius = puckBaseRadius + (6f + firstDragCuePhase * 9f) * density
                drawCircle(
                    color = puckColor.copy(alpha = (0.42f * (1f - firstDragCuePhase * 0.65f)).coerceIn(0.08f, 0.45f)),
                    radius = cueRadius,
                    center = puckCenter,
                    style = Stroke(width = 3f * density)
                )
                // Gentle curved drag hint arc along the puck orbit
                val puckAngle = if (!stage.showMinuteHand) hourAngleDeg else minuteAngleDeg
                val hintRectTopLeft = Offset(cx - puckOrbitRadius, cy - puckOrbitRadius)
                val hintRectSize = Size(puckOrbitRadius * 2f, puckOrbitRadius * 2f)
                drawArc(
                    color = puckColor.copy(alpha = (0.35f + 0.35f * firstDragCuePhase)),
                    startAngle = puckAngle - 90f + 13f,
                    sweepAngle = 22f,
                    useCenter = false,
                    topLeft = hintRectTopLeft,
                    size = hintRectSize,
                    style = Stroke(
                        width = 3.5f * density,
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f * density, 5f * density))
                    )
                )
            }

            if (!stage.showMinuteHand) {
                drawOuterGrabPuck(
                    center = puckCenter,
                    baseRadius = puckBaseRadius,
                    color = effectiveHourColor,
                    isStar = false,
                    isActiveDrag = isDragging,
                    starPath = reusableStarPath
                )
            } else {
                val minuteDragActive = isDragging && activeDragHand != ActiveDragHand.HOUR
                drawOuterGrabPuck(
                    center = puckCenter,
                    baseRadius = puckBaseRadius,
                    color = effectiveMinuteColor,
                    isStar = true,
                    isActiveDrag = minuteDragActive,
                    starPath = reusableStarPath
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

        val dividerRad = Math.toRadians(startAngle.toDouble())
        drawLine(
            color = palette.tickMinor.copy(alpha = 0.25f * alpha),
            start = center,
            end = Offset(
                center.x + cos(dividerRad).toFloat() * sliceRadius,
                center.y + sin(dividerRad).toFloat() * sliceRadius
            ),
            strokeWidth = 1.2f * density
        )

        if (isCoached || isActive) {
            drawArc(
                color = (if (isCoached) palette.hourHand else palette.hourZoneHighlight)
                    .copy(alpha = (if (isCoached) 0.9f * coachPulse else 0.7f) * alpha),
                startAngle = startAngle + 1f,
                sweepAngle = 28f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = (if (isCoached) 5.5f else 3.8f) * density, cap = StrokeCap.Round)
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
    drawGearWheel(
        center = center,
        radius = dialRadius * 0.24f,
        teeth = 12,
        rotationDeg = hourAngleDeg,
        color = gearColor.copy(alpha = 0.20f * alpha)
    )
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
        drawCircle(color = color, radius = radius * 0.82f, center = center, style = Stroke(width = 4f * density))
        for (i in 0 until teeth) {
            val angleRad = Math.toRadians(i * (360.0 / teeth))
            val inner = Offset(
                center.x + cos(angleRad).toFloat() * radius * 0.80f,
                center.y + sin(angleRad).toFloat() * radius * 0.80f
            )
            val outer = Offset(
                center.x + cos(angleRad).toFloat() * radius,
                center.y + sin(angleRad).toFloat() * radius
            )
            drawLine(color = color, start = inner, end = outer, strokeWidth = 4.5f * density, cap = StrokeCap.Butt)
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
            style = Stroke(width = 4.2f * density, cap = StrokeCap.Round)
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
            strokeWidth = if (isHourTick) (dialRadius * 0.025f).coerceIn(2.6f * density, 5.2f * density)
            else (dialRadius * 0.012f).coerceIn(1.3f * density, 2.5f * density),
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawOuterMinuteBadges(
    center: Offset,
    badgeOrbitRadius: Float,
    dialRadius: Float,
    alpha: Float,
    palette: ClockPalette,
    paint: Paint
) {
    val badgeRadius = (dialRadius * 0.095f).coerceIn(9.5f * density, 18f * density)
    paint.color = palette.minuteBadgeInk.copy(alpha = alpha).toArgb()
    paint.textSize = (badgeRadius * 0.88f).coerceIn(8.5f * density, 15.5f * density)
    val textYOffset = -(paint.descent() + paint.ascent()) / 2f

    for (h in 1..12) {
        val mins = if (h == 12) 0 else h * 5
        val deg = (h % 12) * 30f
        val pos = polarOffset(center.x, center.y, badgeOrbitRadius, deg)

        drawCircle(
            color = palette.minuteBadgeBg.copy(alpha = 0.92f * alpha),
            radius = badgeRadius,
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
    dialStyle: DialStyle,
    pulsingNumber: Int?,
    activeHourZone: Int?,
    palette: ClockPalette,
    paint: Paint
) {
    val scaleFactor = if (dialStyle == DialStyle.ROMAN) 0.155f else 0.19f
    val baseSize = (dialRadius * scaleFactor).coerceIn(12f * density, 40f * density)

    for (hour in 1..12) {
        val deg = (hour % 12) * 30f
        val pos = polarOffset(center.x, center.y, numeralRadius, deg)
        val isPulsing = pulsingNumber == hour
        val isZoneActive = activeHourZone == hour

        if (isPulsing) {
            drawCircle(
                color = palette.hourZoneHighlight.copy(alpha = 0.45f),
                radius = (dialRadius * 0.18f).coerceIn(15f * density, 34f * density),
                center = pos
            )
        } else if (isZoneActive) {
            drawCircle(
                color = palette.hourZoneHighlight.copy(alpha = 0.22f),
                radius = (dialRadius * 0.14f).coerceIn(12f * density, 27f * density),
                center = pos
            )
        }

        val label = dialStyle.numeralLabel(hour)
        if (label != null) {
            paint.color = palette.numeralInk.toArgb()
            paint.textSize = if (isPulsing) baseSize * 1.22f else baseSize
            val yOffset = -(paint.descent() + paint.ascent()) / 2f

            drawContext.canvas.nativeCanvas.drawText(
                label,
                pos.x,
                pos.y + yOffset,
                paint
            )
        } else {
            // Minimalist 12·3·6·9 non-cardinal crisp marker dot (still tappable for marimba!)
            drawCircle(
                color = palette.numeralInk,
                radius = (if (isPulsing) 5.5f else 4.0f) * density,
                center = pos
            )
        }
    }
}

private fun DrawScope.drawInner24HourRing(
    center: Offset,
    ringRadius: Float,
    dialRadius: Float,
    alpha: Float,
    palette: ClockPalette,
    paint: Paint
) {
    paint.color = palette.numeralInk.copy(alpha = 0.72f * alpha).toArgb()
    paint.textSize = (dialRadius * 0.095f).coerceIn(8.5f * density, 17f * density)
    val yOffset = -(paint.descent() + paint.ascent()) / 2f

    for (h in 1..12) {
        val h24Label = if (h == 12) "00" else (h + 12).toString()
        val deg = (h % 12) * 30f
        val pos = polarOffset(center.x, center.y, ringRadius, deg)
        drawContext.canvas.nativeCanvas.drawText(h24Label, pos.x, pos.y + yOffset, paint)
    }
}

private fun DrawScope.drawHourArrowHand(
    center: Offset,
    angleDeg: Float,
    length: Float,
    dialRadius: Float,
    color: Color,
    dialSurface: Color,
    highlightGlow: Boolean,
    arrowPath: Path
) {
    rotate(degrees = angleDeg, pivot = center) {
        val shaftWidth = (dialRadius * 0.095f).coerceIn(8f * density, 18f * density)
        val headHalfWidth = (dialRadius * 0.105f).coerceIn(8.5f * density, 19.5f * density)
        val shaftTop = center.y - length * 0.78f

        // Subtle soft drop shadow beneath hour arrow for crisp figure-ground lift
        drawLine(
            color = Color.Black.copy(alpha = 0.14f),
            start = Offset(center.x + 1.5f * density, center.y + 11f * density),
            end = Offset(center.x + 1.5f * density, shaftTop + 2f * density),
            strokeWidth = shaftWidth,
            cap = StrokeCap.Round
        )

        if (highlightGlow) {
            drawLine(
                color = color.copy(alpha = 0.28f),
                start = Offset(center.x, center.y + 8f * density),
                end = Offset(center.x, center.y - length - 3f * density),
                strokeWidth = shaftWidth * 2.1f,
                cap = StrokeCap.Round
            )
        }

        drawLine(
            color = color,
            start = Offset(center.x, center.y + 9f * density),
            end = Offset(center.x, shaftTop),
            strokeWidth = shaftWidth,
            cap = StrokeCap.Round
        )

        arrowPath.reset()
        arrowPath.moveTo(center.x, center.y - length - 4f * density)
        arrowPath.lineTo(center.x + headHalfWidth, shaftTop + 5f * density)
        arrowPath.lineTo(center.x - headHalfWidth, shaftTop + 5f * density)
        arrowPath.close()

        drawPath(arrowPath, color = color)
        drawPath(
            arrowPath,
            color = color,
            style = Stroke(width = 2.6f * density, join = StrokeJoin.Round)
        )
        drawLine(
            color = dialSurface.copy(alpha = 0.35f),
            start = Offset(center.x, center.y - 10f * density),
            end = Offset(center.x, shaftTop + 4f * density),
            strokeWidth = (shaftWidth * 0.22f).coerceAtLeast(2f * density),
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawMinuteStarHand(
    center: Offset,
    angleDeg: Float,
    length: Float,
    dialRadius: Float,
    color: Color,
    dialSurface: Color,
    starPath: Path
) {
    rotate(degrees = angleDeg, pivot = center) {
        val tipY = center.y - length
        val shaftWidth = (dialRadius * 0.055f).coerceIn(4.8f * density, 10.5f * density)
        val starOuter = (dialRadius * 0.092f).coerceIn(8f * density, 17f * density)
        // Subtle soft drop shadow beneath minute hand
        drawLine(
            color = Color.Black.copy(alpha = 0.14f),
            start = Offset(center.x + 1.5f * density, center.y + 14f * density),
            end = Offset(center.x + 1.5f * density, tipY + 2f * density),
            strokeWidth = shaftWidth,
            cap = StrokeCap.Round
        )
        drawLine(
            color = color,
            start = Offset(center.x, center.y + 12f * density),
            end = Offset(center.x, tipY),
            strokeWidth = shaftWidth,
            cap = StrokeCap.Round
        )
        drawFivePointStar(
            center = Offset(center.x, tipY - 2f * density),
            outerRadius = starOuter,
            innerRadius = starOuter * 0.44f,
            fillColor = color,
            innerDotColor = dialSurface,
            starPath = starPath
        )
    }
}

private fun DrawScope.drawOuterGrabPuck(
    center: Offset,
    baseRadius: Float,
    color: Color,
    isStar: Boolean,
    isActiveDrag: Boolean,
    starPath: Path
) {
    val visualRadius = if (isActiveDrag) baseRadius + 3f * density else baseRadius
    drawCircle(
        color = color.copy(alpha = if (isActiveDrag) 0.34f else 0.22f),
        radius = visualRadius + 6f * density,
        center = center
    )
    drawCircle(color = color, radius = visualRadius, center = center)
    drawCircle(
        color = Color.White.copy(alpha = 0.92f),
        radius = visualRadius,
        center = center,
        style = Stroke(width = 2.6f * density)
    )

    if (isStar) {
        drawFivePointStar(
            center = center,
            outerRadius = visualRadius * 0.50f,
            innerRadius = visualRadius * 0.22f,
            fillColor = Color.White,
            innerDotColor = color,
            starPath = starPath
        )
    } else {
        drawCircle(color = Color.White, radius = visualRadius * 0.34f, center = center)
        drawCircle(color = color, radius = visualRadius * 0.15f, center = center)
    }
}

private fun DrawScope.drawFivePointStar(
    center: Offset,
    outerRadius: Float,
    innerRadius: Float,
    fillColor: Color,
    innerDotColor: Color,
    starPath: Path
) {
    starPath.reset()
    for (i in 0 until 10) {
        val r = if (i % 2 == 0) outerRadius else innerRadius
        val angle = Math.toRadians(-90.0 + i * 36.0)
        val x = center.x + cos(angle).toFloat() * r
        val y = center.y + sin(angle).toFloat() * r
        if (i == 0) starPath.moveTo(x, y) else starPath.lineTo(x, y)
    }
    starPath.close()
    drawPath(starPath, color = fillColor)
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

internal fun findTappedNumeral(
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
