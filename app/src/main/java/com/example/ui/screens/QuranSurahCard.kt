package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.design.AmiriFontFamily
import com.example.core.design.AnimatedCheck
import com.example.core.design.FrostedCard
import com.example.core.design.JetBrainsMonoFamily
import com.example.core.design.LocalAppColors
import com.example.core.design.LocalMotion
import com.example.core.design.Pill
import com.example.domain.model.QuranStructureData
import com.example.domain.model.SurahInfo

@Composable
internal fun SavedBookmarksNotesCard(
    bookmarkedKeys: Set<String>,
    rukuNotes: Map<String, String>,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onJumpToRukuKey: (String) -> Unit
) {
    val c = LocalAppColors.current
    val motion = LocalMotion.current
    val combinedKeys = remember(bookmarkedKeys, rukuNotes) {
        (bookmarkedKeys + rukuNotes.keys).distinct().sorted()
    }
    FrostedCard(modifier = Modifier.testTag("quran_saved_notes_card")) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .clickable { onToggleExpanded() },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "Saved bookmarks & reflection notes",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = c.textPrimary
                    )
                    Text(
                        "${bookmarkedKeys.size} bookmark(s) · ${rukuNotes.size} note(s)",
                        style = MaterialTheme.typography.labelSmall,
                        color = c.textSecondary
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "Collapse" else "Expand",
                    tint = c.textSecondary
                )
            }
            AnimatedVisibility(
                visible = expanded,
                enter = if (motion.reduced) fadeIn(tween(0)) else fadeIn() + expandVertically(),
                exit = if (motion.reduced) fadeOut(tween(0)) else fadeOut() + shrinkVertically()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    combinedKeys.forEach { key ->
                        val note = rukuNotes[key]
                        val bookmarked = bookmarkedKeys.contains(key)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = c.glassSurfaceStrong,
                            border = BorderStroke(1.dp, c.glassBorder),
                            onClick = { onJumpToRukuKey(key) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (bookmarked) {
                                    Icon(Icons.Filled.Bookmark, contentDescription = null, tint = c.accentInk, modifier = Modifier.size(16.dp))
                                } else {
                                    Icon(Icons.Outlined.EditNote, contentDescription = null, tint = c.textSecondary, modifier = Modifier.size(16.dp))
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = key.replace(":", " · Ruku "),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = c.textPrimary
                                    )
                                    if (!note.isNullOrBlank()) {
                                        Text(
                                            text = note,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = c.textSecondary,
                                            maxLines = 2
                                        )
                                    }
                                }
                                Pill("Jump", color = c.accentInk, background = c.accentSoft)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun SurahRukuCard(
    surah: SurahInfo,
    markedKeys: Set<String>,
    bookmarkedKeys: Set<String>,
    rukuNotes: Map<String, String>,
    hapticsEnabled: Boolean,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onToggleRuku: (Int, Boolean) -> Unit,
    onToggleBookmark: (String) -> Unit,
    onEditNote: (Int) -> Unit
) {
    val c = LocalAppColors.current
    val motion = LocalMotion.current
    val haptic = LocalHapticFeedback.current
    val completedCount = remember(markedKeys, surah) {
        (1..surah.rukusCount).count { rukuNum ->
            markedKeys.contains("${surah.nameEnglish}:$rukuNum")
        }
    }
    val surahBookmarkCount = remember(bookmarkedKeys, surah) {
        (1..surah.rukusCount).count { rukuNum ->
            bookmarkedKeys.contains("${surah.nameEnglish}:$rukuNum")
        }
    }
    val surahNoteCount = remember(rukuNotes, surah) {
        (1..surah.rukusCount).count { rukuNum ->
            !rukuNotes["${surah.nameEnglish}:$rukuNum"].isNullOrBlank()
        }
    }
    val allDone = completedCount >= surah.rukusCount

    FrostedCard {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .clickable { onToggleExpand() },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "${surah.number}. ${surah.nameEnglish}",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = c.textPrimary,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Text(
                            surah.nameArabic,
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = AmiriFontFamily),
                            fontWeight = FontWeight.Bold,
                            color = c.accentInk
                        )
                    }
                    val revelationLabel = if (surah.isMadani) {
                        stringResource(R.string.quran_revelation_madani)
                    } else {
                        stringResource(R.string.quran_revelation_makki)
                    }
                    Text(
                        "$completedCount / ${surah.rukusCount} Rukus completed · Juz ${surah.juzNumber} · $revelationLabel",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontFeatureSettings = "tnum"
                        ),
                        color = if (allDone) c.success else c.textSecondary
                    )
                }

                if (surahBookmarkCount > 0 || surahNoteCount > 0) {
                    Row(
                        modifier = Modifier.padding(end = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (surahBookmarkCount > 0) {
                            Icon(
                                imageVector = Icons.Filled.Bookmark,
                                contentDescription = "$surahBookmarkCount bookmarked Ruku",
                                tint = c.accentInk,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        if (surahNoteCount > 0) {
                            Icon(
                                imageVector = Icons.Outlined.EditNote,
                                contentDescription = "$surahNoteCount reflection notes",
                                tint = c.accentInk,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                IconButton(onClick = onToggleExpand, modifier = Modifier.size(48.dp)) {
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (expanded) "Collapse" else "Expand",
                        tint = c.textSecondary
                    )
                }
            }

            AnimatedVisibility(
                visible = expanded,
                enter = if (motion.reduced) fadeIn(tween(0)) else fadeIn() + expandVertically(),
                exit = if (motion.reduced) fadeOut(tween(0)) else fadeOut() + shrinkVertically()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    for (rukuNum in 1..surah.rukusCount) {
                        val key = "${surah.nameEnglish}:$rukuNum"
                        val isChecked = markedKeys.contains(key)
                        val isBookmarked = bookmarkedKeys.contains(key)
                        val noteText = rukuNotes[key]
                        val globalIndex = surah.startGlobalRuku + rukuNum - 1

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 52.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isChecked) c.accentSoft else c.glassSurfaceStrong)
                                .border(
                                    1.dp,
                                    if (isChecked) c.accent.copy(alpha = 0.45f) else c.glassBorder,
                                    RoundedCornerShape(14.dp)
                                )
                                .clickable(role = Role.Checkbox) {
                                    if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleRuku(rukuNum, !isChecked)
                                }
                                .semantics {
                                    stateDescription = if (isChecked) "Read" else "Unread"
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AnimatedCheck(checked = isChecked, size = 30.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "Ruku $rukuNum",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (isChecked) FontWeight.SemiBold else FontWeight.Normal,
                                    color = c.textPrimary
                                )
                                Text(
                                    "Ruku #$globalIndex of ${QuranStructureData.TOTAL_RUKUS}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = c.textSecondary
                                )
                                if (!noteText.isNullOrBlank()) {
                                    Text(
                                        noteText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = c.accentInk,
                                        maxLines = 2
                                    )
                                }
                            }
                            IconButton(
                                onClick = { onEditNote(rukuNum) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.EditNote,
                                    contentDescription = "Edit Ruku reflection note",
                                    tint = if (!noteText.isNullOrBlank()) c.accentInk else c.textSecondary
                                )
                            }
                            IconButton(
                                onClick = { onToggleBookmark(key) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                    contentDescription = if (isBookmarked) "Remove bookmark" else "Bookmark Ruku",
                                    tint = if (isBookmarked) c.accentInk else c.textSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
