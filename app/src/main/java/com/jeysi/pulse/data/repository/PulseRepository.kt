package com.jeysi.pulse.data.repository

import com.jeysi.pulse.data.local.PulseDao
import com.jeysi.pulse.data.local.entity.DailyLogEntity
import com.jeysi.pulse.data.local.entity.PeriodLogEntity
import com.jeysi.pulse.data.local.entity.UserSettingsEntity
import com.jeysi.pulse.domain.CycleCalculator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull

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

    suspend fun normalizeAndMergePeriodLogs() {
        val existing = pulseDao.getAllPeriodLogs().firstOrNull() ?: return
        if (existing.isEmpty()) return
        val merged = CycleCalculator.mergePeriodIntervals(existing)
        val mergedEntities = merged.map { (start, end) ->
            PeriodLogEntity(
                startDate = start.toString(),
                endDate = end?.toString()
            )
        }
        val existingPairs = existing.map { it.startDate to it.endDate }.sortedBy { it.first }
        val mergedPairs = mergedEntities.map { it.startDate to it.endDate }
        if (existingPairs != mergedPairs) {
            pulseDao.clearAllPeriodLogs()
            mergedEntities.forEach { pulseDao.upsertPeriodLog(it) }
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
