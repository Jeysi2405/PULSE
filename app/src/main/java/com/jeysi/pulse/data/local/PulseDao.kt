package com.jeysi.pulse.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Query
import androidx.room.Upsert
import com.jeysi.pulse.data.local.entity.DailyLogEntity
import com.jeysi.pulse.data.local.entity.PeriodLogEntity
import com.jeysi.pulse.data.local.entity.UserSettingsEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PulseDao {
    // Period logs
    @Query("SELECT * FROM period_logs ORDER BY startDate DESC")
    fun getAllPeriodLogs(): Flow<List<PeriodLogEntity>>

    @Query("SELECT * FROM period_logs ORDER BY startDate ASC")
    suspend fun getAllPeriodLogsDirect(): List<PeriodLogEntity>

    @Query("SELECT * FROM period_logs WHERE id = :id")
    suspend fun getPeriodLogById(id: Long): PeriodLogEntity?

    @Upsert
    suspend fun upsertPeriodLog(periodLog: PeriodLogEntity): Long

    @Delete
    suspend fun deletePeriodLog(periodLog: PeriodLogEntity)

    @Query("DELETE FROM period_logs WHERE id = :id")
    suspend fun deletePeriodLogById(id: Long)

    @Query("DELETE FROM period_logs")
    suspend fun clearAllPeriodLogs()

    // Daily logs
    @Query("SELECT * FROM daily_logs ORDER BY date DESC")
    fun getAllDailyLogs(): Flow<List<DailyLogEntity>>

    @Query("SELECT * FROM daily_logs ORDER BY date ASC")
    suspend fun getAllDailyLogsDirect(): List<DailyLogEntity>

    @Query("SELECT * FROM daily_logs WHERE date = :date")
    fun getDailyLogByDate(date: String): Flow<DailyLogEntity?>

    @Query("SELECT * FROM daily_logs WHERE date = :date")
    suspend fun getDailyLogByDateDirect(date: String): DailyLogEntity?

    @Upsert
    suspend fun upsertDailyLog(dailyLog: DailyLogEntity)

    @Delete
    suspend fun deleteDailyLog(dailyLog: DailyLogEntity)

    @Query("DELETE FROM daily_logs WHERE date = :date")
    suspend fun deleteDailyLogByDate(date: String)

    @Query("DELETE FROM daily_logs")
    suspend fun clearAllDailyLogs()

    // User settings
    @Query("SELECT * FROM user_settings WHERE id = 1")
    fun getUserSettings(): Flow<UserSettingsEntity?>

    @Query("SELECT * FROM user_settings WHERE id = 1")
    suspend fun getUserSettingsDirect(): UserSettingsEntity?

    @Upsert
    suspend fun upsertUserSettings(settings: UserSettingsEntity)

    @Query("DELETE FROM user_settings")
    suspend fun clearUserSettings()
}
