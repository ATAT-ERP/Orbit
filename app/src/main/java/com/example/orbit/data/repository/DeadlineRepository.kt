package com.example.orbit.data.repository

import com.example.orbit.data.model.DeadlineDto
import com.example.orbit.data.model.DeadlineStatusDto
import com.example.orbit.data.network.DeadlineService
import com.example.orbit.data.network.NetworkResult
import com.example.orbit.data.network.safeApiCall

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