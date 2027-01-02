package com.nexus.personal.core.money

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/**
 * Exact integer representation of Pakistani Rupees stored as paisa (`100L` paisa = `1` PKR).
 *
 * Non-negotiable invariant: NEVER use Float or Double for financial storage, arithmetic,
 * totals, balances, or comparisons. Formatting to PKR happens strictly at the UI boundary.
 */
object Paisa {
    const val PER_PKR: Long = 100L

    fun fromPkr(wholePkr: Long, paisa: Long = 0L): Long {
        require(paisa in -99L..99L) { "paisa remainder must be in -99..99, got $paisa" }
        val scaled = Math.multiplyExact(wholePkr, PER_PKR)
        return Math.addExact(scaled, paisa)
    }

    fun add(a: Long, b: Long): Long = Math.addExact(a, b)

    fun subtract(a: Long, b: Long): Long = Math.subtractExact(a, b)

    /**
     * Parses a user-entered PKR string into integer paisa using exact integer arithmetic only.
     *
     * Supports optional `PKR`/`Rs`/`Rs.` prefix, thousand commas, optional leading `+`/`-`/`−`,
     * and up to 2 decimal digits. Rejects >2 decimal digits, blanks, invalid chars, and overflow.
     */
    fun parsePkr(raw: String, allowNegative: Boolean = false): Long? {
        var cleaned = raw.trim()
            .replace(",", "")
            .replace("−", "-")
        if (cleaned.isEmpty()) return null

        // Strip optional currency prefix
        val lower = cleaned.lowercase(Locale.ROOT)
        cleaned = when {
            lower.startsWith("pkr") -> cleaned.substring(3).trim()
            lower.startsWith("rs.") -> cleaned.substring(3).trim()
            lower.startsWith("rs") -> cleaned.substring(2).trim()
            else -> cleaned
        }
        if (cleaned.isEmpty()) return null

        val isNegative = cleaned.startsWith("-")
        if (isNegative && !allowNegative) return null
        if (cleaned.startsWith("-") || cleaned.startsWith("+")) {
            cleaned = cleaned.substring(1).trim()
        }
        if (cleaned.isEmpty()) return null

        val parts = cleaned.split('.')
        if (parts.size > 2) return null

        val wholePart = parts[0].ifEmpty { "0" }
        val fracPart = if (parts.size == 2) parts[1] else ""

        if (!wholePart.all { it.isDigit() }) return null
        if (!fracPart.all { it.isDigit() }) return null
        if (fracPart.length > 2) return null
        if (parts[0].isEmpty() && fracPart.isEmpty()) return null

        return try {
            val whole = wholePart.toLong()
            val paisa = when (fracPart.length) {
                0 -> 0L
                1 -> fracPart.toLong() * 10L
                else -> fracPart.toLong()
            }
            val magnitude = Math.addExact(Math.multiplyExact(whole, PER_PKR), paisa)
            if (isNegative) Math.negateExact(magnitude) else magnitude
        } catch (_: ArithmeticException) {
            null
        } catch (_: NumberFormatException) {
            null
        }
    }

    /**
     * Formats integer paisa strictly for UI display (e.g., `PKR 1,250.50`, `−PKR 500`).
     */
    fun formatPkr(
        amountPaisa: Long,
        showDecimalsWhenWhole: Boolean = false,
        showPlusSign: Boolean = false
    ): String {
        val isNegative = amountPaisa < 0L
        val absWhole: Long
        val absFrac: Long
        if (amountPaisa == Long.MIN_VALUE) {
            // Avoid overflow on abs(Long.MIN_VALUE)
            absWhole = 92233720368547758L
            absFrac = 8L
        } else {
            val abs = kotlin.math.abs(amountPaisa)
            absWhole = abs / PER_PKR
            absFrac = abs % PER_PKR
        }

        val symbols = DecimalFormatSymbols(Locale.US)
        val wholeFormatted = DecimalFormat("#,##0", symbols).format(absWhole)
        val numberPart = if (absFrac != 0L || showDecimalsWhenWhole) {
            val fracFormatted = absFrac.toString().padStart(2, '0')
            "$wholeFormatted.$fracFormatted"
        } else {
            wholeFormatted
        }

        val sign = when {
            isNegative -> "−"
            showPlusSign && amountPaisa > 0L -> "+"
            else -> ""
        }
        return "${sign}PKR $numberPart"
    }

    /** Plain numeric string (no currency symbol) for pre-filling text input fields. */
    fun toInputString(amountPaisa: Long): String {
        val isNegative = amountPaisa < 0L
        val abs = kotlin.math.abs(amountPaisa)
        val whole = abs / PER_PKR
        val frac = abs % PER_PKR
        val prefix = if (isNegative) "-" else ""
        return if (frac == 0L) "$prefix$whole" else "$prefix$whole.${frac.toString().padStart(2, '0')}"
    }
}
