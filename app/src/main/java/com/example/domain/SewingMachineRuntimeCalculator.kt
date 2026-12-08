package com.example.domain

/**
 * Calculates a machine's live hour-meter value from its persisted start timestamp.
 * Wall-clock timestamps allow a running session to survive app restarts.
 */
object SewingMachineRuntimeCalculator {
    private const val MILLIS_PER_HOUR = 3_600_000.0

    fun elapsedHours(startedAtEpochMillis: Long, nowEpochMillis: Long): Double {
        if (startedAtEpochMillis <= 0L) return 0.0
        return (nowEpochMillis - startedAtEpochMillis).coerceAtLeast(0L) / MILLIS_PER_HOUR
    }

    fun currentHours(baseHours: Double, startedAtEpochMillis: Long, nowEpochMillis: Long): Double {
        val base = baseHours.takeIf { it.isFinite() && it >= 0.0 } ?: 0.0
        return base + elapsedHours(startedAtEpochMillis, nowEpochMillis)
    }
}
