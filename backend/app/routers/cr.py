
from uuid import UUID

from fastapi import APIRouter, Depends, HTTPException, Query

from app.core.permissions import require_roles
from app.core.supabase import admin_supabase

router = APIRouter(prefix="/cr", tags=["CR Workspace"])


def get_active_cr_section(user_id: str):
    result = (
        admin_supabase.table("cr_assignments")
        .select("section_id")
        .eq("student_id", user_id)
        .maybe_single()
        .execute()
    )

    if not result.data:
        raise HTTPException(403, "You are not currently assigned as a CR")

    return result.data["section_id"]


@router.get("/status")
def cr_status(user: dict = Depends(require_roles("student"))):
    assignment = (
        admin_supabase.table("cr_assignments")
        .select("section_id")
        .eq("student_id", user["id"])
        .maybe_single()
        .execute()
    )

    return {
        "is_cr": bool(assignment.data),
        "section_id": assignment.data["section_id"] if assignment.data else None,
    }


@router.get("/requests")
def cr_requests(
    status: str | None = Query(default=None),
    user: dict = Depends(require_roles("student")),
):
    section_id = get_active_cr_section(user["id"])

    query = (
        admin_supabase.table("permission_requests")
        .select("""
            id,
            reason,
            start_at,
            end_at,
            status,
            students!inner (
                roll_number,
                profiles!inner (full_name)
            ),
            permission_types!inner (name)
        """)
        .eq("section_id", section_id)
        .order("created_at", desc=True)
    )

    if status:
        query = query.eq("status", status)

    result = query.execute()

    # Return only the five fields permitted for CRs.
    requests = []
    for item in result.data:
        student = item["students"]
        requests.append({
            "student_name": student["profiles"]["full_name"],
            "roll_number": student["roll_number"],
            "permission_type": item["permission_types"]["name"],
            "permission_date": item["start_at"],
            "current_status": item["status"],
        })

    return requests
