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
    val fertileWindowDates: Set<LocalDate> = emptySet(),
    val hasValidCycleData: Boolean = false,
    val hasValidPeriodData: Boolean = false
)

data class ValidCycle(
    val startDate: LocalDate,
    val nextStartDate: LocalDate,
    val lengthDays: Int
)

object CycleCalculator {
    private val dateFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    const val MIN_CYCLE_LENGTH = 15
    const val MAX_CYCLE_LENGTH = 90
    const val MIN_PERIOD_LENGTH = 1L
    const val MAX_PERIOD_LENGTH = 14L
    const val PREDICTED_CYCLE_COUNT = 6

    private data class Interval(val id: Long, val start: LocalDate, val end: LocalDate?)

    private fun parseInterval(log: PeriodLogEntity): Interval? {
        return try {
            val start = LocalDate.parse(log.startDate, dateFormatter)
            val rawEnd = log.endDate?.takeIf { it.isNotBlank() }?.let { LocalDate.parse(it, dateFormatter) }
            val end = if (rawEnd != null && !rawEnd.isBefore(start)) rawEnd else null
            Interval(log.id, start, end)
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Sorts period logs and merges any overlapping or consecutive (1 day apart) intervals.
     * The merged entity keeps the id of the earliest constituent. Unparseable rows are dropped.
     */
    fun mergePeriodLogs(periodLogs: List<PeriodLogEntity>): List<PeriodLogEntity> {
        val sorted = periodLogs.mapNotNull { parseInterval(it) }
            .sortedWith(compareBy({ it.start }, { it.id }))
        val result = mutableListOf<Interval>()
        var current: Interval? = null
        for (item in sorted) {
            val cur = current
            if (cur == null) {
                current = item
                continue
            }
            val curEffectiveEnd = cur.end ?: cur.start
            if (!item.start.isAfter(curEffectiveEnd.plusDays(1))) {
                val itemEffectiveEnd = item.end ?: item.start
                val newEnd = when {
                    itemEffectiveEnd.isAfter(curEffectiveEnd) -> item.end
                    itemEffectiveEnd == curEffectiveEnd && item.end == null -> null
                    else -> cur.end
                }
                current = cur.copy(end = newEnd)
            } else {
                result.add(cur)
                current = item
            }
        }
        current?.let { result.add(it) }
        return result.map { PeriodLogEntity(id = it.id, startDate = it.start.toString(), endDate = it.end?.toString()) }
    }

    /** Returns realistic cycles (15..90 days) between consecutive merged period starts. */
    fun validCycles(periodLogs: List<PeriodLogEntity>): List<ValidCycle> {
        val starts = mergePeriodLogs(periodLogs).mapNotNull { parseInterval(it)?.start }
        val cycles = mutableListOf<ValidCycle>()
        for (i in 0 until starts.size - 1) {
            val length = ChronoUnit.DAYS.between(starts[i], starts[i + 1]).toInt()
            if (length in MIN_CYCLE_LENGTH..MAX_CYCLE_LENGTH) {
                cycles.add(ValidCycle(starts[i], starts[i + 1], length))
            }
        }
        return cycles
    }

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

    fun calculateSummary(
        periodLogs: List<PeriodLogEntity>,
        dailyLogs: List<DailyLogEntity> = emptyList(),
        defaultCycleLength: Int = 28,
        defaultPeriodLength: Int = 5,
        today: LocalDate = LocalDate.now()
    ): CycleSummary {
        // Merge overlapping and consecutive periods first so split rows never create 1-day cycles.
        val mergedLogs = mergePeriodLogs(periodLogs)
        val parsedLogs = mergedLogs.mapNotNull { log ->
            try {
                val start = LocalDate.parse(log.startDate, dateFormatter)
                val end = log.endDate?.let { LocalDate.parse(it, dateFormatter) }
                start to end
            } catch (_: Exception) {
                null
            }
        }

        if (parsedLogs.isEmpty()) {
            return CycleSummary(
                averageCycleLength = defaultCycleLength,
                averagePeriodLength = defaultPeriodLength
            )
        }

        // Average cycle length uses only realistic gaps between merged period starts
        val validCycles = validCycles(mergedLogs)
        val hasValidCycleData = validCycles.isNotEmpty()
        val avgCycle = if (hasValidCycleData) {
            validCycles.map { it.lengthDays }.average().roundToInt().coerceAtLeast(1)
        } else {
            defaultCycleLength.coerceAtLeast(1)
        }

        // Average period length uses only completed merged periods of realistic length
        val periodLengths = parsedLogs.mapNotNull { (start, end) ->
            if (end != null) {
                ChronoUnit.DAYS.between(start, end) + 1
            } else {
                null
            }
        }.filter { it in MIN_PERIOD_LENGTH..MAX_PERIOD_LENGTH }
        val hasValidPeriodData = periodLengths.isNotEmpty()
        val avgPeriod = if (hasValidPeriodData) {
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

        // Predict next periods starting strictly from lastStart + avgCycle
        val predictions = mutableListOf<PredictedPeriod>()
        var predStart = nextPeriodStart
        for (i in 0 until PREDICTED_CYCLE_COUNT) {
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

        // Past cycles (only realistic merged cycles)
        validCycles.forEach { cycle ->
            ovulationSet.add(cycle.nextStartDate.minusDays(14))
        }

        // Upcoming predicted cycles (one peak ovulation day per predicted cycle)
        for (i in 0 until PREDICTED_CYCLE_COUNT) {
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
            fertileWindowDates = fertileSet,
            hasValidCycleData = hasValidCycleData,
            hasValidPeriodData = hasValidPeriodData
        )
    }
}
