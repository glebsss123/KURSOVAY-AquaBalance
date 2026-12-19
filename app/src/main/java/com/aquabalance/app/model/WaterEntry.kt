package com.aquabalance.app.model

data class WaterEntry(
    val id: Long = 0,
    val profileId: Long = 1,
    val volumeMl: Int,
    val consumedAt: Long
)
