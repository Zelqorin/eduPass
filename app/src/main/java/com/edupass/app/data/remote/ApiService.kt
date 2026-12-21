package com.edupass.app.data.remote

import com.edupass.app.data.remote.dto.ActivePassDto
import com.edupass.app.data.remote.dto.ChangePasswordRequest
import com.edupass.app.data.remote.dto.ChangePasswordResponse
import com.edupass.app.data.remote.dto.LoginRequest
import com.edupass.app.data.remote.dto.LoginResponse
import com.edupass.app.data.remote.dto.PermissionCreateRequest
import com.edupass.app.data.remote.dto.PermissionCreateResponse
import com.edupass.app.data.remote.dto.PermissionDocumentDto
import com.edupass.app.data.remote.dto.PermissionDocumentUploadRequest
import com.edupass.app.data.remote.dto.PermissionRequestDto
import com.edupass.app.data.remote.dto.PermissionTypeDto
import com.edupass.app.data.remote.dto.QrTokenResponse
import com.edupass.app.data.remote.dto.StudentProfile
import com.edupass.app.data.remote.dto.UserProfile
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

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

    @GET("api/v1/student/permission-types")
    suspend fun getStudentPermissionTypes(
        @Header("Authorization") authorization: String
    ): List<PermissionTypeDto>

    @POST("api/v1/student/permissions")
    suspend fun createPermissionRequest(
        @Header("Authorization") authorization: String,
        @Body request: PermissionCreateRequest
    ): PermissionCreateResponse

    @POST("api/v1/student/permissions/{requestId}/documents")
    suspend fun uploadPermissionDocument(
        @Header("Authorization") authorization: String,
        @Path("requestId") requestId: String,
        @Body request: PermissionDocumentUploadRequest
    ): PermissionDocumentDto

    @GET("api/v1/student/permissions")
    suspend fun getStudentPermissions(
        @Header("Authorization") authorization: String,
        @Query("status") status: String? = null,
        @Query("search") search: String? = null,
        @Query("limit") limit: Int? = null
    ): List<PermissionRequestDto>

    @GET("api/v1/student/permissions/{requestId}")
    suspend fun getStudentPermissionDetail(
        @Header("Authorization") authorization: String,
        @Path("requestId") requestId: String
    ): PermissionRequestDto

    @GET("api/v1/student/passes/active")
    suspend fun getActiveStudentPasses(
        @Header("Authorization") authorization: String
    ): List<ActivePassDto>

    @GET("api/v1/student/passes/{requestId}/qr-token")
    suspend fun getPassQrToken(
        @Header("Authorization") authorization: String,
        @Path("requestId") requestId: String
    ): QrTokenResponse
}