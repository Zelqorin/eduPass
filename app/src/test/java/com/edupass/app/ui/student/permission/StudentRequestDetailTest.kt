package com.edupass.app.ui.student.permission

import com.edupass.app.data.remote.dto.ActivePassDto
import com.edupass.app.data.remote.dto.ApproverInfoDto
import com.edupass.app.data.remote.dto.PermissionApprovalDto
import com.edupass.app.data.remote.dto.PermissionDocumentDto
import com.edupass.app.data.remote.dto.PermissionRequestDto
import com.edupass.app.data.remote.dto.PermissionTypeSummaryDto
import com.edupass.app.data.remote.dto.WorkflowStepDto
import com.edupass.app.ui.notifications.NotificationNavigator
import com.edupass.app.ui.student.passes.selectExactActivePass
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StudentRequestDetailTest {

    private fun baseDto(
        id: String = "550e8400-e29b-41d4-a716-446655440000",
        status: String = "pending",
        currentStepOrder: Int = 1,
        destination: String? = "TechHub Campus",
        organizationName: String? = "TechHub",
        submittedAt: String? = "2026-12-28T10:00:00+05:30",
        createdAt: String? = "2026-12-28T09:50:00+05:30",
        workflowSteps: List<WorkflowStepDto> = listOf(
            WorkflowStepDto(step_order = 1, approver_role = "faculty"),
            WorkflowStepDto(step_order = 2, approver_role = "hod"),
            WorkflowStepDto(step_order = 3, approver_role = "principal")
        ),
        approvals: List<PermissionApprovalDto> = emptyList(),
        documents: List<PermissionDocumentDto> = emptyList()
    ) = PermissionRequestDto(
        id = id,
        permission_type_id = "pt-1",
        reason = "Attending workshop on embedded systems.",
        destination = destination,
        organization_name = organizationName,
        contact_number = "9876543210",
        start_at = "2026-12-29T09:00:00+05:30",
        end_at = "2026-12-29T17:00:00+05:30",
        status = status,
        current_step_order = currentStepOrder,
        submitted_at = submittedAt,
        created_at = createdAt,
        permission_types = PermissionTypeSummaryDto(
            code = "INTERNSHIP_EVENT",
            name = "Internship Event",
            requires_document = true
        ),
        permission_documents = documents,
        workflow_steps = workflowSteps,
        approvals = approvals
    )

    @Test
    fun `pending request maps approved, awaiting current, and upcoming workflow steps`() {
        val dto = baseDto(
            status = "pending",
            currentStepOrder = 2,
            approvals = listOf(
                PermissionApprovalDto(
                    step_order = 1,
                    decision = "approved",
                    remarks = "Looks fine",
                    decided_at = "2026-12-28T11:00:00+05:30",
                    approver = ApproverInfoDto(full_name = "Dr. Meera Rao", role = "faculty")
                )
            ),
            documents = listOf(
                PermissionDocumentDto(
                    id = "d-1",
                    file_name = "letter.pdf",
                    uploaded_at = "2026-12-28T10:05:00+05:30"
                )
            )
        )

        val ui = buildStudentRequestDetailUiModel(dto)

        assertEquals("pending", ui.status)
        assertEquals("Pending", ui.statusLabel)
        assertEquals("Awaiting Approval", ui.statusBannerTitle)
        assertTrue(ui.statusBannerSubtitle.contains("HOD"))
        assertEquals("INTERNSHIP EVENT", ui.categoryLabel)
        assertEquals("TechHub Campus", ui.destination)
        assertEquals("TechHub", ui.organizationName)
        assertEquals(5, ui.approvalHistory.size)
        // 1. Student Submitted
        assertEquals("Student Submitted", ui.approvalHistory[0].title)
        assertEquals("Request sent", ui.approvalHistory[0].decisionLabel)
        assertEquals(ApprovalStepState.APPROVED, ui.approvalHistory[0].state)
        // 2. Faculty
        assertEquals(ApprovalStepState.APPROVED, ui.approvalHistory[1].state)
        assertEquals("Dr. Meera Rao", ui.approvalHistory[1].approverName)
        assertEquals("Looks fine", ui.approvalHistory[1].remarks)
        // 3. HOD
        assertEquals(ApprovalStepState.AWAITING_CURRENT, ui.approvalHistory[2].state)
        assertEquals("HOD", ui.approvalHistory[2].roleLabel)
        // 4. Principal (eligible)
        assertEquals(ApprovalStepState.UPCOMING, ui.approvalHistory[3].state)
        assertEquals("Principal", ui.approvalHistory[3].roleLabel)
        // 5. Digital Pass Issued
        assertEquals("Digital Pass Issued", ui.approvalHistory[4].title)
        assertEquals("Pending approval", ui.approvalHistory[4].decisionLabel)
        assertEquals(ApprovalStepState.UPCOMING, ui.approvalHistory[4].state)
        assertFalse(ui.canViewDigitalPass)
        assertEquals(1, ui.documents.size)
        assertEquals("letter.pdf", ui.documents[0].fileName)
        assertNull(ui.passDetails)
        assertNull(ui.rejectionReason)
    }

    @Test
    fun `approved request includes matching active pass details and ignores mismatched pass`() {
        val dto = baseDto(
            status = "approved",
            currentStepOrder = 3,
            approvals = listOf(
                PermissionApprovalDto(step_order = 1, decision = "approved", approver = ApproverInfoDto(full_name = "Dr. A", role = "faculty")),
                PermissionApprovalDto(step_order = 2, decision = "approved", approver = ApproverInfoDto(full_name = "Dr. B", role = "hod")),
                PermissionApprovalDto(step_order = 3, decision = "approved", approver = ApproverInfoDto(full_name = "Dr. C", role = "principal"))
            )
        )
        val matchingPass = ActivePassDto(
            request_id = dto.id,
            permission_type = "Internship Event",
            pass_code = "EDU-1234-5678",
            valid_from = "2026-12-29T09:00:00+05:30",
            valid_until = "2026-12-29T17:00:00+05:30",
            exit_scanned_at = "2026-12-29T09:10:00+05:30",
            entry_scanned_at = null
        )

        val withMatch = buildStudentRequestDetailUiModel(dto, matchingPass)
        assertNotNull(withMatch.passDetails)
        assertTrue(withMatch.canViewDigitalPass)
        assertEquals(5, withMatch.approvalHistory.size)
        assertTrue(withMatch.approvalHistory.all { it.state == ApprovalStepState.APPROVED })
        assertEquals("Digital Pass Issued", withMatch.approvalHistory.last().title)
        assertTrue(withMatch.approvalHistory.last().decisionLabel.contains("EDU-1234-5678"))
        assertEquals("EDU-1234-5678", withMatch.passDetails?.passCode)
        assertEquals("Currently outside", withMatch.passDetails?.scanStatusLabel)
        assertNotNull(withMatch.passDetails?.exitScannedAtText)
        assertNull(withMatch.passDetails?.entryScannedAtText)

        val mismatchedPass = matchingPass.copy(request_id = "other-request-id")
        val withMismatch = buildStudentRequestDetailUiModel(dto, mismatchedPass)
        assertNull(withMismatch.passDetails)
        assertFalse(withMismatch.canViewDigitalPass)
        assertEquals(ApprovalStepState.UPCOMING, withMismatch.approvalHistory.last().state)
    }

    @Test
    fun `rejected request exposes rejection reason, actor, and marks remaining steps not reached`() {
        val dto = baseDto(
            status = "rejected",
            currentStepOrder = 1,
            approvals = listOf(
                PermissionApprovalDto(
                    step_order = 1,
                    decision = "rejected",
                    remarks = "Missing parent consent form.",
                    decided_at = "2026-12-28T12:00:00+05:30",
                    approver = ApproverInfoDto(full_name = "Dr. Meera Rao", role = "faculty")
                )
            )
        )

        val ui = buildStudentRequestDetailUiModel(dto)

        assertEquals("rejected", ui.status)
        assertEquals("Rejected", ui.statusLabel)
        assertEquals("Missing parent consent form.", ui.rejectionReason)
        assertEquals("Missing parent consent form.", ui.statusBannerSubtitle)
        assertEquals("Dr. Meera Rao (Faculty)", ui.rejectedByText)
        assertNotNull(ui.rejectedAtText)
        assertEquals(ApprovalStepState.APPROVED, ui.approvalHistory[0].state)
        assertEquals("Student Submitted", ui.approvalHistory[0].title)
        assertEquals(ApprovalStepState.REJECTED, ui.approvalHistory[1].state)
        assertEquals(ApprovalStepState.NOT_REACHED, ui.approvalHistory[2].state)
        assertEquals(ApprovalStepState.NOT_REACHED, ui.approvalHistory[3].state)
        assertEquals(ApprovalStepState.NOT_REACHED, ui.approvalHistory[4].state)
        assertEquals("Not issued", ui.approvalHistory[4].decisionLabel)
        assertFalse(ui.canViewDigitalPass)
        assertNull(ui.passDetails)
    }

    @Test
    fun `rejected request without remarks uses fallback banner text`() {
        val dto = baseDto(
            status = "rejected",
            approvals = listOf(
                PermissionApprovalDto(
                    step_order = 1,
                    decision = "rejected",
                    remarks = "   ",
                    approver = ApproverInfoDto(full_name = "Dr. Meera Rao", role = "faculty")
                )
            )
        )

        val ui = buildStudentRequestDetailUiModel(dto)

        assertNull(ui.rejectionReason)
        assertTrue(ui.statusBannerSubtitle.contains("declined"))
    }

    @Test
    fun `expired request never exposes pass details and falls back to created date when submitted is null`() {
        val dto = baseDto(
            status = "expired",
            submittedAt = null,
            createdAt = "2026-12-27T08:30:00+05:30",
            destination = "   ",
            organizationName = "City Library"
        )
        val pass = ActivePassDto(
            request_id = dto.id,
            permission_type = "Internship Event",
            pass_code = "EDU-9999",
            valid_from = "2026-12-29T09:00:00+05:30",
            valid_until = "2026-12-29T17:00:00+05:30"
        )

        val ui = buildStudentRequestDetailUiModel(dto, pass)

        assertEquals("expired", ui.status)
        assertEquals("Expired", ui.statusLabel)
        assertEquals("Request Expired", ui.statusBannerTitle)
        assertEquals("Created On", ui.submittedLabel)
        assertNotNull(ui.submittedAtText)
        assertEquals("City Library", ui.destination)
        assertNull(ui.organizationName)
        assertNull(ui.passDetails)
        assertFalse(ui.canViewDigitalPass)
        assertEquals(ApprovalStepState.APPROVED, ui.approvalHistory.first().state)
        assertEquals("Student Submitted", ui.approvalHistory.first().title)
        assertTrue(ui.approvalHistory.drop(1).all { it.state == ApprovalStepState.NOT_REACHED })
        assertEquals("Not issued", ui.approvalHistory.last().decisionLabel)
    }

    @Test
    fun `notification navigator routes student approved to passes and status events to detail screen`() {
        // Approved & expiry warning -> Digital Permission Pass screen
        assertEquals(
            NotificationNavigator.DEST_PASSES,
            NotificationNavigator.destinationKey("permission_approved", "req-123", "student")
        )
        assertEquals(
            NotificationNavigator.DEST_PASSES,
            NotificationNavigator.destinationKey("permission_expiry_warning", "req-123", "student")
        )

        // Pending / forwarded / rejected / expired -> StudentRequestDetail
        val statusEvents = listOf(
            "permission_submitted",
            "permission_forwarded_to_hod",
            "permission_forwarded_to_principal",
            "permission_rejected",
            "permission_expired"
        )
        statusEvents.forEach { event ->
            assertEquals(
                "Expected detail route for $event",
                NotificationNavigator.DEST_STUDENT_REQUEST_DETAIL,
                NotificationNavigator.destinationKey(event, "req-123", "student")
            )
        }

        // Student with request_id but no event_type still opens detail
        assertEquals(
            NotificationNavigator.DEST_STUDENT_REQUEST_DETAIL,
            NotificationNavigator.destinationKey(null, "req-123", "student")
        )

        // Student without request_id falls back to list/pass screens
        assertEquals(
            NotificationNavigator.DEST_PASSES,
            NotificationNavigator.destinationKey("permission_approved", null, "student")
        )
        assertEquals(
            NotificationNavigator.DEST_MY_REQUESTS,
            NotificationNavigator.destinationKey("permission_rejected", "  ", "student")
        )

        assertNull(NotificationNavigator.destinationKey(null, null, "student"))
    }

    @Test
    fun `notification navigator routes faculty notifications with request_id directly to FacultyReviewRequest and preserves hod and principal`() {
        assertEquals(
            NotificationNavigator.DEST_FACULTY_REVIEW_REQUEST,
            NotificationNavigator.destinationKey("permission_submitted", "req-789", "faculty")
        )
        assertEquals(
            NotificationNavigator.DEST_FACULTY_REVIEW_REQUEST,
            NotificationNavigator.destinationKey("pending_approval_reminder", "req-789", "faculty")
        )
        assertEquals(
            NotificationNavigator.DEST_FACULTY_REVIEW_REQUEST,
            NotificationNavigator.destinationKey(null, "req-789", "faculty")
        )
        // Without request_id, faculty falls back to list
        assertEquals(
            NotificationNavigator.DEST_FACULTY_REQUESTS,
            NotificationNavigator.destinationKey("permission_submitted", "   ", "faculty")
        )
        assertEquals(
            NotificationNavigator.DEST_NOTIFICATIONS,
            NotificationNavigator.destinationKey("permission_approved", "req-789", "faculty")
        )

        // HOD notifications route into the HOD workflow (never FacultyPermissionRequests)
        assertEquals(
            NotificationNavigator.DEST_HOD_REQUEST_DETAIL,
            NotificationNavigator.destinationKey("permission_forwarded_to_hod", "req-789", "hod")
        )
        assertEquals(
            NotificationNavigator.DEST_HOD_REQUEST_DETAIL,
            NotificationNavigator.destinationKey("permission_submitted", "req-789", "hod")
        )
        assertEquals(
            NotificationNavigator.DEST_HOD_REQUEST_DETAIL,
            NotificationNavigator.destinationKey("pending_approval_reminder", "req-789", "hod")
        )
        assertEquals(
            NotificationNavigator.DEST_HOD_REQUEST_DETAIL,
            NotificationNavigator.destinationKey(null, "req-789", "hod")
        )
        assertEquals(
            NotificationNavigator.DEST_HOD_REQUESTS,
            NotificationNavigator.destinationKey("permission_forwarded_to_hod", "  ", "hod")
        )
        // Principal navigation remains unchanged
        assertEquals(
            NotificationNavigator.DEST_PRINCIPAL_APPROVALS,
            NotificationNavigator.destinationKey("permission_forwarded_to_principal", "req-789", "principal")
        )
    }

    @Test
    fun `selectExactActivePass returns exact match and never falls back when request_id is specified`() {
        val passA = ActivePassDto(
            request_id = "req-a",
            permission_type = "Workshop",
            pass_code = "PASS-A",
            valid_from = "2026-12-29T09:00:00+05:30",
            valid_until = "2026-12-29T17:00:00+05:30"
        )
        val passB = passA.copy(request_id = "req-b", pass_code = "PASS-B")
        val passes = listOf(passA, passB)

        // Exact selection when matching pass exists
        assertEquals("req-b", selectExactActivePass(passes, "req-b")?.request_id)

        // Must NOT fall back to passA when requested ID is missing/unavailable
        assertNull(selectExactActivePass(passes, "req-missing"))

        // Normal browsing (no request_id specified) selects first available pass
        assertEquals("req-a", selectExactActivePass(passes, null)?.request_id)
        assertEquals("req-a", selectExactActivePass(passes, "  ")?.request_id)
    }
}
