package com.jeysi.pulse.domain

import com.jeysi.pulse.data.local.entity.PeriodLogEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
            LocalDate.of(2026, 3, 12)  // 2026-03-26 minus 14
        )
        assertEquals(3, summary.ovulationDates.size)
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

        // 3 cycles * 6 fertile days each = 18 fertile days
        assertEquals(18, summary.fertileWindowDates.size)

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
}
