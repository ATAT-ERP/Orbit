package com.example.orbit.reminders

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.WorkerParameters
import com.example.orbit.data.network.NetworkModule
import com.example.orbit.data.network.NetworkResult
import com.example.orbit.data.session.SupabaseClient
import io.github.jan.supabase.gotrue.SessionStatus
import io.github.jan.supabase.gotrue.auth
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import java.time.LocalDate

// Revisión diaria: consulta los vencimientos de todas las empresas del usuario y muestra los avisos
class DeadlineReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val config = ReminderSettings(applicationContext).load()
        if (!config.enabled) return Result.success()
        if (isLoggedIn()) {
            ReminderNotifications.show(applicationContext, buildReminders(loadDeadlines(), LocalDate.now()))
        }
        ReminderScheduler.schedule(applicationContext, config, ExistingWorkPolicy.APPEND_OR_REPLACE)
        return Result.success()
    }

    // Con la app cerrada, la sesión guardada tarda un momento en cargarse
    private suspend fun isLoggedIn(): Boolean {
        val status = withTimeoutOrNull(15_000) {
            SupabaseClient.client.auth.sessionStatus.first { it !is SessionStatus.LoadingFromStorage }
        }
        return status is SessionStatus.Authenticated
    }

    // Una consulta por empresa, hasta 3 días adelante; las vencidas entran porque no hay fecha desde
    private suspend fun loadDeadlines(): List<CompanyDeadline> {
        val companies = (NetworkModule.companyRepository.getCompanies() as? NetworkResult.Success)?.data.orEmpty()
        val until = LocalDate.now().plusDays(DAYS_BEFORE).toString()
        return companies.flatMap { company ->
            val result = NetworkModule.deadlineRepository.getDeadlines(company.id, dateTo = until)
            (result as? NetworkResult.Success)?.data.orEmpty().map { CompanyDeadline(company.name, it) }
        }
    }
}