package com.example.orbit.dto

sealed class NetworkResult<out T> {
    data class Success<T>(val data: T) : NetworkResult<T>()
    // errors: motivos por campo que NexusBack manda en las validaciones
    data class Error(
        val code: String,
        val message: String,
        val httpCode: Int,
        val errors: Map<String, List<String>>? = null
    ) : NetworkResult<Nothing>()
    data class Exception(val e: Throwable) : NetworkResult<Nothing>()
}