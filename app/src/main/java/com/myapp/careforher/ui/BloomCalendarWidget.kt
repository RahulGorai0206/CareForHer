package com.myapp.careforher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.myapp.careforher.ui.theme.CareColor
import java.time.LocalDate

@Composable
fun BloomCalendarWidget(
    currentMonth: LocalDate = LocalDate.now(),
    periodDays: List<LocalDate> = emptyList(),
    fertileDays: List<LocalDate> = emptyList(),
    ovulationDay: LocalDate? = null
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(CareColor.BloomCardBackground, RoundedCornerShape(20.dp))
            .padding(16.dp)
    ) {
        Column {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextLabel("<", size = 16, color = CareColor.BloomTextMuted)
                TextLabel(
                    "${currentMonth.month.name.lowercase().replaceFirstChar { it.uppercase() }} ${currentMonth.year}",
                    size = 16,
                    color = CareColor.BloomText,
                    weight = FontWeight.Bold
                )
                TextLabel(">", size = 16, color = CareColor.BloomTextMuted)
            }

            // Days of week
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                listOf("S", "M", "T", "W", "T", "F", "S").forEach { day ->
                    TextLabel(day, size = 12, color = CareColor.BloomTextMuted, weight = FontWeight.SemiBold)
                }
            }
            Spacer(modifier = Modifier.height(16.dp))

            // Days grid (Dummy rendering 5 rows)
            val startDayOfWeek = currentMonth.withDayOfMonth(1).dayOfWeek.value % 7
            val daysInMonth = currentMonth.lengthOfMonth()
            
            var dayCounter = 1
            for (row in 0..4) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    for (col in 0..6) {
                        val isCurrentMonthDay = (row == 0 && col >= startDayOfWeek) || (row > 0 && dayCounter <= daysInMonth)
                        if (isCurrentMonthDay) {
                            val currentDate = currentMonth.withDayOfMonth(dayCounter)
                            val isPeriod = periodDays.contains(currentDate)
                            val isFertile = fertileDays.contains(currentDate)
                            val isOvulation = ovulationDay == currentDate
                            
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            isPeriod -> CareColor.BloomPink
                                            isFertile -> CareColor.BloomGreen
                                            else -> Color.Transparent
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                TextLabel(
                                    dayCounter.toString(),
                                    size = 14,
                                    color = if (isPeriod || isFertile) Color.White else CareColor.BloomText,
                                    weight = if (isPeriod || isFertile) FontWeight.Bold else FontWeight.Normal
                                )
                                if (isOvulation) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .padding(bottom = 4.dp)
                                            .size(4.dp)
                                            .clip(CircleShape)
                                            .background(CareColor.BloomDarkPink)
                                    )
                                }
                            }
                            dayCounter++
                        } else {
                            Box(modifier = Modifier.size(36.dp))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            // Legend
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                LegendItem(color = CareColor.BloomDarkPink, text = "Start/End")
                LegendItem(color = CareColor.BloomPink, text = "Period")
                LegendItem(color = CareColor.BloomGreen, text = "Fertile")
            }
        }
    }
}

@Composable
fun LegendItem(color: Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
        Spacer(modifier = Modifier.width(4.dp))
        TextLabel(text, size = 10, color = CareColor.BloomTextMuted)
    }
}
