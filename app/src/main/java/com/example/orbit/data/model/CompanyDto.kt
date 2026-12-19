package com.example.orbit.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class CompanyDto(
    val id: String,
    val name: String,
    // Datos para reconocer la empresa en la selección; pueden venir vacíos
    @SerialName("legal_name") val legalName: String? = null,
    @SerialName("tax_id") val taxId: String? = null,
    val type: String? = null,
    @SerialName("address_city") val addressCity: String? = null
)