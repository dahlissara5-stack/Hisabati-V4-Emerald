package com.example.domain

data class SewingMachine(
    val id: Long,
    val name: String,
    val brand: String = "",
    val model: String = "",
    val serialNumber: String = "",
    val imageUri: String = "",
    val purchaseDateISO: String = "",
    val condition: String = "used",
    val operatingHours: Double = 0.0,
    val maintenanceIntervalHours: Double = 500.0,
    val nextMaintenanceHours: Double = 500.0,
    val nextMaintenanceDateISO: String = "",
    val lastMaintenanceDateISO: String = "",
    val notes: String = "",
    val accessories: List<SewingMachineAccessory> = emptyList(),
    val maintenanceRecords: List<SewingMaintenanceRecord> = emptyList(),
    val isOperating: Boolean = false,
    val operatingStartedAtEpochMillis: Long = 0L,
    val operatingSessions: List<SewingMachineOperatingSession> = emptyList()
)

data class SewingMaintenanceRecord(
    val id: Long,
    val dateISO: String,
    val title: String,
    val details: String = "",
    val costCents: Long = 0L,
    val operatingHoursAtService: Double = 0.0,
    val nextDueHours: Double = 0.0,
    val nextDueDateISO: String = ""
)


data class SewingMachineOperatingSession(
    val id: Long,
    val startedAtEpochMillis: Long,
    val stoppedAtEpochMillis: Long,
    val durationHours: Double
)
