package com.jeysi.pulse.data.repository

import com.jeysi.pulse.data.local.PulseDao
import com.jeysi.pulse.data.local.entity.DailyLogEntity
import com.jeysi.pulse.data.local.entity.PeriodLogEntity
import com.jeysi.pulse.data.local.entity.UserSettingsEntity
import com.jeysi.pulse.domain.CycleCalculator
import kotlinx.coroutines.flow.Flow

class PulseRepository(private val pulseDao: PulseDao) {

    // Period logs
    val allPeriodLogs: Flow<List<PeriodLogEntity>> = pulseDao.getAllPeriodLogs()

    suspend fun getAllPeriodLogsDirect(): List<PeriodLogEntity> {
        return pulseDao.getAllPeriodLogsDirect()
    }

    suspend fun getPeriodLogById(id: Long): PeriodLogEntity? {
        return pulseDao.getPeriodLogById(id)
    }

    suspend fun upsertPeriodLog(periodLog: PeriodLogEntity, today: java.time.LocalDate = java.time.LocalDate.now()): Long {
        val start = try {
            java.time.LocalDate.parse(periodLog.startDate)
        } catch (_: Exception) {
            return -1L
        }
        if (start.isAfter(today)) {
            return -1L
        }
        val safeEnd = try {
            periodLog.endDate?.takeIf { it.isNotBlank() }?.let { endStr ->
                val end = java.time.LocalDate.parse(endStr)
                if (end.isAfter(today)) {
                    today.toString()
                } else if (end.isBefore(start)) {
                    start.toString()
                } else {
                    endStr
                }
            }
        } catch (_: Exception) {
            null
        }
        return pulseDao.upsertPeriodLog(periodLog.copy(endDate = safeEnd))
    }

    suspend fun deletePeriodLog(periodLog: PeriodLogEntity) {
        pulseDao.deletePeriodLog(periodLog)
    }

    suspend fun deletePeriodLogById(id: Long) {
        pulseDao.deletePeriodLogById(id)
    }

    suspend fun clearAllPeriodLogs() {
        pulseDao.clearAllPeriodLogs()
    }

    private fun buildMergedRangesFromDates(dates: Set<java.time.LocalDate>): List<PeriodLogEntity> {
        if (dates.isEmpty()) return emptyList()
        val sorted = dates.sorted()
        val ranges = mutableListOf<PeriodLogEntity>()

        var rangeStart = sorted.first()
        var rangeEnd = sorted.first()

        for (i in 1 until sorted.size) {
            val cur = sorted[i]
            if (cur == rangeEnd.plusDays(1)) {
                rangeEnd = cur
            } else {
                ranges.add(PeriodLogEntity(startDate = rangeStart.toString(), endDate = rangeEnd.toString()))
                rangeStart = cur
                rangeEnd = cur
            }
        }
        ranges.add(PeriodLogEntity(startDate = rangeStart.toString(), endDate = rangeEnd.toString()))
        return ranges
    }

    suspend fun togglePeriodDate(date: java.time.LocalDate, today: java.time.LocalDate = java.time.LocalDate.now()) {
        if (date.isAfter(today)) return

        val existingLogs = pulseDao.getAllPeriodLogsDirect()
        val loggedDates = mutableSetOf<java.time.LocalDate>()

        existingLogs.forEach { log ->
            try {
                val s = java.time.LocalDate.parse(log.startDate)
                val endStr = log.endDate?.takeIf { it.isNotBlank() }
                if (endStr != null) {
                    val e = java.time.LocalDate.parse(endStr)
                    var cur = s
                    while (!cur.isAfter(e)) {
                        loggedDates.add(cur)
                        cur = cur.plusDays(1)
                    }
                } else {
                    loggedDates.add(s)
                }
            } catch (_: Exception) {
            }
        }

        if (date in loggedDates) {
            loggedDates.remove(date)
        } else {
            loggedDates.add(date)
        }

        val newRanges = buildMergedRangesFromDates(loggedDates)

        pulseDao.clearAllPeriodLogs()
        newRanges.forEach { range ->
            pulseDao.upsertPeriodLog(range)
        }
    }

    /**
     * Cleans up accidental future-dated period logs where startDate > today (deleting them)
     * and clamps any endDate > today to null. Also cleans up any future daily logs,
     * then re-normalizes/merges remaining period logs.
     */
    suspend fun cleanUpFuturePeriodLogs(today: java.time.LocalDate = java.time.LocalDate.now()) {
        val existingPeriods = pulseDao.getAllPeriodLogsDirect()
        existingPeriods.forEach { log ->
            try {
                val start = java.time.LocalDate.parse(log.startDate)
                if (start.isAfter(today)) {
                    pulseDao.deletePeriodLogById(log.id)
                } else {
                    val endStr = log.endDate?.takeIf { it.isNotBlank() }
                    if (endStr != null) {
                        val end = java.time.LocalDate.parse(endStr)
                        if (end.isAfter(today)) {
                            pulseDao.upsertPeriodLog(log.copy(endDate = null))
                        }
                    }
                }
            } catch (_: Exception) {
            }
        }

        val existingDaily = pulseDao.getAllDailyLogsDirect()
        existingDaily.forEach { log ->
            try {
                val logDate = java.time.LocalDate.parse(log.date)
                if (logDate.isAfter(today)) {
                    pulseDao.deleteDailyLogByDate(log.date)
                }
            } catch (_: Exception) {
            }
        }

        normalizePeriodLogs()
    }

    /**
     * Merges overlapping or consecutive period rows into continuous ranges.
     * Merged rows are written first, then absorbed rows are deleted, so a failure midway
     * never loses data (leftover overlaps are merged on the next pass).
     */
    suspend fun normalizePeriodLogs() {
        val existing = pulseDao.getAllPeriodLogsDirect()
        val merged = CycleCalculator.mergePeriodLogs(existing)
        val mergedIds = merged.map { it.id }.toSet()
        val existingById = existing.associateBy { it.id }

        merged.forEach { log ->
            if (existingById[log.id] != log) {
                pulseDao.upsertPeriodLog(log)
            }
        }

        // Absorbed rows are parseable rows whose id is not kept in the merged result.
        // Unparseable rows are left untouched.
        existing.forEach { log ->
            if (log.id !in mergedIds && isParseable(log)) {
                pulseDao.deletePeriodLogById(log.id)
            }
        }
    }

    private fun isParseable(log: PeriodLogEntity): Boolean {
        return try {
            java.time.LocalDate.parse(log.startDate)
            log.endDate?.takeIf { it.isNotBlank() }?.let { java.time.LocalDate.parse(it) }
            true
        } catch (_: Exception) {
            false
        }
    }

    // Daily logs
    val allDailyLogs: Flow<List<DailyLogEntity>> = pulseDao.getAllDailyLogs()

    suspend fun getAllDailyLogsDirect(): List<DailyLogEntity> {
        return pulseDao.getAllDailyLogsDirect()
    }

    fun getDailyLogByDate(date: String): Flow<DailyLogEntity?> {
        return pulseDao.getDailyLogByDate(date)
    }

    suspend fun getDailyLogByDateDirect(date: String): DailyLogEntity? {
        return pulseDao.getDailyLogByDateDirect(date)
    }

    suspend fun upsertDailyLog(dailyLog: DailyLogEntity, today: java.time.LocalDate = java.time.LocalDate.now()) {
        val date = try {
            java.time.LocalDate.parse(dailyLog.date)
        } catch (_: Exception) {
            return
        }
        if (date.isAfter(today)) {
            return
        }
        pulseDao.upsertDailyLog(dailyLog)
    }

    suspend fun deleteDailyLog(dailyLog: DailyLogEntity) {
        pulseDao.deleteDailyLog(dailyLog)
    }

    suspend fun deleteDailyLogByDate(date: String) {
        pulseDao.deleteDailyLogByDate(date)
    }

    suspend fun clearAllDailyLogs() {
        pulseDao.clearAllDailyLogs()
    }

    // User settings
    val userSettings: Flow<UserSettingsEntity?> = pulseDao.getUserSettings()

    suspend fun getUserSettingsDirect(): UserSettingsEntity? {
        return pulseDao.getUserSettingsDirect()
    }

    suspend fun upsertUserSettings(settings: UserSettingsEntity) {
        pulseDao.upsertUserSettings(settings)
    }

    suspend fun clearUserSettings() {
        pulseDao.clearUserSettings()
    }
}
