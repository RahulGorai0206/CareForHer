package com.myapp.careforher.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class AdherenceCalculatorTest {
    @Test
    fun dailyProgressCountsFourCoreTasks() {
        val log = log(morning = true, diet = true, movement = false, evening = true)

        assertEquals(0.75f, AdherenceCalculator.dailyProgress(log), 0.001f)
    }

    @Test
    fun medicationProgressUsesTwoDosesPerDay() {
        val logs = listOf(
            log(morning = true, evening = true),
            log(date = LocalDate.of(2026, 5, 25), morning = true, evening = false)
        )

        assertEquals(0.75f, AdherenceCalculator.medicationProgress(logs), 0.001f)
    }

    private fun log(
        date: LocalDate = LocalDate.of(2026, 5, 26),
        morning: Boolean = false,
        diet: Boolean = false,
        movement: Boolean = false,
        evening: Boolean = false
    ) = DailyLog(
        date = date,
        morningMedicine = morning,
        balancedMeals = diet,
        movement = movement,
        eveningMedicine = evening,
        completedMedicineIds = buildSet {
            if (morning) add("metformin_morning")
            if (evening) add("metformin_evening")
        },
        mood = "Tender",
        symptom = "Cramps",
        buzzCount = 0,
        updatedAt = LocalDateTime.of(2026, 5, 26, 8, 0)
    )
}
