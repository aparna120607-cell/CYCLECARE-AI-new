package com.example

import com.example.data.database.entity.CycleSettingsEntity
import com.example.data.database.entity.PeriodEntity
import com.example.domain.model.CycleRegularity
import com.example.domain.model.FlowIntensity
import com.example.domain.model.PredictionConfidence
import com.example.domain.model.PredictionMethod
import com.example.domain.prediction.CyclePredictionEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class CyclePredictionEngineTest {

    private fun period(start: LocalDate, end: LocalDate? = null, id: Long = 0): PeriodEntity =
        PeriodEntity(
            id = id,
            startDate = start,
            endDate = end,
            flowIntensity = FlowIntensity.MEDIUM
        )

    @Test
    fun `cycle length calculation matches consecutive start dates in non-leap year`() {
        // Prompt example: Jan 1, Jan 29, Feb 27, Mar 27, Apr 26 (2025 is non-leap)
        val periods = listOf(
            period(LocalDate.of(2025, 1, 1), LocalDate.of(2025, 1, 5), 1),
            period(LocalDate.of(2025, 1, 29), LocalDate.of(2025, 2, 2), 2),
            period(LocalDate.of(2025, 2, 27), LocalDate.of(2025, 3, 3), 3),
            period(LocalDate.of(2025, 3, 27), LocalDate.of(2025, 3, 31), 4),
            period(LocalDate.of(2025, 4, 26), LocalDate.of(2025, 4, 30), 5)
        )

        val result = CyclePredictionEngine.analyze(
            periods = periods,
            settings = CycleSettingsEntity(),
            today = LocalDate.of(2025, 5, 10)
        )

        val lengths = result.cycleHistory.map { it.lengthDays }
        assertEquals(listOf(28, 29, 28, 30), lengths)
        assertEquals(4, result.statistics.validCycleCount)
        assertEquals(28.75, result.statistics.meanCycleLength!!, 0.01)
        assertEquals(28.5, result.statistics.medianCycleLength!!, 0.01)
        assertEquals(28, result.statistics.minCycleLength)
        assertEquals(30, result.statistics.maxCycleLength)
        assertEquals(5.0, result.statistics.averagePeriodDuration!!, 0.01)
    }

    @Test
    fun `leap year February and year boundary calculations are exact`() {
        // 2024 is a leap year (Feb has 29 days)
        val periods = listOf(
            period(LocalDate.of(2023, 12, 15), id = 1),
            period(LocalDate.of(2024, 1, 12), id = 2), // 28 days across year boundary
            period(LocalDate.of(2024, 2, 10), id = 3), // 29 days
            period(LocalDate.of(2024, 3, 10), id = 4)  // 29 days across Feb 29, 2024
        )

        val result = CyclePredictionEngine.analyze(
            periods = periods,
            settings = CycleSettingsEntity(),
            today = LocalDate.of(2024, 3, 15)
        )

        assertEquals(listOf(28, 29, 29), result.cycleHistory.map { it.lengthDays })
        assertEquals(29.0, result.statistics.medianCycleLength!!, 0.01)
        assertEquals(LocalDate.of(2024, 4, 8), result.nextPrediction!!.predictedStartDate)
    }

    @Test
    fun `median and standard deviation handle odd and even lists accurately`() {
        assertEquals(29.0, CyclePredictionEngine.calculateMedian(listOf(28, 30, 29))!!, 0.001)
        assertEquals(28.5, CyclePredictionEngine.calculateMedian(listOf(28, 29, 28, 30))!!, 0.001)
        assertNull(CyclePredictionEngine.calculateSampleStdDev(listOf(28)))

        val sd = CyclePredictionEngine.calculateSampleStdDev(listOf(26, 30, 28, 32))!!
        // mean = 29, diffs = -3, +1, -1, +3 => sumSq = 20, /3 = 6.6667 => sqrt = 2.582
        assertEquals(2.582, sd, 0.01)
    }

    @Test
    fun `insufficient historical records return preliminary confidence and no ovulation estimate`() {
        val emptyResult = CyclePredictionEngine.analyze(
            periods = emptyList(),
            settings = CycleSettingsEntity(averageCycleLength = 28, averagePeriodDuration = 5),
            today = LocalDate.of(2025, 5, 1)
        )
        assertNull(emptyResult.nextPrediction)
        assertNull(emptyResult.currentCycleDay)

        val singlePeriodResult = CyclePredictionEngine.analyze(
            periods = listOf(period(LocalDate.of(2025, 5, 1))),
            settings = CycleSettingsEntity(averageCycleLength = 30, averagePeriodDuration = 5),
            today = LocalDate.of(2025, 5, 10)
        )
        val pred = singlePeriodResult.nextPrediction!!
        assertEquals(LocalDate.of(2025, 5, 31), pred.predictedStartDate)
        assertEquals(PredictionConfidence.PRELIMINARY, pred.confidence)
        assertNull(pred.estimatedOvulationDate)
        assertEquals(10, singlePeriodResult.currentCycleDay)
    }

    @Test
    fun `irregular cycles produce limited reliability confidence and wider interval`() {
        val periods = listOf(
            period(LocalDate.of(2025, 1, 1)),
            period(LocalDate.of(2025, 1, 22)), // 21d
            period(LocalDate.of(2025, 3, 5)),  // 42d
            period(LocalDate.of(2025, 3, 29)), // 24d
            period(LocalDate.of(2025, 5, 6))   // 38d
        )

        val result = CyclePredictionEngine.analyze(
            periods = periods,
            settings = CycleSettingsEntity(cycleRegularity = CycleRegularity.IRREGULAR),
            today = LocalDate.of(2025, 5, 15)
        )

        val pred = result.nextPrediction!!
        assertEquals(PredictionConfidence.LIMITED_RELIABILITY, pred.confidence)
        assertTrue(pred.interval.plusMinusDays >= 5)
        assertNotNull(pred.estimatedOvulationDate)
    }

    @Test
    fun `outlier gaps over 90 days are preserved in history but excluded from stats`() {
        val periods = listOf(
            period(LocalDate.of(2024, 1, 1)),
            period(LocalDate.of(2024, 5, 15)), // 135 days gap (outlier)
            period(LocalDate.of(2024, 6, 12)), // 28 days
            period(LocalDate.of(2024, 7, 11))  // 29 days
        )

        val result = CyclePredictionEngine.analyze(
            periods = periods,
            settings = CycleSettingsEntity(),
            today = LocalDate.of(2024, 7, 15)
        )

        assertEquals(3, result.cycleHistory.size)
        assertFalse(result.cycleHistory[0].isValidForStats)
        assertEquals(2, result.statistics.validCycleCount)
        assertEquals(28.5, result.statistics.meanCycleLength!!, 0.01)
    }

    @Test
    fun `prediction methods and period start confirmation behave deterministically`() {
        val periods = listOf(
            period(LocalDate.of(2025, 1, 1)),
            period(LocalDate.of(2025, 1, 29)), // 28
            period(LocalDate.of(2025, 2, 26)), // 28
            period(LocalDate.of(2025, 4, 1))   // 34
        )

        val meanResult = CyclePredictionEngine.analyze(
            periods = periods,
            settings = CycleSettingsEntity(predictionMethod = PredictionMethod.MEAN_ALL),
            today = LocalDate.of(2025, 4, 10)
        )
        // mean = (28+28+34)/3 = 30 => Apr 1 + 30 = May 1
        assertEquals(LocalDate.of(2025, 5, 1), meanResult.nextPrediction!!.predictedStartDate)
        assertFalse(meanResult.needsPeriodStartConfirmation)

        // Past predicted start date without logging actual period triggers confirmation prompt
        val overdueResult = CyclePredictionEngine.analyze(
            periods = periods,
            settings = CycleSettingsEntity(predictionMethod = PredictionMethod.MEDIAN_RECENT),
            today = LocalDate.of(2025, 5, 2)
        )
        // median = 28 => Apr 1 + 28 = Apr 29 <= May 2
        assertEquals(LocalDate.of(2025, 4, 29), overdueResult.nextPrediction!!.predictedStartDate)
        assertTrue(overdueResult.needsPeriodStartConfirmation)
    }
}
