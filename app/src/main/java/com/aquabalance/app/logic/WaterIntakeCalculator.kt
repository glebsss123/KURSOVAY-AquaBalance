package com.aquabalance.app.logic

import com.aquabalance.app.model.WaterEntry
import java.util.Calendar

object WaterIntakeCalculator {
    fun calculateDailyTotal(entries: List<WaterEntry>, at: Long = System.currentTimeMillis()): Int {
        val day = Calendar.getInstance().apply { timeInMillis = at }
        val start = (day.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val end = (day.clone() as Calendar).apply {
            add(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        return entries.filter { it.consumedAt >= start && it.consumedAt < end }.sumOf { it.volumeMl }
    }
}
