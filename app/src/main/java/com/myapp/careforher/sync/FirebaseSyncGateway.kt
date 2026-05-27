package com.myapp.careforher.sync

import android.content.Context
import com.google.android.gms.tasks.Task
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
import com.google.firebase.functions.FirebaseFunctions
import com.google.firebase.messaging.FirebaseMessaging
import com.myapp.careforher.data.local.CareDao
import com.myapp.careforher.data.local.cycleLogEntityFromFirestore
import com.myapp.careforher.data.local.dailyLogEntityFromFirestore
import com.myapp.careforher.data.local.loveNoteEntityFromFirestore
import com.myapp.careforher.data.local.medicineScheduleEntityFromFirestore
import com.myapp.careforher.domain.CycleLog
import com.myapp.careforher.domain.DailyLog
import com.myapp.careforher.domain.LoveNote
import com.myapp.careforher.domain.MedicineSchedule
import com.myapp.careforher.domain.Role
import com.myapp.careforher.notifications.MedicineReminderScheduler
import com.myapp.careforher.widget.CareProgressWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import java.security.SecureRandom
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class FirebaseSyncGateway(
    private val context: Context,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val functions: FirebaseFunctions = FirebaseFunctions.getInstance(),
    private val messaging: FirebaseMessaging = FirebaseMessaging.getInstance()
) : SyncGateway {
    private val prefs = context.getSharedPreferences("care_for_her", Context.MODE_PRIVATE)

    override suspend fun syncDailyLog(log: DailyLog) {
        val coupleId = ensureCoupleId()
        firestore.collection("couples")
            .document(coupleId)
            .collection("daily_logs")
            .document(log.date.toString())
            .set(log.toFirestoreMap())
            .await()
    }

    override suspend fun syncCycleLog(log: CycleLog) {
        val coupleId = ensureCoupleId()
        val id = if (log.id > 0) log.id.toString() else log.startDate.toString()
        firestore.collection("couples")
            .document(coupleId)
            .collection("cycle_logs")
            .document(id)
            .set(log.toFirestoreMap())
            .await()
    }

    override suspend fun syncLoveNote(note: LoveNote) {
        val coupleId = ensureCoupleId()
        val id = if (note.id > 0) note.id.toString() else UUID.randomUUID().toString()
        firestore.collection("couples")
            .document(coupleId)
            .collection("love_notes")
            .document(id)
            .set(note.toFirestoreMap())
            .await()
    }

    override suspend fun syncMedicineSchedule(schedule: MedicineSchedule) {
        val coupleId = ensureCoupleId()
        firestore.collection("couples")
            .document(coupleId)
            .collection("medicine_schedules")
            .document(schedule.id)
            .set(schedule.toFirestoreMap())
            .await()
    }

    override suspend fun deleteMedicineSchedule(scheduleId: String) {
        val coupleId = ensureCoupleId()
        firestore.collection("couples")
            .document(coupleId)
            .collection("medicine_schedules")
            .document(scheduleId)
            .delete()
            .await()
    }

    override suspend fun sendBuzz(targetTask: String) {
        val coupleId = ensureCoupleId()
        firestore.collection("couples")
            .document(coupleId)
            .collection("interactions")
            .document(UUID.randomUUID().toString())
            .set(
                mapOf(
                    "type" to "buzz",
                    "targetTask" to targetTask,
                    "createdAt" to System.currentTimeMillis(),
                    "senderUid" to requireUid()
                )
            )
            .await()
    }

    suspend fun registerDeviceToken() {
        val token = messaging.token.await()
        val uid = requireUid()
        firestore.collection("users")
            .document(uid)
            .set(
                mapOf(
                    "fcmToken" to token,
                    "coupleId" to currentCoupleId(),
                    "role" to currentRole().name,
                    "name" to currentName(),
                    "updatedAt" to System.currentTimeMillis()
                ),
                SetOptions.merge()
            )
            .await()
    }

    suspend fun saveUserProfile(name: String, role: Role) {
        saveRole(role)
        saveName(name)
        firestore.collection("users")
            .document(requireUid())
            .set(
                mapOf(
                    "name" to name,
                    "role" to role.name,
                    "updatedAt" to System.currentTimeMillis()
                ),
                SetOptions.merge()
            )
            .await()
    }

    fun currentName(): String = prefs.getString("name", null).orEmpty()

    fun saveName(name: String) {
        prefs.edit().putString("name", name).apply()
    }

    suspend fun restoreProfileData(): Map<String, String?> {
        val snapshot = firestore.collection("users").document(requireUid()).get().await()
        val name = snapshot.getString("name")
        val roleName = snapshot.getString("role")
        val coupleId = snapshot.getString("coupleId")
        val previousCoupleId = snapshot.getString("previousCoupleId")
        
        if (name != null) saveName(name)
        val role = roleName?.let { runCatching { Role.valueOf(it) }.getOrNull() }
        if (role != null) saveRole(role)
        if (coupleId != null) {
            savePairing(coupleId, role ?: Role.Patient, isPaired = true)
        } else {
            savePairing("solo_${requireUid()}", role ?: Role.Patient, isPaired = false)
        }
        
        return mapOf("name" to name, "role" to roleName, "coupleId" to coupleId, "previousCoupleId" to previousCoupleId)
    }

    suspend fun createPairingCode(reconnect: Boolean = false): String {
        return runCatching { createPairingCodeWithFunction(reconnect) }
            .getOrElse { createPairingCodeOnClient() }
    }

    suspend fun joinPairingCode(rawCode: String): String {
        return runCatching { joinPairingCodeWithFunction(rawCode) }
            .getOrElse { joinPairingCodeOnClient(rawCode) }
    }

    private suspend fun createPairingCodeWithFunction(reconnect: Boolean): String {
        val result = functions.getHttpsCallable("createPairingCode").call(mapOf("reconnect" to reconnect)).await().data as? Map<*, *>
            ?: error("Pairing function returned an invalid response.")
        val code = result["code"] as? String ?: error("Pairing function did not return a code.")
        val coupleId = result["coupleId"] as? String ?: error("Pairing function did not return a couple id.")
        savePairing(coupleId, Role.Partner, isPaired = false)
        return code
    }

    private suspend fun joinPairingCodeWithFunction(rawCode: String): String {
        val code = rawCode.trim().uppercase()
        val result = functions.getHttpsCallable("joinPairingCode").call(mapOf("code" to code)).await().data as? Map<*, *>
            ?: error("Join function returned an invalid response.")
        val coupleId = result["coupleId"] as? String ?: error("Join function did not return a couple id.")
        savePairing(coupleId, Role.Patient, isPaired = true)
        registerDeviceToken()
        return coupleId
    }

    private suspend fun createPairingCodeOnClient(): String {
        val uid = requireUid()
        val current = currentCoupleId()
        val coupleId = if (current != null && !currentIsPaired()) current else "couple_${uid}_${UUID.randomUUID().toString().take(8)}"
        val code = generateCode()
        firestore.collection("couples")
            .document(coupleId)
            .set(
                mapOf(
                    "patientUid" to null,
                    "partnerUid" to uid,
                    "memberUids" to listOf(uid),
                    "mode" to "pairing_pending",
                    "createdAt" to System.currentTimeMillis(),
                    "updatedAt" to System.currentTimeMillis()
                )
            )
            .await()
        firestore.collection("pairing_codes")
            .document(code)
            .set(
                mapOf(
                    "code" to code,
                    "coupleId" to coupleId,
                    "partnerUid" to uid,
                    "claimedBy" to null,
                    "expiresAt" to System.currentTimeMillis() + 24 * 60 * 60 * 1000,
                    "createdAt" to System.currentTimeMillis()
                )
            )
            .await()
        savePairing(coupleId, Role.Partner, isPaired = false)
        return code
    }

    private suspend fun joinPairingCodeOnClient(rawCode: String): String {
        val code = rawCode.trim().uppercase()
        val uid = requireUid()
        val codeRef = firestore.collection("pairing_codes").document(code)
        val coupleId = firestore.runTransaction { transaction ->
            val codeSnapshot = transaction.get(codeRef)
            require(codeSnapshot.exists()) { "Pairing code not found." }
            val expiresAt = codeSnapshot.getLong("expiresAt") ?: 0L
            require(expiresAt > System.currentTimeMillis()) { "Pairing code expired." }
            val partnerUid = codeSnapshot.getString("partnerUid")
            require(partnerUid != uid) { "Use this code on the patient's device." }
            val claimedBy = codeSnapshot.getString("claimedBy")
            require(claimedBy == null || claimedBy == uid) { "Pairing code was already used." }
            val targetCoupleId = codeSnapshot.getString("coupleId") ?: error("Pairing code is missing a couple id.")
            val coupleRef = firestore.collection("couples").document(targetCoupleId)
            transaction.update(
                coupleRef,
                mapOf(
                    "patientUid" to uid,
                    "memberUids" to FieldValue.arrayUnion(uid),
                    "mode" to "paired",
                    "updatedAt" to System.currentTimeMillis()
                )
            )
            transaction.update(
                codeRef,
                mapOf(
                    "claimedBy" to uid,
                    "claimedAt" to System.currentTimeMillis()
                )
            )
            targetCoupleId
        }.await()
        savePairing(coupleId, Role.Patient, isPaired = true)
        registerDeviceToken()
        return coupleId
    }

    fun currentCoupleId(): String? {
        return prefs.getString("couple_id", null)?.takeUnless { it.startsWith("demo_") }
    }

    fun currentIsPaired(): Boolean = prefs.getBoolean("is_paired", false)

    fun currentRole(): Role {
        return runCatching { Role.valueOf(prefs.getString("role", Role.Patient.name) ?: Role.Patient.name) }
            .getOrDefault(Role.Patient)
    }

    fun saveRole(role: Role) {
        prefs.edit().putString("role", role.name).apply()
    }

    fun clearLocalPairing() {
        prefs.edit().remove("couple_id").remove("is_paired").remove("seeded").apply()
    }

    suspend fun refreshPairingStatus(): Boolean {
        val coupleId = currentCoupleId() ?: return false.also { savePairingStatus(false) }
        val snapshot = firestore.collection("couples").document(coupleId).get().await()
        val isPaired = snapshot.getString("mode") == "paired" &&
            snapshot.getString("patientUid") != null &&
            snapshot.getString("partnerUid") != null
        savePairingStatus(isPaired)
        return isPaired
    }

    fun listenToCoupleStatus(onChanged: (Boolean) -> Unit): ListenerRegistration? {
        val coupleId = currentCoupleId() ?: return null
        return firestore.collection("couples").document(coupleId)
            .addSnapshotListener { snapshot, _ ->
                val isPaired = snapshot?.getString("mode") == "paired" &&
                    snapshot.getString("patientUid") != null &&
                    snapshot.getString("partnerUid") != null
                savePairingStatus(isPaired)
                onChanged(isPaired)
            }
    }

    fun mirrorCoupleToRoom(dao: CareDao, scope: CoroutineScope): ListenerRegistration? {
        val coupleId = currentCoupleId() ?: return null
        val registrations = mutableListOf<ListenerRegistration>()
        registrations += firestore.collection("couples")
            .document(coupleId)
            .collection("daily_logs")
            .addSnapshotListener { snapshot, _ ->
                val documents = snapshot?.documents.orEmpty()
                scope.launch {
                    documents.forEach { document ->
                        dailyLogEntityFromFirestore(document.data.orEmpty())?.let { dao.upsertDailyLog(it) }
                    }
                    CareProgressWidgetProvider.updateAll(context)
                }
            }
        registrations += firestore.collection("couples")
            .document(coupleId)
            .collection("cycle_logs")
            .addSnapshotListener { snapshot, _ ->
                val documents = snapshot?.documents.orEmpty()
                scope.launch {
                    documents.forEach { document ->
                        cycleLogEntityFromFirestore(document.id, document.data.orEmpty())?.let { dao.upsertCycleLog(it) }
                    }
                    CareProgressWidgetProvider.updateAll(context)
                }
            }
        registrations += firestore.collection("couples")
            .document(coupleId)
            .collection("love_notes")
            .addSnapshotListener { snapshot, _ ->
                val documents = snapshot?.documents.orEmpty()
                scope.launch {
                    documents.forEach { document ->
                        dao.insertLoveNote(loveNoteEntityFromFirestore(document.id, document.data.orEmpty()))
                    }
                    CareProgressWidgetProvider.updateAll(context)
                }
            }
        registrations += firestore.collection("couples")
            .document(coupleId)
            .collection("medicine_schedules")
            .addSnapshotListener { snapshot, _ ->
                val changes = snapshot?.documentChanges.orEmpty()
                scope.launch {
                    changes.forEach { change ->
                        if (change.type == com.google.firebase.firestore.DocumentChange.Type.REMOVED) {
                            dao.deleteMedicineSchedule(change.document.id)
                            MedicineReminderScheduler.cancelMedicine(context, change.document.id)
                        } else {
                            dao.upsertMedicineSchedule(medicineScheduleEntityFromFirestore(change.document.id, change.document.data))
                        }
                    }
                    MedicineReminderScheduler.ensureScheduled(context)
                    CareProgressWidgetProvider.updateAll(context)
                }
            }
        return ListenerRegistration { registrations.forEach { it.remove() } }
    }

    suspend fun deleteAllSharedData() {
        functions.getHttpsCallable("deleteAllData").call().await()
        clearLocalPairing()
    }

    suspend fun unpairCouple() {
        functions.getHttpsCallable("unpairCouple").call().await()
        clearLocalPairing()
    }

    private suspend fun ensureCoupleId(): String {
        val existing = currentCoupleId()
        if (existing != null) return existing

        val uid = requireUid()
        val coupleId = "solo_$uid"
        firestore.collection("couples")
            .document(coupleId)
            .set(
                mapOf(
                    "patientUid" to uid,
                    "partnerUid" to null,
                    "memberUids" to listOf(uid),
                    "mode" to "solo",
                    "createdAt" to System.currentTimeMillis(),
                    "updatedAt" to System.currentTimeMillis()
                ),
                SetOptions.merge()
            )
            .await()
        savePairing(coupleId, currentRole(), isPaired = false)
        return coupleId
    }

    private suspend fun requireUid(): String {
        auth.currentUser?.uid?.let { return it }
        error("A signed-in Firebase user is required before syncing")
    }

    private fun savePairing(coupleId: String, role: Role, isPaired: Boolean) {
        prefs.edit()
            .putString("couple_id", coupleId)
            .putString("role", role.name)
            .putBoolean("is_paired", isPaired)
            .apply()
    }

    private fun savePairingStatus(isPaired: Boolean) {
        prefs.edit().putBoolean("is_paired", isPaired).apply()
    }

    private fun generateCode(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val random = SecureRandom()
        return buildString {
            repeat(6) { append(alphabet[random.nextInt(alphabet.length)]) }
        }
    }

    private fun DailyLog.toFirestoreMap(): Map<String, Any?> = mapOf(
        "date" to date.toString(),
        "morningMedicine" to morningMedicine,
        "balancedMeals" to balancedMeals,
        "movement" to movement,
        "eveningMedicine" to eveningMedicine,
        "completedMedicineIds" to completedMedicineIds.joinToString(","),
        "mood" to mood,
        "symptom" to symptom,
        "buzzCount" to buzzCount,
        "updatedAt" to updatedAt.toString()
    )

    private fun CycleLog.toFirestoreMap(): Map<String, Any?> = mapOf(
        "startDate" to startDate.toString(),
        "endDate" to endDate?.toString(),
        "flowIntensity" to flowIntensity,
        "cycleType" to cycleType,
        "physicalSymptoms" to physicalSymptoms,
        "moods" to moods,
        "painLevel" to painLevel,
        "discharge" to discharge,
        "medications" to medications,
        "basalTemp" to basalTemp,
        "notes" to notes
    )

    private fun LoveNote.toFirestoreMap(): Map<String, Any?> = mapOf(
        "message" to message,
        "fromRole" to fromRole.name,
        "createdAt" to createdAt.toString()
    )

    private fun MedicineSchedule.toFirestoreMap(): Map<String, Any?> = mapOf(
        "name" to name,
        "time" to time,
        "enabled" to enabled
    )
}

suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { continuation ->
    addOnSuccessListener { result -> continuation.resume(result) }
    addOnFailureListener { exception -> continuation.resumeWithException(exception) }
    addOnCanceledListener { continuation.cancel() }
}
