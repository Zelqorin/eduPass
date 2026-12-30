package com.edupass.app.ui.principal

import com.edupass.app.data.remote.dto.PrincipalRequestSummaryDto
import com.edupass.app.ui.notifications.NotificationNavigator
import com.edupass.app.ui.principal.approvals.PrincipalQueueFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PrincipalWorkflowTest {

    @Test
    fun `principal request summary preserves workflow flags and metadata`() {
        val summary = PrincipalRequestSummaryDto(
            id = "req-1",
            student_id = "stu-1",
            student_name = "Arjun Kumar",
            roll_number = "22CSE1047",
            semester = 5,
            section_name = "B",
            department_name = "Computer Science & Engineering",
            department_code = "CSE",
            permission_type_name = "Internship",
            permission_type_code = "INTERNSHIP",
            organization_name = "Nexora Labs",
            start_at = "2026-12-22T10:00:00Z",
            end_at = "2026-12-22T14:00:00Z",
            status = "pending",
            current_step_order = 3,
            current_approver_role = "principal",
            requires_principal = true,
            can_principal_act = true
        )

        assertTrue(summary.requires_principal)
        assertTrue(summary.can_principal_act)
        assertEquals("principal", summary.current_approver_role)
        assertFalse(PrincipalQueueFilter.AWAITING_PRINCIPAL.label.isBlank())
    }

    @Test
    fun `principal notifications route to principal approvals for forwarded, reminder, and blank event`() {
        assertEquals(
            NotificationNavigator.DEST_PRINCIPAL_APPROVALS,
            NotificationNavigator.destinationKey("permission_forwarded_to_principal", "req-1", "principal")
        )
        assertEquals(
            NotificationNavigator.DEST_PRINCIPAL_APPROVALS,
            NotificationNavigator.destinationKey("pending_approval_reminder", "req-1", "principal")
        )
        assertEquals(
            NotificationNavigator.DEST_PRINCIPAL_APPROVALS,
            NotificationNavigator.destinationKey(null, "req-1", "principal")
        )
    }
}
