package com.edupass.app.data.repository

import com.edupass.app.data.auth.SessionManager
import com.edupass.app.data.remote.ApiClient
import com.edupass.app.data.remote.dto.ChangePasswordRequest
import com.edupass.app.data.remote.dto.LoginRequest

class AuthRepository {

    private val api = ApiClient.apiService
    private val authApi = ApiClient.authApiService

    suspend fun login(
        collegeId: String,
        password: String
    ): Result<AuthResult> {
        return try {
            val loginResponse = authApi.login(
                LoginRequest(
                    college_id = collegeId.trim(),
                    password = password
                )
            )

            val authorization =
                "${loginResponse.token_type} ${loginResponse.access_token}"

            val profile = authApi.getMyProfile(authorization)

            val studentProfile =
                if (profile.role.equals("student", ignoreCase = true)) {
                    authApi.getStudentProfile(authorization)
                } else {
                    null
                }

            Result.success(
                AuthResult(
                    accessToken = loginResponse.access_token,
                    refreshToken = loginResponse.refresh_token,
                    tokenType = loginResponse.token_type,
                    mustChangePassword = loginResponse.must_change_password,
                    profile = profile,
                    studentProfile = studentProfile,
                    expiresAtEpochSeconds = SessionManager.resolveExpiryEpochSeconds(loginResponse)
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