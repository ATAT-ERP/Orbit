package com.example.orbit.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class JournalEntryDto(
    val id: Int,
    val number: Int,
    @SerialName("accounting_date") val accountingDate: String,
    val description: String,
    val status: String
)

@Serializable
data class JournalEntryDetailDto(
    val id: Int,
    val number: Int,
    @SerialName("accounting_date") val accountingDate: String,
    val description: String,
    val status: String,
    @SerialName("source_type") val sourceType: String,
    @SerialName("source_id") val sourceId: String?,
    val currency: String,
    @SerialName("created_at") val createdAt: String,
    val lines: List<JournalLineDto>
)

@Serializable
data class JournalLineDto(
    val id: Int,
    @SerialName("account_code") val accountCode: String,
    @SerialName("account_name") val accountName: String,
    val description: String,
    val debit: String,
    val credit: String
)