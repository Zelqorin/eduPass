
from uuid import UUID

from fastapi import APIRouter, Depends, HTTPException
from pydantic import BaseModel

from app.core.permissions import require_roles
from app.core.supabase import admin_supabase

router = APIRouter(prefix="/faculty", tags=["Faculty Management"])


class AssignSectionRequest(BaseModel):
    faculty_id: UUID
    section_id: UUID


class AssignCRRequest(BaseModel):
    student_id: UUID
    section_id: UUID


@router.post("/assign-section")
def assign_section(
    data: AssignSectionRequest,
    user: dict = Depends(require_roles("admin")),
):
    result = admin_supabase.table("faculty_section_assignments").insert({
        "faculty_id": str(data.faculty_id),
        "section_id": str(data.section_id),
    }).execute()

    return {"message": "Faculty assigned to section", "data": result.data}


@router.post("/assign-cr")
def assign_cr(
    data: AssignCRRequest,
    user: dict = Depends(require_roles("faculty")),
):
    student = (
        admin_supabase.table("students")
        .select("profile_id, section_id")
        .eq("profile_id", str(data.student_id))
        .maybe_single()
        .execute()
    ).data

    if not student or student["section_id"] != str(data.section_id):
        raise HTTPException(400, "Student does not belong to this section")

    existing = (
        admin_supabase.table("cr_assignments")
        .select("id")
        .eq("section_id", str(data.section_id))
        .execute()
    ).data

    if len(existing) >= 2:
        raise HTTPException(400, "This section already has two CRs")

    try:
        result = admin_supabase.table("cr_assignments").insert({
            "student_id": str(data.student_id),
            "section_id": str(data.section_id),
            "assigned_by": user["id"],
        }).execute()

        return {"message": "CR assigned successfully", "data": result.data}

    except Exception:
        raise HTTPException(400, "Could not assign CR. Check existing assignment.")


@router.delete("/remove-cr/{student_id}")
def remove_cr(
    student_id: UUID,
    user: dict = Depends(require_roles("faculty")),
):
    result = (
        admin_supabase.table("cr_assignments")
        .delete()
        .eq("student_id", str(student_id))
        .execute()
    )

    if not result.data:
        raise HTTPException(404, "CR assignment not found")

    return {"message": "CR access removed successfully"}
