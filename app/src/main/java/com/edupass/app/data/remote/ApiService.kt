package com.edupass.app.data.remote

import com.edupass.app.data.remote.dto.LoginRequest
import com.edupass.app.data.remote.dto.LoginResponse
import com.edupass.app.data.remote.dto.UserProfile
import com.edupass.app.data.remote.dto.ChangePasswordRequest
import com.edupass.app.data.remote.dto.ChangePasswordResponse
import com.edupass.app.data.remote.dto.StudentProfile
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST

interface ApiService {

    @POST("api/v1/auth/login")
    suspend fun login(
        @Body request: LoginRequest
    ): LoginResponse

    @GET("api/v1/users/me")
    suspend fun getMyProfile(
        @Header("Authorization") authorization: String
    ): UserProfile
    
    @POST("api/v1/auth/change-password")
    suspend fun changePassword(
        @Header("Authorization") authorization: String,
        @Body request: ChangePasswordRequest
    ): ChangePasswordResponse
    
    @GET("api/v1/student/profile")
    suspend fun getStudentProfile(
        @Header("Authorization") authorization: String
    ): StudentProfile
}