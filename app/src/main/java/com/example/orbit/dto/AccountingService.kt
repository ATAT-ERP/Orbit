package com.example.orbit.dto

import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path

interface AccountingService {
    @GET("accounting/companies/{companyId}/journal-entries/")
    suspend fun getJournalEntries(@Path("companyId") companyId: String): Response<List<JournalEntryDto>>

    @GET("accounting/companies/{companyId}/journal-entries/{entryId}/")
    suspend fun getJournalEntry(
        @Path("companyId") companyId: String,
        @Path("entryId") entryId: Int
    ): Response<JournalEntryDetailDto>
}