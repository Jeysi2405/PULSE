package com.jeysi.pulse

import com.jeysi.pulse.data.local.entity.PeriodLogEntity
import com.jeysi.pulse.ui.screens.formatCountPill
import com.jeysi.pulse.ui.screens.formatDailyLogsSummary
import com.jeysi.pulse.ui.screens.formatDays
import com.jeysi.pulse.ui.screens.formatPeriodDateRange
import com.jeysi.pulse.ui.screens.hasLoggedCycleLengths
import com.jeysi.pulse.ui.screens.hasLoggedPeriodLengths
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class InsightsFormattingTest {

    @Test
    fun formatDaysHandlesSingularAndPlural() {
        assertEquals("1 day", formatDays(1))
        assertEquals("28 days", formatDays(28))
        assertEquals("1 day", formatDays(1L))
        assertEquals("5 days", formatDays(5L))
    }

    @Test
    fun formatCountPillFormatsCompactMultiplier() {
        assertEquals("1x", formatCountPill(1))
        assertEquals("3x", formatCountPill(3))
    }

    @Test
    fun formatDailyLogsSummaryHandlesSingularAndPlural() {
        assertEquals("Based on 1 daily log", formatDailyLogsSummary(1))
        assertEquals("Based on 2 daily logs", formatDailyLogsSummary(2))
    }

    @Test
    fun formatPeriodDateRangeFormatsActiveAndCompletedRanges() {
        assertEquals(
            "Nov 30, 2026 to Present",
            formatPeriodDateRange("2026-11-30", null, Locale.US)
        )
        assertEquals(
            "Nov 30 to Dec 4, 2026",
            formatPeriodDateRange("2026-11-30", "2026-12-04", Locale.US)
        )
        assertEquals(
            "Dec 30, 2025 to Jan 3, 2026",
            formatPeriodDateRange("2025-12-30", "2026-01-03", Locale.US)
        )
        assertEquals(
            "Oct 29, 2026",
            formatPeriodDateRange("2026-10-29", "2026-10-29", Locale.US)
        )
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
