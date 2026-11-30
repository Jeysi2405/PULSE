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
    val averageCycleLength: Int? = null,
    val averagePeriodLength: Int? = null,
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
    val hasValidPeriodData: Boolean = false,
    val predictionAccuracyPercent: Int = 0,
    val accuracyLabel: String = "No Data"
)

data class ValidCycle(
    val startDate: LocalDate,
    val nextStartDate: LocalDate,
    val lengthDays: Int
)

object CycleCalculator {
    private val dateFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    const val MIN_CYCLE_LENGTH = 15L
    const val MAX_CYCLE_LENGTH = 90L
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
                averageCycleLength = null,
                averagePeriodLength = null,
                hasValidCycleData = false,
                hasValidPeriodData = false,
                predictionAccuracyPercent = 0,
                accuracyLabel = "No Data"
            )
        }

        val validCycles = validCycles(mergedLogs)
        val hasValidCycleData = validCycles.isNotEmpty()

        // Recency-weighted moving average for Cycle Length (up to last 6 cycles)
        val averageCycleLength: Int? = if (hasValidCycleData) {
            val recentCycles = validCycles.takeLast(6)
            var weightedSum = 0.0
            var weightSum = 0
            recentCycles.forEachIndexed { index, cycle ->
                val w = index + 1
                weightedSum += cycle.lengthDays * w
                weightSum += w
            }
            (weightedSum / weightSum).roundToInt().coerceIn(MIN_CYCLE_LENGTH.toInt(), MAX_CYCLE_LENGTH.toInt())
        } else {
            null
        }

        // Recency-weighted moving average for Period Length (up to last 6 completed periods)
        val periodLengths = parsedLogs.mapNotNull { (start, end) ->
            if (end != null) {
                ChronoUnit.DAYS.between(start, end) + 1
            } else null
        }.filter { it in MIN_PERIOD_LENGTH..MAX_PERIOD_LENGTH }

        val hasValidPeriodData = periodLengths.isNotEmpty()

        val averagePeriodLength: Int? = if (hasValidPeriodData) {
            val recentPeriods = periodLengths.takeLast(6)
            var weightedSum = 0.0
            var weightSum = 0
            recentPeriods.forEachIndexed { index, len ->
                val w = index + 1
                weightedSum += len * w
                weightSum += w
            }
            (weightedSum / weightSum).roundToInt().coerceIn(MIN_PERIOD_LENGTH.toInt(), MAX_PERIOD_LENGTH.toInt())
        } else {
            null
        }

        val effectiveCycleLength = averageCycleLength ?: 28
        val effectivePeriodLength = averagePeriodLength ?: 5

        val lastStart = parsedLogs.last().first

        val daysBetween = ChronoUnit.DAYS.between(lastStart, today).toInt()
        val currentCycleDay = if (daysBetween >= 0) daysBetween + 1 else 1
        val currentPhase = getPhaseForCycleDay(currentCycleDay, effectivePeriodLength, effectiveCycleLength)

        val nextPeriodStart = lastStart.plusDays(effectiveCycleLength.toLong())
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
                (effectivePeriodLength - (activePeriodDay ?: 1) + 1).coerceAtLeast(1)
            }
        } else null

        val predictions = mutableListOf<PredictedPeriod>()

        // If active period is ongoing and shorter than expected length, project remaining expected active days as predicted
        if (activeLog != null && activeLog.second == null && (activePeriodDay ?: 1) < effectivePeriodLength) {
            val activeStart = activeLog.first
            val projectEnd = activeStart.plusDays((effectivePeriodLength - 1).toLong())
            val firstProjected = today.plusDays(1)
            if (!firstProjected.isAfter(projectEnd)) {
                predictions.add(PredictedPeriod(firstProjected, projectEnd))
            }
        }

        var predStart = nextPeriodStart
        for (i in 0 until PREDICTED_CYCLE_COUNT) {
            val candidateDates = (0 until effectivePeriodLength).map { offset ->
                predStart.plusDays(offset.toLong())
            }
            val validDates = candidateDates.filter { date ->
                date !in loggedPeriodDates && date !in completedTrailingDates
            }
            if (validDates.isNotEmpty()) {
                predictions.add(PredictedPeriod(validDates.first(), validDates.last()))
            }
            predStart = predStart.plusDays(effectiveCycleLength.toLong())
        }

        val ovulationSet = mutableSetOf<LocalDate>()
        val fertileSet = mutableSetOf<LocalDate>()

        validCycles.forEach { cycle ->
            ovulationSet.add(cycle.nextStartDate.minusDays(14))
        }

        for (i in 0 until PREDICTED_CYCLE_COUNT) {
            val cycleStart = nextPeriodStart.plusDays((i * effectiveCycleLength).toLong())
            ovulationSet.add(cycleStart.minusDays(14))
        }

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

        val phaseStatsList = CyclePhase.entries.map { phase ->
            val logsInPhase = dailyLogs.filter { dailyLog ->
                try {
                    val logDate = LocalDate.parse(dailyLog.date, dateFormatter)
                    val priorLogStart = parsedLogs.map { it.first }.filter { !it.isAfter(logDate) }.maxOrNull()
                    if (priorLogStart != null) {
                        val dayIdx = ChronoUnit.DAYS.between(priorLogStart, logDate).toInt() + 1
                        getPhaseForCycleDay(dayIdx, effectivePeriodLength, effectiveCycleLength) == phase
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

        val numCycles = validCycles.size
        val (accuracyPercent, accuracyLabel) = calculateAccuracy(numCycles, validCycles, parsedLogs.size)

        return CycleSummary(
            lastPeriodStartDate = lastStart,
            averageCycleLength = averageCycleLength,
            averagePeriodLength = averagePeriodLength,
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
            hasValidPeriodData = hasValidPeriodData,
            predictionAccuracyPercent = accuracyPercent,
            accuracyLabel = accuracyLabel
        )
    }

    private fun calculateAccuracy(numValidCycles: Int, validCycles: List<ValidCycle>, totalLoggedPeriods: Int): Pair<Int, String> {
        if (numValidCycles == 0) {
            return if (totalLoggedPeriods >= 1) {
                35 to "Initial"
            } else {
                0 to "No Data"
            }
        }

        val baseScore = when (numValidCycles) {
            1 -> 35
            2 -> 50
            3 -> 65
            4 -> 75
            5 -> 82
            else -> 88
        }

        val adjustment = if (numValidCycles >= 2) {
            val lengths = validCycles.map { it.lengthDays.toDouble() }
            val mean = lengths.average()
            val variance = lengths.map { (it - mean) * (it - mean) }.average()
            val stdDev = Math.sqrt(variance)
            when {
                stdDev <= 1.0 -> 10
                stdDev <= 2.0 -> 5
                stdDev <= 4.0 -> 0
                else -> -((stdDev - 4.0) * 3.0).roundToInt()
            }
        } else {
            0
        }

        val percent = (baseScore + adjustment).coerceIn(0, 98)
        val label = when {
            percent < 30 -> "No Data"
            percent < 50 -> "Initial"
            percent < 65 -> "Learning"
            percent < 80 -> "Good"
            percent < 90 -> "High"
            else -> "Very High"
        }

        return percent to label
    }
}
