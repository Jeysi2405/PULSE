package com.jeysi.pulse.domain

import com.jeysi.pulse.data.local.entity.DailyLogEntity
import com.jeysi.pulse.data.local.entity.PeriodLogEntity
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

enum class CyclePhase(val displayName: String) {
    MENSTRUAL("Menstrual Phase"),
    FOLLICULAR("Follicular Phase"),
    OVULATION("Ovulation Phase"),
    LUTEAL("Luteal Phase")
}

data class PhaseStats(
    val phase: CyclePhase,
    val averageEnergy: Double,
    val topSymptom: String?
)

data class PredictedPeriod(
    val startDate: LocalDate,
    val endDate: LocalDate
)

data class CycleSummary(
    val lastPeriodStartDate: LocalDate? = null,
    val averageCycleLength: Int = 28,
    val averagePeriodLength: Int = 5,
    val currentCycleDay: Int? = null,
    val currentPhase: CyclePhase? = null,
    val daysUntilNextPeriod: Int? = null,
    val predictedPeriods: List<PredictedPeriod> = emptyList(),
    val phaseStats: List<PhaseStats> = emptyList(),
    val isActivePeriod: Boolean = false,
    val activePeriodDay: Int? = null,
    val activePeriodRemainingDays: Int? = null,
    val ovulationDates: Set<LocalDate> = emptySet(),
    val fertileWindowDates: Set<LocalDate> = emptySet()
)

object CycleCalculator {
    private val dateFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    fun getPhaseForCycleDay(cycleDay: Int, avgPeriod: Int, avgCycle: Int): CyclePhase {
        val periodLength = avgPeriod.coerceAtLeast(1)
        val cycleLength = avgCycle.coerceAtLeast(periodLength + 3)
        val ovulationDay = (cycleLength - 14).coerceAtLeast(periodLength + 2)

        return when {
            cycleDay <= periodLength -> CyclePhase.MENSTRUAL
            cycleDay < ovulationDay - 1 -> CyclePhase.FOLLICULAR
            cycleDay <= ovulationDay + 1 -> CyclePhase.OVULATION
            else -> CyclePhase.LUTEAL
        }
    }

    fun mergePeriodIntervals(periodLogs: List<PeriodLogEntity>): List<Pair<LocalDate, LocalDate?>> {
        val parsed = periodLogs.mapNotNull { log ->
            try {
                val start = LocalDate.parse(log.startDate, dateFormatter)
                val rawEnd = log.endDate?.takeIf { it.isNotBlank() }?.let { LocalDate.parse(it, dateFormatter) }
                val end = if (rawEnd != null && !rawEnd.isBefore(start)) rawEnd else null
                start to end
            } catch (_: Exception) {
                null
            }
        }.sortedBy { it.first }

        if (parsed.isEmpty()) return emptyList()

        val merged = mutableListOf<Pair<LocalDate, LocalDate?>>()
        var currentStart = parsed[0].first
        var currentEnd = parsed[0].second

        for (i in 1 until parsed.size) {
            val (nextStart, nextEnd) = parsed[i]
            val currentEffectiveEnd = currentEnd ?: currentStart
            if (!nextStart.isAfter(currentEffectiveEnd.plusDays(1))) {
                val nextEffectiveEnd = nextEnd ?: nextStart
                currentEnd = if (nextEffectiveEnd.isAfter(currentEffectiveEnd)) nextEffectiveEnd else currentEffectiveEnd
            } else {
                merged.add(currentStart to currentEnd)
                currentStart = nextStart
                currentEnd = nextEnd
            }
        }
        merged.add(currentStart to currentEnd)
        return merged
    }

    fun calculateSummary(
        periodLogs: List<PeriodLogEntity>,
        dailyLogs: List<DailyLogEntity> = emptyList(),
        defaultCycleLength: Int = 28,
        defaultPeriodLength: Int = 5,
        today: LocalDate = LocalDate.now()
    ): CycleSummary {
        val parsedLogs = mergePeriodIntervals(periodLogs)

        if (parsedLogs.isEmpty()) {
            return CycleSummary(
                averageCycleLength = defaultCycleLength,
                averagePeriodLength = defaultPeriodLength
            )
        }

        // Calculate average cycle length (guard against unrealistic gaps < 15 or > 90 days)
        val cycleLengths = mutableListOf<Long>()
        for (i in 0 until parsedLogs.size - 1) {
            val length = ChronoUnit.DAYS.between(parsedLogs[i].first, parsedLogs[i + 1].first)
            if (length in 15L..90L) {
                cycleLengths.add(length)
            }
        }
        val avgCycle = if (cycleLengths.isNotEmpty()) {
            cycleLengths.average().roundToInt().coerceAtLeast(1)
        } else {
            defaultCycleLength.coerceAtLeast(1)
        }

        // Calculate average period length (guard against unrealistic lengths > 14 days)
        val periodLengths = parsedLogs.mapNotNull { (start, end) ->
            if (end != null && !end.isBefore(start)) {
                val len = ChronoUnit.DAYS.between(start, end) + 1
                if (len in 1L..14L) len else null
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
        val currentPhase = getPhaseForCycleDay(currentCycleDay, avgPeriod, avgCycle)

        val nextPeriodStart = lastStart.plusDays(avgCycle.toLong())
        val daysUntilNext = ChronoUnit.DAYS.between(today, nextPeriodStart).toInt()

        val loggedPeriodDates = mutableSetOf<LocalDate>()
        val completedTrailingDates = mutableSetOf<LocalDate>()
        parsedLogs.forEach { (start, end) ->
            if (end != null && !end.isBefore(start)) {
                var d = start
                while (!d.isAfter(end)) {
                    loggedPeriodDates.add(d)
                    d = d.plusDays(1)
                }
                completedTrailingDates.add(end.plusDays(1))
            } else {
                loggedPeriodDates.add(start)
            }
        }

        // Predict next 6 periods starting strictly from lastStart + avgCycle
        val predictions = mutableListOf<PredictedPeriod>()
        var predStart = nextPeriodStart
        for (i in 0 until 6) {
            val candidateDates = (0 until avgPeriod).map { offset ->
                predStart.plusDays(offset.toLong())
            }
            val validDates = candidateDates.filter { date ->
                date !in loggedPeriodDates && date !in completedTrailingDates
            }
            if (validDates.isNotEmpty()) {
                predictions.add(PredictedPeriod(validDates.first(), validDates.last()))
            }
            predStart = predStart.plusDays(avgCycle.toLong())
        }

        // Calculate Ovulation and Fertile Window Dates strictly from single cycle start dates
        val ovulationSet = mutableSetOf<LocalDate>()
        val fertileSet = mutableSetOf<LocalDate>()

        // Past cycles
        for (i in 0 until parsedLogs.size - 1) {
            val nextStart = parsedLogs[i + 1].first
            ovulationSet.add(nextStart.minusDays(14))
        }

        // Upcoming predicted cycles (current cycle ovulation + next 5 predicted cycles)
        for (i in 0 until 6) {
            val cycleStart = nextPeriodStart.plusDays((i * avgCycle).toLong())
            ovulationSet.add(cycleStart.minusDays(14))
        }

        // Compute fertile window (5 days before through 1 day after each ovulation date,
        // excluding ovulation dates themselves and any logged period dates)
        ovulationSet.forEach { ovDate ->
            for (d in 5 downTo 1) {
                val fertileDay = ovDate.minusDays(d.toLong())
                if (fertileDay !in ovulationSet && fertileDay !in loggedPeriodDates) {
                    fertileSet.add(fertileDay)
                }
            }
            val dayAfter = ovDate.plusDays(1)
            if (dayAfter !in ovulationSet && dayAfter !in loggedPeriodDates) {
                fertileSet.add(dayAfter)
            }
        }

        // Calculate stats per phase
        val phaseStatsList = CyclePhase.entries.map { phase ->
            val logsInPhase = dailyLogs.filter { dailyLog ->
                try {
                    val logDate = LocalDate.parse(dailyLog.date, dateFormatter)
                    val priorLogStart = parsedLogs.map { it.first }.filter { !it.isAfter(logDate) }.maxOrNull()
                    if (priorLogStart != null) {
                        val dayIdx = ChronoUnit.DAYS.between(priorLogStart, logDate).toInt() + 1
                        getPhaseForCycleDay(dayIdx, avgPeriod, avgCycle) == phase
                    } else {
                        false
                    }
                } catch (_: Exception) {
                    false
                }
            }

            val ratedLogs = logsInPhase.filter { it.energyLevel > 0 }
            val avgEnergy = if (ratedLogs.isNotEmpty()) {
                ratedLogs.map { it.energyLevel }.average()
            } else {
                0.0
            }

            val topSymptom = logsInPhase
                .flatMap { it.symptoms.split(",") }
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .groupingBy { it }
                .eachCount()
                .maxByOrNull { it.value }
                ?.key

            PhaseStats(
                phase = phase,
                averageEnergy = avgEnergy,
                topSymptom = topSymptom
            )
        }

        val activeLog = parsedLogs.lastOrNull { (start, end) ->
            !today.isBefore(start) && (end == null || !today.isAfter(end))
        }

        val isActivePeriod = activeLog != null
        val activePeriodDay = if (activeLog != null) {
            ChronoUnit.DAYS.between(activeLog.first, today).toInt() + 1
        } else null

        val activePeriodRemainingDays = if (activeLog != null) {
            val end = activeLog.second
            if (end != null) {
                (ChronoUnit.DAYS.between(today, end).toInt() + 1).coerceAtLeast(1)
            } else {
                (avgPeriod - (activePeriodDay ?: 1) + 1).coerceAtLeast(1)
            }
        } else null

        return CycleSummary(
            lastPeriodStartDate = lastStart,
            averageCycleLength = avgCycle,
            averagePeriodLength = avgPeriod,
            currentCycleDay = currentCycleDay,
            currentPhase = currentPhase,
            daysUntilNextPeriod = daysUntilNext,
            predictedPeriods = predictions,
            phaseStats = phaseStatsList,
            isActivePeriod = isActivePeriod,
            activePeriodDay = activePeriodDay,
            activePeriodRemainingDays = activePeriodRemainingDays,
            ovulationDates = ovulationSet,
            fertileWindowDates = fertileSet
        )
    }
}
