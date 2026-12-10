package com.example.domain

import com.example.data.local.SewServiceEntity
import com.example.data.local.TailoringOrderEntity

/**
 * Shared monthly workshop figures used by the general report and the sewing dashboard.
 * Cancelled orders and customer sewing services are excluded from operating totals.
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
        val monthServices = services.filter { it.ym == ym && !it.isCancelled }
        val clients = (monthOrders.map { it.client.trim() } + monthServices.map { it.client.trim() })
            .filter { it.isNotBlank() }.distinct()
        val sales = monthOrders.sumOf { it.totalCents } + monthServices.sumOf { it.priceCents }
        val costs = monthOrders.sumOf { it.materialCostCents } +
            monthServices.sumOf { it.threadCostCents + it.suppliesCostCents }
        val collected = monthOrders.sumOf {
            (it.paidCents - it.refundedCents).coerceAtLeast(0L)
        } + monthServices.sumOf { it.paidCents.coerceAtLeast(0L) }

        return SewingMonthlyReportSummary(
            orderCount = monthOrders.size,
            serviceCount = monthServices.size,
            uniqueClients = clients.size,
            salesCents = sales,
            costsCents = costs,
            collectedCents = collected
        )
    }
}
