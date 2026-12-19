package com.example.orbit.data.network

import com.example.orbit.data.model.UserDto
import com.example.orbit.data.model.UserUpdateDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH

interface UserService {
    @GET("users/me/")
    suspend fun getCurrentUser(): Response<UserDto>

    @PATCH("users/me/")
    suspend fun updateCurrentUser(@Body update: UserUpdateDto): Response<UserDto>
}