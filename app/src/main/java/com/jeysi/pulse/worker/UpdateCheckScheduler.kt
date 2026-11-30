package com.jeysi.pulse.worker

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

object UpdateCheckScheduler {
    private const val WORK_NAME = "pulse_update_check"

    fun schedule(context: Context) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val workRequest = PeriodicWorkRequestBuilder<UpdateCheckWorker>(24, TimeUnit.HOURS)
            .setConstraints(constraints)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            workRequest
        )
    }

    fun cancel(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
    }

    fun isAutoUpdateNotifyEnabled(context: Context): Boolean {
        val prefs = context.getSharedPreferences("pulse_update_prefs", Context.MODE_PRIVATE)
        return prefs.getBoolean("auto_update_notify", true)
    }

    fun setAutoUpdateNotifyEnabled(context: Context, enabled: Boolean) {
        val prefs = context.getSharedPreferences("pulse_update_prefs", Context.MODE_PRIVATE)
        prefs.edit().putBoolean("auto_update_notify", enabled).apply()
        if (enabled) {
            schedule(context)
        } else {
            cancel(context)
        }
    }
}
