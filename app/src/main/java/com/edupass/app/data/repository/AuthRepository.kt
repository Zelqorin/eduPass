package com.edupass.app.data.repository

import com.edupass.app.data.remote.ApiClient
import com.edupass.app.data.remote.dto.ChangePasswordRequest
import com.edupass.app.data.remote.dto.LoginRequest

class AuthRepository {

    private val api = ApiClient.apiService

    suspend fun login(
        collegeId: String,
        password: String
    ): Result<AuthResult> {
        return try {
            val loginResponse = api.login(
                LoginRequest(
                    college_id = collegeId.trim(),
                    password = password
                )
            )

            val profile = api.getMyProfile(
                "${loginResponse.token_type} ${loginResponse.access_token}"
            )

            Result.success(
                AuthResult(
                    accessToken = loginResponse.access_token,
                    refreshToken = loginResponse.refresh_token,
                    tokenType = loginResponse.token_type,
                    mustChangePassword = loginResponse.must_change_password,
                    profile = profile
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun changePassword(
        accessToken: String,
        currentPassword: String,
        newPassword: String
    ): Result<String> {
        return try {
            val response = api.changePassword(
                authorization = "Bearer $accessToken",
                request = ChangePasswordRequest(
                    current_password = currentPassword,
                    new_password = newPassword
                )
            )

            Result.success(response.message)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}