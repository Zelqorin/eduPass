package com.edupass.app.data.remote.dto

data class WorkflowStepDto(
    val step_order: Int,
    val approver_role: String
)

data class PermissionTypeDto(
    val id: String,
    val code: String,
    val name: String,
    val description: String? = null,
    val requires_document: Boolean = false,
    val workflow_steps: List<WorkflowStepDto> = emptyList()
)

data class PermissionCreateRequest(
    val permission_type_id: String,
    val reason: String,
    val destination: String?,
    val organization_name: String?,
    val contact_number: String?,
    val start_at: String,
    val end_at: String
)

data class PermissionCreateResponse(
    val message: String,
    val request_id: String
)

data class PermissionDocumentUploadRequest(
    val file_name: String,
    val content_type: String,
    val content_base64: String
)

data class PermissionDocumentDto(
    val id: String,
    val file_name: String,
    val uploaded_at: String? = null
)

data class PermissionTypeSummaryDto(
    val code: String? = null,
    val name: String,
    val requires_document: Boolean? = null
)

data class ApproverInfoDto(
    val full_name: String? = null,
    val role: String? = null
)

data class PermissionApprovalDto(
    val step_order: Int,
    val decision: String,
    val remarks: String? = null,
    val decided_at: String? = null,
    val approver: ApproverInfoDto? = null
)

data class PermissionRequestDto(
    val id: String,
    val permission_type_id: String,
    val reason: String,
    val destination: String? = null,
    val organization_name: String? = null,
    val contact_number: String? = null,
    val start_at: String,
    val end_at: String,
    val status: String,
    val current_step_order: Int = 1,
    val submitted_at: String? = null,
    val created_at: String? = null,
    val permission_types: PermissionTypeSummaryDto? = null,
    val permission_documents: List<PermissionDocumentDto>? = null,
    val workflow_steps: List<WorkflowStepDto>? = null,
    val approvals: List<PermissionApprovalDto>? = null
)

data class PassApprovalDto(
    val step_order: Int,
    val decision: String,
    val decided_at: String? = null,
    val approver_name: String? = null,
    val approver_role: String? = null
)

data class ActivePassDto(
    val request_id: String,
    val permission_type: String,
    val permission_type_code: String? = null,
    val reason: String? = null,
    val destination: String? = null,
    val organization_name: String? = null,
    val pass_code: String,
    val valid_from: String,
    val valid_until: String,
    val exit_scanned_at: String? = null,
    val entry_scanned_at: String? = null,
    val approvals: List<PassApprovalDto> = emptyList()
)

data class QrTokenResponse(
    val qr_token: String,
    val valid_from: String,
    val valid_until: String
)
