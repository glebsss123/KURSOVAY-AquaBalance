package com.aquabalance.app.logic

data class WaterProgress(
    val consumedMl: Int,
    val goalMl: Int,
    val remainingMl: Int,
    val progressPercent: Int
)

object GoalCalculator {
    fun calculateProgress(consumedMl: Int, goalMl: Int): WaterProgress {
        require(goalMl > 0) { "Суточная цель должна быть больше нуля" }
        val consumed = consumedMl.coerceAtLeast(0)
        return WaterProgress(
            consumed, goalMl, (goalMl - consumed).coerceAtLeast(0),
            ((consumed.toDouble() / goalMl) * 100).toInt().coerceAtMost(100)
        )
    }
}
