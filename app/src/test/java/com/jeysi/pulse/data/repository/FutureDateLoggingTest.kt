package com.jeysi.pulse.data.repository

import com.jeysi.pulse.data.local.PulseDao
import com.jeysi.pulse.data.local.entity.DailyLogEntity
import com.jeysi.pulse.data.local.entity.PeriodLogEntity
import com.jeysi.pulse.data.local.entity.UserSettingsEntity
import com.jeysi.pulse.domain.CycleCalculator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

class FakePulseDao : PulseDao {
    private val periodLogs = mutableListOf<PeriodLogEntity>()
    private val dailyLogs = mutableMapOf<String, DailyLogEntity>()
    private var userSettings: UserSettingsEntity? = null
    private var nextPeriodId = 1L

    private val _periodFlow = MutableStateFlow<List<PeriodLogEntity>>(emptyList())
    private val _dailyFlow = MutableStateFlow<List<DailyLogEntity>>(emptyList())
    private val _settingsFlow = MutableStateFlow<UserSettingsEntity?>(null)

    private fun notifyPeriodChange() {
        _periodFlow.value = periodLogs.toList().sortedByDescending { it.startDate }
    }

    private fun notifyDailyChange() {
        _dailyFlow.value = dailyLogs.values.toList().sortedByDescending { it.date }
    }

    override fun getAllPeriodLogs(): Flow<List<PeriodLogEntity>> = _periodFlow

    override suspend fun getAllPeriodLogsDirect(): List<PeriodLogEntity> =
        periodLogs.toList().sortedBy { it.startDate }

    override suspend fun getPeriodLogById(id: Long): PeriodLogEntity? =
        periodLogs.find { it.id == id }

    override suspend fun upsertPeriodLog(periodLog: PeriodLogEntity): Long {
        if (periodLog.id == 0L) {
            val assigned = periodLog.copy(id = nextPeriodId++)
            periodLogs.add(assigned)
            notifyPeriodChange()
            return assigned.id
        } else {
            val idx = periodLogs.indexOfFirst { it.id == periodLog.id }
            if (idx >= 0) {
                periodLogs[idx] = periodLog
            } else {
                periodLogs.add(periodLog)
            }
            notifyPeriodChange()
            return periodLog.id
        }
    }

    override suspend fun deletePeriodLog(periodLog: PeriodLogEntity) {
        periodLogs.removeAll { it.id == periodLog.id }
        notifyPeriodChange()
    }

    override suspend fun deletePeriodLogById(id: Long) {
        periodLogs.removeAll { it.id == id }
        notifyPeriodChange()
    }

    override suspend fun clearAllPeriodLogs() {
        periodLogs.clear()
        notifyPeriodChange()
    }

    override fun getAllDailyLogs(): Flow<List<DailyLogEntity>> = _dailyFlow

    override suspend fun getAllDailyLogsDirect(): List<DailyLogEntity> =
        dailyLogs.values.toList().sortedByDescending { it.date }

    override fun getDailyLogByDate(date: String): Flow<DailyLogEntity?> =
        _dailyFlow.map { list -> list.find { it.date == date } }

    override suspend fun getDailyLogByDateDirect(date: String): DailyLogEntity? =
        dailyLogs[date]

    override suspend fun upsertDailyLog(dailyLog: DailyLogEntity) {
        dailyLogs[dailyLog.date] = dailyLog
        notifyDailyChange()
    }

    override suspend fun deleteDailyLog(dailyLog: DailyLogEntity) {
        dailyLogs.remove(dailyLog.date)
        notifyDailyChange()
    }

    override suspend fun deleteDailyLogByDate(date: String) {
        dailyLogs.remove(date)
        notifyDailyChange()
    }

    override suspend fun clearAllDailyLogs() {
        dailyLogs.clear()
        notifyDailyChange()
    }

    override fun getUserSettings(): Flow<UserSettingsEntity?> = _settingsFlow

    override suspend fun getUserSettingsDirect(): UserSettingsEntity? = userSettings

    override suspend fun upsertUserSettings(settings: UserSettingsEntity) {
        userSettings = settings
        _settingsFlow.value = settings
    }

    override suspend fun clearUserSettings() {
        userSettings = null
        _settingsFlow.value = null
    }
}

class FutureDateLoggingTest {

    private lateinit var fakeDao: FakePulseDao
    private lateinit var repository: PulseRepository
    private val today = LocalDate.of(2026, 3, 3)

    @Before
    fun setUp() {
        fakeDao = FakePulseDao()
        repository = PulseRepository(fakeDao)
    }

    @Test
    fun `past dates and today save cleanly`() = runBlocking {
        // Save period log on past date
        val pastResult = repository.upsertPeriodLog(
            PeriodLogEntity(startDate = "2026-02-01", endDate = "2026-02-05"),
            today = today
        )
        assertTrue(pastResult > 0)

        // Save period log starting today
        val todayResult = repository.upsertPeriodLog(
            PeriodLogEntity(startDate = "2026-03-03", endDate = "2026-03-03"),
            today = today
        )
        assertTrue(todayResult > 0)

        // Save daily log on past date
        repository.upsertDailyLog(
            DailyLogEntity(date = "2026-03-02", symptoms = "Cramps", energyLevel = 4),
            today = today
        )

        // Save daily log on today
        repository.upsertDailyLog(
            DailyLogEntity(date = "2026-03-03", symptoms = "Headache", energyLevel = 3),
            today = today
        )

        val periods = fakeDao.getAllPeriodLogsDirect()
        assertEquals(2, periods.size)

        val dailyLog = repository.getDailyLogByDateDirect("2026-03-02")
        assertEquals("Cramps", dailyLog?.symptoms)

        val todayDaily = repository.getDailyLogByDateDirect("2026-03-03")
        assertEquals("Headache", todayDaily?.symptoms)
    }

    @Test
    fun `future period logs and daily logs are rejected`() = runBlocking {
        // Future period log (startDate > today)
        val futurePeriodResult = repository.upsertPeriodLog(
            PeriodLogEntity(startDate = "2026-03-04", endDate = "2026-03-08"),
            today = today
        )
        assertEquals(-1L, futurePeriodResult)
        assertTrue(fakeDao.getAllPeriodLogsDirect().isEmpty())

        // Future daily log (date > today)
        repository.upsertDailyLog(
            DailyLogEntity(date = "2026-03-04", symptoms = "Cramps"),
            today = today
        )
        assertNull(repository.getDailyLogByDateDirect("2026-03-04"))
        assertTrue(fakeDao.getAllDailyLogsDirect().isEmpty())

        // Period starting today but endDate in future -> endDate clamped to today
        val clampedResult = repository.upsertPeriodLog(
            PeriodLogEntity(startDate = "2026-03-03", endDate = "2026-03-10"),
            today = today
        )
        assertTrue(clampedResult > 0)
        val saved = repository.getPeriodLogById(clampedResult)
        assertEquals("2026-03-03", saved?.startDate)
        assertEquals("2026-03-03", saved?.endDate)
    }

    @Test
    fun `togglePeriodDate logs Today, past dates, removes logged day, and blocks future dates`() = runBlocking {
        // 1. Toggle Today (2026-03-03)
        repository.togglePeriodDate(today, today = today)
        val periodsAfterToday = fakeDao.getAllPeriodLogsDirect()
        assertEquals(1, periodsAfterToday.size)
        assertEquals("2026-03-03", periodsAfterToday[0].startDate)
        assertEquals("2026-03-03", periodsAfterToday[0].endDate)

        val summaryAfterToday = CycleCalculator.calculateSummary(periodsAfterToday, today = today)
        assertTrue(summaryAfterToday.isActivePeriod)

        // 2. Toggle past dates (2026-02-10 and 2026-02-11)
        val feb10 = LocalDate.of(2026, 2, 10)
        val feb11 = LocalDate.of(2026, 2, 11)
        repository.togglePeriodDate(feb10, today = today)
        repository.togglePeriodDate(feb11, today = today)

        val periodsAfterFeb = fakeDao.getAllPeriodLogsDirect()
        assertEquals(2, periodsAfterFeb.size)
        assertEquals("2026-02-10", periodsAfterFeb[0].startDate)
        assertEquals("2026-02-11", periodsAfterFeb[0].endDate)

        // 3. Toggle Feb 10 again -> removes Feb 10 cleanly, leaving only Feb 11
        repository.togglePeriodDate(feb10, today = today)
        val periodsAfterRemove = fakeDao.getAllPeriodLogsDirect()
        assertEquals(2, periodsAfterRemove.size)
        assertEquals("2026-02-11", periodsAfterRemove[0].startDate)
        assertEquals("2026-02-11", periodsAfterRemove[0].endDate)

        // 4. Try toggling future date (2026-03-04) -> blocked
        val futureDate = LocalDate.of(2026, 3, 4)
        repository.togglePeriodDate(futureDate, today = today)
        val periodsAfterFuture = fakeDao.getAllPeriodLogsDirect()
        assertEquals(2, periodsAfterFuture.size)
        assertTrue(periodsAfterFuture.none { it.startDate == "2026-03-04" })
    }

    @Test
    fun `existing future-dated period logs are removed by cleanup and normal 28-day predictions resume`() = runBlocking {
        // Directly insert accidental future period logs into DAO
        fakeDao.upsertPeriodLog(PeriodLogEntity(id = 101, startDate = "2026-04-01", endDate = "2026-04-05"))
        fakeDao.upsertPeriodLog(PeriodLogEntity(id = 102, startDate = "2026-05-01", endDate = "2026-05-05"))

        // Directly insert period starting past with future end date
        fakeDao.upsertPeriodLog(PeriodLogEntity(id = 100, startDate = "2026-03-01", endDate = "2026-03-10"))

        // Directly insert valid past period
        fakeDao.upsertPeriodLog(PeriodLogEntity(id = 99, startDate = "2026-02-01", endDate = "2026-02-05"))

        // Run cleanup pass with today = 2026-03-03
        repository.cleanUpFuturePeriodLogs(today = today)

        val cleanedPeriods = fakeDao.getAllPeriodLogsDirect()

        // Verify future startDate entries (2026-04-01, 2026-05-01) were removed
        assertTrue(cleanedPeriods.none { log -> LocalDate.parse(log.startDate).isAfter(today) })

        // Verify period 2026-03-01 had endDate clamped to null
        val marchPeriod = cleanedPeriods.find { it.startDate == "2026-03-01" }
        assertNull(marchPeriod?.endDate)

        // Calculate cycle summary and verify normal 28-day predictions resume
        val summary = CycleCalculator.calculateSummary(
            periodLogs = cleanedPeriods,
            defaultCycleLength = 28,
            defaultPeriodLength = 5,
            today = today
        )

        assertEquals(LocalDate.of(2026, 3, 1), summary.lastPeriodStartDate)
        assertTrue(summary.predictedPeriods.isNotEmpty())
        // First predicted future cycle start date should be 2026-03-01 + 28 days = 2026-03-29
        val nextPredictedCycle = summary.predictedPeriods.find { it.startDate >= LocalDate.of(2026, 3, 29) }
        assertEquals(LocalDate.of(2026, 3, 29), nextPredictedCycle?.startDate)
    }
}
