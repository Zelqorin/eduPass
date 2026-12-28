
import logging
from uuid import UUID

from fastapi import APIRouter, Depends, HTTPException
from pydantic import BaseModel, Field

from app.core.permissions import require_roles
from app.core.supabase import admin_supabase
from app.services.workflow_notifications import (
    notify_coordinator_approval,
    notify_hod_approval,
    notify_principal_approval,
    notify_rejection,
)

logger = logging.getLogger(__name__)

router = APIRouter(prefix="/approvals", tags=["Approvals"])


class ApprovalDecision(BaseModel):
    decision: str
    remarks: str | None = Field(default=None, max_length=1000)


@router.get("/pending")
def pending_approvals(
    user: dict = Depends(require_roles("faculty", "hod", "principal")),
):
    query = (
        admin_supabase.table("permission_requests")
        .select("*, permission_types(name)")
        .eq("status", "pending")
    )

    requests = query.execute().data
    result = []

    for request in requests:
        step = (
            admin_supabase.table("permission_workflow_steps")
            .select("approver_role")
            .eq("permission_type_id", request["permission_type_id"])
            .eq("step_order", request["current_step_order"])
            .maybe_single()
            .execute()
        ).data

        if step and step["approver_role"] == user["role"]:
            if user["role"] == "faculty":
                assignment = (
                    admin_supabase.table("faculty_section_assignments")
                    .select("id")
                    .eq("faculty_id", user["id"])
                    .eq("section_id", request["section_id"])
                    .maybe_single()
                    .execute()
                ).data

                if not assignment:
                    continue

            if user["role"] == "hod":
                section = (
                    admin_supabase.table("sections")
                    .select("department_id")
                    .eq("id", request["section_id"])
                    .single()
                    .execute()
                ).data

                if section["department_id"] != user["department_id"]:
                    continue

            result.append(request)

    return result


@router.post("/{request_id}/decision")
def submit_decision(
    request_id: UUID,
    data: ApprovalDecision,
    user: dict = Depends(require_roles("faculty", "hod", "principal")),
):
    try:
        result = admin_supabase.rpc(
            "process_permission_approval",
            {
                "p_request_id": str(request_id),
                "p_actor_id": user["id"],
                "p_decision": data.decision,
                "p_remarks": data.remarks,
            },
        ).execute()

        decision_result = result.data or {}

        # Trigger workflow notifications (best-effort; never breaks approval).
        try:
            request_row = (
                admin_supabase.table("permission_requests")
                .select("id, student_id, section_id")
                .eq("id", str(request_id))
                .maybe_single()
                .execute()
            ).data
            actor = {
                "id": user["id"],
                "full_name": user.get("full_name", ""),
                "role": user.get("role", ""),
            }

            if request_row:
                status = decision_result.get("status")
                if status == "rejected":
                    notify_rejection(request_row, actor, data.remarks)
                elif status == "pending":
                    next_approver = decision_result.get("next_approver")
                    if next_approver == "hod":
                        notify_coordinator_approval(request_row, actor)
                    elif next_approver == "principal":
                        notify_hod_approval(request_row, actor)
                elif status == "approved":
                    notify_principal_approval(
                        request_row,
                        pass_code=decision_result.get("pass_code"),
                    )
        except Exception:
            event_type = None
            if decision_result:
                status = decision_result.get("status")
                if status == "rejected":
                    event_type = "permission_rejected"
                elif status == "pending":
                    na = decision_result.get("next_approver")
                    event_type = (
                        "permission_forwarded_to_hod"
                        if na == "hod"
                        else "permission_forwarded_to_principal"
                    )
                elif status == "approved":
                    event_type = "permission_approved"
            logger.exception(
                "Workflow notification failed for decision on request %s (event_type=%s)",
                request_id,
                event_type,
            )

        return result.data

    except Exception:
        raise HTTPException(
            status_code=400,
            detail="Approval failed. Check request status and your authorization.",
        )
