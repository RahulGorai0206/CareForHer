package com.myapp.careforher.domain

import androidx.compose.ui.graphics.Color
import java.time.LocalDate
import java.time.LocalDateTime

enum class Role(val label: String) {
    Patient("My Love"),
    Partner("My Rock")
}

enum class AppTab(val label: String) {
    Today("Today"),
    Insights("Insights"),
    Cycle("Cycle"),
    Love("Love"),
    Settings("Settings")
}

data class RoutineTask(
    val id: String,
    val title: String,
    val detail: String,
    val time: String,
    val complete: Boolean,
    val accent: Color
)

data class DailyLog(
    val date: LocalDate,
    val morningMedicine: Boolean,
    val balancedMeals: Boolean,
    val movement: Boolean,
    val eveningMedicine: Boolean,
    val completedMedicineIds: Set<String>,
    val mood: String,
    val symptom: String,
    val buzzCount: Int,
    val updatedAt: LocalDateTime
) {
    val completedCount: Int
        get() = completedMedicineIds.size + listOf(balancedMeals, movement).count { it }
}

data class MedicineSchedule(
    val id: String,
    val name: String,
    val time: String,
    val enabled: Boolean
)

data class CycleLog(
    val id: Long = 0,
    val startDate: LocalDate,
    val endDate: LocalDate?,
    val flowIntensity: String? = null,
    val cycleType: String? = null,
    val physicalSymptoms: List<String> = emptyList(),
    val moods: List<String> = emptyList(),
    val painLevel: Int? = null,
    val discharge: String? = null,
    val medications: List<String> = emptyList(),
    val basalTemp: Float? = null,
    val notes: String = ""
)

data class LoveNote(
    val id: Long = 0,
    val message: String,
    val fromRole: Role,
    val createdAt: LocalDateTime
)

data class AdherenceMetric(
    val label: String,
    val value: String,
    val progress: Float,
    val accent: Color
)

data class CyclePrediction(
    val windowStart: LocalDate?,
    val windowEnd: LocalDate?,
    val confidenceLabel: String,
    val cycleDay: Int?,
    val varianceDays: Long
)
