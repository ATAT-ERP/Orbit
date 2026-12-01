package com.example.orbit.dto

class BillingRepository(private val billingService: BillingService) {

    suspend fun getInvoices(companyId: String): NetworkResult<List<InvoiceDto>> {
        return safeApiCall { billingService.getInvoices(companyId) }
    }
}