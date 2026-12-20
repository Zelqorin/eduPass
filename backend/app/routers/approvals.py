
from uuid import UUID

from fastapi import APIRouter, Depends, HTTPException
from pydantic import BaseModel, Field

from app.core.permissions import require_roles
from app.core.supabase import admin_supabase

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

        return result.data

    except Exception:
        raise HTTPException(
            status_code=400,
            detail="Approval failed. Check request status and your authorization.",
        )
