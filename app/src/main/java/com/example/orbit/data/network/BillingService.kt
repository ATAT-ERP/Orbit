package com.example.orbit.data.network

import com.example.orbit.data.model.CreditNoteDto
import com.example.orbit.data.model.CreditNoteItemDto
import com.example.orbit.data.model.InvoiceDto
import com.example.orbit.data.model.PointOfSaleDto
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path

interface BillingService {
    @GET("billing/companies/{companyId}/invoices/")
    suspend fun getInvoices(@Path("companyId") companyId: String): Response<List<InvoiceDto>>

    @GET("billing/companies/{companyId}/invoices/{invoiceId}/")
    suspend fun getInvoice(
        @Path("companyId") companyId: String,
        @Path("invoiceId") invoiceId: Int
    ): Response<InvoiceDto>

    @GET("billing/companies/{companyId}/credit-notes/")
    suspend fun getCreditNotes(@Path("companyId") companyId: String): Response<List<CreditNoteDto>>

    @GET("billing/companies/{companyId}/credit-notes/{creditNoteId}/")
    suspend fun getCreditNote(
        @Path("companyId") companyId: String,
        @Path("creditNoteId") creditNoteId: Int
    ): Response<CreditNoteDto>

    @GET("billing/companies/{companyId}/credit-notes/{creditNoteId}/items/")
    suspend fun getCreditNoteItems(
        @Path("companyId") companyId: String,
        @Path("creditNoteId") creditNoteId: Int
    ): Response<List<CreditNoteItemDto>>

    @GET("billing/companies/{companyId}/points-of-sale/")
    suspend fun getPointsOfSale(@Path("companyId") companyId: String): Response<List<PointOfSaleDto>>
}