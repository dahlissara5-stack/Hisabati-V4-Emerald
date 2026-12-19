package com.example

import com.example.domain.SewMaterialUsageCodec
import com.example.domain.SewMaterialUsageSnapshot
import org.junit.Assert.assertEquals
import org.junit.Test

class SewMaterialUsageCodecTest {

    @Test
    fun usageSnapshot_roundTripsNamesUnitsAndFractionalQuantities() {
        val original = listOf(
            SewMaterialUsageSnapshot(
                materialId = 12L,
                quantity = 0.4166666667,
                unitCostCents = 12_000L,
                name = "خيط|قطن\nأبيض",
                unit = "بكرة"
            )
        )

        val restored = SewMaterialUsageCodec.decode(SewMaterialUsageCodec.encode(original))

        assertEquals(original, restored)
    }

    @Test
    fun returnedQuantities_roundTripAndIgnoreZeroEntries() {
        val original = linkedMapOf(12L to 0.25, 15L to 1.0, 18L to 0.0)

        val restored = SewMaterialUsageCodec.decodeReturns(SewMaterialUsageCodec.encodeReturns(original))

        assertEquals(mapOf(12L to 0.25, 15L to 1.0), restored)
    }
}
