package com.jeysi.pulse.worker

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.jeysi.pulse.R
import com.jeysi.pulse.data.local.PulseDatabase
import com.jeysi.pulse.domain.CycleCalculator
import kotlinx.coroutines.flow.firstOrNull
import java.time.LocalDate

class PeriodReminderWorker(
    private val context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        return try {
            val database = PulseDatabase.getDatabase(context)
            val dao = database.pulseDao()

            val periodLogs = dao.getAllPeriodLogs().firstOrNull() ?: emptyList()
            val settings = dao.getUserSettingsDirect()

            if (settings?.remindersEnabled == true && periodLogs.isNotEmpty()) {
                val summary = CycleCalculator.calculateSummary(
                    periodLogs = periodLogs,
                    defaultCycleLength = settings.defaultCycleLength,
                    defaultPeriodLength = settings.defaultPeriodLength
                )

                val daysUntil = summary.daysUntilNextPeriod
                if (daysUntil != null && (daysUntil == 2 || daysUntil == 3)) {
                    val prefs = context.getSharedPreferences("pulse_reminder_prefs", Context.MODE_PRIVATE)
                    val todayStr = LocalDate.now().toString()
                    val lastNotified = prefs.getString("last_notified_date", null)
                    if (lastNotified != todayStr && canSendNotification()) {
                        sendNotification(daysUntil)
                        prefs.edit().putString("last_notified_date", todayStr).apply()
                    }
                }
            }
            Result.success()
        } catch (_: Exception) {
            Result.failure()
        }
    }

    private fun canSendNotification(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    private fun sendNotification(daysUntil: Int) {
        val notificationManager = ContextCompat.getSystemService(
            context,
            NotificationManager::class.java
        ) ?: return

        val channelId = "period_reminders_channel"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Period Reminders",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Discreet notifications for predicted cycle start dates"
            }
            notificationManager.createNotificationChannel(channel)
        }

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("PULSE")
            .setContentText("Your cycle may start in $daysUntil days.")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(NOTIFICATION_ID, notification)
    }

    companion object {
        const val NOTIFICATION_ID = 1001
        const val WORK_NAME = "period_reminder_work"
    }
}
