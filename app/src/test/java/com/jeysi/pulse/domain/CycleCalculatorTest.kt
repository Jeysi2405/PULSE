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
    fun `exactly one ovulation date per predicted cycle`() {
        val periodLogs = listOf(
            PeriodLogEntity(id = 1, startDate = "2026-01-01", endDate = "2026-01-05")
        )
        val summary = CycleCalculator.calculateSummary(
            periodLogs = periodLogs,
            defaultCycleLength = 28,
            defaultPeriodLength = 5,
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
            defaultCycleLength = 28,
            defaultPeriodLength = 5,
            today = LocalDate.of(2026, 1, 10)
        )

        // 6 cycles * 6 fertile days each = 36 fertile days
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
    fun `zero predicted period days overlap or trail a completed logged period`() {
        val periodLogs = listOf(
            PeriodLogEntity(id = 1, startDate = "2026-01-01", endDate = "2026-01-05")
        )
        val summary = CycleCalculator.calculateSummary(
            periodLogs = periodLogs,
            defaultCycleLength = 28,
            defaultPeriodLength = 5,
            today = LocalDate.of(2026, 1, 10)
        )

        val loggedDates = (0L..4L).map { LocalDate.of(2026, 1, 1).plusDays(it) }.toSet()
        val trailingDay = LocalDate.of(2026, 1, 6)

        val predictedDates = summary.predictedPeriods.flatMap { pred ->
            generateSequence(pred.startDate) { it.plusDays(1) }
                .takeWhile { !it.isAfter(pred.endDate) }
                .toList()
        }.toSet()

        assertTrue(predictedDates.none { it in loggedDates })
        assertFalse(trailingDay in predictedDates)
        assertEquals(LocalDate.of(2026, 1, 29), summary.predictedPeriods.first().startDate)
    }

    @Test
    fun `empty state returns defaults and null cycle day`() {
        val summary = CycleCalculator.calculateSummary(
            periodLogs = emptyList(),
            defaultCycleLength = 30,
            defaultPeriodLength = 4
        )
        assertNull(summary.lastPeriodStartDate)
        assertNull(summary.currentCycleDay)
        assertEquals(30, summary.averageCycleLength)
        assertEquals(4, summary.averagePeriodLength)
        assertTrue(summary.predictedPeriods.isEmpty())
        assertTrue(summary.ovulationDates.isEmpty())
        assertTrue(summary.fertileWindowDates.isEmpty())
    }

    @Test
    fun `unsorted logs, leap year, and invalid endDate before startDate are handled safely`() {
        val periodLogs = listOf(
            PeriodLogEntity(id = 2, startDate = "2024-02-29", endDate = "2024-02-20"), // invalid end < start
            PeriodLogEntity(id = 1, startDate = "2024-02-01", endDate = "2024-02-05")
        )
        val summary = CycleCalculator.calculateSummary(
            periodLogs = periodLogs,
            defaultCycleLength = 28,
            defaultPeriodLength = 5,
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
            defaultCycleLength = 28,
            defaultPeriodLength = 5,
            today = LocalDate.of(2026, 12, 5)
        )
        assertEquals(5, summary.averagePeriodLength)
        assertTrue(summary.hasValidPeriodData)
    }

    @Test
    fun `split days fall back to default cycle length and predict six future periods`() {
        val logs = listOf(
            PeriodLogEntity(id = 1, startDate = "2026-11-30", endDate = "2026-11-30"),
            PeriodLogEntity(id = 2, startDate = "2026-12-01", endDate = "2026-12-01"),
            PeriodLogEntity(id = 3, startDate = "2026-12-02", endDate = "2026-12-02")
        )
        val summary = CycleCalculator.calculateSummary(
            periodLogs = logs,
            defaultCycleLength = 28,
            defaultPeriodLength = 5,
            today = LocalDate.of(2026, 12, 3)
        )
        assertEquals(28, summary.averageCycleLength)
        assertFalse(summary.hasValidCycleData)
        assertEquals(6, summary.predictedPeriods.size)
        assertEquals(LocalDate.of(2026, 12, 28), summary.predictedPeriods.first().startDate)
        assertEquals(6, summary.ovulationDates.size)
        assertEquals(36, summary.fertileWindowDates.size)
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
            defaultCycleLength = 30,
            defaultPeriodLength = 5,
            today = LocalDate.of(2026, 11, 12)
        )
        // Gap 1: 9 days (ignored), Gap 2: 28 days (valid)
        assertTrue(summary.hasValidCycleData)
        assertEquals(28, summary.averageCycleLength)
        assertEquals(1, CycleCalculator.validCycles(logs).size)
    }
}
