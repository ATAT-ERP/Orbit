package com.example.orbit.data.repository

import com.example.orbit.data.model.CreditNoteDto
import com.example.orbit.data.model.CreditNoteItemDto
import com.example.orbit.data.model.InvoiceDto
import com.example.orbit.data.model.PointOfSaleDto
import com.example.orbit.data.network.BillingService
import com.example.orbit.data.network.NetworkResult
import com.example.orbit.data.network.safeApiCall

class BillingRepository(private val billingService: BillingService) {

    suspend fun getInvoices(companyId: String): NetworkResult<List<InvoiceDto>> {
        return safeApiCall { billingService.getInvoices(companyId) }
    }

    suspend fun getInvoice(companyId: String, invoiceId: Int): NetworkResult<InvoiceDto> {
        return safeApiCall { billingService.getInvoice(companyId, invoiceId) }
    }

    suspend fun getCreditNotes(companyId: String): NetworkResult<List<CreditNoteDto>> {
        return safeApiCall { billingService.getCreditNotes(companyId) }
    }

    suspend fun getCreditNote(companyId: String, creditNoteId: Int): NetworkResult<CreditNoteDto> {
        return safeApiCall { billingService.getCreditNote(companyId, creditNoteId) }
    }

    suspend fun getCreditNoteItems(
        companyId: String,
        creditNoteId: Int
    ): NetworkResult<List<CreditNoteItemDto>> {
        return safeApiCall { billingService.getCreditNoteItems(companyId, creditNoteId) }
    }

    suspend fun getPointsOfSale(companyId: String): NetworkResult<List<PointOfSaleDto>> {
        return safeApiCall { billingService.getPointsOfSale(companyId) }
    }
}