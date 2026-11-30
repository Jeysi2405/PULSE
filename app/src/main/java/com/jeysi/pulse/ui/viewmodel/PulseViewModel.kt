package com.jeysi.pulse.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.jeysi.pulse.data.local.entity.DailyLogEntity
import com.jeysi.pulse.data.local.entity.PeriodLogEntity
import com.jeysi.pulse.data.local.entity.UserSettingsEntity
import com.jeysi.pulse.data.repository.PulseRepository
import com.jeysi.pulse.domain.CycleCalculator
import com.jeysi.pulse.domain.CycleSummary
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PulseUiState(
    val periodLogs: List<PeriodLogEntity> = emptyList(),
    val dailyLogs: List<DailyLogEntity> = emptyList(),
    val userSettings: UserSettingsEntity = UserSettingsEntity(),
    val cycleSummary: CycleSummary = CycleSummary(),
    val isLoading: Boolean = false
)

class PulseViewModel(private val repository: PulseRepository) : ViewModel() {

    val uiState: StateFlow<PulseUiState> = combine(
        repository.allPeriodLogs,
        repository.allDailyLogs,
        repository.userSettings
    ) { periodLogs, dailyLogs, settings ->
        val userSettings = settings ?: UserSettingsEntity()
        val summary = CycleCalculator.calculateSummary(
            periodLogs = periodLogs,
            defaultCycleLength = userSettings.defaultCycleLength,
            defaultPeriodLength = userSettings.defaultPeriodLength
        )
        PulseUiState(
            periodLogs = periodLogs,
            dailyLogs = dailyLogs,
            userSettings = userSettings,
            cycleSummary = summary,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = PulseUiState(isLoading = true)
    )

    fun logPeriod(startDate: String, endDate: String? = null) {
        viewModelScope.launch {
            repository.upsertPeriodLog(
                PeriodLogEntity(
                    startDate = startDate,
                    endDate = endDate
                )
            )
        }
    }

    fun deletePeriod(id: Long) {
        viewModelScope.launch {
            repository.deletePeriodLogById(id)
        }
    }

    fun saveDailyLog(dailyLog: DailyLogEntity) {
        viewModelScope.launch {
            repository.upsertDailyLog(dailyLog)
        }
    }

    fun updateSettings(cycleLength: Int, periodLength: Int, remindersEnabled: Boolean) {
        viewModelScope.launch {
            val currentSettings = repository.getUserSettingsDirect() ?: UserSettingsEntity()
            repository.upsertUserSettings(
                currentSettings.copy(
                    defaultCycleLength = cycleLength,
                    defaultPeriodLength = periodLength,
                    remindersEnabled = remindersEnabled
                )
            )
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            repository.clearAllPeriodLogs()
            repository.clearAllDailyLogs()
            repository.clearUserSettings()
        }
    }

    class Factory(private val repository: PulseRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(PulseViewModel::class.java)) {
                return PulseViewModel(repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
