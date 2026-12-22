package com.edupass.app.data.remote.dto

data class PrincipalProfileDto(
    val employee_id: String = "",
    val designation: String = "Principal",
    val department_name: String = "All Departments",
    val department_code: String = "ALL",
    val approval_scope: String = "Institution-wide"
)

data class PrincipalSectionCountDto(
    val section: String,
    val count: Int
)

data class PrincipalRequestSummaryDto(
    val id: String,
    val student_id: String,
    val student_name: String,
    val roll_number: String,
    val semester: Int? = null,
    val section_id: String = "",
    val section_name: String = "",
    val department_id: String = "",
    val department_name: String = "",
    val department_code: String = "",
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
    val can_principal_act: Boolean = false,
    val submitted_at: String? = null,
    val created_at: String? = null
)

data class PrincipalDashboardDto(
    val total_submitted: Int = 0,
    val passes_issued: Int = 0,
    val issuance_rate_percent: Int = 0,
    val pending_principal_approvals: Int = 0,
    val total_approved: Int = 0,
    val total_rejected: Int = 0,
    val currently_outside: Int = 0,
    val faculty_stage_count: Int = 0,
    val hod_stage_count: Int = 0,
    val principal_stage_count: Int = 0,
    val outside_by_section: List<PrincipalSectionCountDto> = emptyList(),
    val attention_requests: List<PrincipalRequestSummaryDto> = emptyList()
)

data class PrincipalRequestDetailDto(
    val id: String,
    val student_id: String,
    val student_name: String,
    val roll_number: String,
    val semester: Int? = null,
    val section_id: String = "",
    val section_name: String = "",
    val department_id: String = "",
    val department_name: String = "",
    val department_code: String = "",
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
    val can_principal_act: Boolean = false,
    val submitted_at: String? = null,
    val created_at: String? = null,
    val workflow_steps: List<WorkflowStepDto> = emptyList(),
    val approvals: List<FacultyApprovalItemDto> = emptyList(),
    val documents: List<FacultyDocumentDto> = emptyList()
)

data class PrincipalOutsideStudentDto(
    val request_id: String,
    val student_name: String,
    val roll_number: String,
    val semester: Int? = null,
    val section_id: String = "",
    val section_name: String = "",
    val department_id: String = "",
    val department_name: String = "",
    val department_code: String = "",
    val permission_type: String,
    val destination: String? = null,
    val reason: String = "",
    val start_at: String,
    val end_at: String
)

data class DepartmentDto(
    val id: String,
    val name: String,
    val code: String
)

data class PrincipalDepartmentActivityDto(
    val departments: List<DepartmentDto> = emptyList(),
    val total_submitted: Int = 0,
    val passes_issued: Int = 0,
    val rejected_count: Int = 0,
    val issuance_rate_percent: Int = 0,
    val faculty_review_count: Int = 0,
    val hod_review_count: Int = 0,
    val principal_review_count: Int = 0,
    val currently_outside_count: Int = 0
)
