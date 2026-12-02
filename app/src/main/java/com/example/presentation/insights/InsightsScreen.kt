package com.example.presentation.insights

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.CycleLengthRecord
import com.example.domain.usecase.SymptomFrequencyStat
import com.example.presentation.CycleCareUiState
import com.example.ui.components.CycleCareCard
import com.example.ui.theme.LocalCycleSemanticColors
import com.example.utils.DateUtils

@Composable
fun InsightsScreen(
    uiState: CycleCareUiState,
    modifier: Modifier = Modifier
) {
    val stats = uiState.analysis.statistics
    val insights = uiState.insights
    val semantics = LocalCycleSemanticColors.current

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize()
                .testTag("insights_list"),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(
                    text = "Cycle & Health Insights",
                    style = MaterialTheme.typography.headlineLarge
                )
            }

            // Editorial Wellness Banner
            item {
                Image(
                    painter = painterResource(id = R.drawable.img_wellness_banner),
                    contentDescription = "CycleCare botanical wellness artwork",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(124.dp)
                        .clip(MaterialTheme.shapes.large)
                )
            }

            // Cycle Analytics Summary Grid
            item {
                CycleCareCard {
                    Text("Cycle Analytics", style = MaterialTheme.typography.titleLarge)
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StatTile(
                            label = "Average Cycle",
                            value = stats.meanCycleLength?.let { "${String.format("%.1f", it)} d" } ?: "—",
                            modifier = Modifier.weight(1f)
                        )
                        StatTile(
                            label = "Median Cycle",
                            value = stats.medianCycleLength?.let { "${String.format("%.1f", it)} d" } ?: "—",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StatTile(
                            label = "Shortest",
                            value = stats.minCycleLength?.let { "$it d" } ?: "—",
                            modifier = Modifier.weight(1f)
                        )
                        StatTile(
                            label = "Longest",
                            value = stats.maxCycleLength?.let { "$it d" } ?: "—",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StatTile(
                            label = "Variability (SD)",
                            value = stats.standardDeviation?.let { "±${String.format("%.1f", it)} d" } ?: "—",
                            modifier = Modifier.weight(1f)
                        )
                        StatTile(
                            label = "Avg Period",
                            value = stats.averagePeriodDuration?.let { "${String.format("%.1f", it)} d" } ?: "—",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Recent cycle trend: ${stats.recentTrend.label}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }

            // Cycle Length Trend Line Chart
            item {
                val validHistory = uiState.analysis.cycleHistory.filter { it.isValidForStats }
                CycleCareCard {
                    Text("Cycle Length Trend", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(6.dp))
                    if (validHistory.size < 2) {
                        EmptyInsightHint("Log at least 3 period start dates (2 completed cycles) to visualize cycle length trends.")
                    } else {
                        CycleLengthLineChart(
                            records = validHistory.takeLast(8),
                            lineColor = semantics.chartLine,
                            fillColor = semantics.chartFill,
                            gridColor = MaterialTheme.colorScheme.outlineVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            validHistory.takeLast(8).forEach { rec ->
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "${rec.lengthDays}d",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = DateUtils.formatShortMonthDay(rec.startDate),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Symptom Frequency Bar Chart
            item {
                CycleCareCard {
                    Text("Most Frequently Reported Symptoms", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    if (insights.topSymptoms.isEmpty()) {
                        EmptyInsightHint("No symptoms logged yet. Record physical or emotional symptoms in the Track tab.")
                    } else {
                        val topFive = insights.topSymptoms.take(5)
                        SymptomFrequencyBarChart(
                            stats = topFive,
                            barColor = semantics.actualPeriod
                        )
                    }
                }
            }

            // Symptom Frequency by Cycle Phase
            item {
                CycleCareCard {
                    Text("Symptoms by Estimated Phase", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    if (insights.symptomsByPhase.isEmpty()) {
                        EmptyInsightHint("Log both a period start date and symptoms to group symptoms by estimated cycle phase.")
                    } else {
                        insights.symptomsByPhase.forEach { phaseStat ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                shape = MaterialTheme.shapes.small
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = phaseStat.phase.label,
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Text(
                                            text = "${phaseStat.totalLoggedCount} entries",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    val summary = phaseStat.topSymptoms.joinToString(", ") {
                                        "${it.first.label} (${it.second})"
                                    }
                                    Text(
                                        text = summary,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Mood Patterns & Pain Intensity Trends
            item {
                CycleCareCard {
                    Text("Mood Patterns", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    if (insights.moodPatterns.isEmpty()) {
                        EmptyInsightHint("Log emotional symptoms (e.g., Calm, Happy, Irritable, Anxious) to view mood patterns.")
                    } else {
                        insights.moodPatterns.take(5).forEach { mood ->
                            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(mood.moodType.label, style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        "${mood.count}x (${(mood.percentage * 100).toInt()}%)",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                LinearProgressIndicator(
                                    progress = { mood.percentage },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Pain Intensity Trends", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    if (insights.painTrends.isEmpty()) {
                        EmptyInsightHint("Log pain-related symptoms (cramps, headache, back or body pain) to track intensity over time.")
                    } else {
                        insights.painTrends.forEach { pt ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = DateUtils.formatShortMonthYear(pt.month),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Text(
                                    text = "Avg ${String.format("%.1f", pt.averageIntensity)}/3 (${pt.entryCount} logs)",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }
                }
            }

            // Monthly Summaries
            if (insights.monthlySummaries.isNotEmpty()) {
                item {
                    CycleCareCard {
                        Text("Monthly Summaries", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(8.dp))
                        insights.monthlySummaries.forEach { summary ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                shape = MaterialTheme.shapes.small
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = DateUtils.formatMonthYear(summary.month),
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    val items = buildList {
                                        add("${summary.periodDaysCount} period day(s)")
                                        add("${summary.symptomEntriesCount} symptom(s)")
                                        summary.topSymptom?.let { add("Top: ${it.label}") }
                                        summary.avgSleep?.let { add("Sleep: ${String.format("%.1f", it)}/5") }
                                        summary.avgEnergy?.let { add("Energy: ${String.format("%.1f", it)}/5") }
                                    }
                                    Text(
                                        text = items.joinToString(" • "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Non-diagnostic Note
            item {
                CycleCareCard(tonal = true) {
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "All insights are computed purely from your logged dates and entries. CycleCare does not diagnose medical conditions; consult a healthcare professional for persistent changes or severe pain.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(8.dp)) }
        }
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.small
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun EmptyInsightHint(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = Icons.Default.Analytics,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun CycleLengthLineChart(
    records: List<CycleLengthRecord>,
    lineColor: androidx.compose.ui.graphics.Color,
    fillColor: androidx.compose.ui.graphics.Color,
    gridColor: androidx.compose.ui.graphics.Color
) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(150.dp)
            .padding(vertical = 8.dp)
    ) {
        val values = records.map { it.lengthDays.toFloat() }
        val minVal = (values.minOrNull() ?: 20f) - 3f
        val maxVal = (values.maxOrNull() ?: 35f) + 3f
        val range = (maxVal - minVal).coerceAtLeast(1f)

        val leftPad = 12.dp.toPx()
        val rightPad = 12.dp.toPx()
        val topPad = 10.dp.toPx()
        val bottomPad = 10.dp.toPx()

        val chartW = size.width - leftPad - rightPad
        val chartH = size.height - topPad - bottomPad

        // Horizontal guide lines
        for (i in 0..2) {
            val y = topPad + (chartH / 2f) * i
            drawLine(
                color = gridColor,
                start = Offset(leftPad, y),
                end = Offset(size.width - rightPad, y),
                strokeWidth = 1.dp.toPx()
            )
        }

        val points = values.mapIndexed { index, v ->
            val x = if (values.size == 1) {
                leftPad + chartW / 2f
            } else {
                leftPad + (index.toFloat() / (values.size - 1)) * chartW
            }
            val normalized = (v - minVal) / range
            val y = topPad + chartH * (1f - normalized)
            Offset(x, y)
        }

        if (points.size >= 2) {
            val fillPath = Path().apply {
                moveTo(points.first().x, topPad + chartH)
                points.forEach { lineTo(it.x, it.y) }
                lineTo(points.last().x, topPad + chartH)
                close()
            }
            drawPath(path = fillPath, color = fillColor)

            val linePath = Path().apply {
                moveTo(points.first().x, points.first().y)
                for (i in 1 until points.size) {
                    lineTo(points[i].x, points[i].y)
                }
            }
            drawPath(
                path = linePath,
                color = lineColor,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        points.forEach { pt ->
            drawCircle(color = lineColor, radius = 5.dp.toPx(), center = pt)
            drawCircle(
                color = androidx.compose.ui.graphics.Color.White,
                radius = 2.5.dp.toPx(),
                center = pt
            )
        }
    }
}

@Composable
private fun SymptomFrequencyBarChart(
    stats: List<SymptomFrequencyStat>,
    barColor: androidx.compose.ui.graphics.Color
) {
    val maxCount = (stats.maxOfOrNull { it.count } ?: 1).coerceAtLeast(1)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        stats.forEach { item ->
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(item.symptomType.label, style = MaterialTheme.typography.bodyMedium)
                    Text(
                        text = "${item.count} log(s)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                val fraction = item.count.toFloat() / maxCount.toFloat()
                val trackColor = MaterialTheme.colorScheme.surfaceVariant
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(12.dp)
                ) {
                    drawRoundRect(
                        color = trackColor,
                        size = size,
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                    drawRoundRect(
                        color = barColor,
                        size = Size(size.width * fraction, size.height),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                }
            }
        }
    }
}
