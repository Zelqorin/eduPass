package com.edupass.app.ui.notifications

import com.edupass.app.data.remote.dto.NotificationDto

/**
 * UI model for a notification item, bridging between the API DTO and the UI layer.
 *
 * @property id unique notification identifier
 * @property title notification title
 * @property body notification message body
 * @property createdAt ISO-8601 timestamp when the notification was created
 * @property isRead whether the notification has been read
 * @property eventType workflow event identifier (e.g. permission_submitted)
 * @property requestId linked permission request identifier (when applicable)
 * @property data structured JSON payload for client-side navigation
 */
data class NotificationUiModel(
    val id: String,
    val title: String,
    val body: String,
    val createdAt: String,
    val isRead: Boolean,
    val eventType: String? = null,
    val requestId: String? = null,
    val data: Map<String, Any>? = null
) {

    companion object {
        fun fromDto(dto: NotificationDto): NotificationUiModel {
            return NotificationUiModel(
                id = dto.id,
                title = dto.title,
                body = dto.message,
                createdAt = dto.created_at,
                isRead = dto.is_read,
                eventType = dto.event_type,
                requestId = dto.request_id,
                data = dto.data
            )
        }
    }
}
