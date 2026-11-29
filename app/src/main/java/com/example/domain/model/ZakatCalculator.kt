package com.example.domain.model

import androidx.compose.runtime.Immutable

enum class ZakatNisabStandard(
    val title: String,
    val grams: Double,
    val description: String
) {
    GOLD("Gold", 87.48, "87.48g standard"),
    SILVER("Silver", 612.36, "612.36g standard");

    companion object {
        fun fromKey(key: String?): ZakatNisabStandard =
            entries.firstOrNull { it.name.equals(key, ignoreCase = true) } ?: GOLD
    }
}

@Immutable
data class ZakatInput(
    val cash: Double = 0.0,
    val goldGrams: Double = 0.0,
    val goldPricePerGram: Double = 0.0,
    val silverGrams: Double = 0.0,
    val silverPricePerGram: Double = 0.0,
    val investmentsAndGoods: Double = 0.0,
    val receivables: Double = 0.0,
    val shortTermLiabilities: Double = 0.0,
    val nisabStandard: ZakatNisabStandard = ZakatNisabStandard.GOLD
)

@Immutable
data class ZakatBreakdown(
    val goldValue: Double,
    val silverValue: Double,
    val grossWealth: Double,
    val deductibleLiabilities: Double,
    val netWealth: Double,
    val nisabThreshold: Double,
    val hasNisabPrice: Boolean,
    val eligible: Boolean,
    val zakatDue: Double
)

@Immutable
data class FidyahBreakdown(
    val missedDays: Int,
    val mealCost: Double,
    val hasValidCost: Boolean,
    val totalAmount: Double
)

@Immutable
data class ZakatSnapshot(
    val id: String,
    val label: String,
    val hijriYear: String,
    val gregorianDate: String,
    val nisabStandard: String,
    val nisabThresholdAmount: Double,
    val totalAssets: Double,
    val totalLiabilities: Double,
    val netZakatableWealth: Double,
    val zakatDue: Double,
    val aboveNisab: Boolean,
    val note: String = "",
    val savedAtMillis: Long = 0L
)

/**
 * Pure offline Zakat (2.5% lunar year standard) and Fidyah calculator.
 * Never fabricates live metal spot prices; metal prices and staple meal cost are supplied by the user.
 */
object ZakatCalculator {
    const val ZAKAT_RATE = 0.025

    fun calculateZakat(input: ZakatInput): ZakatBreakdown {
        val goldVal = input.goldGrams.coerceAtLeast(0.0) * input.goldPricePerGram.coerceAtLeast(0.0)
        val silverVal = input.silverGrams.coerceAtLeast(0.0) * input.silverPricePerGram.coerceAtLeast(0.0)
        val gross = input.cash.coerceAtLeast(0.0) +
            goldVal +
            silverVal +
            input.investmentsAndGoods.coerceAtLeast(0.0) +
            input.receivables.coerceAtLeast(0.0)
        val deductible = input.shortTermLiabilities.coerceAtLeast(0.0).coerceAtMost(gross)
        val net = (gross - deductible).coerceAtLeast(0.0)

        val unitPrice = when (input.nisabStandard) {
            ZakatNisabStandard.GOLD -> input.goldPricePerGram
            ZakatNisabStandard.SILVER -> input.silverPricePerGram
        }
        val hasPrice = unitPrice > 0.0 && unitPrice.isFinite()
        val threshold = if (hasPrice) input.nisabStandard.grams * unitPrice else 0.0
        val eligible = hasPrice && net >= threshold
        val due = if (eligible) net * ZAKAT_RATE else 0.0
        return ZakatBreakdown(
            goldValue = goldVal,
            silverValue = silverVal,
            grossWealth = gross,
            deductibleLiabilities = deductible,
            netWealth = net,
            nisabThreshold = threshold,
            hasNisabPrice = hasPrice,
            eligible = eligible,
            zakatDue = due
        )
    }

    fun calculateFidyah(missedDays: Int, singleMealCost: Double): FidyahBreakdown {
        val cleanDays = missedDays.coerceAtLeast(0)
        val cleanCost = singleMealCost.coerceAtLeast(0.0)
        val validCost = cleanCost > 0.0 && cleanCost.isFinite()
        return FidyahBreakdown(
            missedDays = cleanDays,
            mealCost = cleanCost,
            hasValidCost = validCost,
            totalAmount = if (validCost) cleanDays * cleanCost else 0.0
        )
    }
}
