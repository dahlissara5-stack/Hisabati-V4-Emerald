package com.example.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SewingPiecePricingTest {
    @Test
    fun calculatesMultiplePieceLinesAndRoundTripsBackupPayload() {
        val lines = listOf(
            SewingPieceLine("وسادة", 3, 150_000L),
            SewingPieceLine("مريول", 2, 250_000L)
        )

        assertEquals(950_000L, SewingPiecePricing.totalCents(lines))
        val encoded = SewingPiecePricing.encode(lines)
        assertTrue(SewingPiecePricing.isValidPayload(encoded))
        assertEquals(lines, SewingPiecePricing.decode(encoded))
    }

    @Test
    fun rejectsInvalidQuantitiesPricesAndOverflow() {
        assertNull(SewingPiecePricing.lineTotalCents(SewingPieceLine("قطعة", 0, 100L)))
        assertNull(SewingPiecePricing.lineTotalCents(SewingPieceLine("قطعة", 1, 0L)))
        assertNull(SewingPiecePricing.lineTotalCents(SewingPieceLine("قطعة", Int.MAX_VALUE, Long.MAX_VALUE)))
        assertFalse(SewingPiecePricing.isValidPayload("""[{"name":"قطعة","quantity":0,"unitPriceCents":100}]"""))
    }

    @Test
    fun emptyPieceLinesDoNotChangeLegacyOrderTotals() {
        assertEquals(0L, SewingPiecePricing.totalCents(emptyList()))
        assertEquals("", SewingPiecePricing.encode(emptyList()))
        assertTrue(SewingPiecePricing.isValidPayload(""))
        assertTrue(SewingPiecePricing.decode("").isEmpty())
    }
}
