
from uuid import UUID

from fastapi import APIRouter, Depends, HTTPException

from app.core.permissions import require_roles
from app.core.supabase import admin_supabase
from app.schemas.workflow import PermissionTypeCreate, WorkflowUpdate

router = APIRouter(
    prefix="/admin/permission-types",
    tags=["Workflow Management"],
)


@router.get("/")
def list_permission_types(
    admin: dict = Depends(require_roles("admin")),
):
    return (
        admin_supabase.table("permission_types")
        .select("*")
        .execute()
    ).data


@router.post("/")
def create_permission_type(
    data: PermissionTypeCreate,
    admin: dict = Depends(require_roles("admin")),
):
    result = admin_supabase.table("permission_types").insert({
        "code": data.code.strip().upper(),
        "name": data.name.strip(),
        "description": data.description,
        "requires_document": data.requires_document,
    }).execute()

    return result.data


@router.put("/{permission_type_id}/workflow")
def update_workflow(
    permission_type_id: UUID,
    data: WorkflowUpdate,
    admin: dict = Depends(require_roles("admin")),
):
    roles = [step.approver_role for step in data.steps]
    orders = [step.step_order for step in data.steps]

    if len(set(roles)) != len(roles):
        raise HTTPException(
            status_code=400,
            detail="Duplicate approver roles are not allowed",
        )

    if sorted(orders) != list(range(1, len(orders) + 1)):
        raise HTTPException(
            status_code=400,
            detail="Step order must be sequential starting at 1",
        )

    if roles[0] != "faculty" or roles[1] != "hod":
        raise HTTPException(
            status_code=400,
            detail="Faculty and HOD approvals are mandatory",
        )

    if len(roles) == 3 and roles[2] != "principal":
        raise HTTPException(
            status_code=400,
            detail="Principal must be the final approval stage",
        )

    try:
        admin_supabase.rpc(
            "update_permission_workflow",
            {
                "p_permission_type_id": str(permission_type_id),
                "p_steps": [
                    {
                        "step_order": step.step_order,
                        "approver_role": step.approver_role,
                    }
                    for step in data.steps
                ],
            },
        ).execute()

        return {"message": "Workflow updated successfully"}

    except Exception:
        raise HTTPException(
            status_code=400,
            detail="Workflow update failed. Verify the permission type and workflow.",
        )
