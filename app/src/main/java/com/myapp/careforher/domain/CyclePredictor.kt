package com.myapp.careforher.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.roundToLong

object CyclePredictor {
    fun predict(cycles: List<CycleLog>, today: LocalDate = LocalDate.now()): CyclePrediction {
        val sorted = cycles.sortedBy { it.startDate }
        val latest = sorted.lastOrNull()
        val cycleDay = latest?.let { ChronoUnit.DAYS.between(it.startDate, today).toInt() + 1 }
        val intervals = sorted.zipWithNext { previous, next ->
            ChronoUnit.DAYS.between(previous.startDate, next.startDate)
        }.filter { it > 0 }

        if (latest == null || intervals.isEmpty()) {
            return CyclePrediction(
                windowStart = latest?.startDate?.plusDays(35),
                windowEnd = latest?.startDate?.plusDays(50),
                confidenceLabel = "Learning",
                cycleDay = cycleDay,
                varianceDays = 0
            )
        }

        val median = intervals.sorted()[intervals.size / 2]
        val mean = intervals.average()
        val variance = intervals
            .map { (it - mean) * (it - mean) }
            .average()
            .let { kotlin.math.sqrt(it).roundToLong() }
        val spread = variance.coerceAtLeast(5)
        val center = latest.startDate.plusDays(median)

        return CyclePrediction(
            windowStart = center.minusDays(spread),
            windowEnd = center.plusDays(spread),
            confidenceLabel = when {
                intervals.size < 3 -> "Low"
                variance <= 7 -> "Moderate"
                else -> "Wide"
            },
            cycleDay = cycleDay,
            varianceDays = variance
        )
    }
}
