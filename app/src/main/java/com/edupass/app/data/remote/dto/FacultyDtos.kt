package com.edupass.app.data.remote.dto

data class FacultyProfileDto(
    val employee_id: String = "",
    val designation: String? = null,
    val department_name: String = "",
    val department_code: String = "",
    val assigned_sections_count: Int = 0,
    val assigned_sections: List<String> = emptyList()
)

data class FacultyRequestSummaryDto(
    val id: String,
    val student_id: String,
    val student_name: String,
    val roll_number: String,
    val semester: Int? = null,
    val section_id: String,
    val section_name: String,
    val department_name: String = "",
    val academic_year: String = "",
    val permission_type_id: String = "",
    val permission_type_name: String,
    val permission_type_code: String = "",
    val reason: String = "",
    val destination: String? = null,
    val organization_name: String? = null,
    val contact_number: String? = null,
    val start_at: String,
    val end_at: String,
    val status: String,
    val current_step_order: Int = 1,
    val current_approver_role: String? = null,
    val requires_principal: Boolean = false,
    val can_faculty_act: Boolean = false,
    val can_hod_act: Boolean = false,
    val hod_decision_status: String? = null,
    val submitted_at: String? = null,
    val created_at: String? = null
)

data class FacultyDashboardDto(
    val department_name: String = "",
    val assigned_sections: Int = 0,
    val pending_requests: Int = 0,
    val approved_requests: Int = 0,
    val rejected_requests: Int = 0,
    val currently_outside: Int = 0,
    val expired_requests: Int = 0,
    val attention_requests: List<FacultyRequestSummaryDto> = emptyList()
)

data class FacultySectionDto(
    val id: String,
    val name: String,
    val academic_year: String = "",
    val department: String = "",
    val department_code: String = "",
    val student_count: Int = 0,
    val pending_count: Int = 0,
    val approved_count: Int = 0,
    val currently_outside_count: Int = 0
)

data class FacultySectionStudentDto(
    val student_id: String,
    val roll_number: String,
    val full_name: String,
    val semester: Int? = null,
    val is_cr: Boolean = false,
    val total_requests: Int = 0,
    val pending_requests: Int = 0,
    val approved_requests: Int = 0
)

data class FacultyDocumentDto(
    val id: String,
    val file_name: String,
    val uploaded_at: String? = null,
    val signed_url: String? = null
)

data class FacultyApprovalItemDto(
    val step_order: Int,
    val decision: String,
    val remarks: String? = null,
    val decided_at: String? = null,
    val approver_name: String? = null,
    val approver_role: String? = null
)

data class FacultyRequestDetailDto(
    val id: String,
    val student_id: String,
    val student_name: String,
    val roll_number: String,
    val semester: Int? = null,
    val section_id: String,
    val section_name: String,
    val department_name: String = "",
    val academic_year: String = "",
    val permission_type_id: String = "",
    val permission_type_name: String,
    val permission_type_code: String = "",
    val reason: String = "",
    val destination: String? = null,
    val organization_name: String? = null,
    val contact_number: String? = null,
    val start_at: String,
    val end_at: String,
    val status: String,
    val current_step_order: Int = 1,
    val current_approver_role: String? = null,
    val requires_principal: Boolean = false,
    val can_faculty_act: Boolean = false,
    val can_hod_act: Boolean = false,
    val hod_decision_status: String? = null,
    val submitted_at: String? = null,
    val created_at: String? = null,
    val workflow_steps: List<WorkflowStepDto> = emptyList(),
    val approvals: List<FacultyApprovalItemDto> = emptyList(),
    val documents: List<FacultyDocumentDto> = emptyList()
)

data class FacultyDecisionRequest(
    val decision: String,
    val remarks: String? = null
)

data class FacultyDecisionResponse(
    val status: String,
    val next_approver: String? = null
)

data class AssignCrRequest(
    val student_id: String,
    val section_id: String
)

data class CrActionResponse(
    val message: String = ""
)

data class FacultyOutsideStudentDto(
    val request_id: String,
    val student_name: String,
    val roll_number: String,
    val semester: Int? = null,
    val section_id: String,
    val section_name: String,
    val permission_type: String,
    val destination: String? = null,
    val reason: String = "",
    val start_at: String,
    val end_at: String
)
