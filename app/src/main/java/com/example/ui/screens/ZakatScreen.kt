package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.design.AppLayout
import com.example.core.design.GlassCard
import com.example.core.design.GlassFilterChip
import com.example.core.design.InfoBanner
import com.example.core.design.JetBrainsMonoFamily
import com.example.core.design.LabeledValue
import com.example.core.design.LocalAppColors
import com.example.core.design.Pill
import com.example.core.design.ScreenHeader
import com.example.core.design.SecondaryGlassButton
import com.example.domain.model.ZakatCalculator
import com.example.domain.model.ZakatInput
import com.example.domain.model.ZakatNisabStandard
import com.example.navigation.LocalContentPadding
import com.example.ui.AppUiState
import com.example.ui.AppViewModel
import java.time.LocalDate
import java.util.Locale

private enum class ZakatSection(val label: String) {
    ZAKAT("Annual Zakat (2.5%)"),
    FIDYAH("Fidyah & Kaffarah")
}

@Composable
fun ZakatScreen(
    state: AppUiState,
    viewModel: AppViewModel,
    widthSizeClass: WindowWidthSizeClass = WindowWidthSizeClass.Compact,
    onBack: () -> Unit
) {
    val c = LocalAppColors.current
    val settings = state.settings
    val bottomPad = LocalContentPadding.current.calculateBottomPadding()
    val isCompact = widthSizeClass == WindowWidthSizeClass.Compact

    var activeSection by rememberSaveable { mutableStateOf(ZakatSection.ZAKAT) }
    var standard by rememberSaveable(settings.zakatNisabStandard) {
        mutableStateOf(ZakatNisabStandard.fromKey(settings.zakatNisabStandard))
    }
    var cashText by rememberSaveable { mutableStateOf("") }
    var goldGramsText by rememberSaveable { mutableStateOf("") }
    var silverGramsText by rememberSaveable { mutableStateOf("") }
    var investmentsText by rememberSaveable { mutableStateOf("") }
    var receivablesText by rememberSaveable { mutableStateOf("") }
    var liabilitiesText by rememberSaveable { mutableStateOf("") }

    var goldPriceText by rememberSaveable(settings.zakatGoldPricePerGram) {
        mutableStateOf(settings.zakatGoldPricePerGram)
    }
    var silverPriceText by rememberSaveable(settings.zakatSilverPricePerGram) {
        mutableStateOf(settings.zakatSilverPricePerGram)
    }
    var fidyahDaysText by rememberSaveable { mutableStateOf("1") }
    var fidyahMealCostText by rememberSaveable(settings.fidyahMealCost) {
        mutableStateOf(settings.fidyahMealCost)
    }
    var currencyCodeText by rememberSaveable(settings.zakatCurrencyCode) {
        mutableStateOf(settings.zakatCurrencyCode)
    }

    val zakatBreakdown = remember(
        cashText, goldGramsText, goldPriceText, silverGramsText, silverPriceText,
        investmentsText, receivablesText, liabilitiesText, standard
    ) {
        ZakatCalculator.calculateZakat(
            ZakatInput(
                cash = parseDecimal(cashText),
                goldGrams = parseDecimal(goldGramsText),
                goldPricePerGram = parseDecimal(goldPriceText),
                silverGrams = parseDecimal(silverGramsText),
                silverPricePerGram = parseDecimal(silverPriceText),
                investmentsAndGoods = parseDecimal(investmentsText),
                receivables = parseDecimal(receivablesText),
                shortTermLiabilities = parseDecimal(liabilitiesText),
                nisabStandard = standard
            )
        )
    }

    val fidyahDays = fidyahDaysText.trim().toIntOrNull()?.coerceIn(0, 3650) ?: 0
    val fidyahBreakdown = remember(fidyahDays, fidyahMealCostText) {
        ZakatCalculator.calculateFidyah(missedDays = fidyahDays, singleMealCost = parseDecimal(fidyahMealCostText))
    }

    @Composable
    fun ZakatSummaryCard() {
        val statusColor = when {
            !zakatBreakdown.hasNisabPrice -> c.textSecondary
            zakatBreakdown.eligible -> c.success
            else -> c.textSecondary
        }
        val statusText = when {
            !zakatBreakdown.hasNisabPrice -> "Enter ${standard.title.lowercase(Locale.ROOT)} price/g to verify Nisab"
            zakatBreakdown.eligible -> "Above Nisab — Zakat due"
            else -> "Below Nisab threshold"
        }
        GlassCard(
            strong = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("zakat_summary_card")
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (activeSection == ZakatSection.ZAKAT) "Estimated Zakat Due" else "Fidyah Estimate",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = c.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Pill(
                        text = if (activeSection == ZakatSection.ZAKAT) statusText else "${fidyahBreakdown.missedDays} day(s)",
                        color = if (activeSection == ZakatSection.ZAKAT) statusColor else c.accentInk,
                        background = c.glassSurfaceStrong
                    )
                }

                if (activeSection == ZakatSection.ZAKAT) {
                    Text(
                        text = formatCurrencyAmount(zakatBreakdown.zakatDue, currencyCodeText),
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontFeatureSettings = "tnum",
                            fontWeight = FontWeight.Bold
                        ),
                        color = if (zakatBreakdown.eligible) c.accentInk else c.textPrimary,
                        modifier = Modifier.testTag("zakat_due_value")
                    )
                    LabeledValue("Total wealth", formatCurrencyAmount(zakatBreakdown.grossWealth, currencyCodeText))
                    LabeledValue("Less short-term debt", formatCurrencyAmount(zakatBreakdown.deductibleLiabilities, currencyCodeText))
                    LabeledValue("Net zakatable wealth", formatCurrencyAmount(zakatBreakdown.netWealth, currencyCodeText))
                    LabeledValue(
                        label = "Nisab (${standard.grams}g ${standard.title})",
                        value = if (zakatBreakdown.hasNisabPrice) {
                            formatCurrencyAmount(zakatBreakdown.nisabThreshold, currencyCodeText)
                        } else {
                            "Rate not entered"
                        }
                    )
                } else {
                    Text(
                        text = if (fidyahBreakdown.hasValidCost) {
                            formatCurrencyAmount(fidyahBreakdown.totalAmount, currencyCodeText)
                        } else {
                            "Enter meal cost"
                        },
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontFeatureSettings = "tnum",
                            fontWeight = FontWeight.Bold
                        ),
                        color = c.accentInk,
                        modifier = Modifier.testTag("fidyah_total_value")
                    )
                    LabeledValue("Days", "${fidyahBreakdown.missedDays}")
                    LabeledValue(
                        label = "Cost per meal (Miskīn)",
                        value = if (fidyahBreakdown.hasValidCost) formatCurrencyAmount(fidyahBreakdown.mealCost, currencyCodeText) else "Not entered"
                    )
                    LabeledValue("Formula", "${fidyahBreakdown.missedDays} × 1 staple meal")
                }

                SecondaryGlassButton(
                    text = "Save rate assumptions locally",
                    onClick = {
                        viewModel.setZakatConfig(
                            standard = standard.name,
                            goldPrice = goldPriceText.trim(),
                            silverPrice = silverPriceText.trim(),
                            fidyahCost = fidyahMealCostText.trim(),
                            currencyCode = currencyCodeText.trim()
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("zakat_save_rates_button")
                )
            }
        }
    }

    @Composable
    fun ActiveInputSection() {
        if (activeSection == ZakatSection.ZAKAT) {
            ZakatInputFormCard(
                standard = standard,
                currencyCodeText = currencyCodeText,
                goldPriceText = goldPriceText,
                silverPriceText = silverPriceText,
                cashText = cashText,
                goldGramsText = goldGramsText,
                silverGramsText = silverGramsText,
                investmentsText = investmentsText,
                receivablesText = receivablesText,
                liabilitiesText = liabilitiesText,
                onSelectStandard = { standard = it },
                onCurrencyCodeChange = { currencyCodeText = it },
                onGoldPriceChange = { goldPriceText = it },
                onSilverPriceChange = { silverPriceText = it },
                onCashChange = { cashText = it },
                onGoldGramsChange = { goldGramsText = it },
                onSilverGramsChange = { silverGramsText = it },
                onInvestmentsChange = { investmentsText = it },
                onReceivablesChange = { receivablesText = it },
                onLiabilitiesChange = { liabilitiesText = it }
            )
        } else {
            FidyahInputCard(
                fidyahDays = fidyahDays,
                fidyahDaysText = fidyahDaysText,
                fidyahMealCostText = fidyahMealCostText,
                onDaysTextChange = { fidyahDaysText = it },
                onMealCostChange = { fidyahMealCostText = it }
            )
        }
    }

    @Composable
    fun SectionTabsRow() {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ZakatSection.entries.forEach { sec ->
                GlassFilterChip(label = sec.label, selected = activeSection == sec, onClick = { activeSection = sec })
            }
        }
    }

    val currentHijriYear = "${state.hijri?.year ?: 1447} AH"
    val todayDate = state.today?.today ?: LocalDate.now()

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            title = stringResource(R.string.screen_zakat_title),
            subtitle = stringResource(R.string.screen_zakat_subtitle),
            onBack = onBack
        )
        if (isCompact) {
            LazyColumn(
                modifier = Modifier.testTag("zakat_list"),
                contentPadding = PaddingValues(
                    start = AppLayout.ScreenMargin,
                    end = AppLayout.ScreenMargin,
                    bottom = bottomPad + AppLayout.BottomClearance
                ),
                verticalArrangement = Arrangement.spacedBy(AppLayout.CardGap)
            ) {
                item { SectionTabsRow() }
                item { ZakatSummaryCard() }
                item { ActiveInputSection() }
                if (activeSection == ZakatSection.ZAKAT) {
                    item {
                        ZakatSnapshotHistoryCard(
                            snapshots = state.zakatSnapshots,
                            breakdown = zakatBreakdown,
                            standard = standard,
                            currencyCode = currencyCodeText,
                            currentHijriYear = currentHijriYear,
                            gregorianDate = todayDate,
                            onSaveSnapshot = { viewModel.saveZakatSnapshot(it) },
                            onDeleteSnapshot = { viewModel.deleteZakatSnapshot(it) },
                            onApplySnapshotStandard = { standard = it }
                        )
                    }
                }
                item {
                    InfoBanner("All figures stay strictly on your device. Consult a qualified scholar for edge cases such as business inventory or mixed jewellery rulings.")
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = AppLayout.ScreenMargin),
                horizontalArrangement = Arrangement.spacedBy(AppLayout.ScreenMargin)
            ) {
                Column(
                    modifier = Modifier
                        .weight(0.45f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = bottomPad + AppLayout.BottomClearance),
                    verticalArrangement = Arrangement.spacedBy(AppLayout.CardGap)
                ) {
                    SectionTabsRow()
                    ZakatSummaryCard()
                    InfoBanner("All figures stay strictly on your device. Consult a qualified scholar for specific Fiqh rulings.")
                }
                Column(
                    modifier = Modifier
                        .weight(0.55f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = bottomPad + AppLayout.BottomClearance),
                    verticalArrangement = Arrangement.spacedBy(AppLayout.CardGap)
                ) {
                    ActiveInputSection()
                    if (activeSection == ZakatSection.ZAKAT) {
                        ZakatSnapshotHistoryCard(
                            snapshots = state.zakatSnapshots,
                            breakdown = zakatBreakdown,
                            standard = standard,
                            currencyCode = currencyCodeText,
                            currentHijriYear = currentHijriYear,
                            gregorianDate = todayDate,
                            onSaveSnapshot = { viewModel.saveZakatSnapshot(it) },
                            onDeleteSnapshot = { viewModel.deleteZakatSnapshot(it) },
                            onApplySnapshotStandard = { standard = it }
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }
}

private fun parseDecimal(raw: String): Double =
    raw.trim().toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0.0 } ?: 0.0

private fun formatCurrencyAmount(amount: Double, currencyCode: String = ""): String {
    val num = String.format(Locale.US, "%,.2f", amount.coerceAtLeast(0.0))
    return if (currencyCode.isBlank()) num else "${currencyCode.trim()} $num"
}
