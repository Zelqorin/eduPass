package com.edupass.app.data.repository

import com.edupass.app.data.remote.ApiClient
import com.edupass.app.data.remote.dto.NotificationDto
import com.google.gson.Gson
import com.google.gson.JsonObject
import retrofit2.HttpException

/**
 * Repository for fetching and managing notification records for the authenticated user.
 *
 * Follows the same [Result<T>] wrapper and [safeApiCall] pattern used by
 * [DeviceTokenRepository], [StudentPermissionRepository], [FacultyRepository],
 * and [PrincipalRepository].
 */
open class NotificationRepository {

    private val api = ApiClient.apiService
    private val gson = Gson()

    /**
     * Fetches the notification records for the currently authenticated user.
     *
     * @param accessToken the Supabase access token (Bearer)
     * @return [Result.success] with a list of [NotificationDto] on success,
     *         or [Result.failure] on error
     */
    open suspend fun getNotifications(
        accessToken: String
    ): Result<List<NotificationDto>> = safeApiCall {
        api.getNotifications(
            authorization = bearer(accessToken)
        )
    }

    /**
     * Marks a notification as read for the authenticated user.
     *
     * @param accessToken the Supabase access token (Bearer)
     * @param notificationId the UUID of the notification to mark as read
     * @return [Result.success] on success, or [Result.failure] on error
     */
    open suspend fun markAsRead(
        accessToken: String,
        notificationId: String
    ): Result<Unit> = safeApiCall {
        api.markNotificationRead(
            authorization = bearer(accessToken),
            notificationId = notificationId
        )
    }

    private fun bearer(accessToken: String): String = "Bearer $accessToken"

    private suspend fun <T> safeApiCall(block: suspend () -> T): Result<T> {
        return try {
            Result.success(block())
        } catch (e: retrofit2.HttpException) {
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

    private fun parseErrorDetail(e: retrofit2.HttpException): String? {
        return try {
            val body = e.response()?.errorBody()?.string() ?: return null
            val json = gson.fromJson(body, JsonObject::class.java)
            json?.get("detail")?.takeIf { it.isJsonPrimitive }?.asString
        } catch (_: Exception) {
            null
        }
    }
}
