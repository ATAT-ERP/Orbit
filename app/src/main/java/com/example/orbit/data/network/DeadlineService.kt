package com.example.orbit.data.network

import com.example.orbit.data.model.DeadlineDto
import com.example.orbit.data.model.DeadlineStatusDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.Path
import retrofit2.http.Query

interface DeadlineService {
    // Fechas opcionales: si son null no se envían
    @GET("deadlines/")
    suspend fun getDeadlines(
        @Query("company_id") companyId: String,
        @Query("due_date_from") dateFrom: String?,
        @Query("due_date_to") dateTo: String?
    ): Response<List<DeadlineDto>>

    @GET("deadlines/{id}/")
    suspend fun getDeadline(@Path("id") deadlineId: String): Response<DeadlineDto>

    @PATCH("deadlines/{id}/")
    suspend fun updateStatus(
        @Path("id") deadlineId: String,
        @Body body: DeadlineStatusDto
    ): Response<DeadlineDto>
}