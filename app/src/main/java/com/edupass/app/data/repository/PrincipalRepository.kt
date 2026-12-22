package com.edupass.app.data.repository

import com.edupass.app.data.remote.ApiClient
import com.edupass.app.data.remote.dto.FacultyDecisionRequest
import com.edupass.app.data.remote.dto.FacultyDecisionResponse
import com.edupass.app.data.remote.dto.PrincipalDashboardDto
import com.edupass.app.data.remote.dto.PrincipalDepartmentActivityDto
import com.edupass.app.data.remote.dto.PrincipalOutsideStudentDto
import com.edupass.app.data.remote.dto.PrincipalProfileDto
import com.edupass.app.data.remote.dto.PrincipalRequestDetailDto
import com.edupass.app.data.remote.dto.PrincipalRequestSummaryDto
import com.google.gson.Gson
import com.google.gson.JsonObject
import retrofit2.HttpException

class PrincipalRepository {

    private val api = ApiClient.apiService
    private val gson = Gson()

    suspend fun getProfile(accessToken: String): Result<PrincipalProfileDto> =
        safeApiCall { api.getPrincipalProfile(bearer(accessToken)) }

    suspend fun getDashboard(accessToken: String): Result<PrincipalDashboardDto> =
        safeApiCall { api.getPrincipalDashboard(bearer(accessToken)) }

    suspend fun getRequests(
        accessToken: String,
        awaitingMyAction: Boolean = false,
        status: String? = null,
        departmentId: String? = null,
        permissionTypeCode: String? = null,
        search: String? = null
    ): Result<List<PrincipalRequestSummaryDto>> = safeApiCall {
        api.getPrincipalRequests(
            authorization = bearer(accessToken),
            awaitingMyAction = awaitingMyAction,
            status = status,
            departmentId = departmentId,
            permissionTypeCode = permissionTypeCode,
            search = search
        )
    }

    suspend fun getRequestDetail(
        accessToken: String,
        requestId: String
    ): Result<PrincipalRequestDetailDto> = safeApiCall {
        api.getPrincipalRequestDetail(bearer(accessToken), requestId)
    }

    suspend fun submitDecision(
        accessToken: String,
        requestId: String,
        decision: String,
        remarks: String?
    ): Result<FacultyDecisionResponse> = safeApiCall {
        api.submitPrincipalDecision(
            authorization = bearer(accessToken),
            requestId = requestId,
            request = FacultyDecisionRequest(decision = decision, remarks = remarks)
        )
    }

    suspend fun getCurrentlyOutside(
        accessToken: String,
        departmentId: String? = null,
        year: Int? = null
    ): Result<List<PrincipalOutsideStudentDto>> = safeApiCall {
        api.getPrincipalCurrentlyOutside(
            authorization = bearer(accessToken),
            departmentId = departmentId,
            year = year
        )
    }

    suspend fun getDepartmentActivity(
        accessToken: String,
        departmentId: String? = null,
        month: String? = null
    ): Result<PrincipalDepartmentActivityDto> = safeApiCall {
        api.getPrincipalDepartmentActivity(
            authorization = bearer(accessToken),
            departmentId = departmentId,
            month = month
        )
    }

    private fun bearer(accessToken: String): String = "Bearer $accessToken"

    private suspend fun <T> safeApiCall(block: suspend () -> T): Result<T> {
        return try {
            Result.success(block())
        } catch (e: HttpException) {
            val detail = parseErrorDetail(e)
            if (e.code() == 401) {
                Result.failure(SessionExpiredException(detail ?: "Session expired. Please sign in again."))
            } else {
                Result.failure(Exception(detail ?: "Request failed (${e.code()})"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun parseErrorDetail(e: HttpException): String? {
        return try {
            val body = e.response()?.errorBody()?.string() ?: return null
            val json = gson.fromJson(body, JsonObject::class.java)
            json?.get("detail")?.takeIf { it.isJsonPrimitive }?.asString
        } catch (_: Exception) {
            null
        }
    }
}
