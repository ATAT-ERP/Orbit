package com.example.orbit.dto

import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path

interface BillingService {
    @GET("billing/companies/{companyId}/invoices/")
    suspend fun getInvoices(@Path("companyId") companyId: String): Response<List<InvoiceDto>>
}