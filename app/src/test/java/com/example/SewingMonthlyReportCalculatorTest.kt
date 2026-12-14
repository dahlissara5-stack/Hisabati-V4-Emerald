package com.example

import com.example.data.local.SewServiceEntity
import com.example.data.local.TailoringOrderEntity
import com.example.domain.SewingMonthlyReportCalculator
import org.junit.Assert.assertEquals
import org.junit.Test

class SewingMonthlyReportCalculatorTest {

    @Test
    fun monthlyReportCombinesOrdersAndServicesAndExcludesCancelledOrders() {
        val orders = listOf(
            TailoringOrderEntity(
                client = "ليلى", item = "فستان", totalCents = 10_000L,
                paidCents = 7_000L, refundedCents = 1_000L,
                materialCostCents = 2_000L, dateISO = "2026-12-03"
            ),
            TailoringOrderEntity(
                client = "سعاد", item = "قميص", totalCents = 50_000L,
                paidCents = 50_000L, materialCostCents = 10_000L,
                dateISO = "2026-12-04", isCancelled = true
            ),
            TailoringOrderEntity(
                client = "ليلى", item = "تنورة", totalCents = 5_000L,
                paidCents = 2_000L, materialCostCents = 1_000L,
                dateISO = "2026-11-30"
            )
        )
        val services = listOf(
            SewServiceEntity(
                client = "ليلى", item = "تقصير", priceCents = 3_000L,
                threadCostCents = 200L, suppliesCostCents = 300L,
                paidCents = 2_500L, dateISO = "2026-12-02", ym = "2026-12"
            ),
            SewServiceEntity(
                client = "مريم", item = "تعديل", priceCents = 2_000L,
                threadCostCents = 100L, suppliesCostCents = 100L,
                paidCents = 0L, dateISO = "2026-12-05", ym = "2026-12"
            )
        )

        val report = SewingMonthlyReportCalculator.calculate("2026-12", orders, services)

        assertEquals(1, report.orderCount)
        assertEquals(2, report.serviceCount)
        assertEquals(2, report.uniqueClients)
        assertEquals(15_000L, report.salesCents)
        assertEquals(12_700L, report.costsCents)
        assertEquals(8_500L, report.collectedCents)
        assertEquals(6_500L, report.receivablesCents)
        assertEquals(2_300L, report.expectedNetCents)
        assertEquals(-4_200L, report.realizedNetCents)
    }
    @Test
    fun cancelledOrderKeepsOnlyItsRemainingRecordedMaterialCost() {
        val orders = listOf(
            TailoringOrderEntity(
                client = "سعاد", item = "قميص", totalCents = 50_000L,
                paidCents = 20_000L, refundedCents = 20_000L,
                materialCostCents = 800L, dateISO = "2026-12-04", isCancelled = true
            )
        )

        val report = SewingMonthlyReportCalculator.calculate("2026-12", orders, emptyList())

        assertEquals(0, report.orderCount)
        assertEquals(0L, report.salesCents)
        assertEquals(0L, report.collectedCents)
        assertEquals(800L, report.costsCents)
        assertEquals(-800L, report.expectedNetCents)
        assertEquals(-800L, report.realizedNetCents)
    }
}

    @Test
    fun cancelledServiceKeepsItsRecordedConsumableCosts() {
        val services = listOf(
            SewServiceEntity(
                client = "مريم", item = "تعديل", priceCents = 2_000L,
                threadCostCents = 120L, suppliesCostCents = 80L,
                paidCents = 0L, dateISO = "2026-12-05", ym = "2026-12",
                isCancelled = true
            )
        )

        val report = SewingMonthlyReportCalculator.calculate("2026-12", emptyList(), services)

        assertEquals(0, report.serviceCount)
        assertEquals(0L, report.salesCents)
        assertEquals(0L, report.collectedCents)
        assertEquals(200L, report.costsCents)
        assertEquals(-200L, report.expectedNetCents)
        assertEquals(-200L, report.realizedNetCents)
    }
}
