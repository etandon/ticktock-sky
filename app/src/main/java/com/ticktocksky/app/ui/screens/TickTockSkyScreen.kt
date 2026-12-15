package com.ticktocksky.app.ui.screens

import android.app.Activity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ticktocksky.app.model.AppMode
import com.ticktocksky.app.model.ClockMath
import com.ticktocksky.app.model.QuestType
import com.ticktocksky.app.model.SkillStage
import com.ticktocksky.app.ui.components.GearedAnalogClock
import com.ticktocksky.app.ui.components.LivingSkyBackdrop
import com.ticktocksky.app.domain.SpeechStatus
import com.ticktocksky.app.ui.components.ParentCornerSheet
import com.ticktocksky.app.ui.components.PipOwlRoost
import com.ticktocksky.app.ui.components.PipRoostSize
import com.ticktocksky.app.ui.components.ToyboxSheet
import com.ticktocksky.app.ui.icons.AppIcons
import com.ticktocksky.app.ui.theme.ClockPalettes
import com.ticktocksky.app.viewmodel.ClockUiState
import com.ticktocksky.app.viewmodel.ClockViewModel
import com.ticktocksky.app.viewmodel.UnlockToastTarget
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

    // Adapt status bar icon tint only when sky brightness polarity changes (not on every drag frame!)
    val view = LocalView.current
    val hourFloat = ClockMath.normalizeMinutes(state.totalMinutes) / 60f
    val isDarkSky = hourFloat < 6.8f || hourFloat > 17.8f
    LaunchedEffect(isDarkSky) {
        val window = (view.context as? Activity)?.window ?: return@LaunchedEffect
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

        // 2. UX-1 True Responsive Architecture:
        //    - Two-pane ONLY in landscape (maxWidth > maxHeight)
        //    - Centered single-column hero stage on phones AND Tablet Portrait (800x1280dp)!
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            val isLandscape = maxWidth > maxHeight
            val isLargeTablet = minOf(maxWidth, maxHeight) >= 600.dp
            val isCompactLandscape = isLandscape && maxWidth < 740.dp
            val pipRoostSize = when {
                isLargeTablet -> PipRoostSize.LARGE
                maxHeight < 520.dp -> PipRoostSize.COMPACT
                maxHeight < 660.dp -> PipRoostSize.COMPACT
                else -> PipRoostSize.STANDARD
            }
            val isClockDraggable = state.mode == AppMode.EXPLORE ||
                state.currentQuest?.type == QuestType.SET_CLOCK ||
                state.currentQuest?.type == QuestType.ADJUST_CLOCK

            if (isLandscape) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (isLargeTablet) 20.dp else 10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    // Left Pane: Full-height centerpiece clock with clean vertical breathing room
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(if (isCompactLandscape) 0.92f else 1.04f)
                            .fillMaxSize()
                            .padding(vertical = if (isLargeTablet) 14.dp else 8.dp, horizontal = 4.dp)
                    ) {
                        GearedAnalogClock(
                            totalMinutes = state.totalMinutes,
                            stage = state.activeStage,
                            palette = palette,
                            dialStyle = state.selectedDialStyle,
                            use24HourFormat = state.use24HourFormat,
                            isDragging = state.isDragging,
                            isInteractive = isClockDraggable,
                            showFirstDragCue = isClockDraggable && !state.hasDraggedOnce,
                            magicPeekEnabled = state.magicPeekEnabled,
                            highlightHourZone = state.activeHighlightHourZone,
                            highlightMinuteArcTo = state.activeHighlightMinuteArcTo,
                            highlightDestinationHour = state.activeHighlightDestinationHour,
                            elapsedStartMinutes = if (state.isElapsedTimeQuestActive) state.currentQuest?.startTotalMinutes else null,
                            elapsedTargetDeltaMinutes = if (state.isElapsedTimeQuestActive) state.currentQuest?.targetDeltaMinutes ?: 0 else 0,
                            maskReadAnswer = state.isReadQuestUnsolved,
                            lastTappedNumber = state.lastTappedNumber,
                            numberTapCounter = state.numberTapCounter,
                            onDragStart = viewModel::onClockDragStart,
                            onDragDelta = viewModel::onClockDragDelta,
                            onDragEnd = viewModel::onClockDragEnd,
                            onNumberTapped = viewModel::onNumberTapped,
                            onAccessibilityStep = viewModel::stepClockForAccessibility
                        )
                    }

                    // Right Pane: Top Nav anchored cleanly; Pip + Context + Dock grouped in balanced vertical rhythm (zero dead void!)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(if (isCompactLandscape) 1.08f else 0.96f)
                            .fillMaxSize()
                            .padding(vertical = if (isLargeTablet) 10.dp else 2.dp, horizontal = if (isLargeTablet) 12.dp else 0.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth()
                        ) {
                            TopNavigationBar(
                                state = state,
                                onSelectMode = viewModel::setMode,
                                onOpenToybox = { viewModel.openToybox(true) },
                                onToggleMute = viewModel::toggleMuteAll,
                                onParentGateUnlocked = { viewModel.openParentCorner(true) },
                                onParentShortTap = { parentHintBanner = true }
                            )
                        }

                        AnimatedVisibility(visible = parentHintBanner, enter = fadeIn(), exit = fadeOut()) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color(0xEE1C2A44),
                                modifier = Modifier.padding(top = 4.dp)
                            ) {
                                Text(
                                    text = "Hold Lock for 3s to open Parent Corner",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(
                                space = if (isLargeTablet) 18.dp else 8.dp,
                                alignment = Alignment.CenterVertically
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .widthIn(max = 460.dp)
                                .fillMaxWidth()
                        ) {
                            PipOwlRoost(
                                totalMinutes = state.totalMinutes,
                                hat = state.selectedHat,
                                isCelebrating = state.isCelebrating,
                                wiggleCounter = state.pipWiggleCounter,
                                onTapPip = viewModel::onPipTapped,
                                roostSize = pipRoostSize
                            )
                            if (state.mode == AppMode.STORY_QUEST && state.currentQuest != null) {
                                StoryQuestBanner(
                                    state = state,
                                    onReplayVoice = viewModel::speakCurrentTimeOrPrompt
                                )
                            } else {
                                ExploreStatusChip(
                                    state = state,
                                    onSpeakTime = viewModel::speakCurrentTimeOrPrompt,
                                    onToggleLiveNow = viewModel::toggleLiveNowMode
                                )
                            }
                            UnlockToastBanner(state = state, onTap = viewModel::onUnlockToastTapped)
                            BottomActionDock(
                                state = state,
                                onToggleMagicPeek = viewModel::toggleMagicPeek,
                                onSpeakTime = viewModel::speakCurrentTimeOrPrompt,
                                onCheckQuest = viewModel::checkQuestAnswer,
                                onNextQuest = { viewModel.startNextQuestForStage(state.activeStage) },
                                onAdjustReadHour = viewModel::adjustReadGuessHour,
                                onAdjustReadMinuteStep = viewModel::adjustReadGuessMinute,
                                onAdjustReadMinuteDelta = viewModel::adjustReadGuessMinuteByDelta
                            )
                        }
                    }
                }
            } else {
                // Portrait (Phones + Tablet Portrait 800x1280dp): Serene centered single-column stage!
                val chromeMaxWidth = if (isLargeTablet) 580.dp else 520.dp
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = if (isLargeTablet) 18.dp else 0.dp, vertical = if (isLargeTablet) 10.dp else 0.dp)
                ) {
                    Box(modifier = Modifier.widthIn(max = chromeMaxWidth).fillMaxWidth()) {
                        TopNavigationBar(
                            state = state,
                            onSelectMode = viewModel::setMode,
                            onOpenToybox = { viewModel.openToybox(true) },
                            onToggleMute = viewModel::toggleMuteAll,
                            onParentGateUnlocked = { viewModel.openParentCorner(true) },
                            onParentShortTap = { parentHintBanner = true }
                        )
                    }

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

                    Spacer(Modifier.height(if (isLargeTablet) 10.dp else 2.dp))

                    PipOwlRoost(
                        totalMinutes = state.totalMinutes,
                        hat = state.selectedHat,
                        isCelebrating = state.isCelebrating,
                        wiggleCounter = state.pipWiggleCounter,
                        onTapPip = viewModel::onPipTapped,
                        roostSize = pipRoostSize
                    )

                    Box(modifier = Modifier.widthIn(max = chromeMaxWidth).fillMaxWidth()) {
                        if (state.mode == AppMode.STORY_QUEST && state.currentQuest != null) {
                            StoryQuestBanner(
                                state = state,
                                onReplayVoice = viewModel::speakCurrentTimeOrPrompt
                            )
                        } else {
                            ExploreStatusChip(
                                state = state,
                                onSpeakTime = viewModel::speakCurrentTimeOrPrompt,
                                onToggleLiveNow = viewModel::toggleLiveNowMode
                            )
                        }
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .widthIn(max = if (isLargeTablet) 640.dp else 520.dp)
                            .fillMaxWidth()
                            .padding(vertical = if (isLargeTablet) 12.dp else 2.dp)
                    ) {
                        GearedAnalogClock(
                            totalMinutes = state.totalMinutes,
                            stage = state.activeStage,
                            palette = palette,
                            dialStyle = state.selectedDialStyle,
                            use24HourFormat = state.use24HourFormat,
                            isDragging = state.isDragging,
                            isInteractive = isClockDraggable,
                            showFirstDragCue = isClockDraggable && !state.hasDraggedOnce,
                            magicPeekEnabled = state.magicPeekEnabled,
                            highlightHourZone = state.activeHighlightHourZone,
                            highlightMinuteArcTo = state.activeHighlightMinuteArcTo,
                            highlightDestinationHour = state.activeHighlightDestinationHour,
                            elapsedStartMinutes = if (state.isElapsedTimeQuestActive) state.currentQuest?.startTotalMinutes else null,
                            elapsedTargetDeltaMinutes = if (state.isElapsedTimeQuestActive) state.currentQuest?.targetDeltaMinutes ?: 0 else 0,
                            maskReadAnswer = state.isReadQuestUnsolved,
                            lastTappedNumber = state.lastTappedNumber,
                            numberTapCounter = state.numberTapCounter,
                            onDragStart = viewModel::onClockDragStart,
                            onDragDelta = viewModel::onClockDragDelta,
                            onDragEnd = viewModel::onClockDragEnd,
                            onNumberTapped = viewModel::onNumberTapped,
                            onAccessibilityStep = viewModel::stepClockForAccessibility
                        )
                    }

                    UnlockToastBanner(state = state, onTap = viewModel::onUnlockToastTapped)

                    Box(modifier = Modifier.widthIn(max = chromeMaxWidth).fillMaxWidth()) {
                        BottomActionDock(
                            state = state,
                            onToggleMagicPeek = viewModel::toggleMagicPeek,
                            onSpeakTime = viewModel::speakCurrentTimeOrPrompt,
                            onCheckQuest = viewModel::checkQuestAnswer,
                            onNextQuest = { viewModel.startNextQuestForStage(state.activeStage) },
                            onAdjustReadHour = viewModel::adjustReadGuessHour,
                            onAdjustReadMinuteStep = viewModel::adjustReadGuessMinute,
                            onAdjustReadMinuteDelta = viewModel::adjustReadGuessMinuteByDelta
                        )
                    }
                }
            }
        }

        // Bottom Sheets
        if (state.showToyboxSheet) {
            ToyboxSheet(
                totalStars = state.totalStars,
                practicedDaysCount = state.practicedDaysCount,
                selectedHat = state.selectedHat,
                selectedTheme = state.selectedTheme,
                selectedDialStyle = state.selectedDialStyle,
                selectedChimePack = state.selectedChimePack,
                lockedItemNotice = state.lockedItemNotice,
                onSelectHat = viewModel::selectHat,
                onSelectTheme = viewModel::selectTheme,
                onSelectDialStyle = viewModel::selectDialStyle,
                onSelectChimePack = viewModel::selectChimePack,
                onDismiss = { viewModel.openToybox(false) }
            )
        }

        if (state.showParentCornerSheet) {
            val speechStatus by viewModel.soundPort.speechStatus.collectAsStateWithLifecycle(SpeechStatus.STARTING)
            ParentCornerSheet(
                speechStatus = speechStatus,
                onPreviewVoice = viewModel::previewVoice,
                onSelectPipVoice = viewModel::selectPipVoice,
                state = state,
                onSelectStage = { viewModel.selectStageFromParent(it) },
                onSetStageLocked = viewModel::setStageLockedByParent,
                onToggleMagicPeek = viewModel::toggleMagicPeek,
                onToggleDigitalBridge = viewModel::toggleDigitalBridge,
                onSetUse24HourFormat = viewModel::setUse24HourFormat,
                onSetVoiceEnabled = viewModel::setVoiceEnabled,
                onSetSoundEffectsEnabled = viewModel::setSoundEffectsEnabled,
                onSwitchProfile = viewModel::switchProfile,
                onAddProfile = viewModel::addProfile,
                onDeleteProfile = viewModel::deleteProfile,
                onAddCustomRoutine = viewModel::addCustomRoutine,
                onDeleteCustomRoutine = viewModel::deleteCustomRoutine,
                onPlayCustomRoutine = viewModel::startRoutineQuest,
                onPracticeTrap = viewModel::startTrapPractice,
                onResetProgress = viewModel::resetProgress,
                onDismiss = { viewModel.openParentCorner(false) }
            )
        }
    }
}

@Composable
private fun UnlockToastBanner(
    state: ClockUiState,
    onTap: () -> Unit
) {
    val activeToast = state.activeUnlockToast
    AnimatedVisibility(visible = activeToast != null) {
        activeToast?.let { toast ->
            val actionHint = when (toast.target) {
                UnlockToastTarget.TOYBOX -> "Tap to try!"
                UnlockToastTarget.STAGE -> "Tap to play!"
            }
            val queueSuffix = if (state.unlockQueue.size > 1) {
                " (+${state.unlockQueue.size - 1} more)"
            } else ""

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFFFFE599),
                shadowElevation = 3.dp,
                modifier = Modifier
                    .padding(bottom = 6.dp)
                    .clickable(onClick = onTap)
            ) {
                Text(
                    text = "🎉 ${toast.message} $actionHint$queueSuffix",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color(0xFF4A2E00),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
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
    val fontScale = LocalDensity.current.fontScale
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val compactMode = maxWidth < 375.dp || fontScale >= 1.2f
        val tightLandscape = maxWidth < 335.dp

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            // Explore / Quests Segmented Switch (strictly >= 48dp touch height, zero truncation on 640x360dp!)
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = Color(0xF2FFFDF6),
                shadowElevation = 3.dp
            ) {
                Row(modifier = Modifier.padding(2.dp)) {
                    ModeTabPill(
                        label = "Play",
                        icon = AppIcons.Explore,
                        selected = state.mode == AppMode.EXPLORE,
                        compact = compactMode,
                        tight = tightLandscape,
                        onClick = { onSelectMode(AppMode.EXPLORE) }
                    )
                    Spacer(Modifier.width(2.dp))
                    ModeTabPill(
                        label = "Quests",
                        icon = AppIcons.Sparkle,
                        selected = state.mode == AppMode.STORY_QUEST,
                        compact = compactMode,
                        tight = tightLandscape,
                        onClick = { onSelectMode(AppMode.STORY_QUEST) }
                    )
                }
            }

            Spacer(Modifier.width(if (tightLandscape) 3.dp else 6.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (tightLandscape) 3.dp else 4.dp)
            ) {
                // Stars & Toybox Button (48dp touch height)
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color(0xF5FFF3CE),
                    shadowElevation = 3.dp,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .clickable(onClick = onOpenToybox)
                        .semantics { contentDescription = "Open Pip's Hat and Clocksmith Toybox. ${state.totalStars} stars." }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = if (tightLandscape) 6.dp else if (compactMode) 8.dp else 10.dp)
                    ) {
                        Icon(
                            imageVector = AppIcons.Star,
                            contentDescription = null,
                            tint = Color(0xFFC47A00),
                            modifier = Modifier.size(if (tightLandscape) 15.dp else 18.dp)
                        )
                        Spacer(Modifier.width(2.dp))
                        Text(
                            text = "${state.totalStars}",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = if (tightLandscape) 13.sp else if (compactMode) 14.sp else 16.sp
                            ),
                            color = Color(0xFF4A2E00),
                            maxLines = 1,
                            softWrap = false
                        )
                        if (!compactMode) {
                            Spacer(Modifier.width(3.dp))
                            Icon(
                                imageVector = AppIcons.Toybox,
                                contentDescription = null,
                                tint = Color(0xFF8C532A),
                                modifier = Modifier.size(17.dp)
                            )
                        }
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
                            imageVector = if (audioOn) AppIcons.VolumeUp else AppIcons.VolumeOff,
                            contentDescription = null,
                            tint = if (audioOn) Color(0xFF0A6C7A) else Color(0xFF5A6270),
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }

                // 3-Second-Hold Parent Corner Gate Button (48dp + TalkBack accessible!)
                ParentHoldGateButton(
                    onUnlocked = onParentGateUnlocked,
                    onShortTap = onParentShortTap
                )
            }
        }
    }
}

@Composable
private fun ModeTabPill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    compact: Boolean,
    tight: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(if (selected) Color(0xFF0A6C7A) else Color.Transparent)
            .clickable(onClick = onClick)
            .semantics {
                this.role = Role.Tab
                this.selected = selected
            }
            .padding(horizontal = if (tight) 6.dp else if (compact) 8.dp else 11.dp, vertical = 6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) Color.White else Color(0xFF3E4B63),
            modifier = Modifier.size(if (tight) 14.dp else 16.dp)
        )
        Spacer(Modifier.width(if (tight) 3.dp else 4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = if (tight) 11.5.sp else if (compact) 12.sp else 14.sp
            ),
            color = if (selected) Color.White else Color(0xFF2B3A54),
            maxLines = 1,
            softWrap = false
        )
    }
}

/**
 * 3-second press-and-hold Parent Gate with live circular progress fill + TalkBack click action.
 */
@Composable
private fun ParentHoldGateButton(
    onUnlocked: () -> Unit,
    onShortTap: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val currentOnUnlocked by rememberUpdatedState(onUnlocked)
    val currentOnShortTap by rememberUpdatedState(onShortTap)
    var holdProgress by remember { mutableFloatStateOf(0f) }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(Color(0xF2FFFDF6))
            .semantics {
                contentDescription = "Parent Corner. Press and hold for 3 seconds, or activate with TalkBack."
                onClick(label = "Open Parent Corner") {
                    currentOnUnlocked()
                    true
                }
            }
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
                                currentOnUnlocked()
                                break
                            }
                            delay(25L)
                        }
                    }
                    waitForUpOrCancellation()
                    holdJob.cancel()
                    if (!unlocked && holdProgress < 0.25f) {
                        currentOnShortTap()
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
            imageVector = AppIcons.Lock,
            contentDescription = null,
            tint = Color(0xFF3D4B63),
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun ExploreStatusChip(
    state: ClockUiState,
    onSpeakTime: () -> Unit,
    onToggleLiveNow: () -> Unit
) {
    val period = ClockMath.timeOfDayPeriod(state.totalMinutes)
    val hourZone = ClockMath.continuousHourZone(state.totalMinutes)
    val primaryLabel = if (state.isLiveNowMode && !state.activeStage.showMinuteHand) {
        ClockMath.stage1LivePhrasing(state.totalMinutes)
    } else {
        ClockMath.bilingualChipLabel(
            state.totalMinutes,
            hourOnlyMode = !state.activeStage.showMinuteHand,
            use24Hour = state.use24HourFormat
        )
    }
    val matchedRoutine = state.matchingExploreRoutine
    val statusTag = when {
        state.isLiveNowMode && !state.activeStage.showMinuteHand -> "Live • $hourZone's yard"
        state.isLiveNowMode -> "Live • ${period.label}"
        matchedRoutine != null -> "${matchedRoutine.emoji} ${matchedRoutine.label} • ${state.activeStage.shortTitle}"
        else -> {
            val noPeek = if (state.activeStageHasNoPeekStar) " 🌟" else ""
            "${period.label} • ${state.activeStage.shortTitle}$noPeek"
        }
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color(0xF2FFFDF6),
            shadowElevation = 3.dp,
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(22.dp))
                .clickable(onClick = onSpeakTime)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Icon(
                    imageVector = AppIcons.VolumeUp,
                    contentDescription = "Hear time",
                    tint = Color(0xFF0A6C7A),
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = primaryLabel,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color(0xFF1C2A44),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = statusTag,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = if (state.isLiveNowMode) Color(0xFFC43E1C) else Color(0xFF0A6C7A),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // E3: 1-tap "Right Now!" live real-time sync pill
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = if (state.isLiveNowMode) Color(0xFFC43E1C) else Color(0xF2FFFDF6),
            shadowElevation = 3.dp,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(22.dp))
                .clickable(onClick = onToggleLiveNow)
                .semantics {
                    contentDescription = if (state.isLiveNowMode) "Live clock on. Tap to stop live sync." else "Sync clock to real time right now"
                }
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp)
            ) {
                Icon(
                    imageVector = AppIcons.Schedule,
                    contentDescription = null,
                    tint = if (state.isLiveNowMode) Color.White else Color(0xFFC43E1C),
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = if (state.isLiveNowMode) "Live" else "Now",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (state.isLiveNowMode) Color.White else Color(0xFF1C2A44),
                    maxLines = 1,
                    softWrap = false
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
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF0A6C7A))
            ) {
                Icon(
                    imageVector = AppIcons.VolumeUp,
                    contentDescription = "Replay spoken prompt",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "${quest.emoji}  ${quest.title}  •  ${state.activeStage.shortTitle}",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFF0A6C7A),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    // UX-4: Calm visual star-mastery pips toward stage completion
                    val stageDone = state.stageCompletedCount(state.activeStage)
                    val stageTotal = state.stageTotalCount(state.activeStage).coerceIn(1, 6)
                    Spacer(Modifier.width(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        for (i in 0 until stageTotal) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(if (i < stageDone) Color(0xFFD98A00) else Color(0xFFD3DFDE))
                            )
                        }
                    }
                }
                Text(
                    text = feedback?.headline ?: quest.prompt,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp),
                    color = Color(0xFF1C2A44),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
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
    onAdjustReadMinuteStep: (Int) -> Unit,
    onAdjustReadMinuteDelta: (Int) -> Unit
) {
    val compactFont = LocalDensity.current.fontScale >= 1.25f
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth()
    ) {
        // Tactile Read-the-Clock Stepper Picker (when in READ_CLOCK quest and not yet solved)
        if (state.isReadQuestUnsolved) {
            ReadClockStepperRow(
                hourDisplay = if (state.use24HourFormat) state.readGuessHour24.toString().padStart(2, '0') else state.readGuessHour12.toString(),
                minute = state.readGuessMinute,
                stage = state.activeStage,
                onAdjustHour = onAdjustReadHour,
                onAdjustMinuteStep = onAdjustReadMinuteStep,
                onAdjustMinuteDelta = onAdjustReadMinuteDelta
            )
            Spacer(Modifier.height(6.dp))
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compactFont) 6.dp else 8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            // Magic Peek X-Ray Toggle Pill (min 52dp, expands safely at 1.5x font scale!)
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = if (state.magicPeekEnabled) Color(0xFF1C2A44) else Color(0xF2FFFDF6),
                shadowElevation = 3.dp,
                modifier = Modifier
                    .heightIn(min = 52.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .clickable(onClick = onToggleMagicPeek)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = if (compactFont) 9.dp else 12.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = if (state.magicPeekEnabled) AppIcons.Visibility else AppIcons.VisibilityOff,
                        contentDescription = "Toggle Magic Peek X-Ray",
                        tint = if (state.magicPeekEnabled) Color(0xFFFFD166) else Color(0xFF3E4B63),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "X-Ray",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = if (compactFont) 12.sp else 14.sp
                        ),
                        color = if (state.magicPeekEnabled) Color.White else Color(0xFF1C2A44),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            if (state.mode == AppMode.EXPLORE) {
                if (state.showDigitalBridge) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = Color(0xF5FFFDF6),
                        shadowElevation = 3.dp,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .clickable(onClick = onSpeakTime)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = ClockMath.formatDigital(
                                    totalMinutes = state.totalMinutes,
                                    stage = state.activeStage,
                                    use24Hour = state.use24HourFormat,
                                    preserveExactMinutes = state.isLiveNowMode
                                ),
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontSize = if (compactFont) 17.sp else 22.sp
                                ),
                                color = Color(0xFF1C2A44),
                                maxLines = 1,
                                softWrap = false
                            )
                            if (!state.use24HourFormat) {
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = ClockMath.formatAmPm(state.totalMinutes),
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontSize = if (compactFont) 11.sp else 13.sp
                                    ),
                                    color = Color(0xFFC43E1C),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                } else {
                    Spacer(Modifier.weight(1f))
                }

                Button(
                    onClick = onSpeakTime,
                    shape = RoundedCornerShape(24.dp),
                    contentPadding = PaddingValues(horizontal = if (compactFont) 10.dp else 14.dp, vertical = 10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC43E1C)),
                    modifier = Modifier.heightIn(min = 52.dp)
                ) {
                    Icon(
                        imageVector = AppIcons.VolumeUp,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "Say It!",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = if (compactFont) 12.sp else 14.sp
                        ),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            } else {
                val solved = state.feedback?.isCorrect == true
                Button(
                    onClick = if (solved) onNextQuest else onCheckQuest,
                    shape = RoundedCornerShape(24.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (solved) Color(0xFF2B9348) else Color(0xFFC43E1C)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp)
                ) {
                    Icon(
                        imageVector = if (solved) AppIcons.PlayArrow else AppIcons.Check,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = when {
                            solved -> "Next Adventure!"
                            state.currentQuest?.type == QuestType.READ_CLOCK -> "Tell Pip!"
                            state.currentQuest?.type == QuestType.ADJUST_CLOCK -> "Check Jump!"
                            else -> "Check Time!"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Tactile Read-the-Clock Stepper Picker.
 * - Stage 1: Hour-only stepper + "o'clock"
 * - Stages 2–4: Single responsive Hour + Minute row (scales at 1.5x font scale!)
 * - Stage 5 (snapMinutes == 1): Ergonomic ±5 / ±1 minute controls + press-and-hold repeat
 *   (kills the 48-tap wall while keeping every target >= 44–48dp on 360dp phones!).
 */
@Composable
private fun ReadClockStepperRow(
    hourDisplay: String,
    minute: Int,
    stage: SkillStage,
    onAdjustHour: (Int) -> Unit,
    onAdjustMinuteStep: (Int) -> Unit,
    onAdjustMinuteDelta: (Int) -> Unit
) {
    val showMinutes = stage.showMinuteHand
    val isStage5Exact = stage == SkillStage.STAGE_5_EXACT_MINUTES

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color(0xF5FFFDF6),
        shadowElevation = 3.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        if (isStage5Exact) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Hour",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color(0xFFC43E1C),
                        modifier = Modifier.padding(end = 8.dp)
                    )
                    RepeatableStepperButton(
                        icon = AppIcons.Remove,
                        tint = Color(0xFFC43E1C),
                        contentDesc = "Previous hour",
                        onStep = { onAdjustHour(-1) }
                    )
                    Text(
                        text = "$hourDisplay:${minute.toString().padStart(2, '0')}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color(0xFF1C2A44),
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .widthIn(min = 84.dp)
                            .padding(horizontal = 8.dp)
                    )
                    RepeatableStepperButton(
                        icon = AppIcons.Add,
                        tint = Color(0xFFC43E1C),
                        contentDesc = "Next hour",
                        onStep = { onAdjustHour(1) }
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    MinuteDeltaPillButton("-5", "Subtract 5 minutes") { onAdjustMinuteDelta(-5) }
                    MinuteDeltaPillButton("-1", "Subtract 1 minute") { onAdjustMinuteDelta(-1) }
                    Text(
                        text = ":${minute.toString().padStart(2, '0')}",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color(0xFF0A6C7A),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.widthIn(min = 44.dp)
                    )
                    MinuteDeltaPillButton("+1", "Add 1 minute") { onAdjustMinuteDelta(1) }
                    MinuteDeltaPillButton("+5", "Add 5 minutes") { onAdjustMinuteDelta(5) }
                }
            }
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp)
            ) {
                RepeatableStepperButton(
                    icon = AppIcons.Remove,
                    tint = Color(0xFFC43E1C),
                    contentDesc = "Previous hour",
                    onStep = { onAdjustHour(-1) }
                )
                Text(
                    text = hourDisplay,
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color(0xFFC43E1C),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier
                        .widthIn(min = 38.dp)
                        .padding(horizontal = 4.dp)
                )
                RepeatableStepperButton(
                    icon = AppIcons.Add,
                    tint = Color(0xFFC43E1C),
                    contentDesc = "Next hour",
                    onStep = { onAdjustHour(1) }
                )

                if (showMinutes) {
                    Text(
                        text = ":",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color(0xFF1C2A44),
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    RepeatableStepperButton(
                        icon = AppIcons.Remove,
                        tint = Color(0xFF0A6C7A),
                        contentDesc = "Previous minutes",
                        onStep = { onAdjustMinuteStep(-1) }
                    )
                    Text(
                        text = minute.toString().padStart(2, '0'),
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color(0xFF0A6C7A),
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier
                            .widthIn(min = 44.dp)
                            .padding(horizontal = 4.dp)
                    )
                    RepeatableStepperButton(
                        icon = AppIcons.Add,
                        tint = Color(0xFF0A6C7A),
                        contentDesc = "Next minutes",
                        onStep = { onAdjustMinuteStep(1) }
                    )
                } else {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "o'clock",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color(0xFF1C2A44),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@Composable
private fun MinuteDeltaPillButton(
    label: String,
    contentDesc: String,
    onStep: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val currentOnStep by rememberUpdatedState(onStep)
    val tint = Color(0xFF0A6C7A)

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .heightIn(min = 48.dp)
            .widthIn(min = 48.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(tint.copy(alpha = 0.14f))
            .semantics {
                contentDescription = contentDesc
                role = Role.Button
                onClick(label = contentDesc) {
                    currentOnStep()
                    true
                }
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    currentOnStep()
                    val repeatJob = scope.launch {
                        delay(380L)
                        while (isActive) {
                            currentOnStep()
                            delay(140L)
                        }
                    }
                    waitForUpOrCancellation()
                    repeatJob.cancel()
                }
            }
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = tint,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun RepeatableStepperButton(
    icon: ImageVector,
    tint: Color,
    contentDesc: String,
    onStep: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val currentOnStep by rememberUpdatedState(onStep)

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(tint.copy(alpha = 0.14f))
            .semantics {
                contentDescription = contentDesc
                role = Role.Button
                onClick(label = contentDesc) {
                    currentOnStep()
                    true
                }
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    currentOnStep()
                    val repeatJob = scope.launch {
                        delay(380L)
                        while (isActive) {
                            currentOnStep()
                            delay(140L)
                        }
                    }
                    waitForUpOrCancellation()
                    repeatJob.cancel()
                }
            }
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(24.dp)
        )
    }
}
