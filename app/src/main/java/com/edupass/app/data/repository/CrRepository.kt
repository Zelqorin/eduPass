package com.edupass.app.data.repository

import com.edupass.app.data.remote.ApiClient
import com.edupass.app.data.remote.dto.CrRequestDto
import com.edupass.app.data.remote.dto.CrSectionSummaryDto
import com.edupass.app.data.remote.dto.CrStatusDto
import com.google.gson.Gson
import com.google.gson.JsonObject
import retrofit2.HttpException

class CrNotAssignedException(message: String) : Exception(message)

class CrRepository {

    private val api = ApiClient.apiService
    private val gson = Gson()

    suspend fun getStatus(accessToken: String): Result<CrStatusDto> =
        safeApiCall { api.getCrStatus(bearer(accessToken)) }

    suspend fun getSection(accessToken: String): Result<CrSectionSummaryDto> =
        safeApiCall { api.getCrSection(bearer(accessToken)) }

    suspend fun getRequests(
        accessToken: String,
        status: String? = null
    ): Result<List<CrRequestDto>> =
        safeApiCall { api.getCrRequests(bearer(accessToken), status = status) }

    private fun bearer(accessToken: String): String = "Bearer $accessToken"

    private suspend fun <T> safeApiCall(block: suspend () -> T): Result<T> {
        return try {
            Result.success(block())
        } catch (e: HttpException) {
            val detail = parseErrorDetail(e)
            when (e.code()) {
                401 -> Result.failure(SessionExpiredException(detail ?: "Session expired. Please sign in again."))
                403 -> Result.failure(CrNotAssignedException(detail ?: "You are not currently assigned as a CR."))
                else -> Result.failure(Exception(detail ?: "Request failed (${e.code()})"))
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
