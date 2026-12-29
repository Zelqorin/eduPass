package com.edupass.app.ui.student.requests

import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import com.edupass.app.data.remote.dto.ActivePassDto
import com.edupass.app.data.remote.dto.ApproverInfoDto
import com.edupass.app.data.remote.dto.PermissionApprovalDto
import com.edupass.app.data.remote.dto.PermissionDocumentDto
import com.edupass.app.data.remote.dto.PermissionRequestDto
import com.edupass.app.data.remote.dto.PermissionTypeSummaryDto
import com.edupass.app.data.remote.dto.WorkflowStepDto
import com.edupass.app.ui.student.permission.StudentRequestDetailScreen
import com.edupass.app.ui.theme.EduPassTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h920dp-xxhdpi")
class StudentRequestsAndDetailScreenshotsTest {

    init {
        System.setProperty("roborazzi.test.record", "true")
    }

    @get:Rule
    val composeRule = createComposeRule()

    private val sampleRequests = listOf(
        PermissionRequestItem(
            id = "req-1",
            category = "HACKATHON",
            title = "Hackathon",
            destination = "Innovation Hub, Block C",
            dateTime = "29 Dec 2026 · 10:00–14:00",
            status = RequestFilterStatus.PENDING
        ),
        PermissionRequestItem(
            id = "req-2",
            category = "INTERNSHIP",
            title = "Internship",
            destination = "Nexora Technologies, Hyderabad",
            dateTime = "05 Jan 2027 – 08 Jan 2027 · 09:00–17:00",
            status = RequestFilterStatus.APPROVED
        ),
        PermissionRequestItem(
            id = "req-3",
            category = "WORKSHOP SEMINAR",
            title = "Workshop / Seminar",
            destination = "National Convention Hall B, Visakhapatnam",
            dateTime = "20 Dec 2026 · 09:30–16:30",
            status = RequestFilterStatus.REJECTED
        ),
        PermissionRequestItem(
            id = "req-4",
            category = "OD",
            title = "On-Duty (OD)",
            destination = "Main Auditorium",
            dateTime = "10 Dec 2026 · 11:00–15:00",
            status = RequestFilterStatus.EXPIRED
        )
    )

    private fun sampleDetailDto(
        status: String,
        currentStepOrder: Int,
        approvals: List<PermissionApprovalDto>
    ) = PermissionRequestDto(
        id = "550e8400-e29b-41d4-a716-446655440000",
        permission_type_id = "PT-001",
        reason = "Attending technical workshop on embedded systems and IoT architecture.",
        destination = "TechHub Campus, Block B",
        organization_name = "TechHub",
        contact_number = "9876543210",
        start_at = "2026-12-29T09:00:00+05:30",
        end_at = "2026-12-29T17:00:00+05:30",
        status = status,
        current_step_order = currentStepOrder,
        submitted_at = "2026-12-28T10:00:00+05:30",
        created_at = "2026-12-28T10:00:00+05:30",
        permission_types = PermissionTypeSummaryDto(
            code = "INTERNSHIP",
            name = "Internship",
            requires_document = true
        ),
        permission_documents = listOf(
            PermissionDocumentDto(
                id = "doc-1",
                file_name = "TechHub_Workshop_Invitation_Letter.pdf",
                uploaded_at = "2026-12-28T10:02:00+05:30"
            )
        ),
        workflow_steps = listOf(
            WorkflowStepDto(step_order = 1, approver_role = "faculty"),
            WorkflowStepDto(step_order = 2, approver_role = "hod")
        ),
        approvals = approvals
    )

    @Test
    fun captureMyRequestsTabWithStickyHeaderAndCompactCards() {
        composeRule.setContent {
            EduPassTheme(darkTheme = false) {
                MyRequestsScreen(
                    requests = sampleRequests,
                    selectedFilter = null
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("build/screenshots/batch1f_requests_no_duplicate.png")
    }

    @Test
    fun captureMyRequestsPendingSelectedDefault() {
        composeRule.setContent {
            EduPassTheme(darkTheme = false) {
                MyRequestsScreen(
                    requests = sampleRequests,
                    selectedFilter = RequestFilterStatus.PENDING
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("build/screenshots/batch1f_requests_pending_default.png")
    }

    @Test
    fun captureMyRequestsScrolledStickyBehavior() {
        val extraRequests = sampleRequests.mapIndexed { idx, item ->
            item.copy(
                id = "${item.id}-b",
                destination = "${item.destination} #${idx + 5}"
            )
        }
        composeRule.setContent {
            EduPassTheme(darkTheme = false) {
                MyRequestsScreen(
                    requests = sampleRequests + extraRequests,
                    selectedFilter = null
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNode(hasScrollToIndexAction())
            .performScrollToNode(hasText("Main Auditorium #8"))
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("build/screenshots/batch1e_my_requests_scrolled.png")
    }

    @Test
    fun captureApprovedRequestDetails() {
        composeRule.setContent {
            EduPassTheme(darkTheme = false) {
                StudentRequestDetailScreen(
                    requestId = "550e8400-e29b-41d4-a716-446655440000",
                    detail = sampleDetailDto(
                        status = "approved",
                        currentStepOrder = 2,
                        approvals = listOf(
                            PermissionApprovalDto(
                                step_order = 1,
                                decision = "approved",
                                remarks = "Verified invitation",
                                decided_at = "2026-12-28T11:00:00+05:30",
                                approver = ApproverInfoDto(full_name = "Dr. Meera Rao", role = "faculty")
                            ),
                            PermissionApprovalDto(
                                step_order = 2,
                                decision = "approved",
                                remarks = "Approved",
                                decided_at = "2026-12-28T14:00:00+05:30",
                                approver = ApproverInfoDto(full_name = "Dr. K. Rao", role = "hod")
                            )
                        )
                    ),
                    activePass = ActivePassDto(
                        request_id = "550e8400-e29b-41d4-a716-446655440000",
                        permission_type = "Workshop / Seminar",
                        pass_code = "EDU-84F2-91C0",
                        valid_from = "2026-12-29T09:00:00+05:30",
                        valid_until = "2026-12-29T17:00:00+05:30"
                    )
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("build/screenshots/batch1e_detail_approved.png")
    }

    @Test
    fun capturePendingRequestDetails() {
        composeRule.setContent {
            EduPassTheme(darkTheme = false) {
                StudentRequestDetailScreen(
                    requestId = "550e8400-e29b-41d4-a716-446655440000",
                    detail = sampleDetailDto(
                        status = "pending",
                        currentStepOrder = 2,
                        approvals = listOf(
                            PermissionApprovalDto(
                                step_order = 1,
                                decision = "approved",
                                remarks = "Looks good",
                                decided_at = "2026-12-28T11:15:00+05:30",
                                approver = ApproverInfoDto(full_name = "Dr. Meera Rao", role = "faculty")
                            )
                        )
                    )
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("build/screenshots/batch1e_detail_pending.png")
    }

    @Test
    fun captureDocumentsAndTimelineAtBottom() {
        composeRule.setContent {
            EduPassTheme(darkTheme = false) {
                StudentRequestDetailScreen(
                    requestId = "550e8400-e29b-41d4-a716-446655440000",
                    detail = sampleDetailDto(
                        status = "pending",
                        currentStepOrder = 2,
                        approvals = listOf(
                            PermissionApprovalDto(
                                step_order = 1,
                                decision = "approved",
                                remarks = "Verified invitation",
                                decided_at = "2026-12-28T11:15:00+05:30",
                                approver = ApproverInfoDto(full_name = "Dr. Meera Rao", role = "faculty")
                            )
                        )
                    )
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Digital Pass Issued").performScrollTo()
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("build/screenshots/batch1e_detail_timeline_bottom.png")
    }
}
