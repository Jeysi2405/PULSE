package com.jeysi.pulse.ui.viewmodel

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.glance.appwidget.updateAll
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.jeysi.pulse.data.export.PdfExporter
import com.jeysi.pulse.data.local.BackupManager
import com.jeysi.pulse.data.local.PinManager
import com.jeysi.pulse.data.local.entity.DailyLogEntity
import com.jeysi.pulse.data.local.entity.PeriodLogEntity
import com.jeysi.pulse.data.local.entity.UserSettingsEntity
import com.jeysi.pulse.data.repository.PulseRepository
import com.jeysi.pulse.data.update.UpdateChecker
import com.jeysi.pulse.data.update.UpdateInfo
import com.jeysi.pulse.domain.CycleCalculator
import com.jeysi.pulse.domain.CycleSummary
import com.jeysi.pulse.widget.PulseWidget
import com.jeysi.pulse.worker.PeriodReminderScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class PulseUiState(
    val periodLogs: List<PeriodLogEntity> = emptyList(),
    val dailyLogs: List<DailyLogEntity> = emptyList(),
    val userSettings: UserSettingsEntity = UserSettingsEntity(),
    val cycleSummary: CycleSummary = CycleSummary(),
    val isLoading: Boolean = false,
    val ovulationDates: Set<LocalDate> = emptySet(),
    val fertileWindowDates: Set<LocalDate> = emptySet()
)

class PulseViewModel(
    application: Application,
    private val repository: PulseRepository
) : AndroidViewModel(application) {

    private val context get() = getApplication<Application>().applicationContext
    private val pinManager = PinManager(application)

    private val _accuracyEvents = Channel<String>(Channel.BUFFERED)
    val accuracyEvents = _accuracyEvents.receiveAsFlow()

    val uiState: StateFlow<PulseUiState> = combine(
        repository.allPeriodLogs,
        repository.allDailyLogs,
        repository.userSettings
    ) { rawPeriodLogs, dailyLogs, settings ->
        val periodLogs = CycleCalculator.mergePeriodLogs(rawPeriodLogs).sortedByDescending { it.startDate }
        val userSettings = settings ?: UserSettingsEntity()
        val summary = CycleCalculator.calculateSummary(
            periodLogs = periodLogs,
            dailyLogs = dailyLogs,
            defaultCycleLength = userSettings.defaultCycleLength,
            defaultPeriodLength = userSettings.defaultPeriodLength
        )
        PulseUiState(
            periodLogs = periodLogs,
            dailyLogs = dailyLogs,
            userSettings = userSettings,
            cycleSummary = summary,
            isLoading = false,
            ovulationDates = summary.ovulationDates,
            fertileWindowDates = summary.fertileWindowDates
        )
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = PulseUiState(isLoading = true)
    )

    init {
        // Safe cleanup pass: delete future-dated period/daily logs, clamp future end dates, and normalize period rows
        viewModelScope.launch(Dispatchers.IO) {
            try {
                repository.cleanUpFuturePeriodLogs()
                updateWidget()
            } catch (_: Exception) {
            }
        }
    }

    private fun checkAndEmitAccuracyImprovement(oldSummary: CycleSummary, newSummary: CycleSummary) {
        val oldAcc = oldSummary.predictionAccuracyPercent
        val newAcc = newSummary.predictionAccuracyPercent
        if (newAcc > oldAcc || (!oldSummary.hasValidCycleData && newSummary.hasValidCycleData)) {
            val msg = buildString {
                append("Cycle predictions improved! ")
                append("Accuracy increased to $newAcc% (${newSummary.accuracyLabel}) based on your real data.")
                if (newSummary.averageCycleLength != null && newSummary.averageCycleLength != oldSummary.averageCycleLength) {
                    append(" Average cycle is now ${newSummary.averageCycleLength} days.")
                }
            }
            _accuracyEvents.trySend(msg)
        }
    }

    private fun updateWidget() {
        viewModelScope.launch {
            try {
                PulseWidget().updateAll(context)
            } catch (_: Exception) {
            }
        }
    }

    fun completeOnboarding(
        lastPeriodStart: LocalDate?,
        cycleLength: Int,
        periodLength: Int,
        enableReminders: Boolean
    ) {
        val safeCycleLength = cycleLength.coerceIn(20, 45)
        val safePeriodLength = periodLength.coerceIn(2, 10)
        val today = LocalDate.now()
        viewModelScope.launch {
            if (lastPeriodStart != null && !lastPeriodStart.isAfter(today)) {
                val calculatedEnd = lastPeriodStart.plusDays((safePeriodLength - 1).toLong())
                val endDate = if (!calculatedEnd.isAfter(today)) {
                    calculatedEnd.toString()
                } else {
                    null
                }
                repository.upsertPeriodLog(
                    PeriodLogEntity(
                        startDate = lastPeriodStart.toString(),
                        endDate = endDate
                    )
                )
                repository.normalizePeriodLogs()
            }
            val currentSettings = repository.getUserSettingsDirect() ?: UserSettingsEntity()
            repository.upsertUserSettings(
                currentSettings.copy(
                    defaultCycleLength = safeCycleLength,
                    defaultPeriodLength = safePeriodLength,
                    remindersEnabled = enableReminders,
                    hasCompletedOnboarding = true
                )
            )
            if (enableReminders) {
                PeriodReminderScheduler.scheduleDailyReminder(context)
            } else {
                PeriodReminderScheduler.cancelReminder(context)
            }
            updateWidget()
        }
    }

    fun logPeriod(startDate: String, endDate: String? = null) {
        val today = LocalDate.now()
        val start = try { LocalDate.parse(startDate) } catch (_: Exception) { return }
        if (start.isAfter(today)) return

        val oldSummary = uiState.value.cycleSummary

        val safeEnd = try {
            endDate?.takeIf { it.isNotBlank() }?.let { endStr ->
                val end = LocalDate.parse(endStr)
                if (end.isAfter(today)) today.toString()
                else if (end.isBefore(start)) start.toString()
                else endStr
            }
        } catch (_: Exception) {
            null
        }

        viewModelScope.launch {
            val existingLogs = repository.getAllPeriodLogsDirect()
            val recentLogPair = existingLogs.mapNotNull { log ->
                try {
                    val s = LocalDate.parse(log.startDate)
                    Pair(s, log)
                } catch (_: Exception) {
                    null
                }
            }.filter { pair -> !pair.first.isAfter(start) && ChronoUnit.DAYS.between(pair.first, start) <= 10 }
            .maxByOrNull { pair -> pair.first }

            if (recentLogPair != null) {
                val recStart = recentLogPair.first
                val recLog = recentLogPair.second
                val recEnd = recLog.endDate?.let { try { LocalDate.parse(it) } catch (_: Exception) { null } }
                val targetEnd = safeEnd?.let { try { LocalDate.parse(it) } catch (_: Exception) { null } } ?: start
                val newEnd = if (recEnd != null) {
                    if (targetEnd.isAfter(recEnd)) targetEnd else recEnd
                } else {
                    targetEnd
                }
                repository.upsertPeriodLog(
                    PeriodLogEntity(
                        id = recLog.id,
                        startDate = recStart.toString(),
                        endDate = newEnd.toString()
                    )
                )
            } else {
                repository.upsertPeriodLog(
                    PeriodLogEntity(
                        startDate = startDate,
                        endDate = safeEnd ?: startDate
                    )
                )
            }

            repository.normalizePeriodLogs()

            val newPeriods = repository.getAllPeriodLogsDirect()
            val newDaily = repository.getAllDailyLogsDirect()
            val newSummary = CycleCalculator.calculateSummary(
                periodLogs = newPeriods,
                dailyLogs = newDaily,
                today = today
            )

            checkAndEmitAccuracyImprovement(oldSummary, newSummary)

            val settings = repository.getUserSettingsDirect()
            if (settings?.remindersEnabled == true) {
                PeriodReminderScheduler.scheduleDailyReminder(context)
            }
            updateWidget()
        }
    }

    fun togglePeriodDate(date: LocalDate) {
        val today = LocalDate.now()
        if (date.isAfter(today)) return

        val oldSummary = uiState.value.cycleSummary

        viewModelScope.launch {
            repository.togglePeriodDate(date, today)

            val newPeriods = repository.getAllPeriodLogsDirect()
            val newDaily = repository.getAllDailyLogsDirect()
            val newSummary = CycleCalculator.calculateSummary(
                periodLogs = newPeriods,
                dailyLogs = newDaily,
                today = today
            )

            checkAndEmitAccuracyImprovement(oldSummary, newSummary)

            val settings = repository.getUserSettingsDirect()
            if (settings?.remindersEnabled == true) {
                PeriodReminderScheduler.scheduleDailyReminder(context)
            }
            updateWidget()
        }
    }

    fun deletePeriod(id: Long) {
        viewModelScope.launch {
            repository.deletePeriodLogById(id)
            val settings = repository.getUserSettingsDirect()
            if (settings?.remindersEnabled == true) {
                PeriodReminderScheduler.scheduleDailyReminder(context)
            }
            updateWidget()
        }
    }

    fun deletePeriodLog(log: PeriodLogEntity) {
        viewModelScope.launch {
            repository.deletePeriodLogById(log.id)
            val settings = repository.getUserSettingsDirect()
            if (settings?.remindersEnabled == true) {
                PeriodReminderScheduler.scheduleDailyReminder(context)
            }
            updateWidget()
        }
    }

    fun restorePeriodLog(log: PeriodLogEntity) {
        val today = LocalDate.now()
        val start = try { LocalDate.parse(log.startDate) } catch (_: Exception) { return }
        if (start.isAfter(today)) return

        val safeEnd = try {
            log.endDate?.takeIf { it.isNotBlank() }?.let { endStr ->
                val end = LocalDate.parse(endStr)
                if (end.isAfter(today)) today.toString()
                else if (end.isBefore(start)) start.toString()
                else endStr
            }
        } catch (_: Exception) {
            null
        }

        viewModelScope.launch {
            repository.upsertPeriodLog(log.copy(endDate = safeEnd))
            repository.normalizePeriodLogs()
            val settings = repository.getUserSettingsDirect()
            if (settings?.remindersEnabled == true) {
                PeriodReminderScheduler.scheduleDailyReminder(context)
            }
            updateWidget()
        }
    }

    fun saveDailyLog(dailyLog: DailyLogEntity) {
        val today = LocalDate.now()
        val date = try { LocalDate.parse(dailyLog.date) } catch (_: Exception) { return }
        if (date.isAfter(today)) return

        viewModelScope.launch {
            repository.upsertDailyLog(dailyLog)
            updateWidget()
        }
    }

    fun updateSettings(
        cycleLength: Int,
        periodLength: Int,
        remindersEnabled: Boolean,
        appLockEnabled: Boolean = uiState.value.userSettings.appLockEnabled,
        themeMode: String = uiState.value.userSettings.themeMode
    ) {
        viewModelScope.launch {
            val currentSettings = repository.getUserSettingsDirect() ?: UserSettingsEntity()
            repository.upsertUserSettings(
                currentSettings.copy(
                    defaultCycleLength = cycleLength,
                    defaultPeriodLength = periodLength,
                    remindersEnabled = remindersEnabled,
                    appLockEnabled = appLockEnabled,
                    themeMode = themeMode.uppercase()
                )
            )
            if (remindersEnabled) {
                PeriodReminderScheduler.scheduleDailyReminder(context)
            } else {
                PeriodReminderScheduler.cancelReminder(context)
            }
            updateWidget()
        }
    }

    fun hasPin(): Boolean = pinManager.hasPin()

    fun verifyPin(pin: String): Boolean = pinManager.verifyPin(pin)

    fun savePin(pin: String) {
        pinManager.savePin(pin)
    }

    fun exportBackup(context: Context, uri: Uri, onResult: (Boolean) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val success = BackupManager.exportBackupToJson(context, uri, repository)
            withContext(Dispatchers.Main) { onResult(success) }
        }
    }

    fun importBackup(context: Context, uri: Uri, onResult: (Boolean) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val success = BackupManager.importBackupFromJson(context, uri, repository)
            withContext(Dispatchers.Main) {
                if (success) {
                    withContext(Dispatchers.IO) {
                        try { repository.normalizePeriodLogs() } catch (_: Exception) {}
                    }
                    updateWidget()
                }
                onResult(success)
            }
        }
    }

    fun exportPdfReport(context: Context, uri: Uri, onResult: (Boolean) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val success = PdfExporter.generatePdfReport(context, uri, uiState.value)
            withContext(Dispatchers.Main) { onResult(success) }
        }
    }

    fun checkForUpdates(onResult: (UpdateInfo) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val info = UpdateChecker.checkForUpdate()
            withContext(Dispatchers.Main) {
                onResult(info)
            }
        }
    }

    fun clearAllData() {
        viewModelScope.launch(Dispatchers.IO) {
            PeriodReminderScheduler.cancelReminder(context)
            pinManager.clearPin()
            repository.clearAllPeriodLogs()
            repository.clearAllDailyLogs()
            repository.clearUserSettings()
            updateWidget()
        }
    }

    class Factory(
        private val application: Application,
        private val repository: PulseRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(PulseViewModel::class.java)) {
                return PulseViewModel(application, repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
