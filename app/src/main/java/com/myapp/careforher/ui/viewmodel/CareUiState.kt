package com.myapp.careforher.ui.viewmodel

import com.myapp.careforher.domain.AdherenceMetric
import com.myapp.careforher.domain.CyclePrediction
import com.myapp.careforher.domain.LoveNote
import com.myapp.careforher.domain.MedicineSchedule
import com.myapp.careforher.domain.Role
import com.myapp.careforher.domain.RoutineTask

data class CareUiState(
    val role: Role = Role.Patient,
    val todayTasks: List<RoutineTask> = emptyList(),
    val completedCount: Int = 0,
    val totalTaskCount: Int = 0,
    val progress: Float = 0f,
    val mood: String = "Tender",
    val symptom: String = "Cramps",
    val buzzCount: Int = 0,
    val metrics: List<AdherenceMetric> = emptyList(),
    val cyclePrediction: CyclePrediction = CyclePrediction(null, null, "Learning", null, 0),
    val loveNotes: List<LoveNote> = emptyList(),
    val medicineSchedules: List<MedicineSchedule> = emptyList()
)

data class AuthUiState(
    val isSignedIn: Boolean = false,
    val email: String = "",
    val name: String = "",
    val isLoading: Boolean = false,
    val message: String? = null,
    val coupleId: String? = null,
    val isPaired: Boolean = false,
    val pairingCode: String? = null,
    val role: Role? = null,
    val hasPreviousCouple: Boolean = false
)
