package com.example.orbit.data.network

import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import retrofit2.Response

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

@Serializable
data class ApiErrorDto(
    val code: String,
    val message: String,
    val errors: Map<String, List<String>>? = null
)

suspend fun <T> safeApiCall(call: suspend () -> Response<T>): NetworkResult<T> {
    return try {
        val response = call()
        val body = response.body()
        if (response.isSuccessful && body != null) {
            NetworkResult.Success(body)
        } else {
            val errorBodyText = response.errorBody()?.string()
            val errorDto: ApiErrorDto? = errorBodyText?.let { text ->
                try {
                    NexusBackClient.jsonConfig.decodeFromString<ApiErrorDto>(text)
                } catch (e: Exception) {
                    null
                }
            }
            NetworkResult.Error(
                code = errorDto?.code ?: "UNKNOWN_ERROR",
                message = errorDto?.message ?: "Error inesperado",
                httpCode = response.code(),
                errors = errorDto?.errors
            )
        }
    } catch (e: Exception) {
        NetworkResult.Exception(e)
    }
}