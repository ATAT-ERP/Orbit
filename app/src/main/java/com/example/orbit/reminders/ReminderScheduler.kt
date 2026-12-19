package com.example.orbit.reminders

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import java.time.Duration
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

// Programa la revisión diaria de vencimientos. Cada revisión deja programada la del día siguiente.
object ReminderScheduler {
    private const val WORK_NAME = "recordatorios_vencimientos"

    // Al guardar se reemplaza lo programado; desde la revisión se encadena la siguiente
    fun schedule(context: Context, config: ReminderConfig, policy: ExistingWorkPolicy = ExistingWorkPolicy.REPLACE) {
        if (!config.enabled) {
            cancel(context)
            return
        }
        val now = LocalDateTime.now()
        val delay = Duration.between(now, nextRun(now, config.time))
        val request = OneTimeWorkRequestBuilder<DeadlineReminderWorker>()
            .setInitialDelay(delay.toMillis(), TimeUnit.MILLISECONDS)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(WORK_NAME, policy, request)
    }

    fun cancel(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
    }
}