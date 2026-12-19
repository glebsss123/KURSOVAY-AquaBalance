package com.aquabalance.app.logic

import com.aquabalance.app.model.WaterEntry
import java.util.Calendar

data class DayIntake(val label: String, val volumeMl: Int)

object StatisticsCalculator {
    fun weekly(entries: List<WaterEntry>): List<DayIntake> {
        val result = mutableListOf<DayIntake>()
        val cal = Calendar.getInstance()
        cal.set(Calendar.DAY_OF_WEEK, cal.firstDayOfWeek)
        for (i in 0..6) {
            val start = (cal.clone() as Calendar).apply {
                set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            val end = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, 1) }.timeInMillis
            val total = entries.filter { it.consumedAt in start until end }.sumOf { it.volumeMl }
            val label = listOf("Вс", "Пн", "Вт", "Ср", "Чт", "Пт", "Сб")[cal.get(Calendar.DAY_OF_WEEK) - 1]
            result.add(DayIntake(label, total))
            cal.add(Calendar.DAY_OF_MONTH, 1)
        }
        return result
    }
}
