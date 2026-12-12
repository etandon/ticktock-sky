package com.ticktocksky.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ticktocksky.app.model.SkillStage
import com.ticktocksky.app.viewmodel.ClockUiState

/**
 * Zero-Trap Parent Corner reached via 3-second press-and-hold gate.
 * Lets parents inspect the 5-Stage Montessori mastery ladder, switch/lock their child's
 * current stage, toggle learning scaffolds, and verify 100% offline/ad-free operation.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ParentCornerSheet(
    state: ClockUiState,
    onSelectStage: (SkillStage) -> Unit,
    onSetStageLocked: (Boolean) -> Unit,
    onToggleMagicPeek: () -> Unit,
    onToggleDigitalBridge: () -> Unit,
    onSetVoiceEnabled: (Boolean) -> Unit,
    onSetSoundEffectsEnabled: (Boolean) -> Unit,
    onResetProgress: () -> Unit,
    onDismiss: () -> Unit
) {
    var confirmReset by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFFFFFDF6)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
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

            Spacer(Modifier.height(18.dp))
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
                            color = Color(0xFF1C2A44)
                        )
                        Text(
                            text = "$done/$total",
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
                text = "Learning Scaffolds & Audio",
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
                title = "Offline Voice Guide (TTS)",
                subtitle = "Reads prompts, times & gentle coaching hints aloud",
                checked = state.voiceEnabled,
                onCheckedChange = onSetVoiceEnabled
            )
            ParentSwitchRow(
                title = "Wooden Ticks & Marimba Chimes",
                subtitle = "Synthesized tactile sounds for numbers and snaps",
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
                    Text("Reset Stars & Stage Progress")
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
