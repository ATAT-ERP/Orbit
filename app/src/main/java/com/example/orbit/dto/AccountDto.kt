package com.example.orbit.dto

import kotlinx.serialization.Serializable

@Serializable
data class AccountDto(
    val id: Int,
    val code: String,
    val name: String
)