package com.example.orbit.data.network

import com.example.orbit.data.model.CompanyDto
import retrofit2.Response
import retrofit2.http.GET

interface CompanyService {
    @GET("companies/")
    suspend fun getCompanies(): Response<List<CompanyDto>>
}