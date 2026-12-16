package com.ticktocksky.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ticktocksky.app.BuildConfig
import com.ticktocksky.app.domain.CustomRoutine
import com.ticktocksky.app.domain.PipVoice
import com.ticktocksky.app.domain.ProfileManager
import com.ticktocksky.app.domain.ProgressSchemaV2
import com.ticktocksky.app.domain.RoutineManager
import com.ticktocksky.app.domain.SpeechStatus
import com.ticktocksky.app.model.ClockMath
import com.ticktocksky.app.model.MisconceptionTag
import com.ticktocksky.app.model.SkillStage
import com.ticktocksky.app.ui.icons.AppIcons
import com.ticktocksky.app.viewmodel.ClockUiState

/**
 * Zero-Trap Parent Corner reached via 3-second press-and-hold gate (or TalkBack action).
 * Sprint 2 adds Offline Multi-Child Profiles (up to 4), Per-Stage Learning Insights +
 * Top Traps with 1-tap "Practice Trap", and 24-Hour Clock Format toggle.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ParentCornerSheet(
    state: ClockUiState,
    onSelectStage: (SkillStage) -> Unit,
    onSetStageLocked: (Boolean) -> Unit,
    onToggleMagicPeek: () -> Unit,
    onToggleDigitalBridge: () -> Unit,
    onSetUse24HourFormat: (Boolean) -> Unit,
    speechStatus: SpeechStatus,
    onPreviewVoice: () -> Unit,
    onSelectPipVoice: (PipVoice) -> Unit,
    onSetVoiceEnabled: (Boolean) -> Unit,
    onSetSoundEffectsEnabled: (Boolean) -> Unit,
    onSwitchProfile: (String) -> Unit,
    onAddProfile: (String) -> Unit,
    onDeleteProfile: (String) -> Unit,
    onAddCustomRoutine: (label: String, emoji: String, hour24: Int, minute: Int) -> Unit,
    onDeleteCustomRoutine: (String) -> Unit,
    onPlayCustomRoutine: (CustomRoutine) -> Unit,
    onPracticeTrap: (MisconceptionTag) -> Unit,
    onResetProgress: () -> Unit,
    onDismiss: () -> Unit
) {
    var confirmReset by remember { mutableStateOf(false) }
    var showPrivacyPolicy by remember { mutableStateOf(false) }
    var showAddProfileField by remember { mutableStateOf(false) }
    var newChildName by remember { mutableStateOf("") }
    var showAddRoutineForm by remember { mutableStateOf(false) }
    var routineLabel by remember { mutableStateOf("") }
    var routineEmoji by remember { mutableStateOf(RoutineManager.PRESET_EMOJIS.first()) }
    var routineHour24 by remember { mutableStateOf(8) }
    var routineMinute by remember { mutableStateOf(0) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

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
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp)
        ) {
            Text(
                text = "Parent Corner",
                style = MaterialTheme.typography.headlineMedium,
                color = Color(0xFF1C2A44)
            )
            Spacer(Modifier.height(6.dp))
            val versionLabel = "v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})"
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFE3F6E8)
                ) {
                    Text(
                        text = "100% Offline  •  Zero Ads  •  All 5 Stages Free",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color(0xFF185A34),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFF4EFE5),
                    modifier = Modifier.clearAndSetSemantics {
                        contentDescription =
                            "App version ${BuildConfig.VERSION_NAME}, build ${BuildConfig.VERSION_CODE}"
                    }
                ) {
                    Text(
                        text = "Version ${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color(0xFF1C2A44),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            // ==================== E6: Offline Child Profiles (up to 4) ====================
            Spacer(Modifier.height(18.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Child Profiles (${state.profiles.size}/${ProgressSchemaV2.MAX_PROFILES})",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color(0xFF1C2A44)
                )
                if (state.profiles.size < ProgressSchemaV2.MAX_PROFILES && !showAddProfileField) {
                    OutlinedButton(
                        onClick = { showAddProfileField = true },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(AppIcons.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add Child")
                    }
                }
            }
            Spacer(Modifier.height(8.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                state.profiles.forEach { profile ->
                    val isActive = profile.id == state.activeProfileId
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (isActive) Color(0xFFD2F3F7) else Color(0xFFF4EFE5))
                            .border(
                                width = if (isActive) 2.dp else 1.dp,
                                color = if (isActive) Color(0xFF0A6C7A) else Color(0xFFD9D2C5),
                                shape = RoundedCornerShape(16.dp)
                            )
                            .clickable { onSwitchProfile(profile.id) }
                            .padding(start = 12.dp, end = if (state.profiles.size > 1) 4.dp else 12.dp, top = 6.dp, bottom = 6.dp)
                    ) {
                        Text(ProfileManager.avatarEmoji(profile.avatarId), style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.width(6.dp))
                        Column {
                            Text(
                                text = profile.name,
                                style = MaterialTheme.typography.labelLarge,
                                color = Color(0xFF1C2A44)
                            )
                            Text(
                                text = "★${profile.totalStars} • S${profile.activeStageNumber}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF47556B)
                            )
                        }
                        if (state.profiles.size > 1) {
                            IconButton(
                                onClick = { onDeleteProfile(profile.id) },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = AppIcons.Delete,
                                    contentDescription = "Delete ${profile.name}",
                                    tint = Color(0xFF8C3A2B),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (showAddProfileField) {
                Spacer(Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = newChildName,
                        onValueChange = { newChildName = it.take(18) },
                        label = { Text("Child's name") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            onAddProfile(newChildName)
                            newChildName = ""
                            showAddProfileField = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0A6C7A))
                    ) {
                        Text("Add")
                    }
                }
            }

            // ==================== E6: Parent Misconception Insights ====================
            Spacer(Modifier.height(16.dp))
            HorizontalDivider(color = Color(0xFFE5DFD3))
            Spacer(Modifier.height(14.dp))

            Text(
                text = "${state.activeProfileName}'s Learning Insights",
                style = MaterialTheme.typography.titleMedium,
                color = Color(0xFF1C2A44)
            )
            Text(
                text = "Days played: ${state.insights.totalPracticedDays}  •  No-Peek Badges: ${state.noPeekStages.size}/5",
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFF4A5A75)
            )

            if (state.insights.topTraps.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Top Tricky Spots",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color(0xFF9C4A00)
                )
                Spacer(Modifier.height(6.dp))
                state.insights.topTraps.forEach { trap ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFFFFF3D9))
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = trap.tag.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = Color(0xFF4A2E00)
                            )
                            Text(
                                text = "${trap.missCount} gentle retries so far",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF6B4E16)
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = { onPracticeTrap(trap.tag) },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC43E1C))
                        ) {
                            Text("Practice Trap", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            // ==================== E5: Custom Family Routines ("My Day with Pip") ====================
            Spacer(Modifier.height(16.dp))
            HorizontalDivider(color = Color(0xFFE5DFD3))
            Spacer(Modifier.height(14.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "My Day with Pip (${state.customRoutines.size}/${RoutineManager.MAX_ROUTINES})",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color(0xFF1C2A44)
                    )
                    Text(
                        text = "Add your family's real wake-up, bus & bedtime anchors!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFF4A5A75)
                    )
                }
                if (state.customRoutines.size < RoutineManager.MAX_ROUTINES && !showAddRoutineForm) {
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = { showAddRoutineForm = true },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(AppIcons.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add")
                    }
                }
            }

            if (state.customRoutines.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                state.customRoutines.forEach { routine ->
                    val timeStr = ClockMath.formatDigital(
                        routine.totalMinutes.toFloat(),
                        use24Hour = state.use24HourFormat
                    ) + if (state.use24HourFormat) "" else " ${ClockMath.formatAmPm(routine.totalMinutes.toFloat())}"
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFFF4EFE5))
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(routine.emoji, style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = routine.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color(0xFF1C2A44),
                                    maxLines = 2
                                )
                                Text(
                                    text = timeStr,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF0A6C7A)
                                )
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedButton(
                                onClick = { onPlayCustomRoutine(routine) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text("Play", style = MaterialTheme.typography.labelMedium)
                            }
                            IconButton(
                                onClick = { onDeleteCustomRoutine(routine.id) },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    imageVector = AppIcons.Delete,
                                    contentDescription = "Delete ${routine.label}",
                                    tint = Color(0xFF8C3A2B),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (showAddRoutineForm) {
                Spacer(Modifier.height(10.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFFF7F2E8))
                        .padding(12.dp)
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        RoutineManager.PRESET_EMOJIS.forEach { emoji ->
                            val selected = emoji == routineEmoji
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) Color(0xFFD2F3F7) else Color.White,
                                modifier = Modifier
                                    .border(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) Color(0xFF0A6C7A) else Color(0xFFD9D2C5),
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .clickable { routineEmoji = emoji }
                            ) {
                                Text(emoji, modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp))
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = routineLabel,
                        onValueChange = { routineLabel = it.take(RoutineManager.MAX_LABEL_LENGTH) },
                        label = { Text("Routine name (max 24 chars)") },
                        placeholder = { Text("e.g., School Bus or Bedtime") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedButton(
                                onClick = { routineHour24 = (routineHour24 + 23) % 24 },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) { Text("-H") }
                            Spacer(Modifier.width(4.dp))
                            OutlinedButton(
                                onClick = { routineHour24 = (routineHour24 + 1) % 24 },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) { Text("+H") }
                            Spacer(Modifier.width(8.dp))
                            val previewMin = routineHour24 * 60f + routineMinute
                            val previewText = ClockMath.formatDigital(previewMin, use24Hour = state.use24HourFormat) +
                                if (state.use24HourFormat) "" else " ${ClockMath.formatAmPm(previewMin)}"
                            Text(
                                text = previewText,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color(0xFF1C2A44)
                            )
                            Spacer(Modifier.width(8.dp))
                            OutlinedButton(
                                onClick = { routineMinute = (routineMinute + 5) % 60 },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) { Text("+5m") }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { showAddRoutineForm = false },
                            modifier = Modifier.weight(1f)
                        ) { Text("Cancel") }
                        Button(
                            onClick = {
                                if (routineLabel.trim().isNotEmpty()) {
                                    onAddCustomRoutine(routineLabel, routineEmoji, routineHour24, routineMinute)
                                    routineLabel = ""
                                    showAddRoutineForm = false
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0A6C7A)),
                            modifier = Modifier.weight(1f)
                        ) { Text("Save Routine") }
                    }
                }
            }

            // ==================== 5-Stage Montessori Ladder ====================
            Spacer(Modifier.height(16.dp))
            HorizontalDivider(color = Color(0xFFE5DFD3))
            Spacer(Modifier.height(14.dp))
            Text(
                text = "5-Stage Montessori Skill Ladder",
                style = MaterialTheme.typography.titleMedium,
                color = Color(0xFF1C2A44)
            )
            Text(
                text = "Tap any stage to match your child's current comfort level.",
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFF4A5A75)
            )
            Spacer(Modifier.height(10.dp))

            SkillStage.entries.forEach { stage ->
                val isSelected = state.activeStage == stage
                val done = state.stageCompletedCount(stage)
                val total = state.stageTotalCount(stage).coerceAtLeast(1)
                val fraction = (done.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                val insight = state.insights.stageInsights.firstOrNull { it.stage == stage }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (isSelected) Color(0xFFD2F3F7) else Color(0xFFF4EFE5))
                        .border(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) Color(0xFF0A6C7A) else Color(0xFFD9D2C5),
                            shape = RoundedCornerShape(16.dp)
                        )
                        .clickable { onSelectStage(stage) }
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stage.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color(0xFF1C2A44),
                            modifier = Modifier.weight(1f)
                        )
                        val accuracyText = insight?.firstTryPercent?.let { " • $it% 1st" } ?: ""
                        val noPeekBadge = if (insight?.hasNoPeekStar == true) " 🌟" else ""
                        Text(
                            text = "$done/$total$accuracyText$noPeekBadge",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color(0xFF0A6C7A)
                        )
                    }
                    Text(
                        text = stage.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFF4A5A75)
                    )
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { fraction },
                        color = Color(0xFF0A6C7A),
                        trackColor = Color(0xFFDCE7EA),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            ParentSwitchRow(
                title = "Lock Current Stage",
                subtitle = "Keep quests on this stage without auto-advancing",
                checked = state.stageLockedByParent,
                onCheckedChange = onSetStageLocked
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = Color(0xFFE5DFD3))

            Text(
                text = "Learning Scaffolds, Format & Audio",
                style = MaterialTheme.typography.titleMedium,
                color = Color(0xFF1C2A44)
            )
            Spacer(Modifier.height(6.dp))

            ParentSwitchRow(
                title = "Magic Peek X-Ray",
                subtitle = "Hour-Zone pizza slices, rotating gears & 5-min jump arcs",
                checked = state.magicPeekEnabled,
                onCheckedChange = { onToggleMagicPeek() }
            )
            ParentSwitchRow(
                title = "Synced Digital Bridge",
                subtitle = "Shows digital readout in Explore mode (hidden during read checks)",
                checked = state.showDigitalBridge,
                onCheckedChange = { onToggleDigitalBridge() }
            )
            ParentSwitchRow(
                title = "24-Hour Clock Format",
                subtitle = "Displays 00:00–23:59 digital readout & inner 13–24 X-Ray ring",
                checked = state.use24HourFormat,
                onCheckedChange = onSetUse24HourFormat
            )
            ParentSwitchRow(
                title = "Pip’s voice",
                subtitle = when (speechStatus) {
                    SpeechStatus.STARTING -> "Checking for an offline English voice…"
                    SpeechStatus.UNAVAILABLE -> "Pip’s voice is unavailable offline. You can still play."
                    SpeechStatus.RECORDINGS_ONLY, SpeechStatus.RECORDINGS_NO_PREVIEW ->
                        "Pip speaks with bundled offline recordings. Custom routines need an offline English device voice."
                    SpeechStatus.READY -> "Pip speaks with your chosen offline voice (device voice for custom routines)."
                },
                checked = state.voiceEnabled,
                onCheckedChange = onSetVoiceEnabled
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth().selectableGroup().padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PipVoice.entries.forEach { voice ->
                    val selected = state.pipVoice == voice
                    val shape = RoundedCornerShape(16.dp)
                    val ink = Color(0xFF1C2A44)
                    Box(
                        modifier = Modifier
                            .clip(shape)
                            .background(if (selected) ink else Color.Transparent)
                            .border(1.dp, if (selected) ink else Color(0xFF858995), shape)
                            .selectable(
                                selected = selected,
                                role = Role.RadioButton,
                                onClick = { onSelectPipVoice(voice) }
                            )
                            .heightIn(min = 48.dp)
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = voice.label,
                            color = if (selected) Color.White else ink,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
            OutlinedButton(
                onClick = onPreviewVoice,
                enabled = state.voiceEnabled && speechStatus.canPreview,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Try Pip’s voice")
            }
            ParentSwitchRow(
                title = "Wooden Ticks & Marimba Chimes",
                subtitle = "Play ticks, chimes and Pip’s hoot.",
                checked = state.soundEffectsEnabled,
                onCheckedChange = onSetSoundEffectsEnabled
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = Color(0xFFE5DFD3))

            if (!confirmReset) {
                OutlinedButton(
                    onClick = { confirmReset = true },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFB3391B)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Reset ${state.activeProfileName}'s Stars & Progress")
                }
            } else {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = { confirmReset = false },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel")
                    }
                    OutlinedButton(
                        onClick = {
                            onResetProgress()
                            confirmReset = false
                        },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFB3391B)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Confirm Reset", fontWeight = FontWeight.Bold)
                    }
                }
            }

            // ==================== Google Play Families Policy: In-App Privacy Policy ====================
            HorizontalDivider(modifier = Modifier.padding(vertical = 14.dp), color = Color(0xFFE5DFD3))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFFF4EFE5))
                    .padding(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Privacy Policy & Child Safety",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color(0xFF1C2A44),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = { showPrivacyPolicy = !showPrivacyPolicy },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text(if (showPrivacyPolicy) "Hide" else "Read")
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "TickTock Sky is 100% offline, has zero internet permissions, zero ads, and collects zero personal data.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF47556B)
                )
                if (showPrivacyPolicy) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Data Collection & Sharing: TickTock Sky does not collect, transmit, sell, or share any personal information, usage analytics, device identifiers, location data, photos, or audio recordings. The app requests zero network permissions and bundles zero third-party advertising or tracking SDKs.\n\n" +
                            "Local On-Device Storage: Child profile names (nicknames you enter), stars, unlocked hats, custom family routines, and audio settings are stored exclusively on this device in private app storage. Nothing ever leaves your device.\n\n" +
                            "Data Retention & Deletion: Local progress remains on this device until you tap \"Reset Stars & Progress\", delete a child profile, clear app data in Android Settings, or uninstall the app.\n\n" +
                            "Pip plays saved recordings and uses Android’s offline voice for other lines.\n\n" +
                            "COPPA & GDPR-K Compliance: Built specifically for children ages 5–8 under Google Play Families standards with a 3-second Parent Gate protecting settings.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF2B3A55)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "TickTock Sky $versionLabel • Offline Educational Edition",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF5A687D)
                )
            }
        }
        }
    }
}

@Composable
private fun ParentSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = onCheckedChange
            )
            .padding(vertical = 8.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = Color(0xFF1C2A44)
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFF47556B)
            )
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = null,
            modifier = Modifier.clearAndSetSemantics {}
        )
    }
}
