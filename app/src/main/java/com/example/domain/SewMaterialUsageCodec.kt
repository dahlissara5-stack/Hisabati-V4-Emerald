package com.example.domain

data class SewMaterialUsageSnapshot(
    val materialId: Long,
    val quantity: Double,
    val unitCostCents: Long,
    val name: String,
    val unit: String
)

object SewMaterialUsageCodec {
    fun encode(items: List<SewMaterialUsageSnapshot>): String =
        items.joinToString("\n") { item ->
            listOf(
                item.materialId.toString(),
                item.quantity.toString(),
                item.unitCostCents.toString(),
                escape(item.name),
                escape(item.unit)
            ).joinToString("|")
        }

    fun decode(raw: String): List<SewMaterialUsageSnapshot> =
        raw.lineSequence().mapNotNull { line ->
            val parts = line.split("|", limit = 5)
            if (parts.size != 5) return@mapNotNull null
            val id = parts[0].toLongOrNull() ?: return@mapNotNull null
            val quantity = parts[1].toDoubleOrNull() ?: return@mapNotNull null
            val unitCost = parts[2].toLongOrNull() ?: return@mapNotNull null
            if (id <= 0L || !quantity.isFinite() || quantity <= 0.0 || unitCost < 0L) {
                return@mapNotNull null
            }
            SewMaterialUsageSnapshot(id, quantity, unitCost, unescape(parts[3]), unescape(parts[4]))
        }.toList()

    fun encodeReturns(items: Map<Long, Double>): String =
        items.entries
            .filter { it.key > 0L && it.value.isFinite() && it.value > 0.0 }
            .sortedBy { it.key }
            .joinToString("\n") { "${it.key}|${it.value}" }

    fun decodeReturns(raw: String): Map<Long, Double> =
        raw.lineSequence().mapNotNull { line ->
            val parts = line.split("|", limit = 2)
            if (parts.size != 2) return@mapNotNull null
            val id = parts[0].toLongOrNull() ?: return@mapNotNull null
            val quantity = parts[1].toDoubleOrNull() ?: return@mapNotNull null
            if (id <= 0L || !quantity.isFinite() || quantity <= 0.0) null else id to quantity
        }.toMap()

    private fun escape(value: String): String =
        value.replace("%", "%25")
            .replace("|", "%7C")
            .replace("\r", "%0D")
            .replace("\n", "%0A")

    private fun unescape(value: String): String =
        value.replace("%0A", "\n")
            .replace("%0D", "\r")
            .replace("%7C", "|")
            .replace("%25", "%")
}
