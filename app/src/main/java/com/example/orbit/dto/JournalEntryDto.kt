package com.example.orbit.dto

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