package com.edupass.app.data.repository

import com.edupass.app.data.remote.ApiClient
import com.edupass.app.data.remote.dto.ActivePassDto
import com.edupass.app.data.remote.dto.PermissionCreateRequest
import com.edupass.app.data.remote.dto.PermissionCreateResponse
import com.edupass.app.data.remote.dto.PermissionDocumentDto
import com.edupass.app.data.remote.dto.PermissionDocumentUploadRequest
import com.edupass.app.data.remote.dto.PermissionRequestDto
import com.edupass.app.data.remote.dto.PermissionTypeDto
import com.edupass.app.data.remote.dto.QrTokenResponse
import com.google.gson.Gson
import com.google.gson.JsonObject
import retrofit2.HttpException

class SessionExpiredException(message: String = "Your session has expired. Please sign in again.") :
    Exception(message)

class RequestUnavailableException(message: String = "This permission request is unavailable.") :
    Exception(message)

class StudentPermissionRepository {

    private val api = ApiClient.apiService
    private val gson = Gson()

    suspend fun getPermissionTypes(accessToken: String): Result<List<PermissionTypeDto>> =
        safeApiCall { api.getStudentPermissionTypes(bearer(accessToken)) }

    suspend fun submitPermission(
        accessToken: String,
        request: PermissionCreateRequest
    ): Result<PermissionCreateResponse> =
        safeApiCall { api.createPermissionRequest(bearer(accessToken), request) }

    suspend fun uploadDocument(
        accessToken: String,
        requestId: String,
        fileName: String,
        contentType: String,
        contentBase64: String
    ): Result<PermissionDocumentDto> = safeApiCall {
        api.uploadPermissionDocument(
            authorization = bearer(accessToken),
            requestId = requestId,
            request = PermissionDocumentUploadRequest(
                file_name = fileName,
                content_type = contentType,
                content_base64 = contentBase64
            )
        )
    }

    suspend fun getMyPermissions(
        accessToken: String,
        status: String? = null,
        search: String? = null,
        limit: Int? = null
    ): Result<List<PermissionRequestDto>> = safeApiCall {
        api.getStudentPermissions(
            authorization = bearer(accessToken),
            status = status,
            search = search,
            limit = limit
        )
    }

    suspend fun getPermissionDetail(
        accessToken: String,
        requestId: String
    ): Result<PermissionRequestDto> {
        return try {
            Result.success(api.getStudentPermissionDetail(bearer(accessToken), requestId))
        } catch (e: HttpException) {
            val detail = parseErrorDetail(e)
            when (e.code()) {
                401 -> Result.failure(SessionExpiredException(detail ?: "Session expired. Please sign in again."))
                403 -> Result.failure(RequestUnavailableException(detail ?: "You are not authorized to view this permission request."))
                404 -> Result.failure(RequestUnavailableException(detail ?: "This permission request could not be found."))
                422 -> Result.failure(RequestUnavailableException("This permission request identifier is invalid."))
                else -> Result.failure(Exception(detail ?: "Request failed (${e.code()})"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getActivePasses(accessToken: String): Result<List<ActivePassDto>> =
        safeApiCall { api.getActiveStudentPasses(bearer(accessToken)) }

    suspend fun getQrToken(
        accessToken: String,
        requestId: String
    ): Result<QrTokenResponse> = safeApiCall {
        api.getPassQrToken(bearer(accessToken), requestId)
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
