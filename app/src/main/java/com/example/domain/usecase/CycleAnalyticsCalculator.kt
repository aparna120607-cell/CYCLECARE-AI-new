package com.example.domain.usecase

import com.example.data.database.entity.DailyWellnessEntity
import com.example.data.database.entity.PeriodEntity
import com.example.data.database.entity.SymptomEntity
import com.example.domain.model.CycleAnalysisResult
import com.example.domain.model.CyclePhase
import com.example.domain.model.SymptomCategory
import com.example.domain.model.SymptomType
import com.example.domain.prediction.CyclePredictionEngine
import java.time.YearMonth

data class SymptomFrequencyStat(
    val symptomType: SymptomType,
    val count: Int,
    val averageIntensityScore: Double
)

data class PhaseSymptomStat(
    val phase: CyclePhase,
    val totalLoggedCount: Int,
    val topSymptoms: List<Pair<SymptomType, Int>>
)

data class MoodPatternStat(
    val moodType: SymptomType,
    val count: Int,
    val percentage: Float
)

data class PainTrendPoint(
    val month: YearMonth,
    val averageIntensity: Double,
    val entryCount: Int
)

data class MonthlySummary(
    val month: YearMonth,
    val periodDaysCount: Int,
    val symptomEntriesCount: Int,
    val topSymptom: SymptomType?,
    val avgSleep: Double?,
    val avgEnergy: Double?
)

data class InsightsReport(
    val topSymptoms: List<SymptomFrequencyStat>,
    val symptomsByPhase: List<PhaseSymptomStat>,
    val moodPatterns: List<MoodPatternStat>,
    val painTrends: List<PainTrendPoint>,
    val monthlySummaries: List<MonthlySummary>
)

object CycleAnalyticsCalculator {

    fun buildInsightsReport(
        periods: List<PeriodEntity>,
        symptoms: List<SymptomEntity>,
        wellnessEntries: List<DailyWellnessEntity>,
        analysis: CycleAnalysisResult
    ): InsightsReport {
        val topSymptoms = symptoms
            .groupBy { it.symptomType }
            .map { (type, entries) ->
                SymptomFrequencyStat(
                    symptomType = type,
                    count = entries.size,
                    averageIntensityScore = entries.map { it.symptomIntensity.score }.average()
                )
            }
            .sortedByDescending { it.count }

        val phaseBuckets = mutableMapOf<CyclePhase, MutableList<SymptomEntity>>()
        for (symptom in symptoms) {
            val status = CyclePredictionEngine.getDayStatus(symptom.date, periods, analysis)
            if (status.estimatedPhase != CyclePhase.UNKNOWN) {
                phaseBuckets.getOrPut(status.estimatedPhase) { mutableListOf() }.add(symptom)
            }
        }
        val symptomsByPhase = listOf(
            CyclePhase.MENSTRUAL,
            CyclePhase.FOLLICULAR,
            CyclePhase.ESTIMATED_OVULATORY_WINDOW,
            CyclePhase.LUTEAL
        ).mapNotNull { phase ->
            val list = phaseBuckets[phase]
            if (list.isNullOrEmpty()) null
            else {
                val topForPhase = list.groupBy { it.symptomType }
                    .mapValues { it.value.size }
                    .entries
                    .sortedByDescending { it.value }
                    .take(3)
                    .map { it.key to it.value }
                PhaseSymptomStat(
                    phase = phase,
                    totalLoggedCount = list.size,
                    topSymptoms = topForPhase
                )
            }
        }

        val emotionalEntries = symptoms.filter { it.symptomType.category == SymptomCategory.EMOTIONAL }
        val totalMoods = emotionalEntries.size.coerceAtLeast(1)
        val moodPatterns = emotionalEntries
            .groupBy { it.symptomType }
            .map { (type, list) ->
                MoodPatternStat(
                    moodType = type,
                    count = list.size,
                    percentage = list.size.toFloat() / totalMoods.toFloat()
                )
            }
            .sortedByDescending { it.count }

        val painEntries = symptoms.filter { it.symptomType.isPainSymptom }
        val painTrends = painEntries
            .groupBy { YearMonth.from(it.date) }
            .entries
            .sortedBy { it.key }
            .takeLast(6)
            .map { (month, list) ->
                PainTrendPoint(
                    month = month,
                    averageIntensity = list.map { it.symptomIntensity.score }.average(),
                    entryCount = list.size
                )
            }

        val monthsSet = sortedSetOf<YearMonth>(compareByDescending { it })
        periods.forEach { monthsSet.add(YearMonth.from(it.startDate)) }
        symptoms.forEach { monthsSet.add(YearMonth.from(it.date)) }
        wellnessEntries.forEach { monthsSet.add(YearMonth.from(it.date)) }

        val monthlySummaries = monthsSet.take(6).map { month ->
            val monthStart = month.atDay(1)
            val monthEnd = month.atEndOfMonth()

            var periodDays = 0
            for (p in periods) {
                val pEnd = p.endDate ?: p.startDate
                val overlapStart = if (p.startDate.isAfter(monthStart)) p.startDate else monthStart
                val overlapEnd = if (pEnd.isBefore(monthEnd)) pEnd else monthEnd
                if (!overlapEnd.isBefore(overlapStart)) {
                    periodDays += (overlapEnd.toEpochDay() - overlapStart.toEpochDay()).toInt() + 1
                }
            }

            val monthSymptoms = symptoms.filter { YearMonth.from(it.date) == month }
            val topSymptom = monthSymptoms.groupBy { it.symptomType }
                .maxByOrNull { it.value.size }?.key

            val monthWellness = wellnessEntries.filter { YearMonth.from(it.date) == month }
            val sleeps = monthWellness.mapNotNull { it.sleepQuality }
            val energies = monthWellness.mapNotNull { it.energyLevel }

            MonthlySummary(
                month = month,
                periodDaysCount = periodDays,
                symptomEntriesCount = monthSymptoms.size,
                topSymptom = topSymptom,
                avgSleep = if (sleeps.isNotEmpty()) sleeps.average() else null,
                avgEnergy = if (energies.isNotEmpty()) energies.average() else null
            )
        }

        return InsightsReport(
            topSymptoms = topSymptoms,
            symptomsByPhase = symptomsByPhase,
            moodPatterns = moodPatterns,
            painTrends = painTrends,
            monthlySummaries = monthlySummaries
        )
    }
}
