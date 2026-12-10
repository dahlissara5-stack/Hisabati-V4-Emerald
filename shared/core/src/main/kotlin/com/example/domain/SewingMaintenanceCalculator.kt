package com.example.domain

/**
 * Resolves the next hour-based maintenance threshold from the hour meter
 * recorded at the service, not from a later/current machine reading.
 */
object SewingMaintenanceCalculator {
    fun resolveNextDueHours(
        operatingHoursAtService: Double,
        maintenanceIntervalHours: Double,
        requestedNextDueHours: Double
    ): Double {
        val serviceHours = operatingHoursAtService.takeIf { it.isFinite() && it >= 0.0 } ?: 0.0
        val interval = maintenanceIntervalHours.takeIf { it.isFinite() && it > 0.0 } ?: 0.0
        return requestedNextDueHours.takeIf { it.isFinite() && it > serviceHours }
            ?: (serviceHours + interval)
    }
}
