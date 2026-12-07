package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.design.GlassAlertDialog
import com.example.core.design.LocalAppColors
import com.example.core.design.Pill

@Composable
fun FiqhGuideDialog(
    onDismiss: () -> Unit
) {
    val c = LocalAppColors.current
    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.MenuBook,
                    contentDescription = null,
                    tint = c.accentInk,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "Ahl al-Hadith Fiqh Guide",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = c.textPrimary
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    "This application defaults calculation estimates to the Ahl al-Hadith methodology (Mithl-1 Asr shadow). Entered mosque timetables always remain authoritative:",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textSecondary
                )

                FiqhProofCard(
                    topic = "Asr Timing (Mithl-1)",
                    arabic = "وَصَلَّى بِيَ الْعَصْرَ حِينَ كَانَ ظِلِّ كُلِّ شَيْءٍ مِثْلَهُ",
                    explanation = "The Asr prayer begins when an object's shadow equals its length (Mithl-1, standard Ahl al-Hadith calculation), in accordance with the narration of Jibreel leading the Prophet (ﷺ).",
                    reference = "Sunan Abi Dawud 393 · Jami' at-Tirmidhi 149 (Sahih)"
                )

                FiqhProofCard(
                    topic = "Raf' al-Yadayn (Raising the Hands)",
                    arabic = "كَانَ إِذَا قَامَ إِلَى الصَّلاَةِ رَفَعَ يَدَيْهِ حَتَّى يَكُونَا حَذْوَ مَنْكِبَيْهِ ثُمَّ يُكَبِّرُ",
                    explanation = "Raising both hands to shoulder or ear level at Takbeeratul Ihram, before going into Ruku, and upon standing up from Ruku saying 'Sami' Allahu liman hamidah'.",
                    reference = "Sahih al-Bukhari 735 · Sahih Muslim 390 (Mutawatir)"
                )

                FiqhProofCard(
                    topic = "Ameen bil-Jahr (Reciting Ameen Aloud)",
                    arabic = "إِذَا أَمَّنَ الإِمَامُ فَأَمِّنُوا فَإِنَّهُ مَنْ وَافَقَ تَأْمِينُهُ تَأْمِينَ الْمَلاَئِكَةِ غُفِرَ لَهُ مَا تَقَدَّمَ مِنْ ذَنْبِهِ",
                    explanation = "Saying Ameen aloud with the Imam in audible prayers (Fajr, Maghrib, Isha, Jumu'ah) when the Imam completes Surah Al-Fatihah.",
                    reference = "Sahih al-Bukhari 780 · Sahih Muslim 410"
                )

                FiqhProofCard(
                    topic = "Combining Prayers during Travel or Rain",
                    arabic = "جَمَعَ رَسُولُ اللَّهِ صلى الله عليه وسلم بَيْنَ الظُّهْرِ وَالْعَصْرِ وَالْمَغْرِبِ وَالْعِشَاءِ",
                    explanation = "Combining Dhuhr with Asr, and Maghrib with Isha (as Jam' Taqdim or Ta'khir) is a Sunnah concession during travel, torrential rain, or severe illness.",
                    reference = "Sahih Muslim 705 · Sunan Abi Dawud 1210"
                )

                FiqhProofCard(
                    topic = "Sunnah Fasting Days",
                    arabic = "تُعْرَضُ الأَعْمَالُ يَوْمَ الاِثْنَيْنِ وَالْخَمِيسِ فَأُحِبُّ أَنْ يُعْرَضَ عَمَلِي وَأَنَا صَائِمٌ",
                    explanation = "Fasting Mondays and Thursdays when deeds are presented, and Ayyam al-Beed (13th, 14th, 15th of the Hijri month). Today's header surfaces markers on these dates.",
                    reference = "Jami' at-Tirmidhi 747 · Sunan an-Nasa'i 2420 (Sahih)"
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = c.accentInk)
            }
        }
    )
}

@Composable
private fun FiqhProofCard(
    topic: String,
    arabic: String,
    explanation: String,
    reference: String
) {
    val c = LocalAppColors.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = c.glassSurface,
        border = BorderStroke(1.dp, c.accent.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    topic,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = c.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Pill("Sunnah", color = c.accentInk, background = c.accentSoft)
            }
            Text(
                arabic,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = c.accentInk,
                    lineHeight = 22.sp
                )
            )
            Text(
                explanation,
                style = MaterialTheme.typography.bodySmall,
                color = c.textPrimary
            )
            Text(
                "— $reference",
                style = MaterialTheme.typography.labelSmall,
                color = c.textSecondary,
                fontStyle = FontStyle.Italic
            )
        }
    }
}
