package com.example.domain

import com.example.data.local.SewServiceEntity
import com.example.data.local.TailoringOrderEntity

/**
 * Shared monthly workshop figures used by the general report and the sewing dashboard.
 * Cancelled orders are excluded from sales and collections, but their unreturned material costs remain real costs.
 */
data class SewingMonthlyReportSummary(
    val orderCount: Int,
    val serviceCount: Int,
    val uniqueClients: Int,
    val salesCents: Long,
    val costsCents: Long,
    val collectedCents: Long
) {
    val receivablesCents: Long get() = (salesCents - collectedCents).coerceAtLeast(0L)
    val expectedNetCents: Long get() = salesCents - costsCents
    val realizedNetCents: Long get() = collectedCents - costsCents
}

object SewingMonthlyReportCalculator {
    fun calculate(
        ym: String,
        orders: List<TailoringOrderEntity>,
        services: List<SewServiceEntity>
    ): SewingMonthlyReportSummary {
        val monthOrders = orders.filter { !it.isCancelled && it.dateISO.startsWith(ym) }
        val monthServices = services.filter { it.ym == ym }
        val activeServices = monthServices.filter { !it.isCancelled }
        val clients = (monthOrders.map { it.client.trim() } + activeServices.map { it.client.trim() })
            .filter { it.isNotBlank() }.distinct()
        val sales = monthOrders.sumOf { it.totalCents } + activeServices.sumOf { it.priceCents }
        // Recorded materials remain real costs even when the service is cancelled.
        val costs = orders.filter { it.dateISO.startsWith(ym) }.sumOf { it.materialCostCents } +
            monthServices.sumOf { it.threadCostCents + it.suppliesCostCents }
        val collected = monthOrders.sumOf {
            (it.paidCents - it.refundedCents).coerceAtLeast(0L)
        } + activeServices.sumOf { it.paidCents.coerceAtLeast(0L) }

        return SewingMonthlyReportSummary(
            orderCount = monthOrders.size,
            serviceCount = activeServices.size,
            uniqueClients = clients.size,
            salesCents = sales,
            costsCents = costs,
            collectedCents = collected
        )
    }
}
