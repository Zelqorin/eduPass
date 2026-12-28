package com.edupass.app.ui.notifications

/**
 * Maps backend notification event types to destination screen keys.
 *
 * Navigation rules:
 * - permission_submitted -> Student request details / Faculty review
 * - permission_forwarded_to_hod -> HOD request details
 * - permission_forwarded_to_principal -> Principal request details
 * - permission_approved -> Student permission details / digital pass
 * - permission_rejected -> Student request details
 * - permission_expiry_warning -> Student permission details
 * - permission_expired -> Student permission history/details
 * - pending_approval_reminder -> Relevant approver's pending request
 *
 * Returns a destination key string that the caller maps to the appropriate
 * Screen enum value. Returns null if no navigation is needed.
 */
object NotificationNavigator {

    /**
     * Determines the target destination key for a notification based on its
     * event type and request id.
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
        if (eventType.isNullOrBlank()) {
            return null
        }

        val role = userRole?.lowercase() ?: ""

        return when (eventType) {
            "permission_submitted" -> {
                if (role == "student") "my_requests"
                else if (role == "faculty" || role == "hod") "faculty_requests"
                else "notifications"
            }
            "permission_forwarded_to_hod" -> {
                if (role == "hod") "faculty_requests"
                else if (role == "principal") "principal_approvals"
                else if (role == "student") "my_requests"
                else "notifications"
            }
            "permission_forwarded_to_principal" -> {
                if (role == "principal") "principal_approvals"
                else if (role == "student") "my_requests"
                else "notifications"
            }
            "permission_approved" -> {
                if (role == "student") "passes"
                else "notifications"
            }
            "permission_rejected" -> {
                if (role == "student") "my_requests"
                else "notifications"
            }
            "permission_expiry_warning" -> {
                if (role == "student") "passes"
                else "notifications"
            }
            "permission_expired" -> {
                if (role == "student") "my_requests"
                else "notifications"
            }
            "pending_approval_reminder" -> {
                if (role == "faculty" || role == "hod") "faculty_requests"
                else if (role == "principal") "principal_approvals"
                else "notifications"
            }
            else -> "notifications"
        }
    }
}
