package com.example.presentation.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.model.DayCycleStatus
import com.example.domain.model.FirstDayOfWeekOption
import com.example.domain.prediction.CyclePredictionEngine
import com.example.presentation.CycleCareUiState
import com.example.ui.components.CycleCareCard
import com.example.ui.components.PhaseBadge
import com.example.ui.theme.LocalCycleSemanticColors
import com.example.utils.DateUtils
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CalendarScreen(
    uiState: CycleCareUiState,
    onSelectDate: (LocalDate) -> Unit,
    onLogPeriodForDate: (LocalDate) -> Unit,
    onLogSymptomsForDate: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    val today = LocalDate.now()
    val selectedDate = uiState.selectedCalendarDate
    var displayedMonth by remember { mutableStateOf(YearMonth.from(selectedDate)) }
    val firstDayOfWeekPref = uiState.userPreferences.firstDayOfWeek
    val semantics = LocalCycleSemanticColors.current

    val orderedDaysOfWeek = remember(firstDayOfWeekPref) {
        if (firstDayOfWeekPref == FirstDayOfWeekOption.MONDAY) {
            listOf(
                DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
                DayOfWeek.THURSDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY, DayOfWeek.SUNDAY
            )
        } else {
            listOf(
                DayOfWeek.SUNDAY, DayOfWeek.MONDAY, DayOfWeek.TUESDAY,
                DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY
            )
        }
    }

    val symptomDates = remember(uiState.symptoms, uiState.dailyWellness) {
        (uiState.symptoms.map { it.date } + uiState.dailyWellness.map { it.date }).toSet()
    }

    val selectedStatus = remember(selectedDate, uiState.periods, uiState.analysis, today) {
        CyclePredictionEngine.getDayStatus(selectedDate, uiState.periods, uiState.analysis, today)
    }
    val selectedSymptoms = remember(selectedDate, uiState.symptoms) {
        uiState.symptoms.filter { it.date == selectedDate }
    }
    val selectedWellness = remember(selectedDate, uiState.dailyWellness) {
        uiState.dailyWellness.firstOrNull { it.date == selectedDate }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize()
                .testTag("calendar_list"),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Cycle Calendar",
                        style = MaterialTheme.typography.headlineLarge
                    )
                    TextButton(
                        onClick = {
                            displayedMonth = YearMonth.from(today)
                            onSelectDate(today)
                        },
                        modifier = Modifier.testTag("calendar_today_button")
                    ) {
                        Text("Today")
                    }
                }
            }

            // Monthly Grid Card
            item {
                CycleCareCard {
                    // Month navigation header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { displayedMonth = displayedMonth.minusMonths(1) },
                            modifier = Modifier.testTag("calendar_prev_month")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = "Previous month"
                            )
                        }
                        Text(
                            text = DateUtils.formatMonthYear(displayedMonth),
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.testTag("calendar_month_label")
                        )
                        IconButton(
                            onClick = { displayedMonth = displayedMonth.plusMonths(1) },
                            modifier = Modifier.testTag("calendar_next_month")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Next month"
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Weekday headers
                    Row(modifier = Modifier.fillMaxWidth()) {
                        orderedDaysOfWeek.forEach { dow ->
                            Text(
                                text = dow.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Calendar Days Grid
                    val firstOfMonth = displayedMonth.atDay(1)
                    val leadingEmpty = (firstOfMonth.dayOfWeek.value - orderedDaysOfWeek.first().value + 7) % 7
                    val daysInMonth = displayedMonth.lengthOfMonth()
                    val totalCells = ((leadingEmpty + daysInMonth + 6) / 7) * 7

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (rowIndex in 0 until (totalCells / 7)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                for (colIndex in 0..6) {
                                    val cellIndex = rowIndex * 7 + colIndex
                                    val dayNum = cellIndex - leadingEmpty + 1
                                    if (dayNum in 1..daysInMonth) {
                                        val date = displayedMonth.atDay(dayNum)
                                        val status = CyclePredictionEngine.getDayStatus(
                                            date = date,
                                            periods = uiState.periods,
                                            analysis = uiState.analysis,
                                            today = today
                                        )
                                        CalendarDayCell(
                                            dayNumber = dayNum,
                                            status = status,
                                            isSelected = date == selectedDate,
                                            hasSymptoms = symptomDates.contains(date),
                                            onClick = { onSelectDate(date) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    } else {
                                        Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Legend Card
            item {
                CycleCareCard(tonal = true) {
                    Text("Calendar Legend", style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LegendChip(color = semantics.actualPeriod, label = "Actual Period")
                        LegendChip(color = semantics.predictedPeriod, label = "Predicted Period")
                        LegendChip(color = semantics.estimatedOvulation, label = "Est. Ovulation")
                        LegendChip(color = semantics.fertileWindow, label = "Est. Fertile Window")
                        LegendBorderChip(
                            borderColor = MaterialTheme.colorScheme.primary,
                            label = "Selected Date"
                        )
                        LegendBorderChip(
                            borderColor = MaterialTheme.colorScheme.secondary,
                            label = "Today"
                        )
                    }
                }
            }

            // Selected Date Details Card
            item {
                CycleCareCard(modifier = Modifier.testTag("selected_date_details_card")) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = DateUtils.formatMedium(selectedDate),
                                style = MaterialTheme.typography.titleLarge
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                selectedStatus.cycleDay?.let { cDay ->
                                    Text(
                                        text = "Cycle Day $cDay",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                                Surface(
                                    color = if (selectedStatus.isActualPeriod) {
                                        semantics.actualPeriod.copy(alpha = 0.14f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    },
                                    shape = MaterialTheme.shapes.extraSmall
                                ) {
                                    Text(
                                        text = when {
                                            selectedStatus.isActualPeriod -> "Actual Record"
                                            selectedStatus.isEstimateOnly -> "Estimate"
                                            else -> "No Period"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                        PhaseBadge(phase = selectedStatus.estimatedPhase)
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    val statusDescription = when {
                        selectedStatus.isActualPeriod -> "Recorded menstrual period day."
                        selectedStatus.isPredictedPeriod -> "Predicted period day (estimate only — confirm if bleeding starts)."
                        selectedStatus.isEstimatedOvulation -> "Estimated ovulation day based on cycle history (calendar estimate only; does not confirm ovulation)."
                        selectedStatus.isEstimatedFertileWindow -> "Estimated fertile window (not for contraception)."
                        else -> selectedStatus.estimatedPhase.summary
                    }
                    Text(
                        text = statusDescription,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (selectedSymptoms.isNotEmpty() || selectedWellness != null) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Recorded Symptoms & Notes", style = MaterialTheme.typography.titleSmall)
                        Spacer(modifier = Modifier.height(6.dp))
                        if (selectedSymptoms.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                selectedSymptoms.forEach { s ->
                                    AssistChip(
                                        onClick = { onLogSymptomsForDate(selectedDate) },
                                        label = { Text("${s.symptomType.label} (${s.symptomIntensity.label})") }
                                    )
                                }
                            }
                        }
                        selectedWellness?.let { w ->
                            val details = buildList {
                                w.sleepQuality?.let { add("Sleep $it/5") }
                                w.energyLevel?.let { add("Energy $it/5") }
                                w.appetite?.let { add("Appetite: ${it.label}") }
                                w.flowIntensity?.let { add("Flow: ${it.label}") }
                            }
                            if (details.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = details.joinToString(" • "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (w.notes.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Note: ${w.notes}",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (!selectedDate.isAfter(today)) {
                            Button(
                                onClick = { onLogPeriodForDate(selectedDate) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.WaterDrop, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (selectedStatus.isActualPeriod) "Edit Period" else "Log Period")
                            }
                        }
                        OutlinedButton(
                            onClick = { onLogSymptomsForDate(selectedDate) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Favorite, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Symptoms")
                        }
                    }
                }
            }

            // Historical Cycle Lengths Section
            if (uiState.analysis.cycleHistory.isNotEmpty()) {
                item {
                    CycleCareCard {
                        Text("Historical Cycles", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(8.dp))
                        uiState.analysis.cycleHistory.reversed().take(6).forEach { record ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "${DateUtils.formatShortMonthDay(record.startDate)} – ${DateUtils.formatShortMonthDay(record.nextStartDate)}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium
                                    )
                                    record.periodDurationDays?.let { dur ->
                                        Text(
                                            text = "Period duration: $dur days",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Surface(
                                    color = if (record.isValidForStats) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    },
                                    shape = MaterialTheme.shapes.small
                                ) {
                                    Text(
                                        text = "${record.lengthDays} days",
                                        style = MaterialTheme.typography.labelLarge,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(8.dp)) }
        }
    }
}

@Composable
private fun CalendarDayCell(
    dayNumber: Int,
    status: DayCycleStatus,
    isSelected: Boolean,
    hasSymptoms: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val semantics = LocalCycleSemanticColors.current

    val bgColor = when {
        status.isActualPeriod -> semantics.actualPeriod
        status.isPredictedPeriod -> semantics.predictedPeriod
        status.isEstimatedOvulation -> semantics.estimatedOvulation
        status.isEstimatedFertileWindow -> semantics.fertileWindow
        else -> Color.Transparent
    }

    val textColor = when {
        status.isActualPeriod -> semantics.onActualPeriod
        status.isPredictedPeriod -> semantics.onPredictedPeriod
        status.isEstimatedOvulation -> semantics.onEstimatedOvulation
        else -> MaterialTheme.colorScheme.onSurface
    }

    val borderModifier = when {
        isSelected -> Modifier.border(
            width = 2.5.dp,
            color = MaterialTheme.colorScheme.primary,
            shape = CircleShape
        )
        status.isToday -> Modifier.border(
            width = 2.dp,
            color = MaterialTheme.colorScheme.secondary,
            shape = CircleShape
        )
        else -> Modifier
    }

    val statusText = when {
        status.isActualPeriod -> "Actual period"
        status.isPredictedPeriod -> "Predicted period"
        status.isEstimatedOvulation -> "Estimated ovulation"
        status.isEstimatedFertileWindow -> "Estimated fertile window"
        else -> "Cycle day"
    }

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(CircleShape)
            .background(bgColor, CircleShape)
            .then(borderModifier)
            .clickable(onClick = onClick)
            .semantics {
                contentDescription = "${status.date}, $statusText"
            }
            .testTag("calendar_day_${status.date}"),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = dayNumber.toString(),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isSelected || status.isToday || status.isActualPeriod) {
                    FontWeight.Bold
                } else {
                    FontWeight.Normal
                },
                color = textColor
            )
            if (hasSymptoms) {
                Spacer(modifier = Modifier.height(1.dp))
                Box(
                    modifier = Modifier
                        .size(4.dp)
                        .background(
                            if (status.isActualPeriod || status.isEstimatedOvulation) {
                                Color.White
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            CircleShape
                        )
                )
            }
        }
    }
}

@Composable
private fun LegendChip(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(12.dp)
                .background(color, CircleShape)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun LegendBorderChip(borderColor: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(12.dp)
                .border(2.dp, borderColor, CircleShape)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.bodySmall)
    }
}
