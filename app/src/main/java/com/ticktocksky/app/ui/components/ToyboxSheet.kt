package com.ticktocksky.app.ui.components

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ticktocksky.app.model.ChimePack
import com.ticktocksky.app.model.ClockTheme
import com.ticktocksky.app.model.PipHat
import com.ticktocksky.app.ui.icons.AppIcons
import com.ticktocksky.app.ui.theme.ClockPalettes

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ToyboxSheet(
    totalStars: Int,
    selectedHat: PipHat,
    selectedTheme: ClockTheme,
    selectedChimePack: ChimePack,
    lockedItemNotice: String?,
    onSelectHat: (PipHat) -> Unit,
    onSelectTheme: (ClockTheme) -> Unit,
    onSelectChimePack: (ChimePack) -> Unit,
    onDismiss: () -> Unit
) {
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
                        text = "Complete Pip's story quests to unlock rewards!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFF4A5A75)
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

            // Section 1: Pip's Hats (worn above the dial!)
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
                    val unlocked = totalStars >= hat.starsRequired
                    val selected = selectedHat == hat
                    ToyboxPillCard(
                        title = hat.displayName,
                        badgeEmoji = hatEmoji(hat),
                        unlocked = unlocked,
                        selected = selected,
                        starsRequired = hat.starsRequired,
                        onClick = { onSelectHat(hat) }
                    )
                }
            }

            Spacer(Modifier.height(22.dp))

            // Section 2: High-Contrast Procedural Clock Dials
            Text(
                text = "High-Contrast Clock Dials",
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
                    val unlocked = totalStars >= theme.starsRequired
                    val selected = selectedTheme == theme
                    val pal = ClockPalettes.forTheme(theme)
                    ThemeSwatchCard(
                        title = theme.displayName,
                        bezelColor = pal.bezelOuter,
                        dialColor = pal.dialSurface,
                        hourColor = pal.hourHand,
                        minuteColor = pal.minuteHand,
                        unlocked = unlocked,
                        selected = selected,
                        starsRequired = theme.starsRequired,
                        onClick = { onSelectTheme(theme) }
                    )
                }
            }

            Spacer(Modifier.height(22.dp))

            // Section 3: Synthesized Musical Chime Packs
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
                    val selected = selectedChimePack == pack
                    ToyboxPillCard(
                        title = pack.displayName,
                        badgeEmoji = null,
                        unlocked = unlocked,
                        selected = selected,
                        starsRequired = pack.starsRequired,
                        showMusicIcon = true,
                        onClick = { onSelectChimePack(pack) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ToyboxPillCard(
    title: String,
    badgeEmoji: String?,
    unlocked: Boolean,
    selected: Boolean,
    starsRequired: Int,
    showMusicIcon: Boolean = false,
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
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        if (badgeEmoji != null) {
            Text(text = badgeEmoji, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.width(6.dp))
        } else if (showMusicIcon) {
            Icon(
                imageVector = AppIcons.MusicNote,
                contentDescription = null,
                tint = if (unlocked) Color(0xFF0A6C7A) else lockedInk,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
        }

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

@Composable
private fun ThemeSwatchCard(
    title: String,
    bezelColor: Color,
    dialColor: Color,
    hourColor: Color,
    minuteColor: Color,
    unlocked: Boolean,
    selected: Boolean,
    starsRequired: Int,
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
                    selected -> "$title clock theme, selected"
                    unlocked -> "$title clock theme, unlocked"
                    else -> "$title clock theme, locked, requires $starsRequired stars"
                }
            }
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(bezelColor)
                .padding(3.dp)
                .clip(CircleShape)
                .background(dialColor)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                Box(Modifier.size(6.dp).clip(CircleShape).background(hourColor))
                Box(Modifier.size(6.dp).clip(CircleShape).background(minuteColor))
            }
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = if (unlocked) Color(0xFF1C2A44) else lockedInk
        )
        Spacer(Modifier.width(6.dp))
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

private fun hatEmoji(hat: PipHat): String = when (hat) {
    PipHat.NONE -> "🦉"
    PipHat.NIGHTCAP -> "🌙"
    PipHat.CHEF -> "👨‍🍳"
    PipHat.CONDUCTOR -> "🚂"
    PipHat.WIZARD -> "🪄"
    PipHat.ASTRONAUT -> "🚀"
    PipHat.CROWN -> "👑"
}
