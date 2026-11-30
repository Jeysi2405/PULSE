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

    suspend fun getPeriodLogById(id: Long): PeriodLogEntity? {
        return pulseDao.getPeriodLogById(id)
    }

    suspend fun upsertPeriodLog(periodLog: PeriodLogEntity): Long {
        return pulseDao.upsertPeriodLog(periodLog)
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

    fun getDailyLogByDate(date: String): Flow<DailyLogEntity?> {
        return pulseDao.getDailyLogByDate(date)
    }

    suspend fun getDailyLogByDateDirect(date: String): DailyLogEntity? {
        return pulseDao.getDailyLogByDateDirect(date)
    }

    suspend fun upsertDailyLog(dailyLog: DailyLogEntity) {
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
