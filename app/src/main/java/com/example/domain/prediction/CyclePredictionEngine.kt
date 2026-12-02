package com.example.domain.prediction

import com.example.data.database.entity.CycleSettingsEntity
import com.example.data.database.entity.PeriodEntity
import com.example.domain.model.CycleAnalysisResult
import com.example.domain.model.CycleLengthRecord
import com.example.domain.model.CyclePhase
import com.example.domain.model.CycleRegularity
import com.example.domain.model.CycleStatistics
import com.example.domain.model.CycleTrend
import com.example.domain.model.DayCycleStatus
import com.example.domain.model.PeriodPrediction
import com.example.domain.model.PredictionConfidence
import com.example.domain.model.PredictionInterval
import com.example.domain.model.PredictionMethod
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.ceil
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Pure, deterministic statistical menstrual cycle prediction engine.
 * Never uses generative AI or random numbers.
 */
object CyclePredictionEngine {

    private const val MIN_VALID_CYCLE_DAYS = 15
    private const val MAX_VALID_CYCLE_DAYS = 90
    private const val RECENT_CYCLE_WINDOW = 6
    private const val DEFAULT_LUTEAL_OFFSET_DAYS = 14L

    fun analyze(
        periods: List<PeriodEntity>,
        settings: CycleSettingsEntity,
        today: LocalDate = LocalDate.now(),
        futureCyclesToProject: Int = 6
    ): CycleAnalysisResult {
        val sortedPeriods = periods.sortedBy { it.startDate }

        val cycleHistory = calculateCycleHistory(sortedPeriods)
        val validCycleLengths = cycleHistory.filter { it.isValidForStats }.map { it.lengthDays }

        val durations = sortedPeriods.mapNotNull { period ->
            period.endDate?.let { end ->
                val days = ChronoUnit.DAYS.between(period.startDate, end).toInt() + 1
                if (days in 1..30) days else null
            }
        }

        val meanCycle = if (validCycleLengths.isNotEmpty()) {
            validCycleLengths.average()
        } else {
            null
        }
        val medianCycle = calculateMedian(validCycleLengths)
        val minCycle = validCycleLengths.minOrNull()
        val maxCycle = validCycleLengths.maxOrNull()
        val stdDev = calculateSampleStdDev(validCycleLengths)
        val trend = calculateTrend(validCycleLengths, stdDev)
        val avgDuration = if (durations.isNotEmpty()) durations.average() else null

        val statistics = CycleStatistics(
            totalRecordedPeriods = sortedPeriods.size,
            completedCycleCount = cycleHistory.size,
            validCycleCount = validCycleLengths.size,
            meanCycleLength = meanCycle,
            medianCycleLength = medianCycle,
            minCycleLength = minCycle,
            maxCycleLength = maxCycle,
            standardDeviation = stdDev,
            recentTrend = trend,
            averagePeriodDuration = avgDuration
        )

        val effectiveCycleLength = determineEffectiveCycleLength(
            validCycleLengths = validCycleLengths,
            settings = settings,
            meanCycle = meanCycle
        ).coerceIn(MIN_VALID_CYCLE_DAYS, MAX_VALID_CYCLE_DAYS)

        val effectivePeriodDuration = (avgDuration?.roundToInt() ?: settings.averagePeriodDuration)
            .coerceIn(1, 15)

        val latestPeriod = sortedPeriods.lastOrNull()
        if (latestPeriod == null) {
            return CycleAnalysisResult(
                currentCycleDay = null,
                currentPhase = CyclePhase.UNKNOWN,
                daysUntilNextPeriod = null,
                lastRecordedPeriodStart = null,
                lastRecordedPeriodEnd = null,
                isOngoingPeriod = false,
                needsPeriodStartConfirmation = false,
                effectiveCycleLengthDays = effectiveCycleLength,
                effectivePeriodDurationDays = effectivePeriodDuration,
                statistics = statistics,
                nextPrediction = null,
                futurePredictions = emptyList(),
                cycleHistory = cycleHistory
            )
        }

        val confidence = determineConfidence(
            validCycleLengths = validCycleLengths,
            stdDev = stdDev,
            regularity = settings.cycleRegularity
        )

        val plusMinusDays = determinePredictionIntervalDays(
            validCycleLengths = validCycleLengths,
            stdDev = stdDev,
            regularity = settings.cycleRegularity
        )

        val hasSufficientHistoryForOvulation = validCycleLengths.size >= 2

        val futurePredictions = buildList {
            for (cycleIndex in 1..futureCyclesToProject.coerceAtLeast(1)) {
                val predictedStart = latestPeriod.startDate.plusDays(
                    effectiveCycleLength.toLong() * cycleIndex
                )
                val predictedEnd = predictedStart.plusDays((effectivePeriodDuration - 1).toLong())
                val ovulationDate = if (hasSufficientHistoryForOvulation && effectiveCycleLength >= 20) {
                    val prevStart = latestPeriod.startDate.plusDays(
                        effectiveCycleLength.toLong() * (cycleIndex - 1)
                    )
                    val candidateOv = predictedStart.minusDays(DEFAULT_LUTEAL_OFFSET_DAYS)
                    if (candidateOv.isAfter(prevStart.plusDays(effectivePeriodDuration.toLong()))) {
                        candidateOv
                    } else null
                } else null

                add(
                    PeriodPrediction(
                        predictedStartDate = predictedStart,
                        predictedEndDate = predictedEnd,
                        interval = PredictionInterval(
                            earliestDate = predictedStart.minusDays(plusMinusDays.toLong()),
                            latestDate = predictedStart.plusDays(plusMinusDays.toLong()),
                            plusMinusDays = plusMinusDays
                        ),
                        estimatedOvulationDate = ovulationDate,
                        estimatedFertileWindowStart = ovulationDate?.minusDays(4),
                        estimatedFertileWindowEnd = ovulationDate?.plusDays(1),
                        confidence = confidence,
                        methodUsed = settings.predictionMethod,
                        basisCycleLengthDays = effectiveCycleLength
                    )
                )
            }
        }

        val nextPrediction = futurePredictions.firstOrNull()

        val daysSinceLatestStart = ChronoUnit.DAYS.between(latestPeriod.startDate, today).toInt()
        val currentCycleDay = if (daysSinceLatestStart >= 0) daysSinceLatestStart + 1 else null

        val isOngoingPeriod = when {
            latestPeriod.endDate != null -> !today.isBefore(latestPeriod.startDate) &&
                !today.isAfter(latestPeriod.endDate)
            else -> currentCycleDay != null && currentCycleDay in 1..effectivePeriodDuration
        }

        val daysUntilNext = nextPrediction?.let {
            ChronoUnit.DAYS.between(today, it.predictedStartDate).toInt()
        }

        val needsConfirmation = nextPrediction != null &&
            !today.isBefore(nextPrediction.predictedStartDate) &&
            !isOngoingPeriod

        val currentPhase = estimatePhaseForDay(
            date = today,
            latestPeriod = latestPeriod,
            effectiveCycleLength = effectiveCycleLength,
            effectivePeriodDuration = effectivePeriodDuration,
            nextPrediction = nextPrediction
        )

        return CycleAnalysisResult(
            currentCycleDay = currentCycleDay,
            currentPhase = currentPhase,
            daysUntilNextPeriod = daysUntilNext,
            lastRecordedPeriodStart = latestPeriod.startDate,
            lastRecordedPeriodEnd = latestPeriod.endDate,
            isOngoingPeriod = isOngoingPeriod,
            needsPeriodStartConfirmation = needsConfirmation,
            effectiveCycleLengthDays = effectiveCycleLength,
            effectivePeriodDurationDays = effectivePeriodDuration,
            statistics = statistics,
            nextPrediction = nextPrediction,
            futurePredictions = futurePredictions,
            cycleHistory = cycleHistory
        )
    }

    fun calculateCycleHistory(sortedPeriods: List<PeriodEntity>): List<CycleLengthRecord> {
        if (sortedPeriods.size < 2) return emptyList()
        val records = mutableListOf<CycleLengthRecord>()
        for (i in 0 until sortedPeriods.lastIndex) {
            val current = sortedPeriods[i]
            val next = sortedPeriods[i + 1]
            val lengthDays = ChronoUnit.DAYS.between(current.startDate, next.startDate).toInt()
            val durationDays = current.endDate?.let { end ->
                ChronoUnit.DAYS.between(current.startDate, end).toInt() + 1
            }
            val isValid = lengthDays in MIN_VALID_CYCLE_DAYS..MAX_VALID_CYCLE_DAYS
            records.add(
                CycleLengthRecord(
                    cycleNumber = i + 1,
                    startDate = current.startDate,
                    nextStartDate = next.startDate,
                    lengthDays = lengthDays,
                    periodDurationDays = durationDays,
                    isValidForStats = isValid
                )
            )
        }
        return records
    }

    fun calculateMedian(values: List<Int>): Double? {
        if (values.isEmpty()) return null
        val sorted = values.sorted()
        val mid = sorted.size / 2
        return if (sorted.size % 2 == 1) {
            sorted[mid].toDouble()
        } else {
            (sorted[mid - 1] + sorted[mid]) / 2.0
        }
    }

    fun calculateSampleStdDev(values: List<Int>): Double? {
        if (values.size < 2) return null
        val mean = values.average()
        val sumSquaredDiff = values.sumOf { (it - mean) * (it - mean) }
        return sqrt(sumSquaredDiff / (values.size - 1))
    }

    private fun calculateTrend(validCycles: List<Int>, stdDev: Double?): CycleTrend {
        if (validCycles.size < 2) return CycleTrend.NOT_ENOUGH_DATA
        if (validCycles.size >= 4) {
            val recentAvg = validCycles.takeLast(3).average()
            val earlierAvg = validCycles.dropLast(3).average()
            val diff = recentAvg - earlierAvg
            if (diff >= 2.0) return CycleTrend.LENGTHENING
            if (diff <= -2.0) return CycleTrend.SHORTENING
        }
        return if ((stdDev ?: 0.0) > 4.0) CycleTrend.VARIABLE else CycleTrend.STEADY
    }

    private fun determineEffectiveCycleLength(
        validCycleLengths: List<Int>,
        settings: CycleSettingsEntity,
        meanCycle: Double?
    ): Int {
        if (validCycleLengths.isEmpty()) {
            return settings.averageCycleLength
        }
        return when (settings.predictionMethod) {
            PredictionMethod.MEDIAN_RECENT -> {
                val recent = validCycleLengths.takeLast(RECENT_CYCLE_WINDOW)
                (calculateMedian(recent) ?: settings.averageCycleLength.toDouble()).roundToInt()
            }
            PredictionMethod.MEAN_ALL -> {
                (meanCycle ?: settings.averageCycleLength.toDouble()).roundToInt()
            }
            PredictionMethod.USER_CONFIGURED -> {
                settings.averageCycleLength
            }
        }
    }

    private fun determineConfidence(
        validCycleLengths: List<Int>,
        stdDev: Double?,
        regularity: CycleRegularity
    ): PredictionConfidence {
        if (validCycleLengths.size < 2) {
            return PredictionConfidence.PRELIMINARY
        }
        val minVal = validCycleLengths.minOrNull() ?: 0
        val maxVal = validCycleLengths.maxOrNull() ?: 0
        val spread = maxVal - minVal
        val sd = stdDev ?: 0.0
        return if (sd > 4.0 || spread > 10 || regularity == CycleRegularity.IRREGULAR) {
            PredictionConfidence.LIMITED_RELIABILITY
        } else {
            PredictionConfidence.MODERATE
        }
    }

    private fun determinePredictionIntervalDays(
        validCycleLengths: List<Int>,
        stdDev: Double?,
        regularity: CycleRegularity
    ): Int {
        if (validCycleLengths.size < 2) {
            return if (regularity == CycleRegularity.IRREGULAR) 5 else 3
        }
        val sd = stdDev ?: 2.0
        return ceil(sd).toInt().coerceIn(1, 10)
    }

    fun getDayStatus(
        date: LocalDate,
        periods: List<PeriodEntity>,
        analysis: CycleAnalysisResult,
        today: LocalDate = LocalDate.now()
    ): DayCycleStatus {
        val sortedPeriods = periods.sortedBy { it.startDate }

        val matchingActualPeriod = sortedPeriods.firstOrNull { period ->
            val effectiveEnd = period.endDate
                ?: period.startDate.plusDays((analysis.effectivePeriodDurationDays - 1).toLong())
            !date.isBefore(period.startDate) && !date.isAfter(effectiveEnd)
        }

        val isActualPeriod = matchingActualPeriod != null

        val isPredictedPeriod = !isActualPeriod && analysis.futurePredictions.any { pred ->
            !date.isBefore(pred.predictedStartDate) && !date.isAfter(pred.predictedEndDate)
        }

        val isEstimatedOvulation = !isActualPeriod && analysis.futurePredictions.any { pred ->
            pred.estimatedOvulationDate == date
        }

        val isEstimatedFertileWindow = !isActualPeriod && analysis.futurePredictions.any { pred ->
            val start = pred.estimatedFertileWindowStart
            val end = pred.estimatedFertileWindowEnd
            start != null && end != null && !date.isBefore(start) && !date.isAfter(end)
        }

        // Determine cycle day relative to the period start immediately on or before `date`
        val anchorPeriod = sortedPeriods.lastOrNull { !it.startDate.isAfter(date) }
        val cycleDay = anchorPeriod?.let {
            val rawDay = ChronoUnit.DAYS.between(it.startDate, date).toInt() + 1
            val len = analysis.effectiveCycleLengthDays.coerceAtLeast(15)
            if (rawDay <= len) {
                rawDay
            } else {
                ((rawDay - 1) % len) + 1
            }
        }

        val estimatedPhase = when {
            isActualPeriod -> CyclePhase.MENSTRUAL
            isPredictedPeriod -> CyclePhase.MENSTRUAL
            isEstimatedOvulation || isEstimatedFertileWindow -> CyclePhase.ESTIMATED_OVULATORY_WINDOW
            anchorPeriod != null && cycleDay != null -> {
                val len = analysis.effectiveCycleLengthDays
                val ovDay = (len - 14).coerceAtLeast(analysis.effectivePeriodDurationDays + 2)
                when {
                    cycleDay <= analysis.effectivePeriodDurationDays -> CyclePhase.MENSTRUAL
                    cycleDay in (ovDay - 2)..(ovDay + 1) -> CyclePhase.ESTIMATED_OVULATORY_WINDOW
                    cycleDay < ovDay - 2 -> CyclePhase.FOLLICULAR
                    else -> CyclePhase.LUTEAL
                }
            }
            else -> CyclePhase.UNKNOWN
        }

        val isEstimateOnly = !isActualPeriod &&
            (isPredictedPeriod || isEstimatedOvulation || isEstimatedFertileWindow ||
                (anchorPeriod != null && date.isAfter(
                    anchorPeriod.endDate
                        ?: anchorPeriod.startDate.plusDays((analysis.effectivePeriodDurationDays - 1).toLong())
                )))

        return DayCycleStatus(
            date = date,
            isActualPeriod = isActualPeriod,
            isPredictedPeriod = isPredictedPeriod,
            isEstimatedOvulation = isEstimatedOvulation,
            isEstimatedFertileWindow = isEstimatedFertileWindow,
            isToday = date == today,
            cycleDay = cycleDay,
            estimatedPhase = estimatedPhase,
            isEstimateOnly = isEstimateOnly
        )
    }

    private fun estimatePhaseForDay(
        date: LocalDate,
        latestPeriod: PeriodEntity,
        effectiveCycleLength: Int,
        effectivePeriodDuration: Int,
        nextPrediction: PeriodPrediction?
    ): CyclePhase {
        val actualEnd = latestPeriod.endDate
            ?: latestPeriod.startDate.plusDays((effectivePeriodDuration - 1).toLong())
        if (!date.isBefore(latestPeriod.startDate) && !date.isAfter(actualEnd)) {
            return CyclePhase.MENSTRUAL
        }

        if (nextPrediction != null) {
            val ovStart = nextPrediction.estimatedFertileWindowStart
            val ovEnd = nextPrediction.estimatedFertileWindowEnd
            if (ovStart != null && ovEnd != null && !date.isBefore(ovStart) && !date.isAfter(ovEnd)) {
                return CyclePhase.ESTIMATED_OVULATORY_WINDOW
            }
            val ovCenter = nextPrediction.estimatedOvulationDate
                ?: nextPrediction.predictedStartDate.minusDays(DEFAULT_LUTEAL_OFFSET_DAYS)
            if (!date.isBefore(ovCenter.minusDays(2)) && !date.isAfter(ovCenter.plusDays(1))) {
                return CyclePhase.ESTIMATED_OVULATORY_WINDOW
            }
            return if (date.isBefore(ovCenter)) {
                CyclePhase.FOLLICULAR
            } else {
                CyclePhase.LUTEAL
            }
        }

        val dayInCycle = ChronoUnit.DAYS.between(latestPeriod.startDate, date).toInt() + 1
        val ovDay = (effectiveCycleLength - 14).coerceAtLeast(effectivePeriodDuration + 2)
        return when {
            dayInCycle <= effectivePeriodDuration -> CyclePhase.MENSTRUAL
            dayInCycle in (ovDay - 2)..(ovDay + 1) -> CyclePhase.ESTIMATED_OVULATORY_WINDOW
            dayInCycle < ovDay -> CyclePhase.FOLLICULAR
            else -> CyclePhase.LUTEAL
        }
    }
}
