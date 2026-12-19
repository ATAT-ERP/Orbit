package com.example.orbit.data.repository

import com.example.orbit.data.model.AccountDto
import com.example.orbit.data.model.GeneralLedgerRowDto
import com.example.orbit.data.model.JournalEntryDetailDto
import com.example.orbit.data.model.JournalEntryDto
import com.example.orbit.data.model.TrialBalanceRowDto
import com.example.orbit.data.network.AccountingService
import com.example.orbit.data.network.NetworkResult
import com.example.orbit.data.network.safeApiCall

class AccountingRepository(private val accountingService: AccountingService) {

    // Sin filtros devuelve todo el historial, como lo usa el dashboard
    suspend fun getJournalEntries(
        companyId: String,
        status: String? = null,
        sourceType: String? = null,
        dateFrom: String? = null,
        dateTo: String? = null
    ): NetworkResult<List<JournalEntryDto>> {
        return safeApiCall {
            accountingService.getJournalEntries(companyId, status, sourceType, dateFrom, dateTo)
        }
    }

    suspend fun getJournalEntry(companyId: String, entryId: Int): NetworkResult<JournalEntryDetailDto> {
        return safeApiCall { accountingService.getJournalEntry(companyId, entryId) }
    }

    suspend fun getAccounts(companyId: String): NetworkResult<List<AccountDto>> {
        return safeApiCall { accountingService.getAccounts(companyId) }
    }

    suspend fun getDailyJournal(
        companyId: String,
        dateFrom: String?,
        dateTo: String?
    ): NetworkResult<List<JournalEntryDetailDto>> {
        return safeApiCall { accountingService.getDailyJournal(companyId, dateFrom, dateTo) }
    }

    suspend fun getGeneralLedger(
        companyId: String,
        accountId: Int,
        dateFrom: String?,
        dateTo: String?
    ): NetworkResult<List<GeneralLedgerRowDto>> {
        return safeApiCall { accountingService.getGeneralLedger(companyId, accountId, dateFrom, dateTo) }
    }

    suspend fun getTrialBalance(
        companyId: String,
        dateFrom: String?,
        dateTo: String?
    ): NetworkResult<List<TrialBalanceRowDto>> {
        return safeApiCall { accountingService.getTrialBalance(companyId, dateFrom, dateTo) }
    }
}