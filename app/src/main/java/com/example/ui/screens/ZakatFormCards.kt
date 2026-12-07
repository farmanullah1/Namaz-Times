package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.design.FrostedCard
import com.example.core.design.GlassFilterChip
import com.example.core.design.GlassOutlinedTextField
import com.example.core.design.LocalAppColors
import com.example.domain.model.ZakatNisabStandard
import java.util.Locale

@Composable
internal fun ZakatInputFormCard(
    standard: ZakatNisabStandard,
    currencyCodeText: String,
    goldPriceText: String,
    silverPriceText: String,
    cashText: String,
    goldGramsText: String,
    silverGramsText: String,
    investmentsText: String,
    receivablesText: String,
    liabilitiesText: String,
    onSelectStandard: (ZakatNisabStandard) -> Unit,
    onCurrencyCodeChange: (String) -> Unit,
    onGoldPriceChange: (String) -> Unit,
    onSilverPriceChange: (String) -> Unit,
    onCashChange: (String) -> Unit,
    onGoldGramsChange: (String) -> Unit,
    onSilverGramsChange: (String) -> Unit,
    onInvestmentsChange: (String) -> Unit,
    onReceivablesChange: (String) -> Unit,
    onLiabilitiesChange: (String) -> Unit
) {
    val c = LocalAppColors.current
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
                        onClick = { onSelectStandard(option) },
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("nisab_${option.name.lowercase(Locale.ROOT)}")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(option.title, style = MaterialTheme.typography.labelLarge, color = if (selected) c.accentInk else c.textPrimary)
                            Text(option.description, style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
                        }
                    }
                }
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf("", "USD", "GBP", "EUR", "PKR", "INR", "SAR", "AED").forEach { code ->
                    val label = code.ifBlank { "No symbol" }
                    GlassFilterChip(
                        label = label,
                        selected = currencyCodeText.equals(code, ignoreCase = true),
                        onClick = { onCurrencyCodeChange(code) },
                        modifier = Modifier.testTag("zakat_currency_${code.ifBlank { "none" }}")
                    )
                }
            }
            GlassOutlinedTextField(
                value = currencyCodeText,
                onValueChange = { raw ->
                    onCurrencyCodeChange(raw.filter { it.isLetterOrDigit() || it == '$' || it == '£' || it == '€' || it == '₹' }.uppercase(Locale.ROOT).take(8))
                },
                label = { Text("Currency label (optional, e.g. USD, PKR, GBP)") },
                placeholder = { Text("Leave empty for plain numbers") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("zakat_currency_input")
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ZakatDecimalField(
                    value = goldPriceText,
                    onValueChange = onGoldPriceChange,
                    label = "Gold price / g",
                    modifier = Modifier
                        .weight(1f)
                        .testTag("zakat_gold_price_input")
                )
                ZakatDecimalField(
                    value = silverPriceText,
                    onValueChange = onSilverPriceChange,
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
            ZakatDecimalField(
                value = cashText,
                onValueChange = onCashChange,
                label = "Cash & bank savings",
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("zakat_cash_input")
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ZakatDecimalField(
                    value = goldGramsText,
                    onValueChange = onGoldGramsChange,
                    label = "Gold held (grams)",
                    modifier = Modifier.weight(1f)
                )
                ZakatDecimalField(
                    value = silverGramsText,
                    onValueChange = onSilverGramsChange,
                    label = "Silver held (grams)",
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ZakatDecimalField(
                    value = investmentsText,
                    onValueChange = onInvestmentsChange,
                    label = "Investments & stock",
                    modifier = Modifier.weight(1f)
                )
                ZakatDecimalField(
                    value = receivablesText,
                    onValueChange = onReceivablesChange,
                    label = "Loans owed to you",
                    modifier = Modifier.weight(1f)
                )
            }
            ZakatDecimalField(
                value = liabilitiesText,
                onValueChange = onLiabilitiesChange,
                label = "Short-term debts due now",
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
internal fun FidyahInputCard(
    fidyahDays: Int,
    fidyahDaysText: String,
    fidyahMealCostText: String,
    onDaysTextChange: (String) -> Unit,
    onMealCostChange: (String) -> Unit
) {
    val c = LocalAppColors.current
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
                    onValueChange = { onDaysTextChange(it.filter { ch -> ch.isDigit() }.take(4)) },
                    label = { Text("Missed days") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("fidyah_days_input")
                )
                ZakatDecimalField(
                    value = fidyahMealCostText,
                    onValueChange = onMealCostChange,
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
                        onClick = { onDaysTextChange(presetDays.toString()) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ZakatDecimalField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier
) {
    GlassOutlinedTextField(
        value = value,
        onValueChange = { raw -> onValueChange(sanitizeZakatDecimal(raw)) },
        label = { Text(label) },
        placeholder = { Text("0") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier
    )
}

private fun sanitizeZakatDecimal(raw: String): String {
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
