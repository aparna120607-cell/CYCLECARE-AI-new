package com.example.presentation.tracking

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.database.entity.PeriodEntity
import com.example.domain.model.AppetiteLevel
import com.example.domain.model.FlowIntensity
import com.example.domain.model.SymptomCategory
import com.example.domain.model.SymptomIntensity
import com.example.domain.model.SymptomType
import com.example.presentation.CycleCareUiState
import com.example.presentation.TrackSection
import com.example.ui.components.CycleCareCard
import com.example.ui.components.CycleCareDatePickerDialog
import com.example.utils.DateUtils
import java.time.LocalDate
import java.time.temporal.ChronoUnit

@Composable
fun TrackScreen(
    uiState: CycleCareUiState,
    onSectionChange: (TrackSection) -> Unit,
    onTrackDateChange: (LocalDate) -> Unit,
    onAddPeriod: (LocalDate, LocalDate?, FlowIntensity, String) -> Unit,
    onUpdatePeriod: (PeriodEntity) -> Unit,
    onDeletePeriod: (Long) -> Unit,
    onToggleSymptom: (LocalDate, SymptomType, SymptomIntensity, Boolean) -> Unit,
    onSaveSymptom: (LocalDate, SymptomType, SymptomIntensity, String) -> Unit,
    onDeleteSymptom: (Long) -> Unit,
    onSaveDailyWellness: (LocalDate, Int?, Int?, AppetiteLevel?, FlowIntensity?, String) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize()
        ) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
                Text(
                    text = "Track & Log",
                    style = MaterialTheme.typography.headlineLarge
                )
                Spacer(modifier = Modifier.height(10.dp))
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    TrackSection.entries.forEachIndexed { index, section ->
                        SegmentedButton(
                            selected = uiState.activeTrackSection == section,
                            onClick = { onSectionChange(section) },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = TrackSection.entries.size
                            ),
                            modifier = Modifier.testTag("track_tab_${section.name.lowercase()}")
                        ) {
                            Text(section.label)
                        }
                    }
                }
            }

            when (uiState.activeTrackSection) {
                TrackSection.PERIODS -> PeriodManagementContent(
                    uiState = uiState,
                    onAddPeriod = onAddPeriod,
                    onUpdatePeriod = onUpdatePeriod,
                    onDeletePeriod = onDeletePeriod
                )
                TrackSection.SYMPTOMS -> SymptomTrackerContent(
                    uiState = uiState,
                    onTrackDateChange = onTrackDateChange,
                    onToggleSymptom = onToggleSymptom,
                    onSaveSymptom = onSaveSymptom,
                    onDeleteSymptom = onDeleteSymptom,
                    onSaveDailyWellness = onSaveDailyWellness
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PeriodManagementContent(
    uiState: CycleCareUiState,
    onAddPeriod: (LocalDate, LocalDate?, FlowIntensity, String) -> Unit,
    onUpdatePeriod: (PeriodEntity) -> Unit,
    onDeletePeriod: (Long) -> Unit
) {
    val today = LocalDate.now()
    var editingPeriod by remember { mutableStateOf<PeriodEntity?>(null) }
    var startDate by remember(uiState.selectedTrackDate) {
        mutableStateOf(
            if (uiState.selectedTrackDate.isAfter(today)) today else uiState.selectedTrackDate
        )
    }
    var endDate by remember { mutableStateOf<LocalDate?>(null) }
    var flowIntensity by remember { mutableStateOf(FlowIntensity.MEDIUM) }
    var notes by remember { mutableStateOf("") }

    var showStartPicker by remember { mutableStateOf(false) }
    var showEndPicker by remember { mutableStateOf(false) }
    var periodToDelete by remember { mutableStateOf<PeriodEntity?>(null) }

    LazyColumn(
        modifier = Modifier.testTag("period_management_list"),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            CycleCareCard {
                Text(
                    text = if (editingPeriod == null) "Record Period" else "Edit Period Record",
                    style = MaterialTheme.typography.titleLarge
                )
                Spacer(modifier = Modifier.height(12.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { showStartPicker = true },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("period_start_date_button")
                    ) {
                        Icon(Icons.Default.Event, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Start: ${DateUtils.formatShortMonthDay(startDate)}")
                    }
                    OutlinedButton(
                        onClick = { showEndPicker = true },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("period_end_date_button")
                    ) {
                        Text(
                            endDate?.let { "End: ${DateUtils.formatShortMonthDay(it)}" }
                                ?: "End date (opt)"
                        )
                    }
                }
                if (endDate != null) {
                    TextButton(onClick = { endDate = null }) {
                        Text("Clear end date (ongoing)")
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text("Flow Intensity", style = MaterialTheme.typography.titleSmall)
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FlowIntensity.entries.forEach { flow ->
                        FilterChip(
                            selected = flowIntensity == flow,
                            onClick = { flowIntensity = flow },
                            label = { Text(flow.label) },
                            modifier = Modifier.testTag("flow_chip_${flow.name.lowercase()}")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Personal notes (encrypted locally)") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("period_notes_input"),
                    maxLines = 3
                )

                Spacer(modifier = Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            val currentEdit = editingPeriod
                            if (currentEdit != null) {
                                onUpdatePeriod(
                                    currentEdit.copy(
                                        startDate = startDate,
                                        endDate = endDate,
                                        flowIntensity = flowIntensity,
                                        notes = notes
                                    )
                                )
                                editingPeriod = null
                                endDate = null
                                notes = ""
                            } else {
                                onAddPeriod(startDate, endDate, flowIntensity, notes)
                                endDate = null
                                notes = ""
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("save_period_button")
                    ) {
                        Icon(
                            if (editingPeriod == null) Icons.Default.Add else Icons.Default.Check,
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (editingPeriod == null) "Save Period" else "Update Period")
                    }

                    if (editingPeriod != null) {
                        OutlinedButton(
                            onClick = {
                                editingPeriod = null
                                startDate = today
                                endDate = null
                                flowIntensity = FlowIntensity.MEDIUM
                                notes = ""
                            }
                        ) {
                            Text("Cancel")
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "Period History (${uiState.periods.size})",
                style = MaterialTheme.typography.titleLarge
            )
        }

        if (uiState.periods.isEmpty()) {
            item {
                CycleCareCard(tonal = true) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.WaterDrop,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "No periods logged yet. Record your latest period above to build your personal cycle timeline.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(uiState.periods, key = { it.id }) { period ->
                CycleCareCard(tonal = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            val endLabel = period.endDate?.let { DateUtils.formatMedium(it) } ?: "Ongoing"
                            Text(
                                text = "${DateUtils.formatMedium(period.startDate)} – $endLabel",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            val durationText = period.endDate?.let {
                                val d = ChronoUnit.DAYS.between(period.startDate, it).toInt() + 1
                                "$d day(s) • "
                            } ?: ""
                            Text(
                                text = "${durationText}Flow: ${period.flowIntensity.label}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (period.notes.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = period.notes,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                        Row {
                            IconButton(
                                onClick = {
                                    editingPeriod = period
                                    startDate = period.startDate
                                    endDate = period.endDate
                                    flowIntensity = period.flowIntensity
                                    notes = period.notes
                                },
                                modifier = Modifier.testTag("edit_period_${period.id}")
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit period")
                            }
                            IconButton(
                                onClick = { periodToDelete = period },
                                modifier = Modifier.testTag("delete_period_${period.id}")
                            ) {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = "Delete period",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    if (showStartPicker) {
        CycleCareDatePickerDialog(
            initialDate = startDate,
            maxDate = today,
            onDateSelected = { picked ->
                startDate = picked
                if (endDate != null && endDate!!.isBefore(picked)) {
                    endDate = null
                }
            },
            onDismiss = { showStartPicker = false }
        )
    }

    if (showEndPicker) {
        CycleCareDatePickerDialog(
            initialDate = endDate ?: startDate,
            maxDate = today,
            onDateSelected = { picked ->
                if (!picked.isBefore(startDate)) {
                    endDate = picked
                }
            },
            onDismiss = { showEndPicker = false }
        )
    }

    periodToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { periodToDelete = null },
            title = { Text("Delete period record?") },
            text = {
                Text("This will remove the record starting ${DateUtils.formatMedium(target.startDate)} and recalculate predictions.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeletePeriod(target.id)
                        periodToDelete = null
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { periodToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SymptomTrackerContent(
    uiState: CycleCareUiState,
    onTrackDateChange: (LocalDate) -> Unit,
    onToggleSymptom: (LocalDate, SymptomType, SymptomIntensity, Boolean) -> Unit,
    onSaveSymptom: (LocalDate, SymptomType, SymptomIntensity, String) -> Unit,
    onDeleteSymptom: (Long) -> Unit,
    onSaveDailyWellness: (LocalDate, Int?, Int?, AppetiteLevel?, FlowIntensity?, String) -> Unit
) {
    val selectedDate = uiState.selectedTrackDate
    val symptomsForDate = remember(uiState.symptoms, selectedDate) {
        uiState.symptoms.filter { it.date == selectedDate }
    }
    val wellnessForDate = remember(uiState.dailyWellness, selectedDate) {
        uiState.dailyWellness.firstOrNull { it.date == selectedDate }
    }

    var activeIntensity by remember { mutableStateOf(SymptomIntensity.MODERATE) }
    var sleepQuality by remember(selectedDate) { mutableStateOf<Int?>(null) }
    var energyLevel by remember(selectedDate) { mutableStateOf<Int?>(null) }
    var appetite by remember(selectedDate) { mutableStateOf<AppetiteLevel?>(null) }
    var dailyFlow by remember(selectedDate) { mutableStateOf<FlowIntensity?>(null) }
    var dailyNotes by remember(selectedDate) { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }

    LaunchedEffect(wellnessForDate) {
        sleepQuality = wellnessForDate?.sleepQuality
        energyLevel = wellnessForDate?.energyLevel
        appetite = wellnessForDate?.appetite
        dailyFlow = wellnessForDate?.flowIntensity
        dailyNotes = wellnessForDate?.notes ?: ""
    }

    val physicalSymptoms = remember {
        SymptomType.entries.filter { it.category == SymptomCategory.PHYSICAL }
    }
    val emotionalSymptoms = remember {
        SymptomType.entries.filter { it.category == SymptomCategory.EMOTIONAL }
    }

    LazyColumn(
        modifier = Modifier.testTag("symptom_tracker_list"),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Date Navigation Bar
        item {
            CycleCareCard(tonal = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { onTrackDateChange(selectedDate.minusDays(1)) }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous day")
                    }
                    TextButton(onClick = { showDatePicker = true }) {
                        Text(
                            text = DateUtils.formatMedium(selectedDate),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    IconButton(
                        onClick = { onTrackDateChange(selectedDate.plusDays(1)) },
                        enabled = selectedDate.isBefore(LocalDate.now())
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next day")
                    }
                }
            }
        }

        // Intensity Selector for Quick Logging
        item {
            CycleCareCard {
                Text("Default Intensity for Taps", style = MaterialTheme.typography.titleSmall)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SymptomIntensity.entries.forEach { level ->
                        FilterChip(
                            selected = activeIntensity == level,
                            onClick = { activeIntensity = level },
                            label = { Text(level.label) },
                            modifier = Modifier.testTag("intensity_chip_${level.name.lowercase()}")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Text("Physical Symptoms", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    physicalSymptoms.forEach { type ->
                        val logged = symptomsForDate.firstOrNull { it.symptomType == type }
                        FilterChip(
                            selected = logged != null,
                            onClick = {
                                onToggleSymptom(selectedDate, type, activeIntensity, logged != null)
                            },
                            label = {
                                Text(
                                    if (logged != null) "${type.label} (${logged.symptomIntensity.label})"
                                    else type.label
                                )
                            },
                            modifier = Modifier.testTag("symptom_chip_${type.name.lowercase()}")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Text("Emotional Symptoms", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    emotionalSymptoms.forEach { type ->
                        val logged = symptomsForDate.firstOrNull { it.symptomType == type }
                        FilterChip(
                            selected = logged != null,
                            onClick = {
                                onToggleSymptom(selectedDate, type, activeIntensity, logged != null)
                            },
                            label = {
                                Text(
                                    if (logged != null) "${type.label} (${logged.symptomIntensity.label})"
                                    else type.label
                                )
                            },
                            modifier = Modifier.testTag("symptom_chip_${type.name.lowercase()}")
                        )
                    }
                }
            }
        }

        // Logged Symptoms Edit/Delete List for Selected Date
        if (symptomsForDate.isNotEmpty()) {
            item {
                CycleCareCard(tonal = true) {
                    Text(
                        text = "Logged on ${DateUtils.formatShortMonthDay(selectedDate)}",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    symptomsForDate.forEach { entry ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = entry.symptomType.label,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.weight(1f)
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                SymptomIntensity.entries.forEach { level ->
                                    FilterChip(
                                        selected = entry.symptomIntensity == level,
                                        onClick = {
                                            onSaveSymptom(selectedDate, entry.symptomType, level, entry.notes)
                                        },
                                        label = { Text(level.label.take(3)) }
                                    )
                                }
                                IconButton(onClick = { onDeleteSymptom(entry.id) }) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = "Delete symptom",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Additional Daily Wellness Tracking
        item {
            CycleCareCard {
                Text("Daily Wellness & Notes", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(10.dp))

                Text("Sleep Quality (1–5)", style = MaterialTheme.typography.titleSmall)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    (1..5).forEach { score ->
                        FilterChip(
                            selected = sleepQuality == score,
                            onClick = { sleepQuality = if (sleepQuality == score) null else score },
                            label = { Text("$score") }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text("Energy Level (1–5)", style = MaterialTheme.typography.titleSmall)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    (1..5).forEach { score ->
                        FilterChip(
                            selected = energyLevel == score,
                            onClick = { energyLevel = if (energyLevel == score) null else score },
                            label = { Text("$score") }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text("Appetite", style = MaterialTheme.typography.titleSmall)
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppetiteLevel.entries.forEach { level ->
                        FilterChip(
                            selected = appetite == level,
                            onClick = { appetite = if (appetite == level) null else level },
                            label = { Text(level.label) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text("Daily Flow", style = MaterialTheme.typography.titleSmall)
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlowIntensity.entries.forEach { flow ->
                        FilterChip(
                            selected = dailyFlow == flow,
                            onClick = { dailyFlow = if (dailyFlow == flow) null else flow },
                            label = { Text(flow.label) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = dailyNotes,
                    onValueChange = { dailyNotes = it },
                    label = { Text("Daily personal notes") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3
                )

                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = {
                        onSaveDailyWellness(
                            selectedDate,
                            sleepQuality,
                            energyLevel,
                            appetite,
                            dailyFlow,
                            dailyNotes
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("save_daily_wellness_button")
                ) {
                    Text("Save Daily Check-In")
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    if (showDatePicker) {
        CycleCareDatePickerDialog(
            initialDate = selectedDate,
            maxDate = LocalDate.now(),
            onDateSelected = onTrackDateChange,
            onDismiss = { showDatePicker = false }
        )
    }
}
