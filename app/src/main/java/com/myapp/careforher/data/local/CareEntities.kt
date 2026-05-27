package com.myapp.careforher.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.myapp.careforher.domain.CycleLog
import com.myapp.careforher.domain.DailyLog
import com.myapp.careforher.domain.LoveNote
import com.myapp.careforher.domain.MedicineSchedule
import com.myapp.careforher.domain.Role
import java.time.LocalDate
import java.time.LocalDateTime

@Entity(tableName = "daily_logs")
data class DailyLogEntity(
    @PrimaryKey val date: String,
    val morningMedicine: Boolean,
    val balancedMeals: Boolean,
    val movement: Boolean,
    val eveningMedicine: Boolean,
    val completedMedicineIds: String,
    val mood: String,
    val symptom: String,
    val buzzCount: Int,
    val updatedAt: String
) {
    fun toDomain(): DailyLog = DailyLog(
        date = LocalDate.parse(date),
        morningMedicine = morningMedicine,
        balancedMeals = balancedMeals,
        movement = movement,
        eveningMedicine = eveningMedicine,
        completedMedicineIds = completedMedicineIds.split(",").filter { it.isNotBlank() }.toSet(),
        mood = mood,
        symptom = symptom,
        buzzCount = buzzCount,
        updatedAt = LocalDateTime.parse(updatedAt)
    )
}

@Entity(tableName = "medicine_schedules")
data class MedicineScheduleEntity(
    @PrimaryKey val id: String,
    val name: String,
    val time: String,
    val enabled: Boolean
) {
    fun toDomain(): MedicineSchedule = MedicineSchedule(
        id = id,
        name = name,
        time = time,
        enabled = enabled
    )
}

@Entity(tableName = "cycle_logs")
data class CycleLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startDate: String,
    val endDate: String?,
    val flowIntensity: String?,
    val cycleType: String?,
    val physicalSymptoms: String, // Comma-separated
    val moods: String, // Comma-separated
    val painLevel: Int?,
    val discharge: String?,
    val medications: String, // Comma-separated
    val basalTemp: Float?,
    val notes: String
) {
    fun toDomain(): CycleLog = CycleLog(
        id = id,
        startDate = LocalDate.parse(startDate),
        endDate = endDate?.let(LocalDate::parse),
        flowIntensity = flowIntensity,
        cycleType = cycleType,
        physicalSymptoms = physicalSymptoms.split(",").filter { it.isNotBlank() },
        moods = moods.split(",").filter { it.isNotBlank() },
        painLevel = painLevel,
        discharge = discharge,
        medications = medications.split(",").filter { it.isNotBlank() },
        basalTemp = basalTemp,
        notes = notes
    )
}

@Entity(tableName = "love_notes")
data class LoveNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val message: String,
    val fromRole: String,
    val createdAt: String
) {
    fun toDomain(): LoveNote = LoveNote(
        id = id,
        message = message,
        fromRole = Role.valueOf(fromRole),
        createdAt = LocalDateTime.parse(createdAt)
    )
}

fun DailyLog.toEntity(): DailyLogEntity = DailyLogEntity(
    date = date.toString(),
    morningMedicine = morningMedicine,
    balancedMeals = balancedMeals,
    movement = movement,
    eveningMedicine = eveningMedicine,
    completedMedicineIds = completedMedicineIds.joinToString(","),
    mood = mood,
    symptom = symptom,
    buzzCount = buzzCount,
    updatedAt = updatedAt.toString()
)

fun dailyLogEntityFromFirestore(data: Map<String, Any?>): DailyLogEntity? {
    val date = data["date"] as? String ?: return null
    return DailyLogEntity(
        date = date,
        morningMedicine = data["morningMedicine"] as? Boolean ?: false,
        balancedMeals = data["balancedMeals"] as? Boolean ?: false,
        movement = data["movement"] as? Boolean ?: false,
        eveningMedicine = data["eveningMedicine"] as? Boolean ?: false,
        completedMedicineIds = data["completedMedicineIds"] as? String ?: "",
        mood = data["mood"] as? String ?: "Tender",
        symptom = data["symptom"] as? String ?: "Cramps",
        buzzCount = (data["buzzCount"] as? Number)?.toInt() ?: 0,
        updatedAt = data["updatedAt"] as? String ?: LocalDateTime.now().toString()
    )
}

fun cycleLogEntityFromFirestore(id: String, data: Map<String, Any?>): CycleLogEntity? {
    val startDate = data["startDate"] as? String ?: return null
    return CycleLogEntity(
        id = id.toLongOrNull() ?: stableEntityId(id),
        startDate = startDate,
        endDate = data["endDate"] as? String,
        flowIntensity = data["flowIntensity"] as? String,
        cycleType = data["cycleType"] as? String,
        physicalSymptoms = (data["physicalSymptoms"] as? List<*>)?.filterIsInstance<String>()?.joinToString(",") ?: "",
        moods = (data["moods"] as? List<*>)?.filterIsInstance<String>()?.joinToString(",") ?: "",
        painLevel = (data["painLevel"] as? Number)?.toInt(),
        discharge = data["discharge"] as? String,
        medications = (data["medications"] as? List<*>)?.filterIsInstance<String>()?.joinToString(",") ?: "",
        basalTemp = (data["basalTemp"] as? Number)?.toFloat(),
        notes = data["notes"] as? String ?: ""
    )
}

fun loveNoteEntityFromFirestore(id: String, data: Map<String, Any?>): LoveNoteEntity {
    return LoveNoteEntity(
        id = id.toLongOrNull() ?: stableEntityId(id),
        message = data["message"] as? String ?: "",
        fromRole = data["fromRole"] as? String ?: Role.Partner.name,
        createdAt = data["createdAt"] as? String ?: LocalDateTime.now().toString()
    )
}

fun medicineScheduleEntityFromFirestore(id: String, data: Map<String, Any?>): MedicineScheduleEntity {
    return MedicineScheduleEntity(
        id = id,
        name = data["name"] as? String ?: "Medicine",
        time = data["time"] as? String ?: "08:00",
        enabled = data["enabled"] as? Boolean ?: true
    )
}

private fun stableEntityId(id: String): Long {
    return id.fold(1125899906842597L) { acc, char -> 31 * acc + char.code }
        .let { if (it == Long.MIN_VALUE) 0L else kotlin.math.abs(it) }
}

fun CycleLog.toEntity(): CycleLogEntity = CycleLogEntity(
    id = id,
    startDate = startDate.toString(),
    endDate = endDate?.toString(),
    flowIntensity = flowIntensity,
    cycleType = cycleType,
    physicalSymptoms = physicalSymptoms.joinToString(","),
    moods = moods.joinToString(","),
    painLevel = painLevel,
    discharge = discharge,
    medications = medications.joinToString(","),
    basalTemp = basalTemp,
    notes = notes
)

fun LoveNote.toEntity(): LoveNoteEntity = LoveNoteEntity(
    id = id,
    message = message,
    fromRole = fromRole.name,
    createdAt = createdAt.toString()
)

fun MedicineSchedule.toEntity(): MedicineScheduleEntity = MedicineScheduleEntity(
    id = id,
    name = name,
    time = time,
    enabled = enabled
)
