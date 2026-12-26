
from fastapi import APIRouter, Depends, HTTPException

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
    result = admin_supabase.table("departments").insert({
        "name": data.name,
        "code": data.code.upper(),
    }).execute()

    return result.data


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
