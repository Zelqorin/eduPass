package com.edupass.app.data.repository

import com.edupass.app.data.remote.ApiClient
import com.edupass.app.data.remote.dto.FacultyDecisionRequest
import com.edupass.app.data.remote.dto.FacultyDecisionResponse
import com.edupass.app.data.remote.dto.FacultyRequestDetailDto
import com.edupass.app.data.remote.dto.FacultyRequestSummaryDto
import com.edupass.app.data.remote.dto.HodDashboardDto
import com.google.gson.Gson
import com.google.gson.JsonObject
import retrofit2.HttpException

class HodRepository {

    private val api = ApiClient.apiService
    private val gson = Gson()

    suspend fun getHodDashboard(accessToken: String): Result<HodDashboardDto> =
        safeApiCall { api.getHodDashboard(bearer(accessToken)) }

    suspend fun getRequests(
        accessToken: String,
        status: String? = null,
        awaitingMyAction: Boolean = false,
        search: String? = null
    ): Result<List<FacultyRequestSummaryDto>> = safeApiCall {
        api.getHodRequests(
            authorization = bearer(accessToken),
            status = status,
            awaitingMyAction = awaitingMyAction,
            search = search
        )
    }

    suspend fun getRequestDetail(
        accessToken: String,
        requestId: String
    ): Result<FacultyRequestDetailDto> {
        return try {
            Result.success(api.getHodRequestDetail(bearer(accessToken), requestId))
        } catch (e: HttpException) {
            val detail = parseErrorDetail(e)
            when (e.code()) {
                401 -> Result.failure(SessionExpiredException(detail ?: "Session expired. Please sign in again."))
                403 -> Result.failure(Exception(detail ?: "You are not authorized to view this permission request."))
                404 -> Result.failure(Exception(detail ?: "This permission request could not be found."))
                422 -> Result.failure(Exception("This permission request identifier is invalid."))
                else -> Result.failure(Exception(detail ?: "Request failed (${e.code()})"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun submitDecision(
        accessToken: String,
        requestId: String,
        decision: String,
        remarks: String?
    ): Result<FacultyDecisionResponse> = safeApiCall {
        api.submitHodDecision(
            authorization = bearer(accessToken),
            requestId = requestId,
            request = FacultyDecisionRequest(decision = decision, remarks = remarks)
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
