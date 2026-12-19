package com.example.orbit.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class InvoiceDto(
    val id: Int,
    @SerialName("point_of_sale") val pointOfSale: Int,
    @SerialName("point_of_sale_number") val pointOfSaleNumber: String,
    @SerialName("invoice_type") val invoiceType: Int,
    @SerialName("invoice_type_display") val invoiceTypeDisplay: String,
    val status: String,
    val number: Int?,
    @SerialName("formatted_number") val formattedNumber: String?,
    @SerialName("issue_date") val issueDate: String?,
    @SerialName("concept_display") val conceptDisplay: String,
    @SerialName("service_date_from") val serviceDateFrom: String?,
    @SerialName("service_date_to") val serviceDateTo: String?,
    @SerialName("due_date") val dueDate: String?,
    @SerialName("receiver_name") val receiverName: String,
    @SerialName("receiver_vat_condition") val receiverVatCondition: Int,
    @SerialName("receiver_document_type") val receiverDocumentType: Int,
    @SerialName("receiver_document_number") val receiverDocumentNumber: String,
    @SerialName("receiver_address") val receiverAddress: String,
    val items: List<InvoiceItemDto>,
    val taxes: List<InvoiceTaxDto>,
    @SerialName("net_taxed") val netTaxed: String,
    @SerialName("net_untaxed") val netUntaxed: String,
    @SerialName("net_exempt") val netExempt: String,
    @SerialName("vat_amount") val vatAmount: String,
    val total: String,
    @SerialName("issuer_legal_name") val issuerLegalName: String?,
    @SerialName("issuer_tax_id") val issuerTaxId: String?,
    @SerialName("issuer_address") val issuerAddress: String?,
    @SerialName("issuer_vat_condition") val issuerVatCondition: Int?,
    @SerialName("issuer_gross_income") val issuerGrossIncome: String?,
    @SerialName("issuer_activity_start_date") val issuerActivityStartDate: String?,
    @SerialName("created_at") val createdAt: String
)

@Serializable
data class InvoiceItemDto(
    val id: Int,
    val description: String,
    val quantity: String,
    @SerialName("unit_price") val unitPrice: String,
    val discount: String,
    @SerialName("tax_treatment") val taxTreatment: String,
    @SerialName("vat_rate") val vatRate: Int?
)

@Serializable
data class InvoiceTaxDto(
    val id: Int,
    @SerialName("tax_type") val taxType: String,
    @SerialName("vat_rate") val vatRate: Int?,
    @SerialName("base_amount") val baseAmount: String,
    val amount: String
)

@Serializable
data class CreditNoteDto(
    val id: Int,
    @SerialName("point_of_sale") val pointOfSale: Int,
    @SerialName("credit_note_type") val creditNoteType: Int,
    val status: String,
    val number: Int?,
    @SerialName("issue_date") val issueDate: String?,
    @SerialName("credit_note_invoices") val creditNoteInvoices: List<CreditNoteInvoiceDto>,
    @SerialName("receiver_name") val receiverName: String?,
    @SerialName("receiver_vat_condition") val receiverVatCondition: Int?,
    @SerialName("receiver_document_type") val receiverDocumentType: Int?,
    @SerialName("receiver_document_number") val receiverDocumentNumber: String?,
    @SerialName("receiver_address") val receiverAddress: String?,
    @SerialName("net_taxed") val netTaxed: String,
    @SerialName("net_untaxed") val netUntaxed: String,
    @SerialName("net_exempt") val netExempt: String,
    @SerialName("vat_amount") val vatAmount: String,
    val total: String,
    @SerialName("issuer_legal_name") val issuerLegalName: String?,
    @SerialName("issuer_tax_id") val issuerTaxId: String?,
    @SerialName("issuer_address") val issuerAddress: String?,
    @SerialName("issuer_vat_condition") val issuerVatCondition: Int?,
    @SerialName("issuer_gross_income") val issuerGrossIncome: String?,
    @SerialName("issuer_activity_start_date") val issuerActivityStartDate: String?,
    @SerialName("created_at") val createdAt: String
)

@Serializable
data class CreditNoteInvoiceDto(
    val id: Int,
    val invoice: Int,
    val total: String
)

@Serializable
data class CreditNoteItemDto(
    val id: Int,
    @SerialName("credit_note_invoice") val creditNoteInvoice: Int,
    val description: String,
    val quantity: String,
    @SerialName("unit_price") val unitPrice: String,
    val discount: String,
    @SerialName("tax_treatment") val taxTreatment: String,
    @SerialName("vat_rate") val vatRate: Int?
)

@Serializable
data class PointOfSaleDto(
    val id: Int,
    val number: String
)