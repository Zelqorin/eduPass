package com.edupass.app.data.remote

import com.edupass.app.data.remote.dto.AssignCrRequest
import com.edupass.app.data.remote.dto.CrActionResponse
import com.edupass.app.data.remote.dto.CrRequestDto
import com.edupass.app.data.remote.dto.CrSectionSummaryDto
import com.edupass.app.data.remote.dto.CrStatusDto
import com.edupass.app.data.remote.dto.ActivePassDto
import com.edupass.app.data.remote.dto.ChangePasswordRequest
import com.edupass.app.data.remote.dto.ChangePasswordResponse
import com.edupass.app.data.remote.dto.DeviceTokenRequest
import com.edupass.app.data.remote.dto.DeviceTokenResponse
import com.edupass.app.data.remote.dto.DeviceTokenUnregisterRequest
import com.edupass.app.data.remote.dto.DeviceTokenUnregisterResponse
import com.edupass.app.data.remote.dto.NotificationDto
import com.edupass.app.data.remote.dto.FacultyDashboardDto
import com.edupass.app.data.remote.dto.FacultyDecisionRequest
import com.edupass.app.data.remote.dto.FacultyDecisionResponse
import com.edupass.app.data.remote.dto.FacultyOutsideStudentDto
import com.edupass.app.data.remote.dto.HodDashboardDto
import com.edupass.app.data.remote.dto.FacultyProfileDto
import com.edupass.app.data.remote.dto.FacultyRequestDetailDto
import com.edupass.app.data.remote.dto.FacultyRequestSummaryDto
import com.edupass.app.data.remote.dto.FacultySectionDto
import com.edupass.app.data.remote.dto.FacultySectionStudentDto
import com.edupass.app.data.remote.dto.LoginRequest
import com.edupass.app.data.remote.dto.LoginResponse
import com.edupass.app.data.remote.dto.RefreshRequest
import com.edupass.app.data.remote.dto.PermissionCreateRequest
import com.edupass.app.data.remote.dto.PermissionCreateResponse
import com.edupass.app.data.remote.dto.PermissionDocumentDto
import com.edupass.app.data.remote.dto.PermissionDocumentUploadRequest
import com.edupass.app.data.remote.dto.PermissionRequestDto
import com.edupass.app.data.remote.dto.PermissionTypeDto
import com.edupass.app.data.remote.dto.PrincipalDashboardDto
import com.edupass.app.data.remote.dto.PrincipalDepartmentActivityDto
import com.edupass.app.data.remote.dto.PrincipalOutsideStudentDto
import com.edupass.app.data.remote.dto.PrincipalProfileDto
import com.edupass.app.data.remote.dto.PrincipalRequestDetailDto
import com.edupass.app.data.remote.dto.PrincipalRequestSummaryDto
import com.edupass.app.data.remote.dto.QrTokenResponse
import com.edupass.app.data.remote.dto.StudentProfile
import com.edupass.app.data.remote.dto.UserProfile
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface ApiService {

    @POST("api/v1/auth/login")
    suspend fun login(
        @Body request: LoginRequest
    ): LoginResponse

    @POST("api/v1/auth/refresh")
    suspend fun refreshSession(
        @Body request: RefreshRequest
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

    // Faculty endpoints
    @GET("api/v1/faculty/profile")
    suspend fun getFacultyProfile(
        @Header("Authorization") authorization: String
    ): FacultyProfileDto

    @GET("api/v1/faculty/dashboard")
    suspend fun getFacultyDashboard(
        @Header("Authorization") authorization: String
    ): FacultyDashboardDto

    @GET("api/v1/faculty/sections")
    suspend fun getFacultySections(
        @Header("Authorization") authorization: String
    ): List<FacultySectionDto>

    @GET("api/v1/faculty/sections/{sectionId}/students")
    suspend fun getFacultySectionStudents(
        @Header("Authorization") authorization: String,
        @Path("sectionId") sectionId: String
    ): List<FacultySectionStudentDto>

    @GET("api/v1/faculty/requests")
    suspend fun getFacultyRequests(
        @Header("Authorization") authorization: String,
        @Query("section_id") sectionId: String? = null,
        @Query("status") status: String? = null,
        @Query("awaiting_my_action") awaitingMyAction: Boolean = false,
        @Query("search") search: String? = null
    ): List<FacultyRequestSummaryDto>

    @GET("api/v1/faculty/requests/{requestId}")
    suspend fun getFacultyRequestDetail(
        @Header("Authorization") authorization: String,
        @Path("requestId") requestId: String
    ): FacultyRequestDetailDto

    @POST("api/v1/faculty/requests/{requestId}/decision")
    suspend fun submitFacultyDecision(
        @Header("Authorization") authorization: String,
        @Path("requestId") requestId: String,
        @Body request: FacultyDecisionRequest
    ): FacultyDecisionResponse

    @GET("api/v1/faculty/currently-outside")
    suspend fun getFacultyCurrentlyOutside(
        @Header("Authorization") authorization: String
    ): List<FacultyOutsideStudentDto>

    @POST("api/v1/faculty/assign-cr")
    suspend fun assignFacultyCr(
        @Header("Authorization") authorization: String,
        @Body request: AssignCrRequest
    ): CrActionResponse

    @DELETE("api/v1/faculty/remove-cr/{studentId}")
    suspend fun removeFacultyCr(
        @Header("Authorization") authorization: String,
        @Path("studentId") studentId: String
    ): CrActionResponse

    // CR Workspace endpoints (strictly read-only for assigned CR students)
    @GET("api/v1/cr/status")
    suspend fun getCrStatus(
        @Header("Authorization") authorization: String
    ): CrStatusDto

    @GET("api/v1/cr/section")
    suspend fun getCrSection(
        @Header("Authorization") authorization: String
    ): CrSectionSummaryDto

    @GET("api/v1/cr/requests")
    suspend fun getCrRequests(
        @Header("Authorization") authorization: String,
        @Query("status") status: String? = null
    ): List<CrRequestDto>

    // HOD endpoints
    @GET("api/v1/dashboard/hod")
    suspend fun getHodDashboard(
        @Header("Authorization") authorization: String
    ): HodDashboardDto

    @GET("api/v1/hod/requests")
    suspend fun getHodRequests(
        @Header("Authorization") authorization: String,
        @Query("status") status: String? = null,
        @Query("awaiting_my_action") awaitingMyAction: Boolean = false,
        @Query("search") search: String? = null
    ): List<FacultyRequestSummaryDto>

    @GET("api/v1/hod/requests/{requestId}")
    suspend fun getHodRequestDetail(
        @Header("Authorization") authorization: String,
        @Path("requestId") requestId: String
    ): FacultyRequestDetailDto

    @POST("api/v1/hod/requests/{requestId}/decision")
    suspend fun submitHodDecision(
        @Header("Authorization") authorization: String,
        @Path("requestId") requestId: String,
        @Body request: FacultyDecisionRequest
    ): FacultyDecisionResponse

    // Principal endpoints
    @GET("api/v1/principal/profile")
    suspend fun getPrincipalProfile(
        @Header("Authorization") authorization: String
    ): PrincipalProfileDto

    @GET("api/v1/principal/dashboard")
    suspend fun getPrincipalDashboard(
        @Header("Authorization") authorization: String
    ): PrincipalDashboardDto

    @GET("api/v1/principal/requests")
    suspend fun getPrincipalRequests(
        @Header("Authorization") authorization: String,
        @Query("awaiting_my_action") awaitingMyAction: Boolean = false,
        @Query("status") status: String? = null,
        @Query("department_id") departmentId: String? = null,
        @Query("permission_type_code") permissionTypeCode: String? = null,
        @Query("search") search: String? = null
    ): List<PrincipalRequestSummaryDto>

    @GET("api/v1/principal/requests/{requestId}")
    suspend fun getPrincipalRequestDetail(
        @Header("Authorization") authorization: String,
        @Path("requestId") requestId: String
    ): PrincipalRequestDetailDto

    @POST("api/v1/principal/requests/{requestId}/decision")
    suspend fun submitPrincipalDecision(
        @Header("Authorization") authorization: String,
        @Path("requestId") requestId: String,
        @Body request: FacultyDecisionRequest
    ): FacultyDecisionResponse

    @GET("api/v1/principal/currently-outside")
    suspend fun getPrincipalCurrentlyOutside(
        @Header("Authorization") authorization: String,
        @Query("department_id") departmentId: String? = null,
        @Query("year") year: Int? = null
    ): List<PrincipalOutsideStudentDto>

    @GET("api/v1/principal/reports/department-activity")
    suspend fun getPrincipalDepartmentActivity(
        @Header("Authorization") authorization: String,
        @Query("department_id") departmentId: String? = null,
        @Query("month") month: String? = null
    ): PrincipalDepartmentActivityDto

    // Device registration for FCM push notifications
    @POST("api/v1/devices/register")
    suspend fun registerDevice(
        @Header("Authorization") authorization: String,
        @Body request: DeviceTokenRequest
    ): DeviceTokenResponse

    // Device unregistration for FCM push notifications (logout cleanup)
    @DELETE("api/v1/devices/unregister")
    suspend fun unregisterDevice(
        @Header("Authorization") authorization: String,
        @Body request: DeviceTokenUnregisterRequest
    ): DeviceTokenUnregisterResponse

    // Notification list for the authenticated user (with optional pagination)
    @GET("api/v1/notifications")
    suspend fun getNotifications(
        @Header("Authorization") authorization: String,
        @Query("page") page: Int? = null,
        @Query("page_size") pageSize: Int? = null
    ): List<NotificationDto>

    // Mark a notification as read
    @PATCH("api/v1/notifications/{notification_id}/read")
    suspend fun markNotificationRead(
        @Header("Authorization") authorization: String,
        @Path("notification_id") notificationId: String
    )

    // Mark all notifications as read for the authenticated user
    @PATCH("api/v1/notifications/read-all")
    suspend fun markAllNotificationsRead(
        @Header("Authorization") authorization: String
    )

    // Permanently delete all notifications for the authenticated user
    @DELETE("api/v1/notifications/")
    suspend fun clearAllNotifications(
        @Header("Authorization") authorization: String
    )
}