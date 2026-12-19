package com.example.orbit.data.repository

import com.example.orbit.data.model.CompanyDto
import com.example.orbit.data.network.CompanyService
import com.example.orbit.data.network.NetworkResult
import com.example.orbit.data.network.safeApiCall

class CompanyRepository(private val companyService: CompanyService) {

    suspend fun getCompanies(): NetworkResult<List<CompanyDto>> {
        return safeApiCall { companyService.getCompanies() }
    }
}