package com.jeysi.pulse.domain

import com.jeysi.pulse.data.local.entity.DailyLogEntity
import com.jeysi.pulse.data.local.entity.PeriodLogEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class CycleCalculatorTest {

    @Test
    fun `zero periods return null averages and empty predictions (no defaults)`() {
        val summary = CycleCalculator.calculateSummary(
            periodLogs = emptyList(),
            today = LocalDate.of(2026, 12, 1)
        )
        assertNull(summary.lastPeriodStartDate)
        assertNull(summary.currentCycleDay)
        assertNull(summary.averageCycleLength)
        assertNull(summary.averagePeriodLength)
        assertTrue(summary.predictedPeriods.isEmpty())
        assertTrue(summary.ovulationDates.isEmpty())
        assertTrue(summary.fertileWindowDates.isEmpty())
        assertEquals(0, summary.predictionAccuracyPercent)
        assertEquals("No Data", summary.accuracyLabel)
    }

    @Test
    fun `logging Day 2+ replaces dotted predicted days with solid logged period days`() {
        // Day 1 logged (ongoing active period)
        val day1Log = listOf(PeriodLogEntity(id = 1, startDate = "2026-11-27", endDate = null))
        val summary1 = CycleCalculator.calculateSummary(
            periodLogs = day1Log,
            today = LocalDate.of(2026, 11, 27)
        )
        // Active period expected length is 5 days, so projected predicted days start on Nov 28
        assertTrue(summary1.predictedPeriods.isNotEmpty())
        val firstPredictedDay1 = summary1.predictedPeriods.first().startDate
        assertEquals(LocalDate.of(2026, 11, 28), firstPredictedDay1)

        // Day 2 logged on Nov 28
        val day1And2Logs = listOf(
            PeriodLogEntity(id = 1, startDate = "2026-11-27", endDate = null),
            PeriodLogEntity(id = 2, startDate = "2026-11-28", endDate = null)
        )
        val summary2 = CycleCalculator.calculateSummary(
            periodLogs = day1And2Logs,
            today = LocalDate.of(2026, 11, 28)
        )
        val merged = CycleCalculator.mergePeriodLogs(day1And2Logs)
        assertEquals(1, merged.size)
        assertEquals("2026-11-27", merged[0].startDate)

        // Nov 28 is now solid logged, so first predicted day moves to Nov 29
        val firstPredictedDay2 = summary2.predictedPeriods.first().startDate
        assertEquals(LocalDate.of(2026, 11, 29), firstPredictedDay2)
    }

    @Test
    fun `recency-weighted averages update accurately as more real cycles are added`() {
        // 3 cycles with lengths 30, 28, 26 days
        val logs = listOf(
            PeriodLogEntity(id = 1, startDate = "2026-01-01", endDate = "2026-01-05"),
            PeriodLogEntity(id = 2, startDate = "2026-01-31", endDate = "2026-02-05"), // Gap 1: 30 days
            PeriodLogEntity(id = 3, startDate = "2026-02-28", endDate = "2026-03-05"), // Gap 2: 28 days
            PeriodLogEntity(id = 4, startDate = "2026-03-26", endDate = "2026-03-31")  // Gap 3: 26 days
        )
        val summary = CycleCalculator.calculateSummary(
            periodLogs = logs,
            today = LocalDate.of(2026, 4, 1)
        )

        // Recency-weighted moving average: (1*30 + 2*28 + 3*26) / (1+2+3) = 164 / 6 = 27.33 -> 27 days
        assertEquals(27, summary.averageCycleLength)
        assertEquals(6, summary.averagePeriodLength)
        assertTrue(summary.hasValidCycleData)
        assertTrue(summary.hasValidPeriodData)
    }

    @Test
    fun `accuracy percentage rises as consistent real cycles are logged`() {
        // 0 periods
        val summary0 = CycleCalculator.calculateSummary(emptyList())
        assertEquals(0, summary0.predictionAccuracyPercent)
        assertEquals("No Data", summary0.accuracyLabel)

        // 1 period
        val log1 = listOf(PeriodLogEntity(id = 1, startDate = "2026-01-01", endDate = "2026-01-05"))
        val summary1 = CycleCalculator.calculateSummary(log1)
        assertEquals(35, summary1.predictionAccuracyPercent)
        assertEquals("Initial", summary1.accuracyLabel)

        // 2 consistent cycles (28 days)
        val log2 = listOf(
            PeriodLogEntity(id = 1, startDate = "2026-01-01", endDate = "2026-01-05"),
            PeriodLogEntity(id = 2, startDate = "2026-01-29", endDate = "2026-02-02"),
            PeriodLogEntity(id = 3, startDate = "2026-02-26", endDate = "2026-03-02")
        )
        val summary2 = CycleCalculator.calculateSummary(log2)
        assertEquals(60, summary2.predictionAccuracyPercent) // 50 base + 10 stdDev bonus
        assertEquals("Learning", summary2.accuracyLabel)

        // 4 consistent cycles (28 days)
        val log4 = listOf(
            PeriodLogEntity(id = 1, startDate = "2026-01-01", endDate = "2026-01-05"),
            PeriodLogEntity(id = 2, startDate = "2026-01-29", endDate = "2026-02-02"),
            PeriodLogEntity(id = 3, startDate = "2026-02-26", endDate = "2026-03-02"),
            PeriodLogEntity(id = 4, startDate = "2026-03-26", endDate = "2026-03-30"),
            PeriodLogEntity(id = 5, startDate = "2026-04-23", endDate = "2026-04-27")
        )
        val summary4 = CycleCalculator.calculateSummary(log4)
        assertEquals(85, summary4.predictionAccuracyPercent) // 75 base + 10 stdDev bonus
        assertEquals("High", summary4.accuracyLabel)
    }

    @Test
    fun `exactly one ovulation date per predicted cycle`() {
        val periodLogs = listOf(
            PeriodLogEntity(id = 1, startDate = "2026-01-01", endDate = "2026-01-05")
        )
        val summary = CycleCalculator.calculateSummary(
            periodLogs = periodLogs,
            today = LocalDate.of(2026, 1, 10)
        )

        val expectedOvulationDates = setOf(
            LocalDate.of(2026, 1, 15), // 2026-01-29 minus 14
            LocalDate.of(2026, 2, 12), // 2026-02-26 minus 14
            LocalDate.of(2026, 3, 12), // 2026-03-26 minus 14
            LocalDate.of(2026, 4, 9),
            LocalDate.of(2026, 5, 7),
            LocalDate.of(2026, 6, 4)
        )
        assertEquals(6, summary.ovulationDates.size)
        assertEquals(expectedOvulationDates, summary.ovulationDates)
    }

    @Test
    fun `exactly six fertile window dates per cycle excluding ovulation and logged period`() {
        val periodLogs = listOf(
            PeriodLogEntity(id = 1, startDate = "2026-01-01", endDate = "2026-01-05")
        )
        val summary = CycleCalculator.calculateSummary(
            periodLogs = periodLogs,
            today = LocalDate.of(2026, 1, 10)
        )

        assertEquals(36, summary.fertileWindowDates.size)

        summary.ovulationDates.forEach { ovDate ->
            assertFalse("Ovulation date should not be in fertileWindowDates", ovDate in summary.fertileWindowDates)
            for (d in 5 downTo 1) {
                assertTrue(
                    "Expected ${ovDate.minusDays(d.toLong())} in fertileWindowDates",
                    ovDate.minusDays(d.toLong()) in summary.fertileWindowDates
                )
            }
            assertTrue(
                "Expected ${ovDate.plusDays(1)} in fertileWindowDates",
                ovDate.plusDays(1) in summary.fertileWindowDates
            )
        }
    }

    @Test
    fun `unsorted logs, leap year, and invalid endDate before startDate are handled safely`() {
        val periodLogs = listOf(
            PeriodLogEntity(id = 2, startDate = "2024-02-29", endDate = "2024-02-20"), // invalid end < start
            PeriodLogEntity(id = 1, startDate = "2024-02-01", endDate = "2024-02-05")
        )
        val summary = CycleCalculator.calculateSummary(
            periodLogs = periodLogs,
            today = LocalDate.of(2024, 3, 2)
        )
        assertEquals(LocalDate.of(2024, 2, 29), summary.lastPeriodStartDate)
        assertEquals(28, summary.averageCycleLength)
        assertEquals(3, summary.currentCycleDay)
        assertTrue(summary.isActivePeriod)
    }

    @Test
    fun `unrated daily logs with energyLevel 0 do not lower phase average`() {
        val periodLogs = listOf(
            PeriodLogEntity(id = 1, startDate = "2026-01-01", endDate = "2026-01-05")
        )
        val dailyLogs = listOf(
            DailyLogEntity(date = "2026-01-01", energyLevel = 4),
            DailyLogEntity(date = "2026-01-02", energyLevel = 0, symptoms = "Cramps")
        )
        val summary = CycleCalculator.calculateSummary(
            periodLogs = periodLogs,
            dailyLogs = dailyLogs,
            today = LocalDate.of(2026, 1, 3)
        )
        val menstrualStats = summary.phaseStats.first { it.phase == CyclePhase.MENSTRUAL }
        assertEquals(4.0, menstrualStats.averageEnergy, 0.001)
        assertEquals("Cramps", menstrualStats.topSymptom)
    }

    @Test
    fun `consecutive 1-day logs merge into one 5-day period`() {
        val logs = listOf(
            PeriodLogEntity(id = 1, startDate = "2026-11-30", endDate = "2026-11-30"),
            PeriodLogEntity(id = 2, startDate = "2026-12-01", endDate = "2026-12-01"),
            PeriodLogEntity(id = 3, startDate = "2026-12-02", endDate = "2026-12-02"),
            PeriodLogEntity(id = 4, startDate = "2026-12-03", endDate = "2026-12-03"),
            PeriodLogEntity(id = 5, startDate = "2026-12-04", endDate = "2026-12-04")
        )
        val merged = CycleCalculator.mergePeriodLogs(logs)
        assertEquals(1, merged.size)
        assertEquals("2026-11-30", merged[0].startDate)
        assertEquals("2026-12-04", merged[0].endDate)
        assertEquals(1L, merged[0].id)

        val summary = CycleCalculator.calculateSummary(
            periodLogs = logs,
            today = LocalDate.of(2026, 12, 5)
        )
        assertEquals(5, summary.averagePeriodLength)
        assertTrue(summary.hasValidPeriodData)
    }

    @Test
    fun `unrealistic cycle gaps under 15 days are ignored`() {
        val logs = listOf(
            PeriodLogEntity(id = 1, startDate = "2026-10-01", endDate = "2026-10-05"),
            PeriodLogEntity(id = 2, startDate = "2026-10-10", endDate = "2026-10-12"),
            PeriodLogEntity(id = 3, startDate = "2026-11-07", endDate = "2026-11-11")
        )
        val summary = CycleCalculator.calculateSummary(
            periodLogs = logs,
            today = LocalDate.of(2026, 11, 12)
        )
        // Gap 1: 9 days (ignored), Gap 2: 28 days (valid)
        assertTrue(summary.hasValidCycleData)
        assertEquals(28, summary.averageCycleLength)
        assertEquals(1, CycleCalculator.validCycles(logs).size)
    }
}
