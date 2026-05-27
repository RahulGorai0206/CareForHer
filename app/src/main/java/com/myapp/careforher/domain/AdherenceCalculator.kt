package com.myapp.careforher.domain

object AdherenceCalculator {
    fun dailyProgress(log: DailyLog): Float = log.completedCount / 4f

    fun medicationProgress(logs: List<DailyLog>): Float {
        if (logs.isEmpty()) return 0f
        val totalDoses = logs.size * 2f
        val taken = logs.sumOf { log ->
            listOf(log.morningMedicine, log.eveningMedicine).count { it }
        }
        return (taken / totalDoses).coerceIn(0f, 1f)
    }

    fun movementProgress(logs: List<DailyLog>): Float = booleanProgress(logs) { it.movement }

    fun dietProgress(logs: List<DailyLog>): Float = booleanProgress(logs) { it.balancedMeals }

    fun streak(logs: List<DailyLog>): Int {
        return logs.sortedByDescending { it.date }
            .takeWhile { dailyProgress(it) >= 0.75f }
            .count()
    }

    private fun booleanProgress(logs: List<DailyLog>, selector: (DailyLog) -> Boolean): Float {
        if (logs.isEmpty()) return 0f
        return (logs.count(selector) / logs.size.toFloat()).coerceIn(0f, 1f)
    }
}
