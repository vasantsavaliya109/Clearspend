package com.vasant.clearspend.util

import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.abs

/**
 * Exact integer-paise monetary utilities for ClearSpend.
 * All financial values are stored and calculated in integer paise (1 INR = 100 paise).
 */
object MoneyUtils {

    data class CurrencySpec(
        val code: String,
        val symbol: String,
        val label: String,
        val useIndianGrouping: Boolean
    )

    val supportedCurrencies = listOf(
        CurrencySpec("INR", "₹", "Indian Rupee (₹)", true),
        CurrencySpec("USD", "$", "US Dollar ($)", false),
        CurrencySpec("EUR", "€", "Euro (€)", false),
        CurrencySpec("GBP", "£", "British Pound (£)", false),
        CurrencySpec("AED", "د.إ", "UAE Dirham (د.إ)", false)
    )

    fun currencySpec(code: String): CurrencySpec =
        supportedCurrencies.firstOrNull { it.code == code } ?: supportedCurrencies.first()

    fun parseRupeesToPaise(input: String): Long? {
        val cleaned = input.trim().replace(",", "").replace("₹", "").replace(" ", "")
        if (cleaned.isEmpty()) return null
        return try {
            val bd = BigDecimal(cleaned)
            if (bd < BigDecimal.ZERO) return null
            bd.multiply(BigDecimal(100)).setScale(0, RoundingMode.HALF_UP).longValueExact()
        } catch (_: Exception) {
            null
        }
    }

    fun paiseToEditableString(paise: Long): String {
        val absVal = abs(paise)
        val whole = absVal / 100
        val frac = absVal % 100
        return if (frac == 0L) {
            whole.toString()
        } else {
            "$whole.${frac.toString().padStart(2, '0')}"
        }
    }

    fun formatPaise(
        paise: Long,
        currencyCode: String = "INR",
        showDecimalsWhenWhole: Boolean = false,
        showPlusSign: Boolean = false
    ): String {
        val spec = currencySpec(currencyCode)
        val isNegative = paise < 0
        val absPaise = abs(paise)
        val whole = absPaise / 100
        val frac = absPaise % 100

        val formattedWhole = if (spec.useIndianGrouping) {
            formatIndianInteger(whole)
        } else {
            formatWesternInteger(whole)
        }

        val decimalPart = if (frac != 0L || showDecimalsWhenWhole) {
            ".${frac.toString().padStart(2, '0')}"
        } else {
            ""
        }

        val sign = when {
            isNegative -> "-"
            showPlusSign && paise > 0 -> "+"
            else -> ""
        }
        return "$sign${spec.symbol}$formattedWhole$decimalPart"
    }

    fun formatCompactPaise(paise: Long, currencyCode: String = "INR"): String {
        val spec = currencySpec(currencyCode)
        val absRupees = abs(paise) / 100
        val sign = if (paise < 0) "-" else ""
        return when {
            absRupees >= 10_000_000 -> "$sign${spec.symbol}${absRupees / 10_000_000}.${(absRupees % 10_000_000) / 1_000_000}Cr"
            absRupees >= 100_000 -> "$sign${spec.symbol}${absRupees / 100_000}.${(absRupees % 100_000) / 10_000}L"
            absRupees >= 1_000 -> "$sign${spec.symbol}${absRupees / 1_000}.${(absRupees % 1_000) / 100}k"
            else -> "$sign${spec.symbol}$absRupees"
        }
    }

    private fun formatIndianInteger(value: Long): String {
        val str = value.toString()
        if (str.length <= 3) return str
        val lastThree = str.substring(str.length - 3)
        val rest = str.substring(0, str.length - 3)
        val sb = StringBuilder()
        var rem = rest
        while (rem.length > 2) {
            sb.insert(0, "," + rem.substring(rem.length - 2))
            rem = rem.substring(0, rem.length - 2)
        }
        sb.insert(0, rem)
        sb.append(",").append(lastThree)
        return sb.toString()
    }

    private fun formatWesternInteger(value: Long): String {
        val str = value.toString()
        val sb = StringBuilder()
        var count = 0
        for (i in str.length - 1 downTo 0) {
            if (count > 0 && count % 3 == 0) sb.append(',')
            sb.append(str[i])
            count++
        }
        return sb.reverse().toString()
    }
}
