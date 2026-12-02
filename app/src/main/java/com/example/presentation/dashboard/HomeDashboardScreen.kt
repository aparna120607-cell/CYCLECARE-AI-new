package com.example.presentation.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.PredictionConfidence
import com.example.presentation.CycleCareUiState
import com.example.ui.components.CycleCareCard
import com.example.ui.components.CycleCareDatePickerDialog
import com.example.ui.components.CycleProgressRing
import com.example.ui.theme.LocalCycleSemanticColors
import com.example.utils.DateUtils
import java.time.LocalDate
import kotlin.math.abs

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeDashboardScreen(
    uiState: CycleCareUiState,
    onLogPeriodClick: () -> Unit,
    onLogSymptomsClick: () -> Unit,
    onViewCalendarClick: () -> Unit,
    onViewInsightsClick: () -> Unit,
    onConfirmPeriodStarted: (LocalDate) -> Unit,
    onDismissConfirmation: () -> Unit,
    modifier: Modifier = Modifier
) {
    val today = LocalDate.now()
    val analysis = uiState.analysis
    val semantics = LocalCycleSemanticColors.current
    val todaySymptoms = remember(uiState.symptoms, today) {
        uiState.symptoms.filter { it.date == today }
    }
    val todayWellness = remember(uiState.dailyWellness, today) {
        uiState.dailyWellness.firstOrNull { it.date == today }
    }

    var showConfirmDatePicker by remember { mutableStateOf(false) }

    val showConfirmationCard = analysis.needsPeriodStartConfirmation &&
        uiState.launchPreferences.dismissedConfirmDateIso != today.toString()

    val (ringHeadline, ringSubline) = when {
        analysis.lastRecordedPeriodStart == null -> {
            "No Logs Yet" to "Log your last period to start tracking"
        }
        analysis.isOngoingPeriod -> {
            val dayNum = analysis.currentCycleDay ?: 1
            "Period Day $dayNum" to "Recorded cycle day $dayNum"
        }
        analysis.daysUntilNextPeriod != null -> {
            val days = analysis.daysUntilNextPeriod
            when {
                days > 1 -> "In $days days" to "Your next period is estimated in $days days."
                days == 1 -> "In 1 day" to "Your next period is estimated tomorrow."
                days == 0 -> "Estimated today" to "Please confirm if your period started."
                else -> "${abs(days)}d past est." to "Estimated ${abs(days)} day(s) ago — confirm if started."
            }
        }
        else -> {
            "Cycle Active" to "Tap Log Period to record your dates"
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize()
                .testTag("home_dashboard_list"),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Greeting Header
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = DateUtils.greetingForHour(),
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.testTag("dashboard_greeting")
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = DateUtils.formatMedium(today),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Period Start Confirmation Prompt (Never auto-assumes predicted period happened)
            if (showConfirmationCard) {
                item {
                    val estDate = analysis.nextPrediction?.predictedStartDate ?: today
                    CycleCareCard(tonal = true) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Confirm Period Start",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Your period was estimated around ${DateUtils.formatShortMonthDay(estDate)}. CycleCare never assumes a predicted period happened — did it start?",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onConfirmPeriodStarted(today) },
                                modifier = Modifier.testTag("confirm_period_today_button")
                            ) {
                                Text("Started Today")
                            }
                            OutlinedButton(
                                onClick = { showConfirmDatePicker = true }
                            ) {
                                Text("Pick Date")
                            }
                            TextButton(onClick = onDismissConfirmation) {
                                Text("Not Yet")
                            }
                        }
                    }
                }
            }

            // Prominent Circular Cycle Visualization Card
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    tonalElevation = 2.dp,
                    shadowElevation = 2.dp
                ) {
                    Column(
                        modifier = Modifier
                            .background(
                                Brush.linearGradient(
                                    listOf(semantics.gradientStart, semantics.gradientEnd)
                                )
                            )
                            .padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CycleProgressRing(
                            cycleDay = analysis.currentCycleDay,
                            effectiveCycleLength = analysis.effectiveCycleLengthDays,
                            effectivePeriodDuration = analysis.effectivePeriodDurationDays,
                            currentPhase = analysis.currentPhase,
                            headlineMessage = ringHeadline,
                            subMessage = ringSubline,
                            modifier = Modifier.testTag("cycle_progress_ring")
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        val nextPred = analysis.nextPrediction
                        if (nextPred != null) {
                            Text(
                                text = "Next predicted period: ${DateUtils.formatMedium(nextPred.predictedStartDate)}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Expected window: ${DateUtils.formatShortMonthDay(nextPred.interval.earliestDate)} – ${DateUtils.formatShortMonthDay(nextPred.interval.latestDate)} (±${nextPred.interval.plusMinusDays}d)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Button(
                                onClick = onLogPeriodClick,
                                modifier = Modifier.testTag("empty_log_period_cta")
                            ) {
                                Icon(Icons.Default.AddCircle, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Log Your First Period")
                            }
                        }
                    }
                }
            }

            // Quick Actions Row/Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Quick Actions",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuickActionTile(
                            icon = Icons.Default.WaterDrop,
                            label = "Log Period",
                            onClick = onLogPeriodClick,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_action_log_period")
                        )
                        QuickActionTile(
                            icon = Icons.Default.Favorite,
                            label = "Log Symptoms",
                            onClick = onLogSymptomsClick,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_action_log_symptoms")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuickActionTile(
                            icon = Icons.Default.CalendarMonth,
                            label = "View Calendar",
                            onClick = onViewCalendarClick,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_action_view_calendar")
                        )
                        QuickActionTile(
                            icon = Icons.Default.Insights,
                            label = "View Insights",
                            onClick = onViewInsightsClick,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_action_view_insights")
                        )
                    }
                }
            }

            // Cycle Metrics Grid
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MetricSummaryCard(
                        icon = Icons.Default.Schedule,
                        title = "Avg Cycle Length",
                        value = if (analysis.statistics.meanCycleLength != null) {
                            "${analysis.statistics.meanCycleLength.toInt()} days"
                        } else if (analysis.lastRecordedPeriodStart != null) {
                            "${analysis.effectiveCycleLengthDays}d baseline"
                        } else {
                            "—"
                        },
                        subtitle = if (analysis.statistics.validCycleCount > 0) {
                            "From ${analysis.statistics.validCycleCount} cycle(s)"
                        } else {
                            "Needs 2+ starts"
                        },
                        modifier = Modifier.weight(1f)
                    )
                    MetricSummaryCard(
                        icon = Icons.Default.WaterDrop,
                        title = "Avg Period",
                        value = if (analysis.statistics.averagePeriodDuration != null) {
                            "${String.format("%.1f", analysis.statistics.averagePeriodDuration)} days"
                        } else if (analysis.lastRecordedPeriodStart != null) {
                            "${analysis.effectivePeriodDurationDays}d baseline"
                        } else {
                            "—"
                        },
                        subtitle = analysis.lastRecordedPeriodStart?.let {
                            "Last: ${DateUtils.formatShortMonthDay(it)}"
                        } ?: "No records yet",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Current Estimated Phase & Confidence Card
            item {
                CycleCareCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Spa,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Estimated Phase & Confidence",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = analysis.currentPhase.summary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    analysis.nextPrediction?.let { pred ->
                        Spacer(modifier = Modifier.height(10.dp))
                        val badgeColor = when (pred.confidence) {
                            PredictionConfidence.MODERATE -> MaterialTheme.colorScheme.primaryContainer
                            PredictionConfidence.PRELIMINARY -> MaterialTheme.colorScheme.surfaceVariant
                            PredictionConfidence.LIMITED_RELIABILITY -> MaterialTheme.colorScheme.secondaryContainer
                        }
                        Surface(
                            color = badgeColor,
                            shape = MaterialTheme.shapes.small
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "Prediction Confidence: ${pred.confidence.label}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = pred.confidence.explanation,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Today's Logged Symptoms Card
            item {
                CycleCareCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Today's Logged Symptoms",
                            style = MaterialTheme.typography.titleMedium
                        )
                        TextButton(onClick = onLogSymptomsClick) {
                            Text(if (todaySymptoms.isEmpty()) "Log Today" else "Edit")
                        }
                    }
                    if (todaySymptoms.isEmpty() && todayWellness == null) {
                        Text(
                            text = "No symptoms or wellness metrics logged for today yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        if (todaySymptoms.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                todaySymptoms.forEach { symptom ->
                                    AssistChip(
                                        onClick = onLogSymptomsClick,
                                        label = {
                                            Text("${symptom.symptomType.label} • ${symptom.symptomIntensity.label}")
                                        }
                                    )
                                }
                            }
                        }
                        todayWellness?.let { wellness ->
                            Spacer(modifier = Modifier.height(8.dp))
                            val metrics = buildList {
                                wellness.sleepQuality?.let { add("Sleep $it/5") }
                                wellness.energyLevel?.let { add("Energy $it/5") }
                                wellness.appetite?.let { add("Appetite: ${it.label}") }
                                wellness.flowIntensity?.let { add("Flow: ${it.label}") }
                            }
                            if (metrics.isNotEmpty()) {
                                Text(
                                    text = metrics.joinToString("  •  "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (wellness.notes.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "\"${wellness.notes}\"",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(8.dp)) }
        }
    }

    if (showConfirmDatePicker) {
        CycleCareDatePickerDialog(
            initialDate = analysis.nextPrediction?.predictedStartDate?.takeIf { !it.isAfter(today) } ?: today,
            maxDate = today,
            onDateSelected = { onConfirmPeriodStarted(it) },
            onDismiss = { showConfirmDatePicker = false }
        )
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(64.dp)
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.size(36.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun MetricSummaryCard(
    icon: ImageVector,
    title: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    CycleCareCard(modifier = modifier, tonal = true) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
