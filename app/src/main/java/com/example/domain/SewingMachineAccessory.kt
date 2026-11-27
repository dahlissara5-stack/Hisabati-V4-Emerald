package com.example.domain

data class SewingMachineAccessory(
    val id: Long,
    val name: String,
    val imageUri: String = "",
    val purchasePriceCents: Long = 0L,
    val quantity: Double = 1.0,
    val purchaseDateISO: String = "",
    val notes: String = ""
)
