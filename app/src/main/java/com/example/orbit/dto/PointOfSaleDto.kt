package com.example.orbit.dto

import kotlinx.serialization.Serializable

@Serializable
data class PointOfSaleDto(
    val id: Int,
    val number: String
)