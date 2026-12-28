
from uuid import UUID

from fastapi import APIRouter, Depends, HTTPException, status
from postgrest.exceptions import APIError

from app.core.permissions import require_roles
from app.core.supabase import admin_supabase
from app.schemas.workflow import (
    PermissionTypeCreate,
    PermissionTypeStatusUpdate,
    PermissionTypeUpdate,
    WorkflowUpdate,
)

router = APIRouter(
    prefix="/admin/permission-types",
    tags=["Workflow Management"],
)


def _enrich_permission_types(types: list[dict]) -> list[dict]:
    if not types:
        return []
    type_ids = [item["id"] for item in types if item.get("id")]

    steps_by_type: dict[str, list[dict]] = {}
    if type_ids:
        steps = (
            admin_supabase.table("permission_workflow_steps")
            .select("id, permission_type_id, step_order, approver_role")
            .in_("permission_type_id", type_ids)
            .order("step_order")
            .execute()
            .data
            or []
        )
        for step in steps:
            tid = step.get("permission_type_id")
            if tid:
                steps_by_type.setdefault(tid, []).append(step)

    pending_counts: dict[str, int] = {}
    if type_ids:
        pending_rows = (
            admin_supabase.table("permission_requests")
            .select("permission_type_id")
            .in_("permission_type_id", type_ids)
            .eq("status", "pending")
            .execute()
            .data
            or []
        )
        for row in pending_rows:
            tid = row.get("permission_type_id")
            if tid:
                pending_counts[tid] = pending_counts.get(tid, 0) + 1

    enriched = []
    for item in types:
        tid = item["id"]
        steps = sorted(
            steps_by_type.get(tid, []),
            key=lambda s: s.get("step_order", 0),
        )
        enriched.append({
            **item,
            "is_active": item.get("is_active", True),
            "requires_document": bool(item.get("requires_document", False)),
            "workflow_steps": steps,
            "pending_request_count": pending_counts.get(tid, 0),
        })
    return enriched


@router.get("/")
def list_permission_types(
    admin: dict = Depends(require_roles("admin")),
):
    rows = (
        admin_supabase.table("permission_types")
        .select("*")
        .order("name")
        .execute()
        .data
        or []
    )
    return _enrich_permission_types(rows)


@router.post("/", status_code=status.HTTP_201_CREATED)
def create_permission_type(
    data: PermissionTypeCreate,
    admin: dict = Depends(require_roles("admin")),
):
    try:
        result = (
            admin_supabase.table("permission_types")
            .insert({
                "code": data.code.strip().upper(),
                "name": data.name.strip(),
                "description": data.description,
                "requires_document": data.requires_document,
                "is_active": data.is_active,
            })
            .execute()
        )
    except APIError as error:
        if error.code == "23505":
            raise HTTPException(
                status_code=409,
                detail="A permission category with this code already exists",
            )
        raise

    if not result.data:
        raise HTTPException(status_code=500, detail="Failed to create permission category")

    created = result.data[0]
    # Seed a valid default workflow (Faculty -> HOD) so the category works immediately.
    admin_supabase.table("permission_workflow_steps").insert([
        {
            "permission_type_id": created["id"],
            "step_order": 1,
            "approver_role": "faculty",
        },
        {
            "permission_type_id": created["id"],
            "step_order": 2,
            "approver_role": "hod",
        },
    ]).execute()

    return _enrich_permission_types([created])[0]


@router.put("/{permission_type_id}")
def update_permission_type(
    permission_type_id: UUID,
    data: PermissionTypeUpdate,
    admin: dict = Depends(require_roles("admin")),
):
    try:
        result = (
            admin_supabase.table("permission_types")
            .update({
                "code": data.code.strip().upper(),
                "name": data.name.strip(),
                "description": data.description,
                "requires_document": data.requires_document,
                "is_active": data.is_active,
            })
            .eq("id", str(permission_type_id))
            .select("*")
            .execute()
        )
    except APIError as error:
        if error.code == "23505":
            raise HTTPException(
                status_code=409,
                detail="A permission category with this code already exists",
            )
        raise

    if not result.data:
        raise HTTPException(status_code=404, detail="Permission category not found")
    return _enrich_permission_types([result.data[0]])[0]


@router.patch("/{permission_type_id}/status")
def update_permission_type_status(
    permission_type_id: UUID,
    data: PermissionTypeStatusUpdate,
    admin: dict = Depends(require_roles("admin")),
):
    result = (
        admin_supabase.table("permission_types")
        .update({"is_active": data.is_active})
        .eq("id", str(permission_type_id))
        .select("*")
        .execute()
    )
    if not result.data:
        raise HTTPException(status_code=404, detail="Permission category not found")
    return _enrich_permission_types([result.data[0]])[0]


@router.get("/{permission_type_id}/workflow")
def get_workflow(
    permission_type_id: UUID,
    admin: dict = Depends(require_roles("admin")),
):
    tid = str(permission_type_id)
    row_resp = (
        admin_supabase.table("permission_types")
        .select("*")
        .eq("id", tid)
        .maybe_single()
        .execute()
    )
    row = row_resp.data if row_resp is not None else None
    if not row:
        raise HTTPException(status_code=404, detail="Permission category not found")

    enriched = _enrich_permission_types([row])[0]
    pending_rows = (
        admin_supabase.table("permission_requests")
        .select("current_step_order")
        .eq("permission_type_id", tid)
        .eq("status", "pending")
        .execute()
        .data
        or []
    )
    pending_by_stage: dict[str, int] = {}
    for req in pending_rows:
        order = str(req.get("current_step_order") or 1)
        pending_by_stage[order] = pending_by_stage.get(order, 0) + 1

    return {
        **enriched,
        "pending_by_stage": pending_by_stage,
    }


@router.put("/{permission_type_id}/workflow")
def update_workflow(
    permission_type_id: UUID,
    data: WorkflowUpdate,
    admin: dict = Depends(require_roles("admin")),
):
    tid = str(permission_type_id)
    existing_resp = (
        admin_supabase.table("permission_types")
        .select("id")
        .eq("id", tid)
        .maybe_single()
        .execute()
    )
    if existing_resp is None or not existing_resp.data:
        raise HTTPException(status_code=404, detail="Permission category not found")

    sorted_steps = sorted(data.steps, key=lambda step: step.step_order)
    roles = [step.approver_role for step in sorted_steps]
    orders = [step.step_order for step in sorted_steps]

    if len(set(roles)) != len(roles):
        raise HTTPException(
            status_code=400,
            detail="Duplicate approver roles are not allowed",
        )

    if orders != list(range(1, len(orders) + 1)):
        raise HTTPException(
            status_code=400,
            detail="Step order must be sequential starting at 1",
        )

    if roles[0] != "faculty" or roles[1] != "hod":
        raise HTTPException(
            status_code=400,
            detail="Faculty and HOD approvals are mandatory as stages 1 and 2",
        )

    if len(roles) == 3 and roles[2] != "principal":
        raise HTTPException(
            status_code=400,
            detail="Principal must be the final approval stage",
        )

    # Prevent shrinking workflow when pending requests are already at a higher stage.
    max_order = len(sorted_steps)
    in_flight = (
        admin_supabase.table("permission_requests")
        .select("id")
        .eq("permission_type_id", tid)
        .eq("status", "pending")
        .gt("current_step_order", max_order)
        .limit(1)
        .execute()
        .data
        or []
    )
    if in_flight:
        raise HTTPException(
            status_code=409,
            detail=(
                "Cannot remove the Principal stage while pending requests are "
                "already awaiting Principal approval. Resolve them first."
            ),
        )

    try:
        admin_supabase.rpc(
            "update_permission_workflow",
            {
                "p_permission_type_id": tid,
                "p_steps": [
                    {
                        "step_order": step.step_order,
                        "approver_role": step.approver_role,
                    }
                    for step in sorted_steps
                ],
            },
        ).execute()
    except APIError as error:
        raise HTTPException(
            status_code=400,
            detail=error.message or "Workflow update failed. Verify the workflow steps.",
        )
    except Exception:
        raise HTTPException(
            status_code=400,
            detail="Workflow update failed. Verify the permission type and workflow.",
        )

    updated_resp = (
        admin_supabase.table("permission_types")
        .select("*")
        .eq("id", tid)
        .maybe_single()
        .execute()
    )
    updated_data = (
        _enrich_permission_types([updated_resp.data])[0]
        if updated_resp is not None and updated_resp.data
        else None
    )
    return {
        "message": "Workflow updated successfully",
        "workflow_steps": updated_data["workflow_steps"] if updated_data else [],
    }
