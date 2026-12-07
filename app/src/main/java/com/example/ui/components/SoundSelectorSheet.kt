package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.design.AppLayout
import com.example.core.design.GlassSwitchRow
import com.example.core.design.LocalAppColors
import com.example.core.design.PrimaryGlassButton
import com.example.core.design.SecondaryGlassButton
import com.example.domain.model.AppSettings
import com.example.domain.model.ReminderSoundMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SoundSelectorSheet(
    settings: AppSettings,
    onSetSoundMode: (ReminderSoundMode, String?) -> Unit,
    onSetSpokenAnnouncement: (Boolean) -> Unit,
    onTestSound: () -> Unit,
    onDismiss: () -> Unit,
    isPlaying: Boolean = false
) {
    val c = LocalAppColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedMode by rememberSaveable(settings.reminderSoundMode) {
        mutableStateOf(settings.reminderSoundMode)
    }
    var spokenEnabled by rememberSaveable(settings.spokenAnnouncementEnabled) {
        mutableStateOf(settings.spokenAnnouncementEnabled)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = c.glassSurfaceStrong,
        contentColor = c.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = AppLayout.ScreenMargin, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = null,
                    tint = c.accentInk,
                    modifier = Modifier.size(26.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    "Adhan & Reminder Audio",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = c.textPrimary
                )
            }

            Text(
                "Choose how Namaz Times reminds you when Adhan or Iqamah arrives:",
                style = MaterialTheme.typography.bodySmall,
                color = c.textSecondary
            )

            ReminderSoundMode.entries.forEach { mode ->
                val isSelected = selectedMode == mode
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(role = Role.RadioButton) {
                            selectedMode = mode
                            onSetSoundMode(mode, settings.customAdhanUri)
                        }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = isSelected,
                        onClick = {
                            selectedMode = mode
                            onSetSoundMode(mode, settings.customAdhanUri)
                        },
                        colors = RadioButtonDefaults.colors(
                            selectedColor = c.accent,
                            unselectedColor = c.textSecondary
                        )
                    )
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = mode.title,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                            ),
                            color = c.textPrimary
                        )
                        if (mode == ReminderSoundMode.CUSTOM_AUDIO) {
                            Text(
                                text = if (settings.customAdhanUri.isNullOrBlank()) {
                                    "No imported audio yet. Import a file in Notifications settings."
                                } else {
                                    "Using imported audio file"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = c.textSecondary
                            )
                        }
                    }
                }
            }

            SecondaryGlassButton(
                text = if (isPlaying) "Stop Audio Preview" else "Play Sound Preview",
                onClick = onTestSound,
                icon = if (isPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                modifier = Modifier.fillMaxWidth()
            )

            GlassSwitchRow(
                title = "Spoken Announcement",
                subtitle = "Speaks the prayer name aloud (e.g. \"Asr Adhan\") when available",
                checked = spokenEnabled,
                onCheckedChange = {
                    spokenEnabled = it
                    onSetSpokenAnnouncement(it)
                }
            )

            Spacer(Modifier.height(4.dp))

            PrimaryGlassButton(
                text = "Done",
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
        }
    }
}
