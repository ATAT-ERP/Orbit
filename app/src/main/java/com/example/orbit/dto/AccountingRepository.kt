package com.example.orbit.dto

class AccountingRepository(private val accountingService: AccountingService) {

    suspend fun getJournalEntries(companyId: String): NetworkResult<List<JournalEntryDto>> {
        return safeApiCall { accountingService.getJournalEntries(companyId) }
    }

    suspend fun getJournalEntry(companyId: String, entryId: Int): NetworkResult<JournalEntryDetailDto> {
        return safeApiCall { accountingService.getJournalEntry(companyId, entryId) }
    }
}