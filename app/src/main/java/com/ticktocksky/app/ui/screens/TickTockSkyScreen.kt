package com.ticktocksky.app.ui.screens

import android.app.Activity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ticktocksky.app.model.AppMode
import com.ticktocksky.app.model.ClockMath
import com.ticktocksky.app.model.QuestType
import com.ticktocksky.app.model.SkillStage
import com.ticktocksky.app.ui.components.GearedAnalogClock
import com.ticktocksky.app.ui.components.LivingSkyBackdrop
import com.ticktocksky.app.ui.components.ParentCornerSheet
import com.ticktocksky.app.ui.components.PipOwlRoost
import com.ticktocksky.app.ui.components.ToyboxSheet
import com.ticktocksky.app.ui.theme.ClockPalettes
import com.ticktocksky.app.viewmodel.ClockUiState
import com.ticktocksky.app.viewmodel.ClockViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Calm, single-clock primary stage for TickTock Sky.
 * Cold-starts directly onto the interactive Living Sky-Clock with generous 48dp+ controls,
 * zero menus/onboarding walls, and Pip the Owl perched cleanly above the dial.
 */
@Composable
fun TickTockSkyScreen(viewModel: ClockViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val palette = remember(state.selectedTheme) { ClockPalettes.forTheme(state.selectedTheme) }
    var parentHintBanner by remember { mutableStateOf(false) }

    // Adapt status bar icon tint to light icons during starry night & twilight
    val view = LocalView.current
    val hourFloat = ClockMath.normalizeMinutes(state.totalMinutes) / 60f
    val isDarkSky = hourFloat < 6.8f || hourFloat > 17.8f
    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !isDarkSky
    }

    LaunchedEffect(parentHintBanner) {
        if (parentHintBanner) {
            delay(2200L)
            parentHintBanner = false
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // 1. Living Dawn-to-Night Procedural Sky Backdrop
        LivingSkyBackdrop(totalMinutes = state.totalMinutes)

        // 2. Calm Single-Clock Foreground Stage
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            // Top Controls Bar (Mode Pill, Toybox, Mute, 3s Parent Lock)
            TopNavigationBar(
                state = state,
                onSelectMode = viewModel::setMode,
                onOpenToybox = { viewModel.openToybox(true) },
                onToggleMute = viewModel::toggleMuteAll,
                onParentGateUnlocked = { viewModel.openParentCorner(true) },
                onParentShortTap = { parentHintBanner = true }
            )

            AnimatedVisibility(visible = parentHintBanner, enter = fadeIn(), exit = fadeOut()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xEE1C2A44),
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    Text(
                        text = "Hold the Lock icon for 3 seconds to open Parent Corner",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            // Pip the Owl perched cleanly ABOVE the clock dial (never overlapping!)
            PipOwlRoost(
                totalMinutes = state.totalMinutes,
                hat = state.selectedHat,
                isCelebrating = state.isCelebrating,
                wiggleCounter = state.pipWiggleCounter,
                onTapPip = viewModel::onPipTapped
            )

            // Context Strip: Either Story Quest Prompt Card or Explore Stage/Time-of-Day Chip
            if (state.mode == AppMode.STORY_QUEST && state.currentQuest != null) {
                StoryQuestBanner(
                    state = state,
                    onReplayVoice = viewModel::speakCurrentTimeOrPrompt
                )
            } else {
                ExploreStatusChip(
                    state = state,
                    onSpeakTime = viewModel::speakCurrentTimeOrPrompt
                )
            }

            // Centerpiece Interactive Geared Analog Clock
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            ) {
                val isClockDraggable = state.mode == AppMode.EXPLORE ||
                    state.currentQuest?.type == QuestType.SET_CLOCK

                GearedAnalogClock(
                    totalMinutes = state.totalMinutes,
                    stage = state.activeStage,
                    palette = palette,
                    isDragging = state.isDragging,
                    isInteractive = isClockDraggable,
                    magicPeekEnabled = state.magicPeekEnabled,
                    highlightHourZone = state.activeHighlightHourZone,
                    highlightMinuteArcTo = state.activeHighlightMinuteArcTo,
                    lastTappedNumber = state.lastTappedNumber,
                    numberTapCounter = state.numberTapCounter,
                    onDragStart = viewModel::onClockDragStart,
                    onDragDelta = viewModel::onClockDragDelta,
                    onDragEnd = viewModel::onClockDragEnd,
                    onNumberTapped = viewModel::onNumberTapped
                )
            }

            // Newly Unlocked Reward Toast (non-intrusive!)
            AnimatedVisibility(visible = state.newlyUnlockedMessage != null) {
                state.newlyUnlockedMessage?.let { msg ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color(0xFFFFE599),
                        shadowElevation = 3.dp,
                        modifier = Modifier
                            .padding(bottom = 6.dp)
                            .clickable { viewModel.openToybox(true) }
                    ) {
                        Text(
                            text = "🎉 $msg Tap to try!",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color(0xFF4A2E00),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            // Bottom Action Dock
            BottomActionDock(
                state = state,
                onToggleMagicPeek = viewModel::toggleMagicPeek,
                onSpeakTime = viewModel::speakCurrentTimeOrPrompt,
                onCheckQuest = viewModel::checkQuestAnswer,
                onNextQuest = { viewModel.startNextQuestForStage(state.activeStage) },
                onAdjustReadHour = viewModel::adjustReadGuessHour,
                onAdjustReadMinute = viewModel::adjustReadGuessMinute
            )
        }

        // Bottom Sheets
        if (state.showToyboxSheet) {
            ToyboxSheet(
                totalStars = state.totalStars,
                selectedHat = state.selectedHat,
                selectedTheme = state.selectedTheme,
                selectedChimePack = state.selectedChimePack,
                onSelectHat = viewModel::selectHat,
                onSelectTheme = viewModel::selectTheme,
                onSelectChimePack = viewModel::selectChimePack,
                onDismiss = { viewModel.openToybox(false) }
            )
        }

        if (state.showParentCornerSheet) {
            ParentCornerSheet(
                state = state,
                onSelectStage = { viewModel.selectStageFromParent(it) },
                onSetStageLocked = viewModel::setStageLockedByParent,
                onToggleMagicPeek = viewModel::toggleMagicPeek,
                onToggleDigitalBridge = viewModel::toggleDigitalBridge,
                onSetVoiceEnabled = viewModel::setVoiceEnabled,
                onSetSoundEffectsEnabled = viewModel::setSoundEffectsEnabled,
                onResetProgress = viewModel::resetProgress,
                onDismiss = { viewModel.openParentCorner(false) }
            )
        }
    }
}

@Composable
private fun TopNavigationBar(
    state: ClockUiState,
    onSelectMode: (AppMode) -> Unit,
    onOpenToybox: () -> Unit,
    onToggleMute: () -> Unit,
    onParentGateUnlocked: () -> Unit,
    onParentShortTap: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        // Explore / Quests Segmented Switch (48dp height for small fingers!)
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = Color(0xF2FFFDF6),
            shadowElevation = 3.dp
        ) {
            Row(modifier = Modifier.padding(4.dp)) {
                ModeTabPill(
                    label = "Play",
                    icon = Icons.Rounded.Explore,
                    selected = state.mode == AppMode.EXPLORE,
                    onClick = { onSelectMode(AppMode.EXPLORE) }
                )
                Spacer(Modifier.width(4.dp))
                ModeTabPill(
                    label = "Quests",
                    icon = Icons.Rounded.AutoAwesome,
                    selected = state.mode == AppMode.STORY_QUEST,
                    onClick = { onSelectMode(AppMode.STORY_QUEST) }
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Stars & Toybox Button
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color(0xF5FFF3CE),
                shadowElevation = 3.dp,
                modifier = Modifier
                    .height(48.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .clickable(onClick = onOpenToybox)
                    .semantics { contentDescription = "Open Pip's Hat and Clocksmith Toybox" }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 11.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = null,
                        tint = Color(0xFFD98A00),
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = "${state.totalStars}",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color(0xFF4A2E00)
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Rounded.Checkroom,
                        contentDescription = null,
                        tint = Color(0xFF8C532A),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Corner Audio Mute Toggle (48dp)
            val audioOn = state.voiceEnabled || state.soundEffectsEnabled
            Surface(
                shape = CircleShape,
                color = Color(0xF2FFFDF6),
                shadowElevation = 3.dp,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onToggleMute)
                    .semantics { contentDescription = if (audioOn) "Mute sound" else "Unmute sound" }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (audioOn) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                        contentDescription = null,
                        tint = if (audioOn) Color(0xFF0A6C7A) else Color(0xFF8E95A1),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            // 3-Second-Hold Parent Corner Gate Button (48dp)
            ParentHoldGateButton(
                onUnlocked = onParentGateUnlocked,
                onShortTap = onParentShortTap
            )
        }
    }
}

@Composable
private fun ModeTabPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .height(40.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(if (selected) Color(0xFF0A6C7A) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) Color.White else Color(0xFF3E4B63),
            modifier = Modifier.size(17.dp)
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) Color.White else Color(0xFF2B3A54)
        )
    }
}

/**
 * 3-second press-and-hold Parent Gate with live circular progress fill.
 */
@Composable
private fun ParentHoldGateButton(
    onUnlocked: () -> Unit,
    onShortTap: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var holdProgress by remember { mutableFloatStateOf(0f) }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(Color(0xF2FFFDF6))
            .semantics { contentDescription = "Parent Corner. Press and hold for 3 seconds." }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    var unlocked = false
                    val holdJob = scope.launch {
                        val totalMs = 3000L
                        val start = System.currentTimeMillis()
                        while (isActive) {
                            val elapsed = System.currentTimeMillis() - start
                            holdProgress = (elapsed.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)
                            if (elapsed >= totalMs) {
                                unlocked = true
                                onUnlocked()
                                break
                            }
                            delay(25L)
                        }
                    }
                    waitForUpOrCancellation()
                    holdJob.cancel()
                    if (!unlocked && holdProgress < 0.25f) {
                        onShortTap()
                    }
                    holdProgress = 0f
                }
            }
    ) {
        if (holdProgress > 0.01f) {
            Canvas(modifier = Modifier.fillMaxSize().padding(3.dp)) {
                drawArc(
                    color = Color(0xFF0A6C7A),
                    startAngle = -90f,
                    sweepAngle = holdProgress * 360f,
                    useCenter = false,
                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }
        Icon(
            imageVector = Icons.Rounded.Lock,
            contentDescription = null,
            tint = Color(0xFF4A5A75),
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun ExploreStatusChip(
    state: ClockUiState,
    onSpeakTime: () -> Unit
) {
    val period = ClockMath.timeOfDayPeriod(state.totalMinutes)
    val spoken = ClockMath.spokenTime(
        state.totalMinutes,
        hourOnlyMode = !state.activeStage.showMinuteHand
    )

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color(0xF2FFFDF6),
        shadowElevation = 3.dp,
        modifier = Modifier
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onSpeakTime)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                contentDescription = "Hear time",
                tint = Color(0xFF0A6C7A),
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = spoken.replaceFirstChar { it.uppercase() },
                style = MaterialTheme.typography.titleLarge,
                color = Color(0xFF1C2A44)
            )
            Spacer(Modifier.width(8.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFFE9F4F6)
            ) {
                Text(
                    text = "${period.label} • ${state.activeStage.shortTitle}",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color(0xFF0A6C7A),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
    }
}

@Composable
private fun StoryQuestBanner(
    state: ClockUiState,
    onReplayVoice: () -> Unit
) {
    val quest = state.currentQuest ?: return
    val feedback = state.feedback
    val cardBg = when {
        feedback?.isCorrect == true -> Color(0xF5E3F9EA)
        feedback?.isCorrect == false -> Color(0xF5FFF3D9)
        else -> Color(0xF5FFFDF6)
    }
    val borderColor = when {
        feedback?.isCorrect == true -> Color(0xFF2B9348)
        feedback?.isCorrect == false -> Color(0xFFE09F3E)
        else -> Color(0xFFD9E6EA)
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = cardBg,
        shadowElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(2.dp, borderColor, RoundedCornerShape(22.dp))
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onReplayVoice)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            // Big Speaker Replay Button for pre-readers!
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF0A6C7A))
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = "Replay spoken prompt",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${quest.emoji}  ${quest.title}  •  ${state.activeStage.shortTitle}",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color(0xFF0A6C7A)
                )
                Text(
                    text = feedback?.headline ?: quest.prompt,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp),
                    color = Color(0xFF1C2A44)
                )
            }
        }
    }
}

@Composable
private fun BottomActionDock(
    state: ClockUiState,
    onToggleMagicPeek: () -> Unit,
    onSpeakTime: () -> Unit,
    onCheckQuest: () -> Unit,
    onNextQuest: () -> Unit,
    onAdjustReadHour: (Int) -> Unit,
    onAdjustReadMinute: (Int) -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth()
    ) {
        // Tactile Read-the-Clock Stepper Picker (when in READ_CLOCK quest and not yet solved)
        if (state.mode == AppMode.STORY_QUEST &&
            state.currentQuest?.type == QuestType.READ_CLOCK &&
            state.feedback?.isCorrect != true
        ) {
            ReadClockStepperRow(
                hour12 = state.readGuessHour12,
                minute = state.readGuessMinute,
                showMinutes = state.activeStage.showMinuteHand,
                onAdjustHour = onAdjustReadHour,
                onAdjustMinute = onAdjustReadMinute
            )
            Spacer(Modifier.height(8.dp))
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            // Magic Peek X-Ray Toggle Pill (48dp+)
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = if (state.magicPeekEnabled) Color(0xFF1C2A44) else Color(0xF2FFFDF6),
                shadowElevation = 3.dp,
                modifier = Modifier
                    .height(52.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .clickable(onClick = onToggleMagicPeek)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp)
                ) {
                    Icon(
                        imageVector = if (state.magicPeekEnabled) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                        contentDescription = "Toggle Magic Peek X-Ray",
                        tint = if (state.magicPeekEnabled) Color(0xFFFFD166) else Color(0xFF3E4B63),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "X-Ray",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (state.magicPeekEnabled) Color.White else Color(0xFF1C2A44)
                    )
                }
            }

            if (state.mode == AppMode.EXPLORE) {
                // Synced Digital Bridge (tappable to hear time aloud!)
                if (state.showDigitalBridge) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = Color(0xF5FFFDF6),
                        shadowElevation = 3.dp,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .clickable(onClick = onSpeakTime)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Text(
                                text = ClockMath.formatDigital(state.totalMinutes, state.activeStage),
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color(0xFF1C2A44)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = ClockMath.formatAmPm(state.totalMinutes),
                                style = MaterialTheme.typography.labelLarge,
                                color = Color(0xFFC43E1C)
                            )
                        }
                    }
                } else {
                    Spacer(Modifier.weight(1f))
                }

                // Big "Quests" quick launch or Speak button
                Button(
                    onClick = onSpeakTime,
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC43E1C)),
                    modifier = Modifier.height(52.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text("Say It!", style = MaterialTheme.typography.labelLarge)
                }
            } else {
                // Story Quest Mode: Check Time or Next Adventure!
                val solved = state.feedback?.isCorrect == true
                Button(
                    onClick = if (solved) onNextQuest else onCheckQuest,
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (solved) Color(0xFF2B9348) else Color(0xFFC43E1C)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                ) {
                    Icon(
                        imageVector = if (solved) Icons.Rounded.PlayArrow else Icons.Rounded.Check,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = when {
                            solved -> "Next Adventure!"
                            state.currentQuest?.type == QuestType.READ_CLOCK -> "Tell Pip!"
                            else -> "Check Time!"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun ReadClockStepperRow(
    hour12: Int,
    minute: Int,
    showMinutes: Boolean,
    onAdjustHour: (Int) -> Unit,
    onAdjustMinute: (Int) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color(0xF5FFFDF6),
        shadowElevation = 3.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            // Hour Stepper (Coral-coded to match Hour Hand!)
            StepperButton(
                icon = Icons.Rounded.Remove,
                tint = Color(0xFFC43E1C),
                contentDesc = "Previous hour",
                onClick = { onAdjustHour(-1) }
            )
            Text(
                text = hour12.toString(),
                style = MaterialTheme.typography.headlineMedium,
                color = Color(0xFFC43E1C),
                textAlign = TextAlign.Center,
                modifier = Modifier.width(44.dp)
            )
            StepperButton(
                icon = Icons.Rounded.Add,
                tint = Color(0xFFC43E1C),
                contentDesc = "Next hour",
                onClick = { onAdjustHour(1) }
            )

            if (showMinutes) {
                Text(
                    text = ":",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color(0xFF1C2A44),
                    modifier = Modifier.padding(horizontal = 6.dp)
                )
                // Minute Stepper (Teal-coded to match Star Minute Hand!)
                StepperButton(
                    icon = Icons.Rounded.Remove,
                    tint = Color(0xFF0A6C7A),
                    contentDesc = "Previous minutes",
                    onClick = { onAdjustMinute(-1) }
                )
                Text(
                    text = minute.toString().padStart(2, '0'),
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color(0xFF0A6C7A),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(48.dp)
                )
                StepperButton(
                    icon = Icons.Rounded.Add,
                    tint = Color(0xFF0A6C7A),
                    contentDesc = "Next minutes",
                    onClick = { onAdjustMinute(1) }
                )
            } else {
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "o'clock",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color(0xFF1C2A44)
                )
            }
        }
    }
}

@Composable
private fun StepperButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    contentDesc: String,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(tint.copy(alpha = 0.14f))
            .clickable(onClick = onClick)
            .semantics { contentDescription = contentDesc }
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(24.dp)
        )
    }
}
