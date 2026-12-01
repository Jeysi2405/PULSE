package com.jeysi.pulse.data.local

import android.content.Context
import android.net.Uri
import com.jeysi.pulse.data.local.entity.DailyLogEntity
import com.jeysi.pulse.data.local.entity.PeriodLogEntity
import com.jeysi.pulse.data.local.entity.UserSettingsEntity
import com.jeysi.pulse.data.repository.PulseRepository
import kotlinx.coroutines.flow.firstOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.time.LocalDate

object BackupManager {

    private const val MAX_BACKUP_BYTES = 5 * 1024 * 1024 // 5 MB

    suspend fun exportBackupToJson(context: Context, uri: Uri, repository: PulseRepository): Boolean {
        return try {
            val periodLogs = repository.allPeriodLogs.firstOrNull() ?: emptyList()
            val dailyLogs = repository.allDailyLogs.firstOrNull() ?: emptyList()
            val userSettings = repository.getUserSettingsDirect() ?: UserSettingsEntity()

            val rootJson = JSONObject().apply {
                put("version", 1)
                put("exportDate", LocalDate.now().toString())

                put("userSettings", JSONObject().apply {
                    put("defaultCycleLength", userSettings.defaultCycleLength)
                    put("defaultPeriodLength", userSettings.defaultPeriodLength)
                    put("remindersEnabled", userSettings.remindersEnabled)
                    put("appLockEnabled", userSettings.appLockEnabled)
                    put("themeMode", userSettings.themeMode)
                })

                put("periodLogs", JSONArray().apply {
                    periodLogs.forEach { log ->
                        put(JSONObject().apply {
                            put("id", log.id)
                            put("startDate", log.startDate)
                            put("endDate", log.endDate ?: JSONObject.NULL)
                        })
                    }
                })

                put("dailyLogs", JSONArray().apply {
                    dailyLogs.forEach { log ->
                        put(JSONObject().apply {
                            put("date", log.date)
                            put("flowLevel", log.flowLevel ?: JSONObject.NULL)
                            put("symptoms", log.symptoms)
                            put("energyLevel", log.energyLevel)
                            put("sexActivity", log.sexActivity ?: JSONObject.NULL)
                        })
                    }
                })
            }

            context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                outputStream.write(rootJson.toString(2).toByteArray(Charsets.UTF_8))
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    suspend fun importBackupFromJson(context: Context, uri: Uri, repository: PulseRepository): Boolean {
        return try {
            val jsonString = context.contentResolver.openInputStream(uri)?.use { inputStream ->
                val buffer = ByteArray(8192)
                val out = ByteArrayOutputStream()
                var totalRead = 0
                while (true) {
                    val read = inputStream.read(buffer)
                    if (read == -1) break
                    totalRead += read
                    if (totalRead > MAX_BACKUP_BYTES) return false
                    out.write(buffer, 0, read)
                }
                out.toString(Charsets.UTF_8.name())
            } ?: return false

            val rootJson = JSONObject(jsonString)
            val hasSettings = rootJson.has("userSettings")
            val hasPeriods = rootJson.has("periodLogs")
            val hasDaily = rootJson.has("dailyLogs")
            if (!hasSettings && !hasPeriods && !hasDaily) {
                return false
            }
            if (hasSettings && rootJson.optJSONObject("userSettings") == null) return false
            if (hasPeriods && rootJson.optJSONArray("periodLogs") == null) return false
            if (hasDaily && rootJson.optJSONArray("dailyLogs") == null) return false

            // Parse User Settings
            val settingsJson = rootJson.optJSONObject("userSettings")
            val settings = if (settingsJson != null) {
                UserSettingsEntity(
                    id = 1,
                    defaultCycleLength = settingsJson.optInt("defaultCycleLength", 28).coerceIn(20, 45),
                    defaultPeriodLength = settingsJson.optInt("defaultPeriodLength", 5).coerceIn(2, 10),
                    remindersEnabled = settingsJson.optBoolean("remindersEnabled", false),
                    appLockEnabled = settingsJson.optBoolean("appLockEnabled", false),
                    themeMode = settingsJson.optString("themeMode", "SYSTEM").uppercase(),
                    hasCompletedOnboarding = true
                )
            } else {
                UserSettingsEntity(hasCompletedOnboarding = true)
            }

            // Parse Period Logs
            val periodLogsJson = rootJson.optJSONArray("periodLogs")
            val periodLogs = mutableListOf<PeriodLogEntity>()
            if (periodLogsJson != null) {
                for (i in 0 until periodLogsJson.length()) {
                    val item = periodLogsJson.getJSONObject(i)
                    val startDateStr = item.getString("startDate")
                    LocalDate.parse(startDateStr)
                    val endDateStr = if (item.isNull("endDate")) null else item.optString("endDate").takeIf { it.isNotBlank() }
                    if (endDateStr != null) {
                        LocalDate.parse(endDateStr)
                    }
                    periodLogs.add(
                        PeriodLogEntity(
                            id = item.optLong("id", 0),
                            startDate = startDateStr,
                            endDate = endDateStr
                        )
                    )
                }
            }

            // Parse Daily Logs
            val dailyLogsJson = rootJson.optJSONArray("dailyLogs")
            val dailyLogs = mutableListOf<DailyLogEntity>()
            if (dailyLogsJson != null) {
                for (i in 0 until dailyLogsJson.length()) {
                    val item = dailyLogsJson.getJSONObject(i)
                    val dateStr = item.getString("date")
                    LocalDate.parse(dateStr)
                    dailyLogs.add(
                        DailyLogEntity(
                            date = dateStr,
                            flowLevel = if (item.isNull("flowLevel")) null else item.optString("flowLevel"),
                            symptoms = item.optString("symptoms", ""),
                            energyLevel = item.optInt("energyLevel", 3),
                            sexActivity = if (item.isNull("sexActivity")) null else item.optString("sexActivity")
                        )
                    )
                }
            }

            // Perform Database Restoration
            repository.clearAllPeriodLogs()
            repository.clearAllDailyLogs()
            repository.clearUserSettings()

            repository.upsertUserSettings(settings)
            periodLogs.forEach { repository.upsertPeriodLog(it) }
            dailyLogs.forEach { repository.upsertDailyLog(it) }

            true
        } catch (_: Exception) {
            false
        }
    }
}
