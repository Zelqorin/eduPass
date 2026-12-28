package com.edupass.app.data.remote.dto

import com.google.gson.annotations.SerializedName

/**
 * Data transfer object for a notification record returned by the backend
 * [GET /api/v1/notifications] endpoint.
 *
 * @property id unique notification identifier
 * @property user_id id of the user the notification belongs to
 * @property title notification title
 * @property message notification message body
 * @property is_read whether the notification has been read
 * @property created_at ISO-8601 timestamp when the notification was created
 * @property event_type workflow event identifier (e.g. permission_submitted)
 * @property request_id linked permission request identifier (when applicable)
 * @property data structured JSON payload for client-side navigation
 */
data class NotificationDto(
    val id: String,
    val user_id: String,
    val title: String,
    val message: String,
    val is_read: Boolean,
    val created_at: String,

    @SerializedName("event_type")
    val event_type: String? = null,

    @SerializedName("request_id")
    val request_id: String? = null,

    @SerializedName("data")
    val data: Map<String, Any>? = null
)
