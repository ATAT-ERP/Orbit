package com.example.orbit.data.repository

import com.example.orbit.data.model.UserDto
import com.example.orbit.data.model.UserUpdateDto
import com.example.orbit.data.network.NetworkResult
import com.example.orbit.data.network.UserService
import com.example.orbit.data.network.safeApiCall

class UserRepository(private val userService: UserService) {

    suspend fun getCurrentUser(): NetworkResult<UserDto> {
        return safeApiCall { userService.getCurrentUser() }
    }

    suspend fun updateCurrentUser(update: UserUpdateDto): NetworkResult<UserDto> {
        return safeApiCall { userService.updateCurrentUser(update) }
    }
}