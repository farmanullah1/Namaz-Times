package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.design.AmiriFontFamily
import com.example.core.design.ErrorBanner
import com.example.core.design.GlassAlertDialog
import com.example.core.design.GlassCard
import com.example.core.design.GlassFilterChip
import com.example.core.design.GlassOutlinedTextField
import com.example.core.design.JetBrainsMonoFamily
import com.example.core.design.LocalAppColors
import com.example.core.design.Pill
import com.example.domain.model.AdhkarItem
import com.example.domain.model.PersonalDuaEntry
import java.util.UUID

internal val PERSONAL_DUA_TAGS = listOf("Personal", "Family", "Travel", "Seeking")

@Composable
internal fun PersonalDuaCard(
    entry: PersonalDuaEntry,
    onToggleFavorite: () -> Unit,
    onCopy: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val c = LocalAppColors.current
    GlassCard(
        strong = entry.isFavorite,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("personal_dua_card_${entry.id}")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = entry.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = c.textPrimary
                    )
                    Pill(entry.tag, color = c.accentInk, background = c.accentSoft)
                }
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = if (entry.isFavorite) Icons.Filled.Star else Icons.Outlined.StarOutline,
                        contentDescription = if (entry.isFavorite) "Remove favorite" else "Mark favorite",
                        tint = if (entry.isFavorite) c.accentInk else c.textSecondary
                    )
                }
            }

            if (entry.arabic.isNotBlank()) {
                Text(
                    text = entry.arabic,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = AmiriFontFamily,
                        lineHeight = 36.sp
                    ),
                    color = c.textPrimary,
                    textAlign = TextAlign.End,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (entry.notes.isNotBlank()) {
                Text(
                    text = entry.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textSecondary
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TextButton(
                    onClick = onCopy,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) { Text("Copy", color = c.accentInk) }
                TextButton(
                    onClick = onEdit,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) { Text("Edit", color = c.accentInk) }
                Spacer(Modifier.weight(1f))
                TextButton(
                    onClick = onDelete,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) { Text("Delete", color = c.error) }
            }
        }
    }
}

@Composable
internal fun PersonalDuaEditorDialog(
    initial: PersonalDuaEntry?,
    onDismiss: () -> Unit,
    onSave: (PersonalDuaEntry) -> Unit
) {
    val c = LocalAppColors.current
    var title by rememberSaveable(initial?.id) { mutableStateOf(initial?.title ?: "") }
    var arabic by rememberSaveable(initial?.id) { mutableStateOf(initial?.arabic ?: "") }
    var notes by rememberSaveable(initial?.id) { mutableStateOf(initial?.notes ?: "") }
    var tag by rememberSaveable(initial?.id) { mutableStateOf(initial?.tag ?: "Personal") }
    var error by rememberSaveable(initial?.id) { mutableStateOf<String?>(null) }

    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (initial == null) "Add Personal Du‘a" else "Edit Personal Du‘a",
                color = c.textPrimary
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GlassOutlinedTextField(
                    value = title,
                    onValueChange = { title = it; error = null },
                    label = { Text("Title") },
                    placeholder = { Text("Guidance, health, parents…") },
                    isError = error != null && title.isBlank(),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("personal_dua_title_input")
                )
                GlassOutlinedTextField(
                    value = arabic,
                    onValueChange = { arabic = it },
                    label = { Text("Arabic text (optional)") },
                    minLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("personal_dua_arabic_input")
                )
                GlassOutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Meaning or personal notes (optional)") },
                    minLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("personal_dua_notes_input")
                )
                Text("Tag", style = MaterialTheme.typography.labelMedium, color = c.textSecondary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PERSONAL_DUA_TAGS.forEach { option ->
                        GlassFilterChip(
                            label = option,
                            selected = tag == option,
                            onClick = { tag = option }
                        )
                    }
                }
                error?.let { msg ->
                    ErrorBanner(
                        title = "Title required",
                        message = msg,
                        onDismiss = { error = null }
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val cleanTitle = title.trim()
                    if (cleanTitle.isEmpty()) {
                        error = "Enter a short title for this du‘a."
                        return@TextButton
                    }
                    onSave(
                        PersonalDuaEntry(
                            id = initial?.id ?: UUID.randomUUID().toString(),
                            title = cleanTitle,
                            arabic = arabic.trim(),
                            notes = notes.trim(),
                            tag = tag,
                            isFavorite = initial?.isFavorite ?: false,
                            updatedAtMillis = System.currentTimeMillis()
                        )
                    )
                },
                modifier = Modifier.testTag("personal_dua_save_button")
            ) {
                Text("Save", color = c.accentInk)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = c.textSecondary)
            }
        }
    )
}

@Composable
internal fun AdhkarCard(
    item: AdhkarItem,
    currentCount: Int,
    onTap: () -> Unit
) {
    val c = LocalAppColors.current
    val done = currentCount >= item.targetCount
    GlassCard(
        strong = !done,
        onClick = onTap,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("adhkar_card_${item.id}")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.titleEnglish,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (done) c.success else c.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (done) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = "Completed",
                            tint = c.success,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Pill(
                        text = "$currentCount / ${item.targetCount}",
                        color = if (done) c.success else c.accentInk,
                        background = if (done) c.success.copy(alpha = 0.16f) else c.accentSoft
                    )
                }
            }

            Text(
                text = item.arabic,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = AmiriFontFamily,
                    lineHeight = 36.sp
                ),
                color = c.textPrimary,
                textAlign = TextAlign.End,
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                text = item.transliteration,
                style = MaterialTheme.typography.bodySmall,
                color = c.accentInk
            )

            Text(
                text = item.translation,
                style = MaterialTheme.typography.bodySmall,
                color = c.textPrimary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.hint,
                    style = MaterialTheme.typography.labelSmall,
                    color = c.textSecondary,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .clip(CircleShape)
                        .background(if (done) c.success.copy(alpha = 0.14f) else c.glassSurfaceStrong)
                        .clickable(role = Role.Button, onClick = onTap)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (done) "Done · Tap to reset" else "+1 Tap",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontFeatureSettings = "tnum"
                        ),
                        color = if (done) c.success else c.textPrimary
                    )
                }
            }
        }
    }
}
