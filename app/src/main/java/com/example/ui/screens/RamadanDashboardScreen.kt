package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.design.AppLayout
import com.example.core.design.FrostedCard
import com.example.core.design.GlassCard
import com.example.core.design.GlassChip
import com.example.core.design.GlassFilterChip
import com.example.core.design.InfoBanner
import com.example.core.design.JetBrainsMonoFamily
import com.example.core.design.LocalAppColors
import com.example.core.design.LocalUse24HourClock
import com.example.core.design.Pill
import com.example.core.design.ScreenHeader
import com.example.core.time.formatClock
import com.example.core.time.formatDuration
import com.example.domain.model.PrayerName
import com.example.domain.model.RamadanCatalog
import com.example.domain.model.RamadanSunnahHelper
import com.example.navigation.LocalContentPadding
import com.example.ui.AppUiState
import com.example.ui.AppViewModel
import com.example.ui.setTaraweehRakaat
import com.example.ui.toggleLastTenDeed
import com.example.ui.toggleTaraweehDate
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@Composable
fun RamadanDashboardScreen(
    state: AppUiState,
    viewModel: AppViewModel,
    onBack: () -> Unit
) {
    val c = LocalAppColors.current
    val use24Hour = LocalUse24HourClock.current
    val bottomPad = LocalContentPadding.current.calculateBottomPadding()
    val liveNowMillis = viewModel.clockTick.collectAsStateWithLifecycle().value.nowMillis
    val zone = state.today?.zone ?: ZoneId.systemDefault()
    val dateIso = (state.today?.today ?: LocalDate.now(zone)).toString()

    val fajrToday = state.today?.resolved?.get(PrayerName.FAJR)?.adhan
    val nextFajr = if (state.today?.next?.prayer == PrayerName.FAJR && state.today.next.isTomorrow) {
        state.today.next.instant
    } else null
    val maghribToday = state.today?.resolved?.get(PrayerName.MAGHRIB)?.adhan

    val summary = remember(
        liveNowMillis,
        fajrToday,
        nextFajr,
        maghribToday,
        state.settings.fastingDates,
        state.settings.ramadanTaraweehDates
    ) {
        RamadanSunnahHelper.summarize(
            now = Instant.ofEpochMilli(liveNowMillis),
            todayFajr = fajrToday,
            nextFajr = nextFajr,
            todayMaghrib = maghribToday,
            fastingDates = state.settings.fastingDates,
            taraweehDates = state.settings.ramadanTaraweehDates
        )
    }

    val suhoorText = summary.suhoorEndInstant?.let { formatClock(it, zone, use24Hour) }
        ?: stringResource(R.string.not_entered)
    val iftarText = summary.iftarInstant?.let { formatClock(it, zone, use24Hour) }
        ?: stringResource(R.string.not_entered)
    val fastedToday = dateIso in state.settings.fastingDates
    val taraweehToday = dateIso in state.settings.ramadanTaraweehDates
    val initialNight = remember(state.hijri) {
        val hijriDay = state.hijri?.day ?: 21
        if (state.hijri?.month == 9 && hijriDay in 21..30) hijriDay else 21
    }
    var selectedNight by rememberSaveable(initialNight) { mutableIntStateOf(initialNight) }
    val nightKey = "night_$selectedNight"
    val nightChecked = state.settings.ramadanLastTenDeeds[nightKey].orEmpty()

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            title = stringResource(R.string.ramadan_dashboard_title),
            subtitle = state.hijri?.formatted ?: stringResource(R.string.ramadan_dashboard_subtitle),
            onBack = onBack
        )
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("ramadan_dashboard_list"),
            contentPadding = PaddingValues(
                start = AppLayout.ScreenMargin,
                end = AppLayout.ScreenMargin,
                bottom = bottomPad + AppLayout.BottomClearance
            ),
            verticalArrangement = Arrangement.spacedBy(AppLayout.CardGap)
        ) {
            item {
                GlassCard(
                    strong = true,
                    contentPadding = 16.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ramadan_hero_card")
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = summary.activeCountdownLabel,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = c.textPrimary,
                                modifier = Modifier
                                    .weight(1f)
                                    .semantics { heading() }
                            )
                            Pill(
                                text = "${summary.fastingDaysLogged} fasts · ${summary.taraweehNightsLogged} nights",
                                color = c.accentInk,
                                background = c.accentSoft
                            )
                        }
                        if (summary.countdownMillis != null) {
                            Text(
                                text = formatDuration(summary.countdownMillis),
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontFeatureSettings = "tnum"
                                ),
                                fontWeight = FontWeight.Bold,
                                color = c.accentInk
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(c.glassSurfaceStrong)
                                    .padding(12.dp)
                            ) {
                                Text("Suhoor · السحور", style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
                                Text(
                                    text = suhoorText,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    fontWeight = FontWeight.SemiBold,
                                    color = c.textPrimary
                                )
                            }
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(c.glassSurfaceStrong)
                                    .padding(12.dp)
                            ) {
                                Text("Iftar · الإفطار", style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
                                Text(
                                    text = iftarText,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    fontWeight = FontWeight.SemiBold,
                                    color = c.textPrimary
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (fastedToday) c.success.copy(alpha = 0.16f) else c.accentSoft,
                            border = BorderStroke(1.dp, if (fastedToday) c.success else c.accent),
                            onClick = { viewModel.toggleFastingDate(dateIso) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("ramadan_toggle_fast_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (fastedToday) Icons.Filled.CheckCircle else Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    tint = if (fastedToday) c.success else c.accentInk,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (fastedToday) "Fasted today ($dateIso)" else "Log today's fast ($dateIso)",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (fastedToday) c.success else c.accentInk
                                )
                            }
                        }
                    }
                }
            }

            item {
                FrostedCard(modifier = Modifier.testTag("ramadan_taraweeh_card")) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Outlined.NightsStay, contentDescription = null, tint = c.accentInk)
                                Text(
                                    text = "Taraweeh & Qiyam Log",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = c.textPrimary,
                                    modifier = Modifier.semantics { heading() }
                                )
                            }
                            Pill(
                                text = "${state.settings.ramadanTaraweehDates.size} nights",
                                color = c.accentInk,
                                background = c.accentSoft
                            )
                        }
                        Text(
                            text = "Track your personal night prayers honestly on this device. Counts start at zero unless you log them.",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.textSecondary
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(8, 12, 20).forEach { count ->
                                GlassFilterChip(
                                    label = "$count rakaat target",
                                    selected = state.settings.ramadanTaraweehRakaat == count,
                                    onClick = { viewModel.setTaraweehRakaat(count) }
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (taraweehToday) c.success.copy(alpha = 0.16f) else c.glassSurfaceStrong,
                            border = BorderStroke(1.dp, if (taraweehToday) c.success else c.glassBorder),
                            onClick = { viewModel.toggleTaraweehDate(dateIso) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("ramadan_toggle_taraweeh_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (taraweehToday) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                    contentDescription = null,
                                    tint = if (taraweehToday) c.success else c.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (taraweehToday) "Taraweeh logged tonight (${state.settings.ramadanTaraweehRakaat} rakaat)" else "Log tonight's Taraweeh",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (taraweehToday) c.success else c.textPrimary
                                )
                            }
                        }
                    }
                }
            }

            item {
                FrostedCard(modifier = Modifier.testTag("ramadan_last_ten_card")) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Last 10 Nights Devotion Checklist",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = c.textPrimary,
                            modifier = Modifier.semantics { heading() }
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            RamadanCatalog.lastTenNights.forEach { n ->
                                val isOdd = n in RamadanCatalog.oddNights
                                GlassChip(
                                    label = if (isOdd) "Night $n ★" else "Night $n",
                                    selected = selectedNight == n,
                                    onClick = { selectedNight = n },
                                    modifier = Modifier.testTag("ramadan_night_$n")
                                )
                            }
                        }
                        RamadanCatalog.lastTenDeeds.forEach { (deedId, label) ->
                            val checked = deedId in nightChecked
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (checked) c.success.copy(alpha = 0.12f) else c.glassSurfaceStrong)
                                    .clickable(role = Role.Checkbox) {
                                        viewModel.toggleLastTenDeed(nightKey, deedId)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                    .testTag("ramadan_deed_$deedId"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = if (checked) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                    contentDescription = null,
                                    tint = if (checked) c.success else c.textSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = c.textPrimary
                                )
                            }
                        }
                    }
                }
            }

            item {
                InfoBanner(
                    "Suhoor & Iftar follow your active mosque timetable first and astronomical Fajr/Maghrib estimates second. " +
                        "Unentered mosque fields never display fabricated times."
                )
            }
        }
    }
}
