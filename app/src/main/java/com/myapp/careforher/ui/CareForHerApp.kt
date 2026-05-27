package com.myapp.careforher.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import com.myapp.careforher.domain.AdherenceMetric
import com.myapp.careforher.domain.AppTab
import com.myapp.careforher.domain.CyclePrediction
import com.myapp.careforher.domain.LoveNote
import com.myapp.careforher.domain.MedicineSchedule
import com.myapp.careforher.domain.Role
import com.myapp.careforher.domain.RoutineTask
import com.myapp.careforher.ui.theme.CareColor
import com.myapp.careforher.ui.viewmodel.AuthUiState
import com.myapp.careforher.ui.viewmodel.CareUiState
import com.myapp.careforher.ui.viewmodel.CareViewModel
import java.time.format.DateTimeFormatter

@Composable
fun CareForHerApp(viewModel: CareViewModel = viewModel()) {
    val authState by viewModel.authState.collectAsState()
    val uiState by viewModel.uiState.collectAsState()
    val selectedTab by viewModel.selectedTab.collectAsState()

    if (!authState.isSignedIn) {
        AuthScreen(
            authState = authState,
            onSignIn = viewModel::signIn,
            onCreateAccount = viewModel::createAccount
        )
    } else {
        CareForHerScreen(
            authState = authState,
            uiState = uiState,
            selectedTab = selectedTab,
            onTabSelected = viewModel::selectTab,
            onToggleTask = viewModel::toggleTask,
            onBuzz = viewModel::sendBuzz,
            onMoodSelected = viewModel::setMood,
            onSymptomSelected = viewModel::setSymptom,
            onSendLove = viewModel::sendLoveNote,
            onSaveCycleLog = viewModel::saveCycleLog,
            onSignOut = viewModel::signOut,
            onCreatePairingCode = { reconnect -> viewModel.createPairingCode(reconnect) },
            onJoinPairingCode = viewModel::joinPairingCode,
            onSaveMedicineSchedule = viewModel::saveMedicineSchedule,
            onDeleteMedicineSchedule = viewModel::deleteMedicineSchedule,
            onDetachCouple = viewModel::detachCouple,
            onDeleteAllSharedData = viewModel::deleteAllSharedData
        )
    }
}

@Composable
private fun CareForHerScreen(
    authState: AuthUiState,
    uiState: CareUiState,
    selectedTab: AppTab,
    onTabSelected: (AppTab) -> Unit,
    onToggleTask: (String) -> Unit,
    onBuzz: (String) -> Unit,
    onMoodSelected: (String) -> Unit,
    onSymptomSelected: (String) -> Unit,
    onSendLove: (String) -> Unit,
    onSaveCycleLog: (com.myapp.careforher.domain.CycleLog) -> Unit,
    onSignOut: () -> Unit,
    onCreatePairingCode: (Boolean) -> Unit,
    onJoinPairingCode: (String) -> Unit,
    onSaveMedicineSchedule: (String, String, String?) -> Unit,
    onDeleteMedicineSchedule: (String) -> Unit,
    onDetachCouple: () -> Unit,
    onDeleteAllSharedData: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFFFFF3ED), CareColor.Paper, Color(0xFFF2FBF7))
                )
            )
            .safeDrawingPadding()
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val contentWidth = if (maxWidth > 720.dp) 690.dp else Dp.Unspecified
            val layoutModifier = Modifier.fillMaxSize().then(if (contentWidth != Dp.Unspecified) Modifier.width(contentWidth).align(Alignment.TopCenter) else Modifier)
            
            if (!authState.isPaired) {
                LazyColumn(
                    modifier = layoutModifier,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 18.dp, vertical = 12.dp)
                ) {
                    item { AppHeader(role = uiState.role, authState = authState) }
                    item {
                        SetupScreen(
                            authState = authState,
                            role = uiState.role,
                            schedules = uiState.medicineSchedules,
                            onCreatePairingCode = onCreatePairingCode,
                            onJoinPairingCode = onJoinPairingCode,
                            onSaveMedicineSchedule = onSaveMedicineSchedule,
                            onDeleteMedicineSchedule = onDeleteMedicineSchedule
                        )
                    }
                    item {
                        Spacer(Modifier.height(14.dp))
                        SmallActionButton(label = "Sign out", filled = false, onClick = onSignOut)
                        Spacer(Modifier.height(14.dp))
                        PrivacyStrip()
                    }
                }
            } else {
                Column(modifier = layoutModifier) {
                    Box(modifier = Modifier.weight(1f)) {
                        val scrollState = rememberScrollState()
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .then(if (selectedTab != AppTab.Cycle) Modifier.verticalScroll(scrollState) else Modifier)
                                .padding(horizontal = 18.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                                when (selectedTab) {
                                    AppTab.Today -> {
                                        AppHeader(role = uiState.role, authState = authState)
                                        Spacer(Modifier.height(14.dp))
                                        DailyPulseCard(
                                            progress = uiState.progress,
                                            completed = uiState.completedCount,
                                            total = uiState.totalTaskCount,
                                            buzzes = uiState.buzzCount,
                                            role = uiState.role
                                        )
                                        Spacer(Modifier.height(14.dp))
                                        if (uiState.role == Role.Patient) {
                                            PatientToday(
                                                tasks = uiState.todayTasks,
                                                mood = uiState.mood,
                                                onToggle = onToggleTask,
                                                onMoodSelected = onMoodSelected
                                            )
                                        } else {
                                            PartnerToday(tasks = uiState.todayTasks, onBuzz = onBuzz)
                                        }
                                    }
                                    AppTab.Insights -> InsightsScreen(metrics = uiState.metrics)
                                    AppTab.Cycle -> BloomPeriodTracker(
                                        uiState = uiState,
                                        onSaveLog = onSaveCycleLog
                                    )
                                    AppTab.Love -> LoveScreen(notes = uiState.loveNotes, onSend = onSendLove)
                                    AppTab.Settings -> SettingsScreen(
                                        authState = authState,
                                        role = uiState.role,
                                        schedules = uiState.medicineSchedules,
                                        onSaveMedicineSchedule = onSaveMedicineSchedule,
                                        onDeleteMedicineSchedule = onDeleteMedicineSchedule,
                                        onDetachCouple = onDetachCouple,
                                        onSignOut = onSignOut,
                                        onDeleteAllSharedData = onDeleteAllSharedData
                                    )
                                }
                            }
                        }
                    }
                    Box(modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)) {
                        BottomNavigationBar(selected = selectedTab, onSelected = onTabSelected)
                    }
                }
            }
        }
    }
}

@Composable
private fun SetupScreen(
    authState: AuthUiState,
    role: Role,
    schedules: List<MedicineSchedule>,
    onCreatePairingCode: (Boolean) -> Unit,
    onJoinPairingCode: (String) -> Unit,
    onSaveMedicineSchedule: (String, String, String?) -> Unit,
    onDeleteMedicineSchedule: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SimpleGuideCard(role = role, paired = false)
        PairingCard(
            authState = authState,
            role = role,
            onCreatePairingCode = onCreatePairingCode,
            onJoinPairingCode = onJoinPairingCode
        )
        if (authState.coupleId == null) {
            if (role == Role.Partner) {
                CareCard(background = Color.White) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextLabel("Reminder setup", size = 18, weight = FontWeight.Black, color = CareColor.Ink)
                        TextLabel("Create a code first. Then you can add medicine reminders before the patient joins.", size = 14, color = CareColor.Muted, lineHeight = 20)
                    }
                }
            }
        } else {
            MedicineScheduleEditor(
                schedules = schedules,
                onSaveMedicineSchedule = onSaveMedicineSchedule,
                onDeleteMedicineSchedule = onDeleteMedicineSchedule
            )
        }
    }
}

@Composable
private fun PairingCard(
    authState: AuthUiState,
    role: Role,
    onCreatePairingCode: (Boolean) -> Unit,
    onJoinPairingCode: (String) -> Unit
) {
    var code by rememberSaveable { mutableStateOf("") }
    CareCard(background = Color(0xFFF4FBF8)) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    TextLabel("Connect Partner", size = 18, weight = FontWeight.Black, color = CareColor.Ink)
                    TextLabel(
                        if (role == Role.Partner) "Create a code and share it with the patient." else "Enter the code from your partner.",
                        size = 12,
                        color = CareColor.Muted,
                        maxLines = 2
                    )
                }
                MiniPill(role.label, CareColor.Lavender, CareColor.Blue)
            }
            if (authState.pairingCode != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.White)
                        .border(1.dp, CareColor.Border, RoundedCornerShape(8.dp))
                        .padding(14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    TextLabel("Share code: ${authState.pairingCode}", size = 23, weight = FontWeight.Black, color = CareColor.Coral, textAlign = TextAlign.Center)
                }
            }
            authState.message?.let {
                TextLabel(it, size = 13, color = CareColor.Muted, lineHeight = 18)
            }
            if (role == Role.Partner) {
                if (authState.hasPreviousCouple) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SmallActionButton(
                            label = if (authState.isLoading) "Working" else "Reconnect to previous space",
                            filled = true,
                            onClick = { onCreatePairingCode(true) }
                        )
                        SmallActionButton(
                            label = "Create new space instead",
                            filled = false,
                            onClick = { onCreatePairingCode(false) }
                        )
                    }
                } else {
                    SmallActionButton(
                        label = if (authState.isLoading) "Working" else if (authState.pairingCode == null) "Create code" else "Create new code",
                        filled = true,
                        onClick = { onCreatePairingCode(false) }
                    )
                }
            } else {
                CareTextField(value = code, onValueChange = { code = it.uppercase().take(6) }, label = "Enter code")
                SupportButton(text = "Join with code", onClick = { onJoinPairingCode(code) })
            }
        }
    }
}

@Composable
private fun SimpleGuideCard(role: Role, paired: Boolean) {
    val lines = if (!paired) {
        listOf(
            "1. Sign in on both phones.",
            "2. Partner taps Create code.",
            "3. Patient enters that code."
        )
    } else if (role == Role.Patient) {
        listOf(
            "1. Mark medicine, food, and movement.",
            "2. Log period start when it begins.",
            "3. Read support notes in Love."
        )
    } else {
        listOf(
            "1. Watch today's care gently.",
            "2. Buzz only for pending items.",
            "3. Send a short support note."
        )
    }
    CareCard(background = Color.White) {
        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            TextLabel(if (paired) "What to do now" else "First setup", size = 18, weight = FontWeight.Black, color = CareColor.Ink)
            lines.forEach { line -> TextLabel(line, size = 14, color = CareColor.Muted, lineHeight = 20) }
        }
    }
}

@Composable
private fun AuthScreen(
    authState: AuthUiState,
    onSignIn: (String, String) -> Unit,
    onCreateAccount: (String, String, String, String, Role) -> Unit
) {
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirm by rememberSaveable { mutableStateOf("") }
    var role by rememberSaveable { mutableStateOf(Role.Patient) }
    var creating by rememberSaveable { mutableStateOf(false) }
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFFFFF3ED), CareColor.Paper, Color(0xFFF2FBF7))))
            .safeDrawingPadding()
            .padding(18.dp)
    ) {
        val contentWidth = if (maxWidth > 520.dp) 460.dp else Dp.Unspecified
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .then(if (contentWidth != Dp.Unspecified) Modifier.width(contentWidth).align(Alignment.Center) else Modifier),
            verticalArrangement = Arrangement.Center,
            contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 18.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxWidth()) {
                    CareCard(background = Color.White.copy(alpha = .92f)) {
                        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            TextLabel("CARE FOR HER", color = CareColor.Coral, size = 12, weight = FontWeight.ExtraBold)
                            TextLabel(if (creating) "Create your account" else "Welcome back", size = 30, weight = FontWeight.Black, color = CareColor.Ink)
                            TextLabel(
                                if (creating) "Partner creates the code. Patient connects with it." else "Sign in to continue. If this email is new, create an account.",
                                size = 14,
                                color = CareColor.Muted,
                                lineHeight = 20
                            )
                        }
                    }
                    CareCard {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            if (creating) {
                                TextLabel("I am signing up as", size = 12, weight = FontWeight.Black, color = CareColor.Muted)
                                SegmentedControl(
                                    labels = Role.entries.map { it.label },
                                    selectedIndex = Role.entries.indexOf(role),
                                    onSelected = { role = Role.entries[it] }
                                )
                                CareTextField(value = name, onValueChange = { name = it }, label = "Name")
                            }
                            CareTextField(value = email, onValueChange = { email = it }, label = "Email", keyboardType = KeyboardType.Email)
                            CareTextField(value = password, onValueChange = { password = it }, label = "Password", password = true)
                            if (creating) {
                                CareTextField(value = confirm, onValueChange = { confirm = it }, label = "Confirm password", password = true)
                            }
                            if (authState.message != null) {
                                TextLabel(authState.message, size = 13, color = CareColor.Coral, lineHeight = 18)
                            }
                            SupportButton(
                                text = if (authState.isLoading) "Working..." else if (creating) "Create account" else "Sign in",
                                onClick = {
                                    if (creating) onCreateAccount(name, email, password, confirm, role) else onSignIn(email, password)
                                }
                            )
                            SmallActionButton(
                                label = if (creating) "I already have an account" else "Create new account",
                                filled = false,
                                onClick = { creating = !creating }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppHeader(role: Role, authState: AuthUiState) {
    val displayName = authState.name.ifBlank { authState.email.substringBefore("@").ifBlank { "Care user" } }
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                TextLabel("CARE FOR HER", color = CareColor.Coral, size = 12, weight = FontWeight.ExtraBold)
                TextLabel(displayName, size = 28, weight = FontWeight.Black, color = CareColor.Ink)
                TextLabel(authState.email, size = 12, weight = FontWeight.Bold, color = CareColor.Muted, maxLines = 1)
            }
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(CareColor.Coral, CareColor.Teal))),
                contentAlignment = Alignment.Center
            ) {
                TextLabel(profileInitials(displayName), color = Color.White, size = 13, weight = FontWeight.Black)
            }
        }
        MiniPill(role.label, CareColor.Lavender, CareColor.Blue)
    }
}

private fun profileInitials(name: String): String {
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    return parts.take(2).joinToString("") { it.first().uppercase() }.ifBlank { "U" }
}

@Composable
private fun DailyPulseCard(progress: Float, completed: Int, total: Int, buzzes: Int, role: Role) {
    CareCard(background = Color(0xFFFFF7F0)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            ProgressRing(progress = progress, modifier = Modifier.size(112.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TextLabel("Today", size = 22, weight = FontWeight.Black, color = CareColor.Ink)
                TextLabel(
                    if (role == Role.Patient) {
                        "$completed of $total done. Tap each item once you finish it."
                    } else {
                        "$completed of $total done. Pending items may need gentle support."
                    },
                    size = 14,
                    color = CareColor.Muted,
                    lineHeight = 19
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MiniPill("Meds ${if (progress >= .75f) "steady" else "watch"}", CareColor.Mint, CareColor.Teal)
                    MiniPill("$buzzes buzzes", CareColor.Lavender, CareColor.Blue)
                }
            }
        }
    }
}

@Composable
private fun BottomNavigationBar(selected: AppTab, onSelected: (AppTab) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .border(1.dp, CareColor.Border, RoundedCornerShape(16.dp))
            .padding(8.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        AppTab.entries.forEach { tab ->
            val active = tab == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (active) CareColor.Ink else Color.Transparent)
                    .clickable { onSelected(tab) }
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                TextLabel(tab.label, size = 12, weight = FontWeight.Black, color = if (active) Color.White else CareColor.Muted, maxLines = 1)
            }
        }
    }
}

@Composable
private fun PatientToday(
    tasks: List<RoutineTask>,
    mood: String,
    onToggle: (String) -> Unit,
    onMoodSelected: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionTitle("Today's Checklist", "Tap once when each item is done.")
        tasks.forEach { task ->
            TaskCard(task = task, actionLabel = if (task.complete) "Done" else "Mark", onClick = { onToggle(task.id) })
        }
        MoodCheckIn(mood = mood, onMoodSelected = onMoodSelected)
    }
}

@Composable
private fun PartnerToday(tasks: List<RoutineTask>, onBuzz: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionTitle("Partner View", "See what is done. Buzz only for pending items.")
        tasks.forEach { task ->
            TaskCard(
                task = task,
                actionLabel = if (task.complete) "Seen" else "Buzz",
                onClick = { if (!task.complete) onBuzz(task.title) }
            )
        }
        CareCard {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                StatusDot(CareColor.Coral)
                Column(modifier = Modifier.weight(1f)) {
                    TextLabel("Suggested support", size = 17, weight = FontWeight.Black, color = CareColor.Ink)
                    TextLabel("Ask what would make the next step easier: food, company, reminder, or rest.", size = 14, color = CareColor.Muted, lineHeight = 19)
                }
            }
        }
    }
}

@Composable
private fun InsightsScreen(metrics: List<AdherenceMetric>) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionTitle("Progress", "Simple weekly and monthly care trends.")
        CareCard {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                metrics.forEach { metric -> MetricRow(metric) }
            }
        }
        CareCard(background = Color(0xFFF4FBF8)) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                TextLabel("Monthly trend", size = 18, weight = FontWeight.Black, color = CareColor.Ink)
                TrendChart()
            }
        }
    }
}

@Composable
private fun CycleScreen(
    prediction: CyclePrediction,
    symptom: String,
    onSymptomSelected: (String) -> Unit,
    onLogCycleStart: () -> Unit
) {
    val formatter = DateTimeFormatter.ofPattern("MMM d")
    val windowText = if (prediction.windowStart != null && prediction.windowEnd != null) {
        "${prediction.windowStart.format(formatter)} - ${prediction.windowEnd.format(formatter)}"
    } else {
        "Add more cycles"
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionTitle("Period Tracker", "Track irregular cycles without assuming 28 days.")
        CareCard(background = Color(0xFFFFF5F3)) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Column {
                        TextLabel("Cycle day", size = 13, weight = FontWeight.Bold, color = CareColor.Muted)
                        TextLabel(prediction.cycleDay?.let { "Day $it" } ?: "Learning", size = 32, weight = FontWeight.Black, color = CareColor.Ink)
                    }
                    MiniPill(prediction.confidenceLabel, CareColor.Lavender, CareColor.Blue)
                }
                CycleTimeline()
                TextLabel("Next period window: $windowText. Variance: ${prediction.varianceDays} days.", size = 14, color = CareColor.Muted, lineHeight = 20)
                SmallActionButton(label = "Log period start", filled = true, onClick = onLogCycleStart)
            }
        }
        CareCard {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                TextLabel("Symptoms today", size = 18, weight = FontWeight.Black, color = CareColor.Ink)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Cramps", "Mood", "Fatigue").forEach { item ->
                        Chip(label = item, selected = symptom == item, onClick = { onSymptomSelected(item) })
                    }
                }
            }
        }
    }
}

@Composable
private fun LoveScreen(notes: List<LoveNote>, onSend: (String) -> Unit) {
    var customMessage by rememberSaveable { mutableStateOf("") }
    val suggestions = listOf(
        "I am with you today.",
        "Want a walk together?",
        "You are more than the tracker."
    )
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionTitle("Love Notes", "Send small support messages.")
        CareCard(background = Color(0xFFFFF3EF)) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                TextLabel("Send a supportive note", size = 18, weight = FontWeight.Black, color = CareColor.Ink)
                CareTextField(value = customMessage, onValueChange = { customMessage = it.take(160) }, label = "Custom message")
                SmallActionButton(
                    label = "Send custom note",
                    filled = true,
                    onClick = {
                        if (customMessage.isNotBlank()) {
                            onSend(customMessage.trim())
                            customMessage = ""
                        }
                    }
                )
                suggestions.forEach { note -> SupportButton(text = note, onClick = { onSend(note) }) }
            }
        }
        notes.forEach { note ->
            CareCard {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextLabel(note.message, size = 15, color = CareColor.Ink, lineHeight = 21)
                    TextLabel("From ${note.fromRole.label}", size = 12, weight = FontWeight.Bold, color = CareColor.Coral)
                }
            }
        }
    }
}

@Composable
private fun SettingsScreen(
    authState: AuthUiState,
    role: Role,
    schedules: List<MedicineSchedule>,
    onSaveMedicineSchedule: (String, String, String?) -> Unit,
    onDeleteMedicineSchedule: (String) -> Unit,
    onDetachCouple: () -> Unit,
    onSignOut: () -> Unit,
    onDeleteAllSharedData: () -> Unit
) {
    var showDeleteDialog by remember { mutableStateOf(false) }

    if (showDeleteDialog) {
        Dialog(onDismissRequest = { showDeleteDialog = false }) {
            CareCard(background = Color.White) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    TextLabel("Delete all shared data?", size = 20, weight = FontWeight.Black, color = CareColor.Coral)
                    TextLabel("This will permanently delete all logs, cycle history, notes, and schedules for both you and your partner. It will also unpair your devices. This action cannot be undone.", size = 15, color = CareColor.Ink, lineHeight = 22)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                    ) {
                        SmallActionButton(label = "Cancel", filled = false, onClick = { showDeleteDialog = false })
                        SmallActionButton(label = "Delete", filled = true, onClick = {
                            showDeleteDialog = false
                            onDeleteAllSharedData()
                        })
                    }
                }
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionTitle("Settings", "The important setup details in one place.")
        CareCard {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                InfoRow("Signed in", authState.email.ifBlank { "Unknown" })
                InfoRow("Role", role.label)
                InfoRow("Couple space", authState.coupleId ?: "Not connected")
                InfoRow("Medicine reminders", "${schedules.count { it.enabled }} scheduled")
                InfoRow("Privacy", "Only paired accounts can read shared care data")
                if (authState.isPaired) {
                    SmallActionButton(label = "Detach partner", filled = false, onClick = onDetachCouple)
                }
            }
        }
        MedicineScheduleEditor(
            schedules = schedules,
            onSaveMedicineSchedule = onSaveMedicineSchedule,
            onDeleteMedicineSchedule = onDeleteMedicineSchedule
        )
        CareCard(background = Color(0xFFFFF7F0)) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TextLabel("Before release", size = 17, weight = FontWeight.Black, color = CareColor.Ink)
                TextLabel("Add a privacy policy, consent screen, app icon, and doctor-reviewed medical copy before publishing.", size = 14, color = CareColor.Muted, lineHeight = 20)
            }
        }
        if (role == Role.Partner && authState.isPaired) {
            SmallActionButton(label = "Delete all shared data", filled = false, onClick = { showDeleteDialog = true })
        }
        SmallActionButton(label = "Sign out", filled = false, onClick = onSignOut)
        PrivacyStrip()
    }
}

@Composable
private fun MedicineScheduleEditor(
    schedules: List<MedicineSchedule>,
    onSaveMedicineSchedule: (String, String, String?) -> Unit,
    onDeleteMedicineSchedule: (String) -> Unit
) {
    var medicineName by rememberSaveable { mutableStateOf("") }
    var medicineTime by rememberSaveable { mutableStateOf("08:00") }
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    CareCard(background = Color(0xFFF4FBF8)) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            TextLabel("Medicine reminders", size = 18, weight = FontWeight.Black, color = CareColor.Ink)
            TextLabel("Patient receives an Android notification 5 minutes before each time.", size = 13, color = CareColor.Muted, lineHeight = 18)
            CareTextField(value = medicineName, onValueChange = { medicineName = it }, label = "Medicine name")
            CareTextField(value = medicineTime, onValueChange = { medicineTime = it.take(5) }, label = "Time (HH:mm)", keyboardType = KeyboardType.Number)
            SmallActionButton(
                label = if (editingId == null) "Add reminder" else "Save reminder",
                filled = true,
                onClick = {
                    onSaveMedicineSchedule(medicineName, medicineTime, editingId)
                    medicineName = ""
                    medicineTime = "08:00"
                    editingId = null
                }
            )
            schedules.forEach { schedule ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        TextLabel(schedule.name, size = 15, weight = FontWeight.Black, color = CareColor.Ink)
                        TextLabel(schedule.time, size = 12, weight = FontWeight.Bold, color = CareColor.Teal)
                    }
                    SmallActionButton(
                        label = "Edit",
                        filled = false,
                        onClick = {
                            editingId = schedule.id
                            medicineName = schedule.name
                            medicineTime = schedule.time
                        }
                    )
                    SmallActionButton(label = "Delete", filled = false, onClick = { onDeleteMedicineSchedule(schedule.id) })
                }
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        TextLabel(label, size = 14, weight = FontWeight.Bold, color = CareColor.Ink, maxLines = 1)
        TextLabel(
            value,
            size = 13,
            color = CareColor.Muted,
            maxLines = 1,
            textAlign = TextAlign.End,
            modifier = Modifier
                .weight(1f)
                .padding(start = 12.dp)
        )
    }
}

@Composable
private fun TaskCard(task: RoutineTask, actionLabel: String, onClick: () -> Unit) {
    CareCard {
        Row(
            modifier = Modifier.fillMaxWidth().clickable { onClick() },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(if (task.complete) task.accent else Color.Transparent)
                    .border(2.dp, if (task.complete) task.accent else CareColor.Border, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (task.complete) {
                    TextLabel("✓", size = 14, weight = FontWeight.Black, color = Color.White)
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextLabel(task.title, size = 17, weight = FontWeight.Black, color = if (task.complete) CareColor.Muted else CareColor.Ink, maxLines = 1)
                    if (task.complete) {
                        StatusDot(CareColor.Teal)
                    } else if (actionLabel == "Buzz") {
                        StatusDot(CareColor.Amber)
                    }
                }
                TextLabel(task.detail, size = 13, color = CareColor.Muted, maxLines = 2, lineHeight = 18)
                TextLabel(task.time, size = 12, weight = FontWeight.Bold, color = task.accent)
            }
            if (actionLabel == "Buzz" && !task.complete) {
                SmallActionButton(label = "Buzz", filled = true, onClick = onClick)
            }
        }
    }
}

@Composable
private fun MoodCheckIn(mood: String, onMoodSelected: (String) -> Unit) {
    CareCard(background = Color(0xFFF4FBF8)) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            TextLabel("Mood check-in", size = 18, weight = FontWeight.Black, color = CareColor.Ink)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Tender", "Steady", "Low").forEach { item ->
                    Chip(label = item, selected = mood == item, onClick = { onMoodSelected(item) })
                }
            }
        }
    }
}

@Composable
private fun MetricRow(metric: AdherenceMetric) {
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TextLabel(metric.label, size = 14, weight = FontWeight.Bold, color = CareColor.Ink)
            TextLabel(metric.value, size = 14, weight = FontWeight.Black, color = metric.accent)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(9.dp)
                .clip(RoundedCornerShape(99.dp))
                .background(metric.accent.copy(alpha = .14f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(metric.progress.coerceIn(0f, 1f))
                    .height(9.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(metric.accent)
            )
        }
    }
}

@Composable
private fun TrendChart() {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(122.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Color.White)
            .padding(12.dp)
    ) {
        val points = listOf(.42f, .58f, .54f, .70f, .66f, .81f, .78f)
        val step = size.width / points.lastIndex.coerceAtLeast(1)
        val path = Path()
        points.forEachIndexed { index, value ->
            val x = index * step
            val y = size.height - (value * size.height)
            if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawLine(Color(0xFFE9DDD6), Offset(0f, size.height * .72f), Offset(size.width, size.height * .72f), strokeWidth = 2f)
        drawPath(path, CareColor.Teal, style = Stroke(width = 7f, cap = StrokeCap.Round))
        points.forEachIndexed { index, value ->
            drawCircle(CareColor.Coral, radius = 8f, center = Offset(index * step, size.height - value * size.height))
        }
    }
}

@Composable
private fun CycleTimeline() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(180.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(160.dp)) {
            val stroke = Stroke(width = 24f, cap = StrokeCap.Round)
            
            // Draw background track
            drawArc(CareColor.Border.copy(alpha = 0.5f), -90f, 360f, useCenter = false, style = stroke)
            
            // Period (Days 1-5, approx 1/6th)
            drawArc(CareColor.Coral, -90f, 60f, useCenter = false, style = stroke)
            
            // Follicular (approx 1/3rd)
            drawArc(CareColor.Teal, -30f, 100f, useCenter = false, style = stroke)
            
            // Ovulation/Watch (approx 1/12th)
            drawArc(CareColor.Amber, 70f, 30f, useCenter = false, style = stroke)
            
            // Luteal/Late (remaining)
            drawArc(CareColor.Blue, 100f, 170f, useCenter = false, style = stroke)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            TextLabel("Phase", size = 13, weight = FontWeight.Bold, color = CareColor.Muted)
            TextLabel("Follicular", size = 18, weight = FontWeight.Black, color = CareColor.Teal)
        }
    }
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            StatusDot(CareColor.Coral)
            TextLabel("Bleed", size = 12, weight = FontWeight.Bold)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            StatusDot(CareColor.Teal)
            TextLabel("Follicular", size = 12, weight = FontWeight.Bold)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            StatusDot(CareColor.Amber)
            TextLabel("Watch", size = 12, weight = FontWeight.Bold)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            StatusDot(CareColor.Blue)
            TextLabel("Luteal", size = 12, weight = FontWeight.Bold)
        }
    }
}

@Composable
private fun ProgressRing(progress: Float, modifier: Modifier = Modifier) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawArc(CareColor.Border, -90f, 360f, useCenter = false, style = Stroke(16f, cap = StrokeCap.Round))
            drawArc(CareColor.Coral, -90f, 360f * progress.coerceIn(0f, 1f), useCenter = false, style = Stroke(16f, cap = StrokeCap.Round))
        }
        TextLabel("${(progress * 100).toInt()}%", size = 24, weight = FontWeight.Black, color = CareColor.Ink)
    }
}

@Composable
private fun SegmentedControl(labels: List<String>, selectedIndex: Int, onSelected: (Int) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(Color.White)
            .border(1.dp, CareColor.Border, RoundedCornerShape(8.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        labels.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (selected) CareColor.Coral else Color.Transparent)
                    .clickable { onSelected(index) }
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                TextLabel(label, size = 14, weight = FontWeight.Black, color = if (selected) Color.White else CareColor.Muted)
            }
        }
    }
}

@Composable
private fun CareCard(
    modifier: Modifier = Modifier,
    background: Color = CareColor.Surface,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(background)
            .border(1.dp, CareColor.Border.copy(alpha = .78f), RoundedCornerShape(8.dp))
            .padding(16.dp)
    ) {
        content()
    }
}

@Composable
private fun SectionTitle(title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        TextLabel(title, size = 20, weight = FontWeight.Black, color = CareColor.Ink)
        TextLabel(subtitle, size = 13, color = CareColor.Muted, lineHeight = 18)
    }
}

@Composable
private fun Chip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) CareColor.Ink else Color.White)
            .border(1.dp, if (selected) CareColor.Ink else CareColor.Border, RoundedCornerShape(8.dp))
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        TextLabel(label, size = 13, weight = FontWeight.Bold, color = if (selected) Color.White else CareColor.Muted)
    }
}

@Composable
private fun MiniPill(label: String, background: Color, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(99.dp))
            .background(background)
            .padding(horizontal = 10.dp, vertical = 7.dp)
    ) {
        TextLabel(label, size = 12, weight = FontWeight.Black, color = color, maxLines = 1)
    }
}

@Composable
private fun SmallActionButton(label: String, filled: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (filled) CareColor.Ink else Color.Transparent)
            .border(1.dp, if (filled) CareColor.Ink else CareColor.Border, RoundedCornerShape(8.dp))
            .clickable { onClick() }
            .padding(horizontal = 13.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        TextLabel(label, size = 12, weight = FontWeight.Black, color = if (filled) Color.White else CareColor.Muted)
    }
}

@Composable
private fun SupportButton(text: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(Color.White)
            .border(1.dp, CareColor.Border, RoundedCornerShape(8.dp))
            .clickable { onClick() }
            .padding(14.dp)
    ) {
        TextLabel(text, size = 15, weight = FontWeight.Bold, color = CareColor.Ink)
    }
}

@Composable
private fun CareTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    keyboardType: KeyboardType = KeyboardType.Text,
    password: Boolean = false
) {
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        TextLabel(label, size = 12, weight = FontWeight.Black, color = CareColor.Muted)
        androidx.compose.foundation.text.BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = TextStyle(color = CareColor.Ink, fontSize = 16.sp, fontWeight = FontWeight.Bold),
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = keyboardType),
            visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(Color.White)
                .border(1.dp, CareColor.Border, RoundedCornerShape(8.dp))
                .padding(horizontal = 14.dp, vertical = 13.dp)
        )
    }
}

@Composable
private fun StatusDot(color: Color) {
    Box(
        modifier = Modifier
            .size(10.dp)
            .clip(CircleShape)
            .background(color)
    )
}

@Composable
private fun PrivacyStrip() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(CareColor.Ink)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        StatusDot(CareColor.Mint)
        Spacer(Modifier.width(10.dp))
        TextLabel("Designed for encrypted dyadic care, explicit consent, and role-scoped sharing.", size = 13, color = Color.White.copy(alpha = .86f), lineHeight = 18)
    }
}

@Composable
fun TextLabel(
    text: String,
    modifier: Modifier = Modifier,
    size: Int = 14,
    color: Color = CareColor.Ink,
    weight: FontWeight = FontWeight.Normal,
    maxLines: Int = Int.MAX_VALUE,
    lineHeight: Int = size + 4,
    textAlign: TextAlign = TextAlign.Start
) {
    androidx.compose.foundation.text.BasicText(
        text = text,
        modifier = modifier,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        style = TextStyle(
            color = color,
            fontSize = size.sp,
            fontWeight = weight,
            lineHeight = lineHeight.sp,
            textAlign = textAlign
        )
    )
}

@Preview(showBackground = true)
@Composable
private fun CareForHerPreview() {
    CareForHerScreen(
        authState = AuthUiState(isSignedIn = true, email = "demo@example.com", coupleId = "couple_demo"),
        uiState = CareUiState(),
        selectedTab = AppTab.Today,
        onTabSelected = {},
        onToggleTask = {},
        onBuzz = {},
        onMoodSelected = {},
        onSymptomSelected = {},
        onSendLove = {},
        onSaveCycleLog = {},
        onSignOut = {},
        onCreatePairingCode = {},
        onJoinPairingCode = {},
        onSaveMedicineSchedule = { _, _, _ -> },
        onDeleteMedicineSchedule = {},
        onDetachCouple = {},
        onDeleteAllSharedData = {}
    )
}
