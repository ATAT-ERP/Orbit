package com.example.orbit.data.network

import com.example.orbit.data.model.LoginRequestDto
import com.example.orbit.data.model.LoginResponseDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

interface AuthService {

    @POST("users/login/")
    suspend fun login(@Body body: LoginRequestDto): Response<LoginResponseDto>

    @POST("users/logout/")
    suspend fun logout(): Response<Unit>
}