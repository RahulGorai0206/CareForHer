package com.myapp.careforher.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import java.time.LocalDate

class CyclePredictorTest {
    @Test
    fun predictionUsesHistoricalIntervalsInsteadOfStaticTwentyEightDays() {
        val cycles = listOf(
            CycleLog(startDate = LocalDate.of(2026, 1, 1), endDate = null, notes = ""),
            CycleLog(startDate = LocalDate.of(2026, 2, 12), endDate = null, notes = ""),
            CycleLog(startDate = LocalDate.of(2026, 3, 30), endDate = null, notes = "")
        )

        val prediction = CyclePredictor.predict(cycles, LocalDate.of(2026, 5, 1))

        assertEquals(33, prediction.cycleDay)
        assertNotNull(prediction.windowStart)
        assertNotNull(prediction.windowEnd)
    }

    @Test
    fun predictionStartsInLearningModeWithInsufficientHistory() {
        val cycles = listOf(CycleLog(startDate = LocalDate.of(2026, 4, 10), endDate = null, notes = ""))

        val prediction = CyclePredictor.predict(cycles, LocalDate.of(2026, 4, 20))

        assertEquals("Learning", prediction.confidenceLabel)
        assertEquals(11, prediction.cycleDay)
    }
}
