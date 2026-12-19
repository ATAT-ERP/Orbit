package com.example.orbit.data.network

import com.example.orbit.data.model.AccountDto
import com.example.orbit.data.model.GeneralLedgerRowDto
import com.example.orbit.data.model.JournalEntryDetailDto
import com.example.orbit.data.model.JournalEntryDto
import com.example.orbit.data.model.TrialBalanceRowDto
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface AccountingService {
    // Filtros del historial: los null no se envían
    @GET("accounting/companies/{companyId}/journal-entries/")
    suspend fun getJournalEntries(
        @Path("companyId") companyId: String,
        @Query("status") status: String?,
        @Query("source_type") sourceType: String?,
        @Query("accounting_date_from") dateFrom: String?,
        @Query("accounting_date_to") dateTo: String?
    ): Response<List<JournalEntryDto>>

    @GET("accounting/companies/{companyId}/journal-entries/{entryId}/")
    suspend fun getJournalEntry(
        @Path("companyId") companyId: String,
        @Path("entryId") entryId: Int
    ): Response<JournalEntryDetailDto>

    @GET("accounting/companies/{companyId}/accounts/")
    suspend fun getAccounts(@Path("companyId") companyId: String): Response<List<AccountDto>>

    // Reportes: las fechas son opcionales; si son null, Retrofit no las envía y se consulta todo el historial
    @GET("accounting/companies/{companyId}/reports/daily-journal/")
    suspend fun getDailyJournal(
        @Path("companyId") companyId: String,
        @Query("accounting_date_from") dateFrom: String?,
        @Query("accounting_date_to") dateTo: String?
    ): Response<List<JournalEntryDetailDto>>

    @GET("accounting/companies/{companyId}/reports/general-ledger/{accountId}/")
    suspend fun getGeneralLedger(
        @Path("companyId") companyId: String,
        @Path("accountId") accountId: Int,
        @Query("accounting_date_from") dateFrom: String?,
        @Query("accounting_date_to") dateTo: String?
    ): Response<List<GeneralLedgerRowDto>>

    @GET("accounting/companies/{companyId}/reports/trial-balance/")
    suspend fun getTrialBalance(
        @Path("companyId") companyId: String,
        @Query("accounting_date_from") dateFrom: String?,
        @Query("accounting_date_to") dateTo: String?
    ): Response<List<TrialBalanceRowDto>>
}