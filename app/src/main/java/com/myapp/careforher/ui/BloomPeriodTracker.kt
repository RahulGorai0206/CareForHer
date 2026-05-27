package com.myapp.careforher.ui

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.myapp.careforher.domain.CycleLog
import com.myapp.careforher.domain.CyclePrediction
import com.myapp.careforher.ui.theme.CareColor
import com.myapp.careforher.ui.viewmodel.CareUiState

enum class BloomScreen {
    HOME,
    LOG_DATES,
    SYMPTOMS,
    HISTORY
}

@Composable
fun BloomPeriodTracker(
    uiState: CareUiState,
    onSaveLog: (CycleLog) -> Unit
) {
    var currentScreen by remember { mutableStateOf(BloomScreen.HOME) }
    var draftLog by remember { mutableStateOf<CycleLog?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CareColor.BloomBackground)
    ) {
        Crossfade(targetState = currentScreen, label = "bloom_nav") { screen ->
            when (screen) {
                BloomScreen.HOME -> BloomHomeScreen(
                    uiState = uiState,
                    onNavigateToLogDates = { currentScreen = BloomScreen.LOG_DATES },
                    onNavigateToHistory = { currentScreen = BloomScreen.HISTORY }
                )
                BloomScreen.LOG_DATES -> BloomLogDatesScreen(
                    uiState = uiState,
                    initialLog = draftLog,
                    onNext = { log ->
                        draftLog = log
                        currentScreen = BloomScreen.SYMPTOMS
                    },
                    onCancel = { currentScreen = BloomScreen.HOME }
                )
                BloomScreen.SYMPTOMS -> BloomSymptomsScreen(
                    draftLog = draftLog!!,
                    onSave = { finalizedLog ->
                        onSaveLog(finalizedLog)
                        currentScreen = BloomScreen.HOME
                    },
                    onBack = { currentScreen = BloomScreen.LOG_DATES }
                )
                BloomScreen.HISTORY -> BloomHistoryScreen(
                    uiState = uiState,
                    onBack = { currentScreen = BloomScreen.HOME }
                )
            }
        }
    }
}

@Composable
fun BloomHomeScreen(
    uiState: CareUiState,
    onNavigateToLogDates: () -> Unit,
    onNavigateToHistory: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        // Header
        Column {
            TextLabel("Good morning", size = 14, color = CareColor.BloomDarkPink)
            TextLabel("Bloom 🌸", size = 28, color = CareColor.BloomText, weight = FontWeight.Bold)
        }

        // Next Period Card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(CareColor.BloomCardBackground, shape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp))
                .border(1.dp, CareColor.BloomBorder, androidx.compose.foundation.shape.RoundedCornerShape(20.dp))
                .padding(20.dp)
        ) {
            Column {
                TextLabel("Next period", size = 14, color = CareColor.BloomTextMuted)
                TextLabel("in 12 days", size = 28, color = CareColor.BloomDarkPink, weight = FontWeight.Black)
                Spacer(modifier = Modifier.height(4.dp))
                TextLabel("Jun 8 - cycle day 16", size = 12, color = CareColor.BloomTextMuted)
            }
        }

        // Calendar Widget
        BloomCalendarWidget(
            currentMonth = java.time.LocalDate.of(2026, 5, 1),
            periodDays = listOf(
                java.time.LocalDate.of(2026, 5, 12),
                java.time.LocalDate.of(2026, 5, 13),
                java.time.LocalDate.of(2026, 5, 14),
                java.time.LocalDate.of(2026, 5, 15),
                java.time.LocalDate.of(2026, 5, 16),
                java.time.LocalDate.of(2026, 5, 17)
            ),
            fertileDays = listOf(
                java.time.LocalDate.of(2026, 5, 22),
                java.time.LocalDate.of(2026, 5, 23),
                java.time.LocalDate.of(2026, 5, 24),
                java.time.LocalDate.of(2026, 5, 25),
                java.time.LocalDate.of(2026, 5, 26),
                java.time.LocalDate.of(2026, 5, 27)
            ),
            ovulationDay = java.time.LocalDate.of(2026, 5, 27)
        )
        
        // Log Button
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onNavigateToLogDates() }
                .background(CareColor.BloomDarkPink, shape = androidx.compose.foundation.shape.RoundedCornerShape(24.dp))
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
             TextLabel("Log period dates", size = 16, color = Color.White, weight = FontWeight.Bold)
        }
        
        // Today's Insights
        TextLabel("TODAY'S INSIGHTS", size = 12, color = CareColor.BloomTextMuted, weight = FontWeight.Bold)
        InsightCard(icon = "✨", title = "Follicular phase", desc = "Energy is rising — great time to exercise")
        InsightCard(icon = "❤️", title = "Libido may increase", desc = "Approaching ovulation window")
        InsightCard(icon = "💧", title = "Stay hydrated", desc = "Estrogen peaks this week — drink more water")
        
        // Recent Logs
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
             TextLabel("RECENT LOGS", size = 12, color = CareColor.BloomTextMuted, weight = FontWeight.Bold)
             TextLabel("History", size = 12, color = CareColor.BloomDarkPink, weight = FontWeight.Bold, modifier = Modifier.clickable { onNavigateToHistory() })
        }
        
        RecentLogCard(date = "15 May", title = "Period day 4", badges = listOf("Medium", "Cramps", "Tired"))
        RecentLogCard(date = "12 May", title = "Period started", badges = listOf("Start", "Light", "Bloating"))
    }
}

@Composable
fun InsightCard(icon: String, title: String, desc: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(CareColor.BloomCardBackground, shape = RoundedCornerShape(16.dp))
            .border(1.dp, CareColor.BloomBorder, RoundedCornerShape(16.dp))
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TextLabel(icon, size = 24)
        Spacer(modifier = Modifier.width(16.dp))
        Column {
            TextLabel(title, size = 14, color = CareColor.BloomText, weight = FontWeight.Bold)
            TextLabel(desc, size = 12, color = CareColor.BloomTextMuted)
        }
    }
}

@Composable
fun RecentLogCard(date: String, title: String, badges: List<String>) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(CareColor.BloomCardBackground, shape = RoundedCornerShape(16.dp))
            .border(1.dp, CareColor.BloomBorder, RoundedCornerShape(16.dp))
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(40.dp)) {
            val parts = date.split(" ")
            TextLabel(parts.firstOrNull() ?: "", size = 20, color = CareColor.BloomDarkPink, weight = FontWeight.Bold)
            TextLabel(parts.lastOrNull() ?: "", size = 12, color = CareColor.BloomTextMuted)
        }
        Spacer(modifier = Modifier.width(16.dp))
        Column {
            TextLabel(title, size = 14, color = CareColor.BloomText, weight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                badges.forEach { badge ->
                    Box(
                        modifier = Modifier
                            .background(CareColor.BloomLightPink.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        TextLabel(badge, size = 10, color = CareColor.BloomText, weight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
fun BloomLogDatesScreen(
    uiState: CareUiState,
    initialLog: CycleLog?,
    onNext: (CycleLog) -> Unit,
    onCancel: () -> Unit
) {
    var flowIntensity by remember { mutableStateOf(initialLog?.flowIntensity) }
    var cycleType by remember { mutableStateOf(initialLog?.cycleType) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        // Top Bar
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextLabel("< Back", size = 14, color = CareColor.BloomTextMuted, modifier = Modifier.clickable { onCancel() })
            Spacer(modifier = Modifier.weight(1f))
            TextLabel("Log period dates", size = 18, color = CareColor.BloomText, weight = FontWeight.Bold)
            Spacer(modifier = Modifier.weight(1f))
        }

        TextLabel("SELECT PERIOD DATES", size = 12, color = CareColor.BloomTextMuted, weight = FontWeight.Bold)
        
        // Calendar Placeholder (to be interactive later)
        BloomCalendarWidget(currentMonth = java.time.LocalDate.of(2026, 5, 1))

        // Start / End
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Box(modifier = Modifier.weight(1f).border(1.dp, CareColor.BloomBorder, RoundedCornerShape(12.dp)).padding(16.dp)) {
                TextLabel("Start: 12-05-2026", size = 14)
            }
            Box(modifier = Modifier.weight(1f).border(1.dp, CareColor.BloomBorder, RoundedCornerShape(12.dp)).padding(16.dp)) {
                TextLabel("End: 17-05-2026", size = 14)
            }
        }
        TextLabel("Duration: 6 days", size = 12, color = CareColor.BloomDarkPink, modifier = Modifier.align(Alignment.End))

        // Flow Intensity
        TextLabel("FLOW INTENSITY", size = 12, color = CareColor.BloomTextMuted, weight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Spotting", "Light", "Medium", "Heavy").forEach { intensity ->
                val selected = flowIntensity == intensity
                Box(
                    modifier = Modifier
                        .clickable { flowIntensity = intensity }
                        .background(if (selected) CareColor.BloomLightPink else CareColor.BloomCardBackground, RoundedCornerShape(16.dp))
                        .border(1.dp, if (selected) CareColor.BloomDarkPink else CareColor.BloomBorder, RoundedCornerShape(16.dp))
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    TextLabel(intensity, size = 14, color = if (selected) CareColor.BloomDarkPink else CareColor.BloomTextMuted)
                }
            }
        }

        // Cycle Type
        TextLabel("CYCLE TYPE", size = 12, color = CareColor.BloomTextMuted, weight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Regular", "Irregular", "Skipped").forEach { type ->
                val selected = cycleType == type
                Box(
                    modifier = Modifier
                        .clickable { cycleType = type }
                        .background(if (selected) CareColor.BloomLightPink else CareColor.BloomCardBackground, RoundedCornerShape(16.dp))
                        .border(1.dp, if (selected) CareColor.BloomDarkPink else CareColor.BloomBorder, RoundedCornerShape(16.dp))
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    TextLabel(type, size = 14, color = if (selected) CareColor.BloomDarkPink else CareColor.BloomTextMuted)
                }
            }
        }

        // Notes
        TextLabel("NOTES FOR THIS PERIOD", size = 12, color = CareColor.BloomTextMuted, weight = FontWeight.Bold)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(100.dp)
                .background(CareColor.BloomCardBackground, RoundedCornerShape(16.dp))
                .border(1.dp, CareColor.BloomBorder, RoundedCornerShape(16.dp))
                .padding(16.dp)
        ) {
            TextLabel("Any observations for this cycle...", size = 14, color = CareColor.BloomTextMuted)
        }

        // Buttons
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clickable { onCancel() }
                    .background(CareColor.BloomBorder, RoundedCornerShape(24.dp))
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                 TextLabel("Cancel", size = 16, color = CareColor.BloomText, weight = FontWeight.Bold)
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clickable {
                        val log = initialLog ?: CycleLog(startDate = java.time.LocalDate.now(), endDate = null, notes = "")
                        onNext(log.copy(flowIntensity = flowIntensity, cycleType = cycleType))
                    }
                    .background(CareColor.BloomDarkPink, RoundedCornerShape(24.dp))
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                 TextLabel("Next: symptoms ->", size = 16, color = Color.White, weight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun BloomSymptomsScreen(
    draftLog: CycleLog,
    onSave: (CycleLog) -> Unit,
    onBack: () -> Unit
) {
    val painLevelStrings = listOf("None", "Mild", "Moderate", "Severe")
    var physicalSymptoms by remember { mutableStateOf(draftLog.physicalSymptoms ?: emptyList()) }
    var painLevel by remember { mutableStateOf(draftLog.painLevel?.let { painLevelStrings.getOrNull(it) } ?: "None") }
    var moods by remember { mutableStateOf(draftLog.moods ?: emptyList()) }
    var discharge by remember { mutableStateOf(draftLog.discharge ?: "Dry") }
    var medications by remember { mutableStateOf(draftLog.medications ?: emptyList()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        // Top Bar
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextLabel("< Back", size = 14, color = CareColor.BloomTextMuted, modifier = Modifier.clickable { onBack() })
            Spacer(modifier = Modifier.weight(1f))
            TextLabel("Symptoms & notes", size = 18, color = CareColor.BloomText, weight = FontWeight.Bold)
            Spacer(modifier = Modifier.weight(1f))
            TextLabel("Save", size = 14, color = CareColor.BloomDarkPink, weight = FontWeight.Bold, modifier = Modifier.clickable {
                onSave(
                    draftLog.copy(
                        physicalSymptoms = physicalSymptoms,
                        painLevel = painLevelStrings.indexOf(painLevel).takeIf { it >= 0 },
                        moods = moods,
                        discharge = discharge,
                        medications = medications
                    )
                )
            })
        }

        // Physical Symptoms
        TextLabel("PHYSICAL SYMPTOMS", size = 12, color = CareColor.BloomTextMuted, weight = FontWeight.Bold)
        FlowRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Cramps", "Headache", "Backache", "Nausea", "Bloating", "Tender breasts", "Fatigue", "Acne", "Insomnia").forEach { sym ->
                val selected = physicalSymptoms.contains(sym)
                Box(
                    modifier = Modifier
                        .clickable {
                            physicalSymptoms = if (selected) physicalSymptoms - sym else physicalSymptoms + sym
                        }
                        .background(if (selected) CareColor.BloomLightPink else CareColor.BloomCardBackground, RoundedCornerShape(16.dp))
                        .border(1.dp, if (selected) CareColor.BloomDarkPink else CareColor.BloomBorder, RoundedCornerShape(16.dp))
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    TextLabel(sym, size = 14, color = if (selected) CareColor.BloomDarkPink else CareColor.BloomTextMuted)
                }
            }
        }

        // Pain Level
        TextLabel("PAIN LEVEL", size = 12, color = CareColor.BloomTextMuted, weight = FontWeight.Bold)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf("None", "Mild", "Moderate", "Severe").forEach { level ->
                val selected = painLevel == level
                Box(
                    modifier = Modifier
                        .clickable { painLevel = level }
                        .background(if (selected) CareColor.BloomLightPink else CareColor.BloomCardBackground, RoundedCornerShape(16.dp))
                        .border(1.dp, if (selected) CareColor.BloomDarkPink else CareColor.BloomBorder, RoundedCornerShape(16.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    TextLabel(level, size = 14, color = if (selected) CareColor.BloomDarkPink else CareColor.BloomTextMuted)
                }
            }
        }

        // Mood
        TextLabel("MOOD", size = 12, color = CareColor.BloomTextMuted, weight = FontWeight.Bold)
        FlowRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Calm", "Happy", "Anxious", "Sad", "Irritable", "Mood swings", "Sensitive").forEach { m ->
                val selected = moods.contains(m)
                Box(
                    modifier = Modifier
                        .clickable {
                            moods = if (selected) moods - m else moods + m
                        }
                        .background(if (selected) CareColor.BloomLightPink else CareColor.BloomCardBackground, RoundedCornerShape(16.dp))
                        .border(1.dp, if (selected) CareColor.BloomDarkPink else CareColor.BloomBorder, RoundedCornerShape(16.dp))
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    TextLabel(m, size = 14, color = if (selected) CareColor.BloomDarkPink else CareColor.BloomTextMuted)
                }
            }
        }

        // Discharge
        TextLabel("DISCHARGE", size = 12, color = CareColor.BloomTextMuted, weight = FontWeight.Bold)
        FlowRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Dry", "Sticky", "Creamy", "Egg white", "Watery").forEach { d ->
                val selected = discharge == d
                Box(
                    modifier = Modifier
                        .clickable { discharge = d }
                        .background(if (selected) CareColor.BloomLightPink else CareColor.BloomCardBackground, RoundedCornerShape(16.dp))
                        .border(1.dp, if (selected) CareColor.BloomDarkPink else CareColor.BloomBorder, RoundedCornerShape(16.dp))
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    TextLabel(d, size = 14, color = if (selected) CareColor.BloomDarkPink else CareColor.BloomTextMuted)
                }
            }
        }

        // Save Button
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    onSave(
                        draftLog.copy(
                            physicalSymptoms = physicalSymptoms,
                            painLevel = painLevelStrings.indexOf(painLevel).takeIf { it >= 0 },
                            moods = moods,
                            discharge = discharge,
                            medications = medications
                        )
                    )
                }
                .background(CareColor.BloomDarkPink, RoundedCornerShape(24.dp))
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
             TextLabel("Save log", size = 16, color = Color.White, weight = FontWeight.Bold)
        }
    }
}

@Composable
fun BloomHistoryScreen(
    uiState: CareUiState,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        // Top Bar
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextLabel("< Back", size = 14, color = CareColor.BloomTextMuted, modifier = Modifier.clickable { onBack() })
            Spacer(modifier = Modifier.weight(1f))
            TextLabel("Bloom 🌸 History", size = 18, color = CareColor.BloomText, weight = FontWeight.Bold)
            Spacer(modifier = Modifier.weight(1f))
        }

        // Success Banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(CareColor.BloomGreen.copy(alpha = 0.1f), RoundedCornerShape(12.dp))
                .border(1.dp, CareColor.BloomGreen.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                .padding(16.dp)
        ) {
            TextLabel("SUCCESS! Log saved successfully! Here's your updated cycle history.", size = 12, color = CareColor.BloomGreen)
        }

        // Cycle Statistics
        TextLabel("CYCLE STATISTICS", size = 12, color = CareColor.BloomTextMuted, weight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Box(modifier = Modifier.weight(1f).background(CareColor.BloomCardBackground, RoundedCornerShape(16.dp)).border(1.dp, CareColor.BloomBorder, RoundedCornerShape(16.dp)).padding(16.dp)) {
                Column {
                    TextLabel("Avg cycle length", size = 12, color = CareColor.BloomTextMuted)
                    Spacer(modifier = Modifier.height(8.dp))
                    TextLabel("28 days", size = 24, color = CareColor.BloomDarkPink, weight = FontWeight.Bold)
                }
            }
            Box(modifier = Modifier.weight(1f).background(CareColor.BloomCardBackground, RoundedCornerShape(16.dp)).border(1.dp, CareColor.BloomBorder, RoundedCornerShape(16.dp)).padding(16.dp)) {
                Column {
                    TextLabel("Avg period length", size = 12, color = CareColor.BloomTextMuted)
                    Spacer(modifier = Modifier.height(8.dp))
                    TextLabel("5 days", size = 24, color = CareColor.BloomDarkPink, weight = FontWeight.Bold)
                }
            }
        }

        // Phase Overview
        TextLabel("CYCLE PHASE OVERVIEW", size = 12, color = CareColor.BloomTextMuted, weight = FontWeight.Bold)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(CareColor.BloomCardBackground, RoundedCornerShape(16.dp))
                .border(1.dp, CareColor.BloomBorder, RoundedCornerShape(16.dp))
                .padding(16.dp)
        ) {
            Column {
                Row(modifier = Modifier.fillMaxWidth().height(16.dp).clip(RoundedCornerShape(8.dp))) {
                    Box(modifier = Modifier.weight(5f).fillMaxHeight().background(CareColor.BloomPink))
                    Box(modifier = Modifier.weight(9f).fillMaxHeight().background(CareColor.BloomLightPink))
                    Box(modifier = Modifier.weight(3f).fillMaxHeight().background(CareColor.BloomGreen))
                    Box(modifier = Modifier.weight(11f).fillMaxHeight().background(CareColor.BloomCardBackground).border(1.dp, CareColor.BloomBorder))
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    LegendItem(color = CareColor.BloomPink, text = "Period (5d)")
                    LegendItem(color = CareColor.BloomLightPink, text = "Follicular (9d)")
                    LegendItem(color = CareColor.BloomGreen, text = "Ovulation (3d)")
                }
            }
        }

        // Symptom Frequency
        TextLabel("SYMPTOM FREQUENCY", size = 12, color = CareColor.BloomTextMuted, weight = FontWeight.Bold)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(CareColor.BloomCardBackground, RoundedCornerShape(16.dp))
                .border(1.dp, CareColor.BloomBorder, RoundedCornerShape(16.dp))
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SymptomRow(name = "Cramps", percentage = 80, color = CareColor.BloomDarkPink)
                SymptomRow(name = "Bloating", percentage = 65, color = CareColor.BloomPink)
                SymptomRow(name = "Headache", percentage = 40, color = CareColor.BloomLightPink)
            }
        }
    }
}

@Composable
fun SymptomRow(name: String, percentage: Int, color: Color) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        TextLabel(name, size = 14, color = CareColor.BloomText, modifier = Modifier.weight(1f))
        Box(modifier = Modifier.weight(2f).height(8.dp).background(CareColor.BloomBorder, RoundedCornerShape(4.dp))) {
            Box(modifier = Modifier.fillMaxHeight().fillMaxWidth(percentage / 100f).background(color, RoundedCornerShape(4.dp)))
        }
        TextLabel("$percentage%", size = 12, color = CareColor.BloomTextMuted, modifier = Modifier.width(40.dp).padding(start = 8.dp))
    }
}
