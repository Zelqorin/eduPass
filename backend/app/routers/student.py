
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
    student = (
        admin_supabase.table("students")
        .select("section_id")
        .eq("profile_id", user["id"])
        .maybe_single()
        .execute()
    ).data

    if not student:
        raise HTTPException(404, "Student record not found")

    if data.start_at.tzinfo is None or data.end_at.tzinfo is None:
        raise HTTPException(400, "Date and time must include timezone")

    if data.end_at <= data.start_at:
        raise HTTPException(400, "End time must be after start time")

    permission_type = (
        admin_supabase.table("permission_types")
        .select("id")
        .eq("id", str(data.permission_type_id))
        .eq("is_active", True)
        .maybe_single()
        .execute()
    ).data

    if not permission_type:
        raise HTTPException(400, "Invalid or inactive permission type")

    result = admin_supabase.table("permission_requests").insert({
        "student_id": user["id"],
        "section_id": student["section_id"],
        "permission_type_id": str(data.permission_type_id),
        "reason": data.reason,
        "destination": data.destination,
        "organization_name": data.organization_name,
        "contact_number": data.contact_number,
        "start_at": data.start_at.isoformat(),
        "end_at": data.end_at.isoformat(),
        "status": "pending",
        "current_step_order": 1,
    }).execute()

    return result.data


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
