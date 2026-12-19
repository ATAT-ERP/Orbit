package com.example.orbit.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class AccountDto(
    val id: Int,
    val code: String,
    val name: String,
    @SerialName("account_type") val accountType: String,
    @SerialName("is_active") val isActive: Boolean
)