package com.myapp.careforher.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.myapp.careforher.data.local.CareDatabase
import com.myapp.careforher.data.repository.CareRepository
import com.myapp.careforher.data.repository.OfflineCareRepository
import com.myapp.careforher.domain.AdherenceCalculator
import com.myapp.careforher.domain.AdherenceMetric
import com.myapp.careforher.domain.AppTab
import com.myapp.careforher.domain.CyclePredictor
import com.myapp.careforher.domain.DailyLog
import com.myapp.careforher.domain.MedicineSchedule
import com.myapp.careforher.domain.Role
import com.myapp.careforher.domain.RoutineTask
import com.myapp.careforher.notifications.MedicineReminderScheduler
import com.myapp.careforher.sync.FirebaseSyncGateway
import com.myapp.careforher.sync.await
import com.myapp.careforher.ui.theme.CareColor
import com.google.firebase.firestore.ListenerRegistration
import com.myapp.careforher.widget.CareProgressWidgetProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

class CareViewModel(application: Application) : AndroidViewModel(application) {
    private val today = LocalDate.now()
    private val auth = FirebaseAuth.getInstance()
    private val dao = CareDatabase.get(application).careDao()
    private val syncGateway = FirebaseSyncGateway(application)
    private val repository: CareRepository = OfflineCareRepository(
        dao = dao,
        syncGateway = syncGateway
    )
    private var mirrorRegistration: ListenerRegistration? = null
    private var pairingRegistration: ListenerRegistration? = null
    private val role = MutableStateFlow(syncGateway.currentRole())
    val authState = MutableStateFlow(
        AuthUiState(
            isSignedIn = auth.currentUser != null,
            email = auth.currentUser?.email.orEmpty(),
            name = syncGateway.currentName(),
            coupleId = syncGateway.currentCoupleId(),
            isPaired = syncGateway.currentIsPaired(),
            role = syncGateway.currentRole()
        )
    )
    val selectedTab = MutableStateFlow(AppTab.Today)

    private val careData = combine(
        repository.observeToday(today),
        repository.observeRecentLogs(30),
        repository.observeCycleLogs(),
        repository.observeLoveNotes(),
        repository.observeMedicineSchedules()
    ) { todayLog, recentLogs, cycleLogs, notes, schedules ->
        CareData(todayLog, recentLogs, cycleLogs, notes, schedules)
    }

    val uiState = combine(role, careData) { selectedRole, data ->
        val todayLog = data.todayLog
        val recentLogs = data.recentLogs
        val cycleLogs = data.cycleLogs
        val notes = data.notes
        val schedules = data.schedules
        val enabledSchedules = schedules.filter { it.enabled }
        CareUiState(
            role = selectedRole,
            todayTasks = todayLog.toTasks(enabledSchedules),
            completedCount = todayLog.completedMedicineIds.size + listOf(todayLog.balancedMeals, todayLog.movement).count { it },
            totalTaskCount = enabledSchedules.size + 2,
            progress = calculateProgress(todayLog, enabledSchedules),
            mood = todayLog.mood,
            symptom = todayLog.symptom,
            buzzCount = todayLog.buzzCount,
            metrics = buildMetrics(todayLog, recentLogs),
            cyclePrediction = CyclePredictor.predict(cycleLogs, today),
            loveNotes = notes,
            medicineSchedules = schedules
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CareUiState())

    private data class CareData(
        val todayLog: DailyLog,
        val recentLogs: List<DailyLog>,
        val cycleLogs: List<com.myapp.careforher.domain.CycleLog>,
        val notes: List<com.myapp.careforher.domain.LoveNote>,
        val schedules: List<MedicineSchedule>
    )

    init {
        auth.addAuthStateListener { firebaseAuth ->
            val user = firebaseAuth.currentUser
            authState.value = authState.value.copy(
                isSignedIn = user != null,
                email = user?.email.orEmpty(),
                name = syncGateway.currentName(),
                isLoading = false,
                message = null,
                coupleId = syncGateway.currentCoupleId(),
                isPaired = syncGateway.currentIsPaired(),
                role = syncGateway.currentRole()
            )
            if (user != null) {
                viewModelScope.launch {
                    restoreUserProfile()
                    val paired = runCatching { syncGateway.refreshPairingStatus() }
                        .getOrDefault(syncGateway.currentIsPaired())
                    authState.value = authState.value.copy(
                        coupleId = syncGateway.currentCoupleId(),
                        isPaired = paired,
                        role = syncGateway.currentRole()
                    )
                    runCatching { syncGateway.registerDeviceToken() }
                    startRemoteMirror()
                    if (!paired) {
                        startPairingStatusListener()
                    }
                    CareProgressWidgetProvider.updateAll(getApplication())
                }
            } else {
                pairingRegistration?.remove()
                pairingRegistration = null
            }
        }
        viewModelScope.launch {
            MedicineReminderScheduler.ensureScheduled(getApplication())
            com.myapp.careforher.notifications.CycleReminderScheduler.ensureScheduled(getApplication())
        }
    }

    fun signIn(email: String, password: String) {
        authenticate(email, password, createAccount = false)
    }

    fun createAccount(name: String, email: String, password: String, confirmPassword: String, selectedRole: Role) {
        if (name.isBlank()) {
            authState.value = authState.value.copy(message = "Enter your name.")
            return
        }
        if (password != confirmPassword) {
            authState.value = authState.value.copy(message = "Passwords do not match.")
            return
        }
        authenticate(email, password, createAccount = true, selectedRole = selectedRole, name = name.trim())
    }

    fun signOut() {
        mirrorRegistration?.remove()
        mirrorRegistration = null
        pairingRegistration?.remove()
        pairingRegistration = null
        viewModelScope.launch { dao.clearAll() }
        auth.signOut()
    }

    fun selectTab(tab: AppTab) {
        selectedTab.value = tab
    }

    fun toggleTask(taskId: String) {
        viewModelScope.launch {
            repository.toggleTask(today, taskId)
            CareProgressWidgetProvider.updateAll(getApplication())
        }
    }

    fun setMood(mood: String) {
        viewModelScope.launch {
            repository.setMood(today, mood)
            CareProgressWidgetProvider.updateAll(getApplication())
        }
    }

    fun setSymptom(symptom: String) {
        viewModelScope.launch {
            repository.setSymptom(today, symptom)
            CareProgressWidgetProvider.updateAll(getApplication())
        }
    }

    fun sendBuzz(taskId: String) {
        viewModelScope.launch {
            repository.sendBuzz(today, taskId)
            CareProgressWidgetProvider.updateAll(getApplication())
        }
    }

    fun sendLoveNote(message: String) {
        viewModelScope.launch { repository.sendLoveNote(message, role.value) }
    }

    fun saveCycleLog(log: com.myapp.careforher.domain.CycleLog) {
        viewModelScope.launch {
            repository.saveCycleLog(log)
            CareProgressWidgetProvider.updateAll(getApplication())
        }
    }

    fun saveMedicineSchedule(name: String, time: String, id: String? = null) {
        if (name.isBlank() || !Regex("^\\d{2}:\\d{2}$").matches(time)) {
            authState.value = authState.value.copy(message = "Use a medicine name and time like 08:00.")
            return
        }
        viewModelScope.launch {
            repository.saveMedicineSchedule(
                MedicineSchedule(
                    id = id ?: "med_${System.currentTimeMillis()}",
                    name = name.trim(),
                    time = time,
                    enabled = true
                )
            )
            MedicineReminderScheduler.ensureScheduled(getApplication())
            CareProgressWidgetProvider.updateAll(getApplication())
        }
    }

    fun deleteMedicineSchedule(scheduleId: String) {
        viewModelScope.launch {
            MedicineReminderScheduler.cancelMedicine(getApplication(), scheduleId)
            repository.deleteMedicineSchedule(scheduleId)
            MedicineReminderScheduler.ensureScheduled(getApplication())
            CareProgressWidgetProvider.updateAll(getApplication())
        }
    }

    fun detachCouple() {
        viewModelScope.launch {
            authState.value = authState.value.copy(isLoading = true, message = "Disconnecting...")
            runCatching { syncGateway.unpairCouple() }
            role.value = authState.value.role ?: Role.Patient
            authState.value = authState.value.copy(coupleId = null, isPaired = false, pairingCode = null, hasPreviousCouple = true, message = "Disconnected from partner.", isLoading = false)
            mirrorRegistration?.remove()
            mirrorRegistration = null
            pairingRegistration?.remove()
            pairingRegistration = null
            dao.clearAll()
            CareProgressWidgetProvider.updateAll(getApplication())
        }
    }

    fun deleteAllSharedData() {
        viewModelScope.launch {
            authState.value = authState.value.copy(isLoading = true, message = "Deleting data...")
            runCatching { syncGateway.deleteAllSharedData() }
                .onSuccess {
                    detachCouple()
                    authState.value = authState.value.copy(isLoading = false, message = "All shared data deleted.")
                }
                .onFailure {
                    authState.value = authState.value.copy(isLoading = false, message = "Failed to delete data.")
                }
        }
    }

    fun createPairingCode(reconnect: Boolean = false) {
        viewModelScope.launch {
            authState.value = authState.value.copy(isLoading = true, message = "Generating code...")
            runCatching { syncGateway.createPairingCode(reconnect) }
                .onSuccess { code ->
                    role.value = Role.Partner
                    authState.value = authState.value.copy(
                        isLoading = false,
                        pairingCode = code,
                        coupleId = syncGateway.currentCoupleId(),
                        isPaired = false,
                        role = Role.Partner,
                        message = "Share this code with the patient."
                    )
                    startPairingStatusListener()
                }
                .onFailure { error ->
                    authState.value = authState.value.copy(
                        isLoading = false,
                        message = error.localizedMessage ?: "Could not create pairing code."
                    )
                }
        }
    }

    fun joinPairingCode(code: String) {
        viewModelScope.launch {
            authState.value = authState.value.copy(isLoading = true, message = null)
            runCatching { syncGateway.joinPairingCode(code) }
                .onSuccess { coupleId ->
                    role.value = Role.Patient
                    authState.value = authState.value.copy(
                        isLoading = false,
                        pairingCode = null,
                        coupleId = coupleId,
                        isPaired = true,
                        role = Role.Patient,
                        message = "Connected to your partner."
                    )
                    startRemoteMirror()
                }
                .onFailure { error ->
                    authState.value = authState.value.copy(
                        isLoading = false,
                        message = error.localizedMessage ?: "Could not join with that code."
                    )
                }
        }
    }

    private fun authenticate(email: String, password: String, createAccount: Boolean, selectedRole: Role? = null, name: String = "") {
        if (email.isBlank() || password.length < 6) {
            authState.value = authState.value.copy(message = "Use a valid email and a password with at least 6 characters.")
            return
        }
        viewModelScope.launch {
            authState.value = authState.value.copy(isLoading = true, message = null)
            runCatching {
                if (createAccount) {
                    auth.createUserWithEmailAndPassword(email.trim(), password).await()
                    selectedRole?.let {
                        syncGateway.saveUserProfile(name, it)
                        role.value = it
                        authState.value = authState.value.copy(role = it, name = name)
                    }
                } else {
                    auth.signInWithEmailAndPassword(email.trim(), password).await()
                    restoreUserProfile()
                }
                Unit
            }.onFailure { error ->
                val message = when {
                    !createAccount && error is FirebaseAuthInvalidUserException -> "No account found for this email. Create an account first."
                    else -> error.localizedMessage ?: "Authentication failed."
                }
                authState.value = authState.value.copy(
                    isLoading = false,
                    message = message
                )
            }
        }
    }

    private suspend fun seedIfNeeded() {
        val prefs = getApplication<Application>().getSharedPreferences("care_for_her", Application.MODE_PRIVATE)
        if (prefs.getBoolean("seeded", false)) return
        prefs.edit().putBoolean("seeded", true).apply()
    }

    private fun startRemoteMirror() {
        mirrorRegistration?.remove()
        mirrorRegistration = syncGateway.mirrorCoupleToRoom(dao, viewModelScope)
        startPairingStatusListener()
        role.value = syncGateway.currentRole()
    }

    private suspend fun restoreUserProfile() {
        runCatching {
            val data = syncGateway.restoreProfileData()
            data["name"]?.let { authState.value = authState.value.copy(name = it) }
            data["role"]?.let { Role.valueOf(it) }?.let {
                role.value = it
                authState.value = authState.value.copy(role = it)
            }
        }
    }

    private fun startPairingStatusListener() {
        pairingRegistration?.remove()
        pairingRegistration = syncGateway.listenToCoupleStatus { paired ->
            authState.value = authState.value.copy(
                coupleId = syncGateway.currentCoupleId(),
                isPaired = paired,
                pairingCode = if (paired) null else authState.value.pairingCode,
                message = if (paired) "Connected to your partner." else authState.value.message
            )
            if (paired && mirrorRegistration == null) {
                mirrorRegistration = syncGateway.mirrorCoupleToRoom(dao, viewModelScope)
                role.value = syncGateway.currentRole()
                viewModelScope.launch {
                    seedIfNeeded()
                    runCatching { syncGateway.registerDeviceToken() }
                }
            } else if (!paired && mirrorRegistration != null) {
                mirrorRegistration?.remove()
                mirrorRegistration = null
                viewModelScope.launch { dao.clearAll() }
            }
            CareProgressWidgetProvider.updateAll(getApplication())
        }
    }

    private fun DailyLog.toTasks(schedules: List<MedicineSchedule>): List<RoutineTask> {
        val medicineTasks = schedules.map {
            RoutineTask(
                id = "med:${it.id}",
                title = it.name,
                detail = "Scheduled medicine",
                time = it.time,
                complete = it.id in completedMedicineIds,
                accent = CareColor.Teal
            )
        }
        return medicineTasks + listOf(
            RoutineTask("diet", "Balanced meals", "Low-glycemic choices logged", "All day", balancedMeals, CareColor.Coral),
            RoutineTask("movement", "Movement goal", "30 minute walk or strength set", "6:30 PM", movement, CareColor.Blue)
        )
    }

    private fun calculateProgress(log: DailyLog, schedules: List<MedicineSchedule>): Float {
        val total = schedules.size + 2
        val complete = log.completedMedicineIds.count { id -> schedules.any { it.id == id } } +
            listOf(log.balancedMeals, log.movement).count { it }
        return if (total == 0) 0f else complete / total.toFloat()
    }

    private fun buildMetrics(todayLog: DailyLog, logs: List<DailyLog>): List<AdherenceMetric> {
        val recent = if (logs.isEmpty()) listOf(todayLog) else logs
        return listOf(
            AdherenceMetric("Daily adherence", "${(AdherenceCalculator.dailyProgress(todayLog) * 100).toInt()}%", AdherenceCalculator.dailyProgress(todayLog), CareColor.Teal),
            AdherenceMetric("Weekly medication", "${(AdherenceCalculator.medicationProgress(recent.take(7)) * 100).toInt()}%", AdherenceCalculator.medicationProgress(recent.take(7)), CareColor.Coral),
            AdherenceMetric("Movement consistency", "${(AdherenceCalculator.movementProgress(recent) * 100).toInt()}%", AdherenceCalculator.movementProgress(recent), CareColor.Blue),
            AdherenceMetric("Low-glycemic meals", "${(AdherenceCalculator.dietProgress(recent) * 100).toInt()}%", AdherenceCalculator.dietProgress(recent), CareColor.Amber)
        )
    }
}
