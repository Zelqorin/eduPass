package com.edupass.app.data.repository

import com.edupass.app.data.remote.ApiClient
import com.edupass.app.data.remote.dto.DeviceTokenRequest
import com.edupass.app.data.remote.dto.DeviceTokenResponse
import com.edupass.app.data.remote.dto.DeviceTokenUnregisterRequest
import com.edupass.app.data.remote.dto.DeviceTokenUnregisterResponse
import com.google.gson.Gson
import com.google.gson.JsonObject
import retrofit2.HttpException

/**
 * Repository for registering and unregistering FCM device tokens with the backend.
 *
 * Follows the same [Result<T>] wrapper and [safeApiCall] pattern used by
 * [StudentPermissionRepository], [FacultyRepository], and [PrincipalRepository].
 */
open class DeviceTokenRepository {

    private val api = ApiClient.apiService
    private val gson = Gson()

    /**
     * Registers the FCM token for the currently authenticated user.
     *
     * @param accessToken the Supabase access token (Bearer)
     * @param fcmToken    the Firebase Cloud Messaging registration token
     * @return [Result.success] with [DeviceTokenResponse] on success, or [Result.failure] on error
     */
    open suspend fun registerDevice(
        accessToken: String,
        fcmToken: String
    ): Result<DeviceTokenResponse> = safeApiCall {
        api.registerDevice(
            authorization = bearer(accessToken),
            request = DeviceTokenRequest(fcm_token = fcmToken, device_type = "android")
        )
    }

    /**
     * Unregisters the FCM token for the currently authenticated user.
     *
     * Only deletes the token if it belongs to the authenticated user, preventing
     * one user from removing another user's device registration.
     *
     * @param accessToken the Supabase access token (Bearer)
     * @param fcmToken    the Firebase Cloud Messaging registration token
     * @return [Result.success] with [DeviceTokenUnregisterResponse] on success, or [Result.failure] on error
     */
    open suspend fun unregisterDevice(
        accessToken: String,
        fcmToken: String
    ): Result<DeviceTokenUnregisterResponse> = safeApiCall {
        api.unregisterDevice(
            authorization = bearer(accessToken),
            request = DeviceTokenUnregisterRequest(fcm_token = fcmToken)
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
