package com.example.orbit.dto

class AccountingRepository(private val accountingService: AccountingService) {

    suspend fun getJournalEntries(companyId: String): NetworkResult<List<JournalEntryDto>> {
        return safeApiCall { accountingService.getJournalEntries(companyId) }
    }
}