package com.nexus.personal.core.money

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PaisaTest {

    @Test
    fun parsePkr_exactIntegerWithoutFloatRounding() {
        assertEquals(125_050L, Paisa.parsePkr("1,250.50"))
        assertEquals(125_050L, Paisa.parsePkr("PKR 1250.5"))
        assertEquals(10_000L, Paisa.parsePkr("Rs. 100"))
        assertEquals(5L, Paisa.parsePkr("0.05"))
        assertEquals(10L, Paisa.parsePkr("0.1"))
        assertEquals(-50_025L, Paisa.parsePkr("-500.25", allowNegative = true))
        assertNull(Paisa.parsePkr("-500.25", allowNegative = false))
    }

    @Test
    fun parsePkr_rejectsMoreThanTwoDecimalsAndInvalidStrings() {
        assertNull(Paisa.parsePkr("10.125"))
        assertNull(Paisa.parsePkr(""))
        assertNull(Paisa.parsePkr("PKR "))
        assertNull(Paisa.parsePkr("12.3.4"))
        assertNull(Paisa.parsePkr("abc"))
    }

    @Test
    fun largeValues_exactWithoutPrecisionLoss() {
        // 900 billion PKR + 99 paisa — Float/Double would silently corrupt nearby paisa values
        val largeA = Paisa.parsePkr("900,000,000,000.99")!!
        val onePaisa = 1L
        val sum = Paisa.add(largeA, onePaisa)
        assertEquals(90_000_000_000_100L, sum)
        assertEquals("PKR 900,000,000,001.00", Paisa.formatPkr(sum, showDecimalsWhenWhole = true))
    }

    @Test
    fun formatPkr_handlesNegativePlusAndWholeNumbers() {
        assertEquals("PKR 1,250", Paisa.formatPkr(125_000L))
        assertEquals("PKR 1,250.50", Paisa.formatPkr(125_050L))
        assertEquals("−PKR 500", Paisa.formatPkr(-50_000L))
        assertEquals("+PKR 131,550", Paisa.formatPkr(13_155_000L, showPlusSign = true))
    }

    @Test(expected = ArithmeticException::class)
    fun add_overflowThrowsInsteadOfWrapping() {
        Paisa.add(Long.MAX_VALUE, 1L)
    }
}
