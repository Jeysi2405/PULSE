package com.jeysi.pulse.domain

import com.jeysi.pulse.data.local.entity.PeriodLogEntity
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

data class PredictedPeriod(
    val startDate: LocalDate,
    val endDate: LocalDate
)

data class CycleSummary(
    val lastPeriodStartDate: LocalDate? = null,
    val averageCycleLength: Int = 28,
    val averagePeriodLength: Int = 5,
    val currentCycleDay: Int? = null,
    val daysUntilNextPeriod: Int? = null,
    val predictedPeriods: List<PredictedPeriod> = emptyList()
)

object CycleCalculator {
    private val dateFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    fun calculateSummary(
        periodLogs: List<PeriodLogEntity>,
        defaultCycleLength: Int = 28,
        defaultPeriodLength: Int = 5,
        today: LocalDate = LocalDate.now()
    ): CycleSummary {
        val parsedLogs = periodLogs.mapNotNull { log ->
            try {
                val start = LocalDate.parse(log.startDate, dateFormatter)
                val end = log.endDate?.let { LocalDate.parse(it, dateFormatter) }
                start to end
            } catch (e: Exception) {
                null
            }
        }.sortedBy { it.first }

        if (parsedLogs.isEmpty()) {
            return CycleSummary(
                averageCycleLength = defaultCycleLength,
                averagePeriodLength = defaultPeriodLength
            )
        }

        // Calculate average cycle length
        val cycleLengths = mutableListOf<Long>()
        for (i in 0 until parsedLogs.size - 1) {
            val length = ChronoUnit.DAYS.between(parsedLogs[i].first, parsedLogs[i + 1].first)
            if (length > 0) {
                cycleLengths.add(length)
            }
        }
        val avgCycle = if (cycleLengths.isNotEmpty()) {
            cycleLengths.average().roundToInt().coerceAtLeast(1)
        } else {
            defaultCycleLength.coerceAtLeast(1)
        }

        // Calculate average period length
        val periodLengths = parsedLogs.mapNotNull { (start, end) ->
            if (end != null && !end.isBefore(start)) {
                ChronoUnit.DAYS.between(start, end) + 1
            } else {
                null
            }
        }
        val avgPeriod = if (periodLengths.isNotEmpty()) {
            periodLengths.average().roundToInt().coerceAtLeast(1)
        } else {
            defaultPeriodLength.coerceAtLeast(1)
        }

        val lastStart = parsedLogs.last().first

        val daysBetween = ChronoUnit.DAYS.between(lastStart, today).toInt()
        val currentCycleDay = if (daysBetween >= 0) daysBetween + 1 else 1

        val nextPeriodStart = lastStart.plusDays(avgCycle.toLong())
        val daysUntilNext = ChronoUnit.DAYS.between(today, nextPeriodStart).toInt()

        // Predict next 3 periods
        val predictions = mutableListOf<PredictedPeriod>()
        var predStart = nextPeriodStart
        for (i in 0 until 3) {
            val predEnd = predStart.plusDays((avgPeriod - 1).toLong())
            predictions.add(PredictedPeriod(predStart, predEnd))
            predStart = predStart.plusDays(avgCycle.toLong())
        }

        return CycleSummary(
            lastPeriodStartDate = lastStart,
            averageCycleLength = avgCycle,
            averagePeriodLength = avgPeriod,
            currentCycleDay = currentCycleDay,
            daysUntilNextPeriod = daysUntilNext,
            predictedPeriods = predictions
        )
    }
}
