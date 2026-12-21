
from datetime import datetime, timezone

from fastapi import APIRouter, Depends, HTTPException

from app.core.permissions import require_roles
from app.core.supabase import admin_supabase
from app.schemas.permissions import PermissionCreate

router = APIRouter(prefix="/student", tags=["Student"])



@router.post("/permissions")
def create_permission(
    data: PermissionCreate,
    user: dict = Depends(require_roles("student")),
):
    if data.start_at.tzinfo is None or data.end_at.tzinfo is None:
        raise HTTPException(400, "Timezone information is required")

    if data.end_at <= data.start_at:
        raise HTTPException(400, "End time must be after start time")

    try:
        result = admin_supabase.rpc(
            "submit_permission_request",
            {
                "p_student_id": user["id"],
                "p_permission_type_id": str(data.permission_type_id),
                "p_reason": data.reason,
                "p_destination": data.destination,
                "p_organization_name": data.organization_name,
                "p_contact_number": data.contact_number,
                "p_start_at": data.start_at.isoformat(),
                "p_end_at": data.end_at.isoformat(),
            },
        ).execute()

        return {
            "message": "Permission request submitted",
            "request_id": result.data,
        }

    except Exception:
        raise HTTPException(400, "Permission submission failed")


@router.get("/permissions")
def my_permissions(
    user: dict = Depends(require_roles("student")),
):
    return (
        admin_supabase.table("permission_requests")
        .select("*, permission_types(name)")
        .eq("student_id", user["id"])
        .order("created_at", desc=True)
        .execute()
    ).data



@router.get("/profile")
def get_student_profile(
    user: dict = Depends(require_roles("student")),
):
    result = (
        admin_supabase.table("students")
        .select(
            """
            roll_number,
            semester,
            section:sections(
                id,
                name,
                department:departments(name, code),
                academic_year:academic_years(name)
            )
            """
        )
        .eq("profile_id", user["id"])
        .maybe_single()
        .execute()
    )

    if not result.data:
        raise HTTPException(
            status_code=404,
            detail="Student academic profile not found",
        )

    student = result.data

    cr_result = (
        admin_supabase.table("cr_assignments")
        .select("id")
        .eq("student_id", user["id"])
        .limit(1)
        .execute()
    )

    section = student["section"]

    return {
        "roll_number": student["roll_number"],
        "semester": student["semester"],
        "section": section["name"],
        "section_id": section["id"],
        "department": section["department"]["name"],
        "department_code": section["department"]["code"],
        "academic_year": section["academic_year"]["name"],
        "is_cr": bool(cr_result.data),
    }
