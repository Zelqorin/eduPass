package com.edupass.app.ui.notifications

/**
 * Maps backend notification event types to destination screen keys.
 *
 * Navigation rules:
 * - For students with a non-blank requestId:
 *   - permission_submitted -> student_request_detail
 *   - permission_forwarded_to_hod -> student_request_detail
 *   - permission_forwarded_to_principal -> student_request_detail
 *   - permission_approved -> student_request_detail
 *   - permission_rejected -> student_request_detail
 *   - permission_expiry_warning -> student_request_detail
 *   - permission_expired -> student_request_detail
 * - For students without a requestId (fallback):
 *   - permission_approved / permission_expiry_warning -> passes
 *   - permission_submitted / forwarded / rejected / expired -> my_requests
 * - For faculty / hod / principal (unchanged):
 *   - permission_submitted / permission_forwarded_to_hod / pending_approval_reminder -> faculty_requests
 *   - permission_forwarded_to_principal / pending_approval_reminder -> principal_approvals
 *
 * Returns a destination key string that the caller maps to the appropriate
 * Screen enum value. Returns null if no navigation is needed.
 */
object NotificationNavigator {

    const val DEST_STUDENT_REQUEST_DETAIL = "student_request_detail"
    const val DEST_PASSES = "passes"
    const val DEST_MY_REQUESTS = "my_requests"
    const val DEST_FACULTY_REQUESTS = "faculty_requests"
    const val DEST_PRINCIPAL_APPROVALS = "principal_approvals"
    const val DEST_NOTIFICATIONS = "notifications"

    private val STUDENT_REQUEST_EVENTS = setOf(
        "permission_submitted",
        "permission_forwarded_to_hod",
        "permission_forwarded_to_principal",
        "permission_approved",
        "permission_rejected",
        "permission_expiry_warning",
        "permission_expired"
    )

    /**
     * Determines the target destination key for a notification based on its
     * event type, request id, and authenticated user role.
     *
     * @param eventType the notification event_type from the backend
     * @param requestId the linked permission request id (may be null)
     * @param userRole the authenticated user's role (student, faculty, hod, principal)
     * @return destination key, or null if no navigation is needed
     */
    fun destinationKey(
        eventType: String?,
        requestId: String?,
        userRole: String?
    ): String? {
        val role = userRole?.trim()?.lowercase() ?: ""
        val cleanRequestId = requestId?.trim()?.takeIf { it.isNotEmpty() }
        val cleanEventType = eventType?.trim()

        if (cleanEventType.isNullOrEmpty()) {
            // Allow FCM taps that supply request_id without event_type for students
            return if (role == "student" && cleanRequestId != null) {
                DEST_STUDENT_REQUEST_DETAIL
            } else {
                null
            }
        }

        if (role == "student" && cleanRequestId != null && cleanEventType in STUDENT_REQUEST_EVENTS) {
            return DEST_STUDENT_REQUEST_DETAIL
        }

        return when (cleanEventType) {
            "permission_submitted" -> {
                if (role == "student") DEST_MY_REQUESTS
                else if (role == "faculty" || role == "hod") DEST_FACULTY_REQUESTS
                else DEST_NOTIFICATIONS
            }
            "permission_forwarded_to_hod" -> {
                if (role == "hod") DEST_FACULTY_REQUESTS
                else if (role == "principal") DEST_PRINCIPAL_APPROVALS
                else if (role == "student") DEST_MY_REQUESTS
                else DEST_NOTIFICATIONS
            }
            "permission_forwarded_to_principal" -> {
                if (role == "principal") DEST_PRINCIPAL_APPROVALS
                else if (role == "student") DEST_MY_REQUESTS
                else DEST_NOTIFICATIONS
            }
            "permission_approved" -> {
                if (role == "student") DEST_PASSES
                else DEST_NOTIFICATIONS
            }
            "permission_rejected" -> {
                if (role == "student") DEST_MY_REQUESTS
                else DEST_NOTIFICATIONS
            }
            "permission_expiry_warning" -> {
                if (role == "student") DEST_PASSES
                else DEST_NOTIFICATIONS
            }
            "permission_expired" -> {
                if (role == "student") DEST_MY_REQUESTS
                else DEST_NOTIFICATIONS
            }
            "pending_approval_reminder" -> {
                if (role == "faculty" || role == "hod") DEST_FACULTY_REQUESTS
                else if (role == "principal") DEST_PRINCIPAL_APPROVALS
                else DEST_NOTIFICATIONS
            }
            else -> DEST_NOTIFICATIONS
        }
    }
}
