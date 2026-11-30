package com.jeysi.pulse

import com.jeysi.pulse.data.local.entity.PeriodLogEntity
import com.jeysi.pulse.ui.screens.formatDailyLogsSummary
import com.jeysi.pulse.ui.screens.formatDays
import com.jeysi.pulse.ui.screens.formatTimes
import com.jeysi.pulse.ui.screens.hasLoggedCycleLengths
import com.jeysi.pulse.ui.screens.hasLoggedPeriodLengths
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InsightsFormattingTest {

    @Test
    fun formatDaysHandlesSingularAndPlural() {
        assertEquals("1 day", formatDays(1))
        assertEquals("28 days", formatDays(28))
        assertEquals("1 day", formatDays(1L))
        assertEquals("5 days", formatDays(5L))
    }

    @Test
    fun formatTimesHandlesSingularAndPlural() {
        assertEquals("1 time", formatTimes(1))
        assertEquals("3 times", formatTimes(3))
    }

    @Test
    fun formatDailyLogsSummaryHandlesSingularAndPlural() {
        assertEquals("Based on 1 daily log", formatDailyLogsSummary(1))
        assertEquals("Based on 2 daily logs", formatDailyLogsSummary(2))
    }

    @Test
    fun hasLoggedCycleLengthsRequiresTwoDistinctStartDates() {
        assertFalse(hasLoggedCycleLengths(emptyList()))
        assertFalse(
            hasLoggedCycleLengths(
                listOf(PeriodLogEntity(startDate = "2026-10-01", endDate = "2026-10-05"))
            )
        )
        assertFalse(
            hasLoggedCycleLengths(
                listOf(
                    PeriodLogEntity(startDate = "2026-10-01", endDate = "2026-10-03"),
                    PeriodLogEntity(startDate = "2026-10-01", endDate = "2026-10-04")
                )
            )
        )
        assertTrue(
            hasLoggedCycleLengths(
                listOf(
                    PeriodLogEntity(startDate = "2026-10-01", endDate = "2026-10-05"),
                    PeriodLogEntity(startDate = "2026-10-29", endDate = null)
                )
            )
        )
    }

    @Test
    fun hasLoggedPeriodLengthsRequiresValidEndDate() {
        assertFalse(hasLoggedPeriodLengths(emptyList()))
        assertFalse(
            hasLoggedPeriodLengths(
                listOf(PeriodLogEntity(startDate = "2026-10-01", endDate = null))
            )
        )
        assertFalse(
            hasLoggedPeriodLengths(
                listOf(PeriodLogEntity(startDate = "2026-10-05", endDate = "2026-10-01"))
            )
        )
        assertTrue(
            hasLoggedPeriodLengths(
                listOf(PeriodLogEntity(startDate = "2026-10-01", endDate = "2026-10-01"))
            )
        )
    }
}
