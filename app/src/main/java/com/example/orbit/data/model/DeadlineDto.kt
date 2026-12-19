package com.example.orbit.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// overdue y due_soon vienen calculados por el backend
@Serializable
data class DeadlineDto(
    val id: String,
    val company: String,
    val name: String,
    val period: String?,
    @SerialName("due_date") val dueDate: String,
    val status: String,
    val notes: String?,
    @SerialName("created_at") val createdAt: String,
    @SerialName("updated_at") val updatedAt: String,
    val overdue: Boolean,
    @SerialName("due_soon") val dueSoon: Boolean
)

// Cuerpo del PATCH para cambiar solo el estado
@Serializable
data class DeadlineStatusDto(val status: String)