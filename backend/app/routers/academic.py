from uuid import UUID

from fastapi import APIRouter, Depends, HTTPException, Response, status
from postgrest.exceptions import APIError

from app.core.permissions import require_roles
from app.core.supabase import admin_supabase
from app.schemas.academic import (
    DepartmentCreate,
    AcademicYearCreate,
    SectionCreate,
)

router = APIRouter(prefix="/admin/academic", tags=["Academic Management"])


@router.post("/departments")
def create_department(
    data: DepartmentCreate,
    admin: dict = Depends(require_roles("admin")),
):
    try:
        result = admin_supabase.table("departments").insert({
            "name": data.name,
            "code": data.code.upper(),
        }).execute()
        return result.data
    except APIError as error:
        if error.code == "23505":
            raise HTTPException(
                409,
                "A department with this name or code already exists",
            )
        raise


@router.get("/departments/{department_id}")
def get_department(
    department_id: UUID,
    admin: dict = Depends(require_roles("admin")),
):
    result = (
        admin_supabase.table("departments")
        .select("*")
        .eq("id", str(department_id))
        .maybe_single()
        .execute()
    )
    if not result.data:
        raise HTTPException(404, "Department not found")
    return result.data


@router.put("/departments/{department_id}")
def update_department(
    department_id: UUID,
    data: DepartmentCreate,
    admin: dict = Depends(require_roles("admin")),
):
    try:
        result = (
            admin_supabase.table("departments")
            .update({"name": data.name, "code": data.code.upper()})
            .eq("id", str(department_id))
            .select("*")
            .execute()
        )
    except APIError as error:
        if error.code == "23505":
            raise HTTPException(
                409,
                "A department with this name or code already exists",
            )
        raise

    if not result.data:
        raise HTTPException(404, "Department not found")
    return result.data[0]


@router.delete(
    "/departments/{department_id}",
    status_code=status.HTTP_204_NO_CONTENT,
)
def delete_department(
    department_id: UUID,
    admin: dict = Depends(require_roles("admin")),
):
    try:
        result = (
            admin_supabase.table("departments")
            .delete()
            .eq("id", str(department_id))
            .select("id")
            .execute()
        )
    except APIError as error:
        if error.code == "23503":
            raise HTTPException(
                409,
                "Department is in use and cannot be deleted",
            )
        raise

    if not result.data:
        raise HTTPException(404, "Department not found")
    return Response(status_code=status.HTTP_204_NO_CONTENT)


@router.post("/academic-years")
def create_academic_year(
    data: AcademicYearCreate,
    admin: dict = Depends(require_roles("admin")),
):
    result = admin_supabase.table("academic_years").insert({
        "name": data.name,
        "start_date": str(data.start_date) if data.start_date else None,
        "end_date": str(data.end_date) if data.end_date else None,
    }).execute()

    return result.data


@router.post("/sections")
def create_section(
    data: SectionCreate,
    admin: dict = Depends(require_roles("admin")),
):
    result = admin_supabase.table("sections").insert({
        "department_id": str(data.department_id),
        "academic_year_id": str(data.academic_year_id),
        "name": data.name.upper(),
    }).execute()

    return result.data


@router.get("/departments")
def list_departments(
    admin: dict = Depends(require_roles("admin")),
):
    return admin_supabase.table("departments").select("*").execute().data


@router.get("/sections")
def list_sections(
    admin: dict = Depends(require_roles("admin")),
):
    return admin_supabase.table("sections").select(
        "id, name, department_id, academic_year_id"
    ).execute().data


@router.get("/academic-years")
def list_academic_years(
    admin: dict = Depends(require_roles("admin")),
):
    return (
        admin_supabase.table("academic_years")
        .select("id, name, start_date, end_date, is_active, created_at")
        .order("start_date", desc=True)
        .execute()
        .data
        or []
    )
