package com.nexus.personal

import org.junit.Assert.assertEquals
import org.junit.Test

class FoundationSanityTest {
    @Test
    fun moneyUnits_paisaPerPkr_isExactHundred() {
        val paisaPerPkr = 100L
        assertEquals(100L, paisaPerPkr)
    }
}
