package com.example.orbit.dto

class DeadlineRepository(private val deadlineService: DeadlineService) {

    suspend fun getDeadlines(
        companyId: String,
        dateFrom: String? = null,
        dateTo: String? = null
    ): NetworkResult<List<DeadlineDto>> {
        return safeApiCall { deadlineService.getDeadlines(companyId, dateFrom, dateTo) }
    }

    suspend fun getDeadline(deadlineId: String): NetworkResult<DeadlineDto> {
        return safeApiCall { deadlineService.getDeadline(deadlineId) }
    }

    suspend fun completeDeadline(deadlineId: String): NetworkResult<DeadlineDto> {
        return safeApiCall { deadlineService.updateStatus(deadlineId, DeadlineStatusDto("completed")) }
    }
}