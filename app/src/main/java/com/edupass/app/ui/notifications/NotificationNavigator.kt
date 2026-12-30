package com.edupass.app.ui.notifications

/**
 * Maps backend notification event types to destination screen keys.
 *
 * Navigation rules:
 * - For students with a non-blank requestId:
 *   - permission_approved / permission_expiry_warning -> passes (select exact request_id)
 *   - permission_submitted / forwarded / rejected / expired -> student_request_detail
 *   - missing/blank event_type with request_id -> student_request_detail
 * - For students without a requestId (fallback):
 *   - permission_approved / permission_expiry_warning -> passes
 *   - permission_submitted / forwarded / rejected / expired -> my_requests
 * - For faculty:
 *   - permission_submitted / pending_approval_reminder (or blank event_type) with requestId -> faculty_review_request
 *   - without requestId -> faculty_requests
 * - For hod:
 *   - permission_forwarded_to_hod / permission_submitted / pending_approval_reminder (or blank event_type) with requestId -> hod_request_detail
 *   - without requestId -> hod_requests
 * - For principal (unchanged):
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
    const val DEST_FACULTY_REVIEW_REQUEST = "faculty_review_request"
    const val DEST_HOD_REQUESTS = "hod_requests"
    const val DEST_HOD_REQUEST_DETAIL = "hod_request_detail"
    const val DEST_PRINCIPAL_APPROVALS = "principal_approvals"
    const val DEST_NOTIFICATIONS = "notifications"

    private val STUDENT_PASS_EVENTS = setOf(
        "permission_approved",
        "permission_expiry_warning"
    )

    private val STUDENT_REQUEST_STATUS_EVENTS = setOf(
        "permission_submitted",
        "permission_forwarded_to_hod",
        "permission_forwarded_to_principal",
        "permission_rejected",
        "permission_expired"
    )

    private val FACULTY_REVIEW_EVENTS = setOf(
        "permission_submitted",
        "pending_approval_reminder"
    )

    private val HOD_REVIEW_EVENTS = setOf(
        "permission_forwarded_to_hod",
        "permission_submitted",
        "pending_approval_reminder"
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
            return when {
                role == "student" && cleanRequestId != null -> DEST_STUDENT_REQUEST_DETAIL
                role == "faculty" && cleanRequestId != null -> DEST_FACULTY_REVIEW_REQUEST
                role == "hod" && cleanRequestId != null -> DEST_HOD_REQUEST_DETAIL
                role == "principal" && cleanRequestId != null -> DEST_PRINCIPAL_APPROVALS
                else -> null
            }
        }

        if (role == "student" && cleanRequestId != null) {
            if (cleanEventType in STUDENT_PASS_EVENTS) {
                return DEST_PASSES
            }
            if (cleanEventType in STUDENT_REQUEST_STATUS_EVENTS) {
                return DEST_STUDENT_REQUEST_DETAIL
            }
        }

        if (role == "faculty" && cleanRequestId != null && cleanEventType in FACULTY_REVIEW_EVENTS) {
            return DEST_FACULTY_REVIEW_REQUEST
        }

        if (role == "hod" && cleanEventType in HOD_REVIEW_EVENTS) {
            return if (cleanRequestId != null) DEST_HOD_REQUEST_DETAIL else DEST_HOD_REQUESTS
        }

        return when (cleanEventType) {
            "permission_submitted" -> {
                if (role == "student") DEST_MY_REQUESTS
                else if (role == "faculty") DEST_FACULTY_REQUESTS
                else if (role == "hod") DEST_HOD_REQUESTS
                else DEST_NOTIFICATIONS
            }
            "permission_forwarded_to_hod" -> {
                if (role == "hod") DEST_HOD_REQUESTS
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
                if (role == "faculty") DEST_FACULTY_REQUESTS
                else if (role == "hod") DEST_HOD_REQUESTS
                else if (role == "principal") DEST_PRINCIPAL_APPROVALS
                else DEST_NOTIFICATIONS
            }
            else -> DEST_NOTIFICATIONS
        }
    }
}
