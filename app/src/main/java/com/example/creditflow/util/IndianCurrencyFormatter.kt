package com.example.creditflow.util

import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Exact Indian Rupee (₹) formatter and parser operating exclusively on integer paise (Long).
 * Avoids floating-point arithmetic completely to guarantee financial accuracy.
 */
object IndianCurrencyFormatter {

    private const val PAISE_PER_RUPEE = 100L
    private const val MAX_RUPEES = 9_99_99_99_999L // ~999 crore safety cap

    /**
     * Formats exact paise into Indian numbering format (e.g., 12500000 -> "₹1,25,000", 12500050 -> "₹1,25,000.50").
     */
    fun formatPaise(amountPaise: Long, includeSymbol: Boolean = true): String {
        val isNegative = amountPaise < 0L
        val absPaise = if (amountPaise == Long.MIN_VALUE) Long.MAX_VALUE else kotlin.math.abs(amountPaise)
        val rupees = absPaise / PAISE_PER_RUPEE
        val paise = absPaise % PAISE_PER_RUPEE

        val formattedRupees = formatIndianGrouping(rupees)
        val prefix = buildString {
            if (isNegative) append("-")
            if (includeSymbol) append("₹")
        }
        return if (paise == 0L) {
            "$prefix$formattedRupees"
        } else {
            val paiseStr = paise.toString().padStart(2, '0')
            "$prefix$formattedRupees.$paiseStr"
        }
    }

    /**
     * Formats non-negative whole rupees with Indian 3-2-2 digit grouping.
     */
    fun formatIndianGrouping(rupees: Long): String {
        val digits = rupees.toString()
        if (digits.length <= 3) return digits

        val lastThree = digits.takeLast(3)
        val remaining = digits.dropLast(3)
        val grouped = StringBuilder()
        var index = remaining.length
        while (index > 0) {
            val start = (index - 2).coerceAtLeast(0)
            if (grouped.isNotEmpty()) {
                grouped.insert(0, ',')
            }
            grouped.insert(0, remaining.substring(start, index))
            index = start
        }
        return "$grouped,$lastThree"
    }

    /**
     * Parses a user-entered INR string (e.g., "40000", "15,500.50", "₹8,000") into exact paise.
     * Returns null if blank, malformed, negative, or exceeds safe monetary bounds.
     */
    fun parseRupeesToPaise(rawInput: String): Long? {
        val cleaned = rawInput
            .trim()
            .replace("₹", "")
            .replace(",", "")
            .replace(" ", "")

        if (cleaned.isEmpty()) return null
        if (!cleaned.matches(Regex("^\\d+(\\.\\d{0,2})?$"))) return null

        return try {
            val bd = BigDecimal(cleaned).setScale(2, RoundingMode.UNNECESSARY)
            if (bd < BigDecimal.ZERO) return null
            if (bd.toLong() > MAX_RUPEES) return null
            bd.movePointRight(2).longValueExact()
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Converts paise to a plain editable rupee string without grouping commas (e.g. "15500" or "15500.50").
     */
    fun toPlainInputString(amountPaise: Long): String {
        if (amountPaise <= 0L) return ""
        val rupees = amountPaise / PAISE_PER_RUPEE
        val paise = amountPaise % PAISE_PER_RUPEE
        return if (paise == 0L) {
            rupees.toString()
        } else {
            "$rupees.${paise.toString().padStart(2, '0')}"
        }
    }

    /**
     * Sanitizes incremental keyboard input for INR money fields (digits and at most 1 decimal with 2 places).
     */
    fun sanitizeMoneyInput(input: String): String {
        val filtered = input.filter { it.isDigit() || it == '.' }
        val firstDot = filtered.indexOf('.')
        if (firstDot == -1) {
            return filtered.take(10)
        }
        val integerPart = filtered.substring(0, firstDot).take(10)
        val decimalPart = filtered.substring(firstDot + 1).replace(".", "").take(2)
        return "$integerPart.$decimalPart"
    }
}
