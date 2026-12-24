package com.example.domain

import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

data class SewingPieceLine(
    val name: String,
    val quantity: Int,
    val unitPriceCents: Long
)

object SewingPiecePricing {
    private val adapter by lazy {
        val type = Types.newParameterizedType(List::class.java, SewingPieceLine::class.java)
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
            .adapter<List<SewingPieceLine>>(type)
    }

    fun lineTotalCents(line: SewingPieceLine): Long? {
        if (line.name.isBlank() || line.quantity <= 0 || line.unitPriceCents <= 0L) return null
        return runCatching { Math.multiplyExact(line.quantity.toLong(), line.unitPriceCents) }.getOrNull()
    }

    fun totalCents(lines: List<SewingPieceLine>): Long? {
        var total = 0L
        for (line in lines) {
            val lineTotal = lineTotalCents(line) ?: return null
            total = runCatching { Math.addExact(total, lineTotal) }.getOrNull() ?: return null
        }
        return total
    }

    fun isValidPayload(raw: String): Boolean {
        if (raw.isBlank()) return true
        return runCatching {
            val lines = adapter.fromJson(raw) ?: return false
            lines.isNotEmpty() && totalCents(lines) != null
        }.getOrDefault(false)
    }

    fun encode(lines: List<SewingPieceLine>): String =
        if (lines.isEmpty()) "" else adapter.toJson(lines)

    fun decode(raw: String): List<SewingPieceLine> =
        if (raw.isBlank()) emptyList()
        else runCatching { adapter.fromJson(raw).orEmpty() }.getOrDefault(emptyList())
}
