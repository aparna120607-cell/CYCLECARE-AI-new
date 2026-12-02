package com.example.domain.model

import kotlinx.serialization.Serializable
import java.time.LocalDate

@Serializable
enum class FlowIntensity(val label: String, val level: Int) {
    SPOTTING("Spotting", 1),
    LIGHT("Light", 2),
    MEDIUM("Medium", 3),
    HEAVY("Heavy", 4)
}

@Serializable
enum class CycleRegularity(val label: String, val description: String) {
    REGULAR("Regular", "Cycles usually vary by only a few days."),
    SOMEWHAT_IRREGULAR("Somewhat irregular", "Cycles sometimes shift by a week or more."),
    IRREGULAR("Irregular", "Cycle lengths vary significantly from month to month."),
    NOT_SURE("Not sure", "Still learning my personal cycle pattern.")
}

@Serializable
enum class PredictionMethod(val label: String, val description: String) {
    MEDIAN_RECENT("Median of recent cycles", "Uses your latest start date plus the median of recent valid cycles (recommended)."),
    MEAN_ALL("Average of valid cycles", "Uses your latest start date plus the mean of all valid recorded cycles."),
    USER_CONFIGURED("Personal baseline length", "Uses your configured average cycle length from settings.")
}

@Serializable
enum class PredictionConfidence(val label: String, val explanation: String) {
    PRELIMINARY(
        "Preliminary",
        "Insufficient historical information yet. Log at least 2 completed cycles for pattern-based estimates."
    ),
    MODERATE(
        "Moderate",
        "Based on usable and reasonably consistent recorded cycle history. Natural variation can still occur."
    ),
    LIMITED_RELIABILITY(
        "Limited reliability",
        "Your recorded cycles show higher variability or irregular intervals, so prediction intervals are wider."
    )
}

@Serializable
enum class CyclePhase(val label: String, val summary: String) {
    MENSTRUAL(
        "Menstrual Phase",
        "Estimated bleeding days at the start of your cycle."
    ),
    FOLLICULAR(
        "Follicular Phase",
        "Estimated post-period phase as the body prepares for mid-cycle."
    ),
    ESTIMATED_OVULATORY_WINDOW(
        "Estimated Ovulatory Window",
        "Calendar-based mid-cycle estimate only. Does not confirm ovulation or replace contraception."
    ),
    LUTEAL(
        "Luteal Phase",
        "Estimated second half of the cycle leading up to your next predicted period."
    ),
    UNKNOWN(
        "Getting Started",
        "Log your last period start date to view estimated cycle phases."
    )
}

@Serializable
enum class SymptomCategory(val label: String) {
    PHYSICAL("Physical"),
    EMOTIONAL("Emotional")
}

@Serializable
enum class SymptomType(val label: String, val category: SymptomCategory, val isPainSymptom: Boolean = false) {
    // Physical
    CRAMPS("Cramps", SymptomCategory.PHYSICAL, isPainSymptom = true),
    HEADACHE("Headache", SymptomCategory.PHYSICAL, isPainSymptom = true),
    BLOATING("Bloating", SymptomCategory.PHYSICAL),
    ACNE("Acne", SymptomCategory.PHYSICAL),
    BREAST_TENDERNESS("Breast tenderness", SymptomCategory.PHYSICAL, isPainSymptom = true),
    BACK_PAIN("Back pain", SymptomCategory.PHYSICAL, isPainSymptom = true),
    FATIGUE("Fatigue", SymptomCategory.PHYSICAL),
    NAUSEA("Nausea", SymptomCategory.PHYSICAL),
    BODY_PAIN("Body pain", SymptomCategory.PHYSICAL, isPainSymptom = true),

    // Emotional
    HAPPY("Happy", SymptomCategory.EMOTIONAL),
    SAD("Sad", SymptomCategory.EMOTIONAL),
    IRRITABLE("Irritable", SymptomCategory.EMOTIONAL),
    ANXIOUS("Anxious", SymptomCategory.EMOTIONAL),
    STRESSED("Stressed", SymptomCategory.EMOTIONAL),
    CALM("Calm", SymptomCategory.EMOTIONAL),
    EMOTIONAL("Emotional", SymptomCategory.EMOTIONAL)
}

@Serializable
enum class SymptomIntensity(val label: String, val score: Int) {
    MILD("Mild", 1),
    MODERATE("Moderate", 2),
    SEVERE("Severe", 3)
}

@Serializable
enum class AppetiteLevel(val label: String) {
    LOW("Low"),
    NORMAL("Normal"),
    INCREASED("Increased"),
    CRAVINGS("Cravings")
}

@Serializable
enum class ReminderType(val label: String, val defaultTime: String) {
    UPCOMING_PERIOD("Upcoming predicted period", "09:00"),
    DAILY_SYMPTOM("Daily symptom logging", "20:00"),
    PERIOD_CONFIRMATION("Period start confirmation", "10:00"),
    CUSTOM("Custom personal reminder", "18:00")
}

@Serializable
enum class ThemeMode(val label: String) {
    SYSTEM("System default"),
    LIGHT("Light"),
    DARK("Dark")
}

@Serializable
enum class FirstDayOfWeekOption(val label: String) {
    SUNDAY("Sunday"),
    MONDAY("Monday")
}

@Serializable
enum class CycleTrend(val label: String) {
    NOT_ENOUGH_DATA("Not enough data"),
    STEADY("Steady"),
    LENGTHENING("Slightly lengthening"),
    SHORTENING("Slightly shortening"),
    VARIABLE("Variable")
}

data class CycleLengthRecord(
    val cycleNumber: Int,
    val startDate: LocalDate,
    val nextStartDate: LocalDate,
    val lengthDays: Int,
    val periodDurationDays: Int?,
    val isValidForStats: Boolean
)

data class CycleStatistics(
    val totalRecordedPeriods: Int,
    val completedCycleCount: Int,
    val validCycleCount: Int,
    val meanCycleLength: Double?,
    val medianCycleLength: Double?,
    val minCycleLength: Int?,
    val maxCycleLength: Int?,
    val standardDeviation: Double?,
    val recentTrend: CycleTrend,
    val averagePeriodDuration: Double?
)

data class PredictionInterval(
    val earliestDate: LocalDate,
    val latestDate: LocalDate,
    val plusMinusDays: Int
)

data class PeriodPrediction(
    val predictedStartDate: LocalDate,
    val predictedEndDate: LocalDate,
    val interval: PredictionInterval,
    val estimatedOvulationDate: LocalDate?,
    val estimatedFertileWindowStart: LocalDate?,
    val estimatedFertileWindowEnd: LocalDate?,
    val confidence: PredictionConfidence,
    val methodUsed: PredictionMethod,
    val basisCycleLengthDays: Int
)

data class CycleAnalysisResult(
    val currentCycleDay: Int?,
    val currentPhase: CyclePhase,
    val daysUntilNextPeriod: Int?,
    val lastRecordedPeriodStart: LocalDate?,
    val lastRecordedPeriodEnd: LocalDate?,
    val isOngoingPeriod: Boolean,
    val needsPeriodStartConfirmation: Boolean,
    val effectiveCycleLengthDays: Int,
    val effectivePeriodDurationDays: Int,
    val statistics: CycleStatistics,
    val nextPrediction: PeriodPrediction?,
    val futurePredictions: List<PeriodPrediction>,
    val cycleHistory: List<CycleLengthRecord>
)

data class DayCycleStatus(
    val date: LocalDate,
    val isActualPeriod: Boolean,
    val isPredictedPeriod: Boolean,
    val isEstimatedOvulation: Boolean,
    val isEstimatedFertileWindow: Boolean,
    val isToday: Boolean,
    val cycleDay: Int?,
    val estimatedPhase: CyclePhase,
    val isEstimateOnly: Boolean
)
