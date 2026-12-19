package com.aquabalance.app.model

data class ReminderSettings(
    val id: Long = 1,
    val profileId: Long = 1,
    val enabled: Boolean = false,
    val intervalMinutes: Int = 120,
    val startTime: String = "08:00",
    val endTime: String = "22:00"
)
