from datetime import datetime, timezone
from uuid import UUID

from fastapi import APIRouter, Depends, HTTPException, Query, Response, status
from postgrest.exceptions import APIError

from app.core.permissions import require_roles
from app.core.supabase import admin_supabase
from app.schemas.academic import (
    AcademicYearCreate,
    AcademicYearStatusUpdate,
    AcademicYearUpdate,
    DepartmentAssignHodRequest,
    DepartmentCreate,
    DepartmentStatusUpdate,
    DepartmentUpdate,
    SectionCreate,
    SectionUpdate,
)

router = APIRouter(prefix="/admin/academic", tags=["Academic Management"])


def _maybe_data(response):
    return response.data if response is not None else None


def _enrich_departments(departments: list[dict]) -> list[dict]:
    if not departments:
        return []

    dept_ids = [dept["id"] for dept in departments if dept.get("id")]
    profiles = (
        admin_supabase.table("profiles")
        .select("id, college_id, full_name, role, department_id, is_active")
        .in_("department_id", dept_ids)
        .in_("role", ["student", "faculty", "hod"])
        .execute()
        .data
        or []
    )

    hod_by_dept: dict[str, dict] = {}
    student_counts: dict[str, int] = {}
    faculty_counts: dict[str, int] = {}

    for profile in profiles:
        dept_id = profile.get("department_id")
        if not dept_id:
            continue
        role = profile.get("role")
        if role == "student":
            student_counts[dept_id] = student_counts.get(dept_id, 0) + 1
        elif role in ("faculty", "hod"):
            faculty_counts[dept_id] = faculty_counts.get(dept_id, 0) + 1
            if role == "hod" and profile.get("is_active", True):
                # Prefer the first active HOD if multiple exist.
                hod_by_dept.setdefault(dept_id, profile)

    enriched = []
    for dept in departments:
        dept_id = dept["id"]
        hod = hod_by_dept.get(dept_id)
        enriched.append({
            **dept,
            "is_active": dept.get("is_active", True),
            "hod_id": hod["id"] if hod else None,
            "hod_name": hod["full_name"] if hod else None,
            "hod_college_id": hod["college_id"] if hod else None,
            "student_count": student_counts.get(dept_id, 0),
            "faculty_count": faculty_counts.get(dept_id, 0),
        })
    return enriched


def _get_enriched_department_or_404(department_id: str) -> dict:
    result = _maybe_data(
        admin_supabase.table("departments")
        .select("*")
        .eq("id", department_id)
        .maybe_single()
        .execute()
    )
    if not result:
        raise HTTPException(404, "Department not found")
    return _enrich_departments([result])[0]


@router.post("/departments", status_code=status.HTTP_201_CREATED)
def create_department(
    data: DepartmentCreate,
    admin: dict = Depends(require_roles("admin")),
):
    try:
        result = (
            admin_supabase.table("departments")
            .insert({
                "name": data.name,
                "code": data.code.upper(),
                "is_active": True,
            })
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
        raise HTTPException(500, "Failed to create department")
    return _enrich_departments([result.data[0]])[0]


@router.get("/departments/{department_id}")
def get_department(
    department_id: UUID,
    admin: dict = Depends(require_roles("admin")),
):
    return _get_enriched_department_or_404(str(department_id))


@router.put("/departments/{department_id}")
def update_department(
    department_id: UUID,
    data: DepartmentUpdate,
    admin: dict = Depends(require_roles("admin")),
):
    payload: dict = {
        "name": data.name,
        "code": data.code.upper(),
        "updated_at": datetime.now(timezone.utc).isoformat(),
    }
    if data.is_active is not None:
        payload["is_active"] = data.is_active

    try:
        result = (
            admin_supabase.table("departments")
            .update(payload)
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
    return _enrich_departments([result.data[0]])[0]


@router.patch("/departments/{department_id}/status")
def update_department_status(
    department_id: UUID,
    data: DepartmentStatusUpdate,
    admin: dict = Depends(require_roles("admin")),
):
    result = (
        admin_supabase.table("departments")
        .update({
            "is_active": data.is_active,
            "updated_at": datetime.now(timezone.utc).isoformat(),
        })
        .eq("id", str(department_id))
        .select("*")
        .execute()
    )
    if not result.data:
        raise HTTPException(404, "Department not found")
    return _enrich_departments([result.data[0]])[0]


@router.get("/departments/{department_id}/hod-candidates")
def list_department_hod_candidates(
    department_id: UUID,
    admin: dict = Depends(require_roles("admin")),
):
    dept_id = str(department_id)
    _get_enriched_department_or_404(dept_id)

    profiles = (
        admin_supabase.table("profiles")
        .select("id, college_id, full_name, role, is_active")
        .eq("department_id", dept_id)
        .in_("role", ["faculty", "hod"])
        .eq("is_active", True)
        .order("full_name")
        .execute()
        .data
        or []
    )

    profile_ids = [p["id"] for p in profiles]
    faculty_meta_by_id: dict[str, dict] = {}
    if profile_ids:
        faculty_rows = (
            admin_supabase.table("faculty_profiles")
            .select("profile_id, employee_id, designation")
            .in_("profile_id", profile_ids)
            .execute()
            .data
            or []
        )
        faculty_meta_by_id = {row["profile_id"]: row for row in faculty_rows}

    return [
        {
            "id": p["id"],
            "college_id": p["college_id"],
            "full_name": p["full_name"],
            "role": p["role"],
            "employee_id": (faculty_meta_by_id.get(p["id"]) or {}).get("employee_id"),
            "designation": (faculty_meta_by_id.get(p["id"]) or {}).get("designation"),
        }
        for p in profiles
    ]


@router.put("/departments/{department_id}/hod")
def assign_department_hod(
    department_id: UUID,
    data: DepartmentAssignHodRequest,
    admin: dict = Depends(require_roles("admin")),
):
    dept_id = str(department_id)
    _get_enriched_department_or_404(dept_id)
    now_iso = datetime.now(timezone.utc).isoformat()

    existing_hods = (
        admin_supabase.table("profiles")
        .select("id, role")
        .eq("department_id", dept_id)
        .eq("role", "hod")
        .execute()
        .data
        or []
    )

    if data.hod_id is None:
        for existing in existing_hods:
            admin_supabase.table("profiles").update({
                "role": "faculty",
                "updated_at": now_iso,
            }).eq("id", existing["id"]).execute()
        return _get_enriched_department_or_404(dept_id)

    target_id = str(data.hod_id)
    target = _maybe_data(
        admin_supabase.table("profiles")
        .select("id, role, department_id, is_active, college_id")
        .eq("id", target_id)
        .maybe_single()
        .execute()
    )
    if not target:
        raise HTTPException(404, "Selected faculty member not found")
    if not target.get("is_active", False):
        raise HTTPException(400, "Inactive users cannot be assigned as HOD")
    if target.get("role") not in ("faculty", "hod"):
        raise HTTPException(400, "Only faculty or HOD accounts can be assigned as HOD")
    if target.get("department_id") != dept_id:
        raise HTTPException(
            400,
            "Selected faculty member must belong to this department before being assigned as HOD",
        )

    # Demote any previous HOD(s) in this department first.
    demoted_ids: list[str] = []
    for existing in existing_hods:
        if existing["id"] != target_id:
            admin_supabase.table("profiles").update({
                "role": "faculty",
                "updated_at": now_iso,
            }).eq("id", existing["id"]).execute()
            demoted_ids.append(existing["id"])

    if target.get("role") != "hod":
        try:
            admin_supabase.table("profiles").update({
                "role": "hod",
                "updated_at": now_iso,
            }).eq("id", target_id).execute()
        except Exception:
            for prev_id in demoted_ids:
                admin_supabase.table("profiles").update({
                    "role": "hod",
                    "updated_at": now_iso,
                }).eq("id", prev_id).execute()
            raise

    admin_supabase.table("departments").update({
        "updated_at": now_iso,
    }).eq("id", dept_id).execute()

    return _get_enriched_department_or_404(dept_id)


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


def _enrich_academic_years(years: list[dict]) -> list[dict]:
    if not years:
        return []
    year_ids = [y["id"] for y in years if y.get("id")]
    sections = (
        admin_supabase.table("sections")
        .select("academic_year_id")
        .in_("academic_year_id", year_ids)
        .execute()
        .data
        or []
    )
    section_counts: dict[str, int] = {}
    for row in sections:
        yid = row.get("academic_year_id")
        if yid:
            section_counts[yid] = section_counts.get(yid, 0) + 1
    return [
        {**year, "section_count": section_counts.get(year["id"], 0)}
        for year in years
    ]


def _enrich_sections(sections: list[dict]) -> list[dict]:
    if not sections:
        return []
    dept_ids = list({s["department_id"] for s in sections if s.get("department_id")})
    year_ids = list({s["academic_year_id"] for s in sections if s.get("academic_year_id")})
    section_ids = [s["id"] for s in sections if s.get("id")]

    dept_by_id: dict[str, str] = {}
    if dept_ids:
        depts = (
            admin_supabase.table("departments")
            .select("id, name, code")
            .in_("id", dept_ids)
            .execute()
            .data
            or []
        )
        dept_by_id = {d["id"]: d["name"] for d in depts}

    year_by_id: dict[str, str] = {}
    if year_ids:
        years = (
            admin_supabase.table("academic_years")
            .select("id, name")
            .in_("id", year_ids)
            .execute()
            .data
            or []
        )
        year_by_id = {y["id"]: y["name"] for y in years}

    student_counts: dict[str, int] = {}
    if section_ids:
        students = (
            admin_supabase.table("students")
            .select("section_id")
            .in_("section_id", section_ids)
            .execute()
            .data
            or []
        )
        for row in students:
            sid = row.get("section_id")
            if sid:
                student_counts[sid] = student_counts.get(sid, 0) + 1

    cr_counts: dict[str, int] = {}
    if section_ids:
        crs = (
            admin_supabase.table("cr_assignments")
            .select("section_id")
            .in_("section_id", section_ids)
            .execute()
            .data
            or []
        )
        for row in crs:
            sid = row.get("section_id")
            if sid:
                cr_counts[sid] = cr_counts.get(sid, 0) + 1

    return [
        {
            "id": sec["id"],
            "name": sec["name"],
            "department_id": sec["department_id"],
            "department_name": dept_by_id.get(sec["department_id"]),
            "academic_year_id": sec["academic_year_id"],
            "academic_year_name": year_by_id.get(sec["academic_year_id"]),
            "student_count": student_counts.get(sec["id"], 0),
            "cr_count": cr_counts.get(sec["id"], 0),
            "created_at": sec.get("created_at"),
        }
        for sec in sections
    ]


@router.post("/academic-years", status_code=status.HTTP_201_CREATED)
def create_academic_year(
    data: AcademicYearCreate,
    admin: dict = Depends(require_roles("admin")),
):
    requested_sections = data.sections or []

    # Validate referenced departments exist before creating the academic year.
    if requested_sections:
        unique_dept_ids = list({str(s.department_id) for s in requested_sections})
        existing_depts = (
            admin_supabase.table("departments")
            .select("id")
            .in_("id", unique_dept_ids)
            .execute()
            .data
            or []
        )
        found_dept_ids = {row["id"] for row in existing_depts}
        if len(found_dept_ids) != len(unique_dept_ids):
            raise HTTPException(
                404,
                "One or more selected departments were not found",
            )

    try:
        result = (
            admin_supabase.table("academic_years")
            .insert({
                "name": data.name,
                "start_date": str(data.start_date) if data.start_date else None,
                "end_date": str(data.end_date) if data.end_date else None,
                "is_active": data.is_active,
            })
            .execute()
        )
    except APIError as error:
        if error.code == "23505":
            raise HTTPException(409, "An academic year with this name already exists")
        if error.code == "23514":
            raise HTTPException(400, "End date must be on or after start date")
        raise

    if not result.data:
        raise HTTPException(500, "Failed to create academic year")

    created_year = result.data[0]

    if requested_sections:
        section_rows = [
            {
                "department_id": str(section.department_id),
                "academic_year_id": created_year["id"],
                "name": section.name.upper(),
            }
            for section in requested_sections
        ]
        try:
            section_result = (
                admin_supabase.table("sections")
                .insert(section_rows)
                .execute()
            )
            if not section_result.data or len(section_result.data) != len(section_rows):
                raise HTTPException(500, "Failed to create sections for academic year")
        except HTTPException:
            try:
                admin_supabase.table("academic_years").delete().eq(
                    "id", created_year["id"]
                ).execute()
            except Exception:
                pass
            raise
        except APIError as error:
            try:
                admin_supabase.table("academic_years").delete().eq(
                    "id", created_year["id"]
                ).execute()
            except Exception:
                pass
            if error.code == "23505":
                raise HTTPException(
                    409,
                    "Duplicate section name for the selected department and academic year",
                )
            if error.code == "23503":
                raise HTTPException(
                    404,
                    "One or more selected departments were not found",
                )
            raise
        except Exception:
            try:
                admin_supabase.table("academic_years").delete().eq(
                    "id", created_year["id"]
                ).execute()
            except Exception:
                pass
            raise

    return _enrich_academic_years([created_year])[0]


@router.put("/academic-years/{year_id}")
def update_academic_year(
    year_id: UUID,
    data: AcademicYearUpdate,
    admin: dict = Depends(require_roles("admin")),
):
    try:
        result = (
            admin_supabase.table("academic_years")
            .update({
                "name": data.name,
                "start_date": str(data.start_date) if data.start_date else None,
                "end_date": str(data.end_date) if data.end_date else None,
                "is_active": data.is_active,
            })
            .eq("id", str(year_id))
            .select("id, name, start_date, end_date, is_active, created_at")
            .execute()
        )
    except APIError as error:
        if error.code == "23505":
            raise HTTPException(409, "An academic year with this name already exists")
        if error.code == "23514":
            raise HTTPException(400, "End date must be on or after start date")
        raise

    if not result.data:
        raise HTTPException(404, "Academic year not found")
    return _enrich_academic_years([result.data[0]])[0]


@router.patch("/academic-years/{year_id}/status")
def update_academic_year_status(
    year_id: UUID,
    data: AcademicYearStatusUpdate,
    admin: dict = Depends(require_roles("admin")),
):
    result = (
        admin_supabase.table("academic_years")
        .update({"is_active": data.is_active})
        .eq("id", str(year_id))
        .select("id, name, start_date, end_date, is_active, created_at")
        .execute()
    )
    if not result.data:
        raise HTTPException(404, "Academic year not found")
    return _enrich_academic_years([result.data[0]])[0]


@router.delete(
    "/academic-years/{year_id}",
    status_code=status.HTTP_204_NO_CONTENT,
)
def delete_academic_year(
    year_id: UUID,
    admin: dict = Depends(require_roles("admin")),
):
    try:
        result = (
            admin_supabase.table("academic_years")
            .delete()
            .eq("id", str(year_id))
            .select("id")
            .execute()
        )
    except APIError as error:
        if error.code == "23503":
            raise HTTPException(
                409,
                "Academic year is in use by sections and cannot be deleted",
            )
        raise

    if not result.data:
        raise HTTPException(404, "Academic year not found")
    return Response(status_code=status.HTTP_204_NO_CONTENT)


@router.post("/sections", status_code=status.HTTP_201_CREATED)
def create_section(
    data: SectionCreate,
    admin: dict = Depends(require_roles("admin")),
):
    try:
        result = (
            admin_supabase.table("sections")
            .insert({
                "department_id": str(data.department_id),
                "academic_year_id": str(data.academic_year_id),
                "name": data.name.upper(),
            })
            .execute()
        )
    except APIError as error:
        if error.code == "23505":
            raise HTTPException(
                409,
                "A section with this name already exists for the selected department and academic year",
            )
        if error.code == "23503":
            raise HTTPException(404, "Department or academic year not found")
        raise

    if not result.data:
        raise HTTPException(500, "Failed to create section")
    return _enrich_sections([result.data[0]])[0]


@router.put("/sections/{section_id}")
def update_section(
    section_id: UUID,
    data: SectionUpdate,
    admin: dict = Depends(require_roles("admin")),
):
    try:
        result = (
            admin_supabase.table("sections")
            .update({
                "department_id": str(data.department_id),
                "academic_year_id": str(data.academic_year_id),
                "name": data.name.upper(),
            })
            .eq("id", str(section_id))
            .select("id, name, department_id, academic_year_id, created_at")
            .execute()
        )
    except APIError as error:
        if error.code == "23505":
            raise HTTPException(
                409,
                "A section with this name already exists for the selected department and academic year",
            )
        if error.code == "23503":
            raise HTTPException(404, "Department or academic year not found")
        raise

    if not result.data:
        raise HTTPException(404, "Section not found")
    return _enrich_sections([result.data[0]])[0]


@router.delete(
    "/sections/{section_id}",
    status_code=status.HTTP_204_NO_CONTENT,
)
def delete_section(
    section_id: UUID,
    admin: dict = Depends(require_roles("admin")),
):
    try:
        result = (
            admin_supabase.table("sections")
            .delete()
            .eq("id", str(section_id))
            .select("id")
            .execute()
        )
    except APIError as error:
        if error.code == "23503":
            raise HTTPException(
                409,
                "Section is in use by students or permission records and cannot be deleted",
            )
        raise

    if not result.data:
        raise HTTPException(404, "Section not found")
    return Response(status_code=status.HTTP_204_NO_CONTENT)


@router.get("/departments")
def list_departments(
    admin: dict = Depends(require_roles("admin")),
):
    rows = (
        admin_supabase.table("departments")
        .select("*")
        .order("name")
        .execute()
        .data
        or []
    )
    return _enrich_departments(rows)


@router.get("/sections")
def list_sections(
    department_id: UUID | None = Query(default=None),
    academic_year_id: UUID | None = Query(default=None),
    admin: dict = Depends(require_roles("admin")),
):
    query = admin_supabase.table("sections").select(
        "id, name, department_id, academic_year_id, created_at"
    )
    if department_id is not None:
        query = query.eq("department_id", str(department_id))
    if academic_year_id is not None:
        query = query.eq("academic_year_id", str(academic_year_id))
    rows = query.order("name").execute().data or []
    return _enrich_sections(rows)


@router.get("/academic-years")
def list_academic_years(
    admin: dict = Depends(require_roles("admin")),
):
    rows = (
        admin_supabase.table("academic_years")
        .select("id, name, start_date, end_date, is_active, created_at")
        .order("start_date", desc=True)
        .execute()
        .data
        or []
    )
    return _enrich_academic_years(rows)
