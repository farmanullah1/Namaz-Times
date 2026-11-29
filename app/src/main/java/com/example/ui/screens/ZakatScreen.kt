package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.design.AppLayout
import com.example.core.design.FrostedCard
import com.example.core.design.GlassCard
import com.example.core.design.GlassFilterChip
import com.example.core.design.GlassOutlinedTextField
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

    var activeSection by remember { mutableStateOf(ZakatSection.ZAKAT) }
    var standard by remember(settings.zakatNisabStandard) {
        mutableStateOf(ZakatNisabStandard.fromKey(settings.zakatNisabStandard))
    }
    var cashText by remember { mutableStateOf("") }
    var goldGramsText by remember { mutableStateOf("") }
    var silverGramsText by remember { mutableStateOf("") }
    var investmentsText by remember { mutableStateOf("") }
    var receivablesText by remember { mutableStateOf("") }
    var liabilitiesText by remember { mutableStateOf("") }

    var goldPriceText by remember(settings.zakatGoldPricePerGram) {
        mutableStateOf(settings.zakatGoldPricePerGram)
    }
    var silverPriceText by remember(settings.zakatSilverPricePerGram) {
        mutableStateOf(settings.zakatSilverPricePerGram)
    }
    var fidyahDaysText by remember { mutableStateOf("1") }
    var fidyahMealCostText by remember(settings.fidyahMealCost) {
        mutableStateOf(settings.fidyahMealCost)
    }

    val cash = parseDecimal(cashText)
    val goldGrams = parseDecimal(goldGramsText)
    val silverGrams = parseDecimal(silverGramsText)
    val investments = parseDecimal(investmentsText)
    val receivables = parseDecimal(receivablesText)
    val liabilities = parseDecimal(liabilitiesText)
    val goldPrice = parseDecimal(goldPriceText)
    val silverPrice = parseDecimal(silverPriceText)

    val zakatBreakdown = remember(
        cash, goldGrams, goldPrice, silverGrams, silverPrice,
        investments, receivables, liabilities, standard
    ) {
        ZakatCalculator.calculateZakat(
            ZakatInput(
                cash = cash,
                goldGrams = goldGrams,
                goldPricePerGram = goldPrice,
                silverGrams = silverGrams,
                silverPricePerGram = silverPrice,
                investmentsAndGoods = investments,
                receivables = receivables,
                shortTermLiabilities = liabilities,
                nisabStandard = standard
            )
        )
    }

    val fidyahDays = fidyahDaysText.trim().toIntOrNull()?.coerceIn(0, 3650) ?: 0
    val fidyahMealCost = parseDecimal(fidyahMealCostText)
    val fidyahBreakdown = remember(fidyahDays, fidyahMealCost) {
        ZakatCalculator.calculateFidyah(missedDays = fidyahDays, singleMealCost = fidyahMealCost)
    }

    @Composable
    fun ZakatSummaryCard() {
        val statusColor = when {
            !zakatBreakdown.hasNisabPrice -> c.textSecondary
            zakatBreakdown.eligible -> c.success
            else -> c.textSecondary
        }
        val statusText = when {
            !zakatBreakdown.hasNisabPrice -> "Enter ${standard.title.lowercase()} price/g to verify Nisab"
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
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (activeSection == ZakatSection.ZAKAT) "Estimated Zakat Due" else "Fidyah Estimate",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = c.textPrimary
                    )
                    Pill(
                        text = if (activeSection == ZakatSection.ZAKAT) statusText else "${fidyahBreakdown.missedDays} day(s)",
                        color = if (activeSection == ZakatSection.ZAKAT) statusColor else c.accent,
                        background = c.glassSurfaceStrong
                    )
                }

                if (activeSection == ZakatSection.ZAKAT) {
                    Text(
                        text = formatCurrencyAmount(zakatBreakdown.zakatDue),
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontFeatureSettings = "tnum",
                            fontWeight = FontWeight.Bold
                        ),
                        color = if (zakatBreakdown.eligible) c.accent else c.textPrimary,
                        modifier = Modifier.testTag("zakat_due_value")
                    )
                    LabeledValue("Total wealth", formatCurrencyAmount(zakatBreakdown.grossWealth))
                    LabeledValue("Less short-term debt", formatCurrencyAmount(zakatBreakdown.deductibleLiabilities))
                    LabeledValue("Net zakatable wealth", formatCurrencyAmount(zakatBreakdown.netWealth))
                    LabeledValue(
                        label = "Nisab (${standard.grams}g ${standard.title})",
                        value = if (zakatBreakdown.hasNisabPrice) {
                            formatCurrencyAmount(zakatBreakdown.nisabThreshold)
                        } else {
                            "Rate not entered"
                        }
                    )
                } else {
                    Text(
                        text = if (fidyahBreakdown.hasValidCost) {
                            formatCurrencyAmount(fidyahBreakdown.totalAmount)
                        } else {
                            "Enter meal cost"
                        },
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontFeatureSettings = "tnum",
                            fontWeight = FontWeight.Bold
                        ),
                        color = c.accent,
                        modifier = Modifier.testTag("fidyah_total_value")
                    )
                    LabeledValue("Days", "${fidyahBreakdown.missedDays}")
                    LabeledValue(
                        label = "Cost per meal (Miskīn)",
                        value = if (fidyahBreakdown.hasValidCost) formatCurrencyAmount(fidyahBreakdown.mealCost) else "Not entered"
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
                            fidyahCost = fidyahMealCostText.trim()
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
    fun ZakatInputFormCard() {
        FrostedCard {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Nisab standard & metal rates",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = c.textPrimary
                )
                Text(
                    "Metal prices vary daily by currency and region, so Namaz Times never invents market rates.",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ZakatNisabStandard.entries.forEach { option ->
                        val selected = standard == option
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) c.accentSoft else c.glassSurfaceStrong,
                            border = BorderStroke(1.dp, if (selected) c.accent else c.glassBorder),
                            onClick = { standard = option },
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("nisab_${option.name.lowercase()}")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(option.title, style = MaterialTheme.typography.labelLarge, color = if (selected) c.accent else c.textPrimary)
                                Text(option.description, style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DecimalField(
                        value = goldPriceText,
                        onValueChange = { goldPriceText = it },
                        label = "Gold price / g",
                        modifier = Modifier
                            .weight(1f)
                            .testTag("zakat_gold_price_input")
                    )
                    DecimalField(
                        value = silverPriceText,
                        onValueChange = { silverPriceText = it },
                        label = "Silver price / g",
                        modifier = Modifier
                            .weight(1f)
                            .testTag("zakat_silver_price_input")
                    )
                }

                Text(
                    "Holdings (held for one lunar year / Hawl)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = c.textPrimary,
                    modifier = Modifier.padding(top = 4.dp)
                )
                DecimalField(
                    value = cashText,
                    onValueChange = { cashText = it },
                    label = "Cash & bank savings",
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("zakat_cash_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DecimalField(
                        value = goldGramsText,
                        onValueChange = { goldGramsText = it },
                        label = "Gold held (grams)",
                        modifier = Modifier.weight(1f)
                    )
                    DecimalField(
                        value = silverGramsText,
                        onValueChange = { silverGramsText = it },
                        label = "Silver held (grams)",
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DecimalField(
                        value = investmentsText,
                        onValueChange = { investmentsText = it },
                        label = "Investments & stock",
                        modifier = Modifier.weight(1f)
                    )
                    DecimalField(
                        value = receivablesText,
                        onValueChange = { receivablesText = it },
                        label = "Loans owed to you",
                        modifier = Modifier.weight(1f)
                    )
                }
                DecimalField(
                    value = liabilitiesText,
                    onValueChange = { liabilitiesText = it },
                    label = "Short-term debts due now",
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    @Composable
    fun FidyahInputCard() {
        FrostedCard {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Fidyah calculator",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = c.textPrimary
                )
                Text(
                    "Calculates food compensation (1 staple meal per missed fast day for those unable to fast). Enter your local community's cost of one meal.",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textSecondary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassOutlinedTextField(
                        value = fidyahDaysText,
                        onValueChange = { fidyahDaysText = it.filter { ch -> ch.isDigit() }.take(4) },
                        label = { Text("Missed days") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("fidyah_days_input")
                    )
                    DecimalField(
                        value = fidyahMealCostText,
                        onValueChange = { fidyahMealCostText = it },
                        label = "Meal cost",
                        modifier = Modifier
                            .weight(1f)
                            .testTag("fidyah_cost_input")
                    )
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(1, 7, 15, 29, 30).forEach { presetDays ->
                        GlassFilterChip(
                            label = "$presetDays days",
                            selected = fidyahDays == presetDays,
                            onClick = { fidyahDaysText = presetDays.toString() }
                        )
                    }
                }
            }
        }
    }

    @Composable
    fun SectionTabsRow() {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ZakatSection.entries.forEach { sec ->
                GlassFilterChip(
                    label = sec.label,
                    selected = activeSection == sec,
                    onClick = { activeSection = sec }
                )
            }
        }
    }

    val currentHijriYear = "${state.hijri?.year ?: 1447} AH"
    val todayDate = state.today?.today ?: java.time.LocalDate.now()

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            title = "Zakat & Fidyah",
            subtitle = "Private offline calculation · الزكاة والفدية",
            onBack = onBack
        )
        if (isCompact) {
            LazyColumn(
                contentPadding = PaddingValues(
                    start = AppLayout.ScreenMargin,
                    end = AppLayout.ScreenMargin,
                    bottom = bottomPad + AppLayout.BottomClearance
                ),
                verticalArrangement = Arrangement.spacedBy(AppLayout.CardGap)
            ) {
                item { SectionTabsRow() }
                item { ZakatSummaryCard() }
                item {
                    if (activeSection == ZakatSection.ZAKAT) ZakatInputFormCard() else FidyahInputCard()
                }
                if (activeSection == ZakatSection.ZAKAT) {
                    item {
                        ZakatSnapshotHistoryCard(
                            snapshots = state.zakatSnapshots,
                            breakdown = zakatBreakdown,
                            standard = standard,
                            currentHijriYear = currentHijriYear,
                            gregorianDate = todayDate,
                            onSaveSnapshot = { viewModel.saveZakatSnapshot(it) },
                            onDeleteSnapshot = { viewModel.deleteZakatSnapshot(it) }
                        )
                    }
                }
                item {
                    InfoBanner(
                        "All figures stay strictly on your device. Consult a qualified scholar for edge cases such as business inventory or mixed jewellery rulings."
                    )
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
                    InfoBanner(
                        "All figures stay strictly on your device. Consult a qualified scholar for specific Fiqh rulings."
                    )
                }
                Column(
                    modifier = Modifier
                        .weight(0.55f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = bottomPad + AppLayout.BottomClearance),
                    verticalArrangement = Arrangement.spacedBy(AppLayout.CardGap)
                ) {
                    if (activeSection == ZakatSection.ZAKAT) {
                        ZakatInputFormCard()
                        ZakatSnapshotHistoryCard(
                            snapshots = state.zakatSnapshots,
                            breakdown = zakatBreakdown,
                            standard = standard,
                            currentHijriYear = currentHijriYear,
                            gregorianDate = todayDate,
                            onSaveSnapshot = { viewModel.saveZakatSnapshot(it) },
                            onDeleteSnapshot = { viewModel.deleteZakatSnapshot(it) }
                        )
                    } else {
                        FidyahInputCard()
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
private fun DecimalField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier
) {
    GlassOutlinedTextField(
        value = value,
        onValueChange = { raw -> onValueChange(sanitizeDecimal(raw)) },
        label = { Text(label) },
        placeholder = { Text("0") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier
    )
}

private fun sanitizeDecimal(raw: String): String {
    val sb = StringBuilder()
    var seenDot = false
    raw.forEach { ch ->
        when {
            ch.isDigit() -> sb.append(ch)
            ch == '.' && !seenDot -> {
                seenDot = true
                sb.append(ch)
            }
        }
    }
    return sb.toString().take(12)
}

private fun parseDecimal(raw: String): Double =
    raw.trim().toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0.0 } ?: 0.0

private fun formatCurrencyAmount(amount: Double): String =
    String.format(Locale.US, "%,.2f", amount.coerceAtLeast(0.0))
