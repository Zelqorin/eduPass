
from datetime import datetime, timezone
from typing import Literal
from uuid import UUID

from fastapi import APIRouter, Depends, HTTPException, Query
from postgrest.exceptions import APIError

from app.core.permissions import require_roles
from app.core.supabase import admin_supabase
from app.schemas.faculty import UpdateFacultyRequest
from app.schemas.students import CreateStudentRequest, UpdateStudentRequest
from app.schemas.users import CreateUserRequest
from app.services.user_service import create_student as provision_student
from app.services.user_service import create_user
from app.services.user_service import update_student_without_rpc

router = APIRouter(prefix="/admin", tags=["Admin"])


def _related_record(value):
    if isinstance(value, list):
        return value[0] if value else {}
    return value or {}


def _nullable_filter(query, column: str, value):
    if value is None:
        return query.is_(column, "null")
    return query.eq(column, value)


def _faculty_response(profile, faculty_profile=None):
    faculty_profile = faculty_profile or _related_record(
        profile.get("faculty_profiles")
    )
    department = _related_record(profile.get("departments"))
    return {
        "faculty_id": profile["id"],
        "college_id": profile["college_id"],
        "full_name": profile["full_name"],
        "role": profile["role"],
        "employee_id": faculty_profile.get("employee_id"),
        "designation": faculty_profile.get("designation"),
        "is_active": profile["is_active"],
        "department_id": profile["department_id"],
        "department_name": department.get("name"),
    }


@router.post("/users")
def provision_user(
    data: CreateUserRequest,
    admin: dict = Depends(require_roles("admin")),
):
    return create_user(data)


@router.get("/students")
def list_students(
    department_id: UUID | None = Query(default=None),
    academic_year_id: UUID | None = Query(default=None),
    section_id: UUID | None = Query(default=None),
    admin: dict = Depends(require_roles("admin")),
):
    if department_id is None and section_id is None:
        raise HTTPException(
            400,
            "Provide a department_id or section_id filter",
        )

    section_query = (
        admin_supabase.table("sections")
        .select(
            "id, name, department_id, academic_year_id, "
            "departments!inner(name), academic_years(name)"
        )
    )
    if department_id is not None:
        section_query = section_query.eq("department_id", str(department_id))
    if academic_year_id is not None:
        section_query = section_query.eq(
            "academic_year_id",
            str(academic_year_id),
        )
    if section_id is not None:
        section_query = section_query.eq("id", str(section_id))

    sections = section_query.order("name").execute().data or []
    if not sections:
        return []

    section_by_id = {section["id"]: section for section in sections}
    students = (
        admin_supabase.table("students")
        .select(
            "profile_id, roll_number, section_id, semester, "
            "profiles!inner(id, college_id, full_name, is_active)"
        )
        .in_("section_id", list(section_by_id))
        .order("roll_number")
        .execute()
        .data
        or []
    )

    result = []
    for student in students:
        section = section_by_id.get(student["section_id"])
        if section is None:
            continue
        profile = _related_record(student.get("profiles"))
        department = _related_record(section.get("departments"))
        academic_year = _related_record(section.get("academic_years"))
        result.append({
            "student_id": student["profile_id"],
            "college_id": profile.get("college_id"),
            "full_name": profile.get("full_name"),
            "is_active": profile.get("is_active"),
            "roll_number": student["roll_number"],
            "section_id": section["id"],
            "section_name": section["name"],
            "department_id": section["department_id"],
            "department_name": department.get("name"),
            "academic_year_id": section["academic_year_id"],
            "academic_year_name": academic_year.get("name"),
            "semester": student["semester"],
        })
    return result


@router.get("/permission-requests/latest-pending")
def list_latest_pending_permission_requests(
    admin: dict = Depends(require_roles("admin")),
):
    requests = (
        admin_supabase.table("permission_requests")
        .select(
            "id, student_id, section_id, reason, destination, organization_name, "
            "start_at, end_at, status, submitted_at, "
            "permission_types(name), "
            "students!inner(roll_number, semester, profiles!inner(full_name)), "
            "sections!inner(name, departments(name, code), academic_years(name))"
        )
        .eq("status", "pending")
        .order("submitted_at", desc=True)
        .limit(10)
        .execute()
        .data
        or []
    )

    result = []
    for request in requests:
        student = _related_record(request.get("students"))
        profile = _related_record(student.get("profiles"))
        section = _related_record(request.get("sections"))
        department = _related_record(section.get("departments"))
        academic_year = _related_record(section.get("academic_years"))
        permission_type = _related_record(request.get("permission_types"))
        result.append({
            "id": request["id"],
            "student_id": request["student_id"],
            "student_name": profile.get("full_name") or "Student",
            "roll_number": student.get("roll_number") or "",
            "semester": student.get("semester"),
            "department_name": department.get("name") or "",
            "department_code": department.get("code") or "",
            "section_name": section.get("name") or "",
            "academic_year": academic_year.get("name") or "",
            "permission_type_name": permission_type.get("name") or "Permission",
            "reason": request.get("reason") or "",
            "destination": (
                request.get("destination") or request.get("organization_name")
            ),
            "start_at": request["start_at"],
            "end_at": request["end_at"],
            "status": request["status"],
            "submitted_at": request["submitted_at"],
        })
    return result


@router.post("/students", status_code=201)
def create_student(
    data: CreateStudentRequest,
    admin: dict = Depends(require_roles("admin")),
):
    return provision_student(data)


@router.put("/students/{student_id}")
def update_student(
    student_id: UUID,
    data: UpdateStudentRequest,
    admin: dict = Depends(require_roles("admin")),
):
    try:
        result = admin_supabase.rpc(
            "update_student_details",
            {
                "p_student_id": str(student_id),
                "p_full_name": data.full_name,
                "p_roll_number": data.roll_number,
                "p_section_id": str(data.section_id),
                "p_semester": data.semester,
                "p_is_active": data.is_active,
            },
        ).execute()
    except APIError as error:
        if error.code == "PGRST202":
            return update_student_without_rpc(str(student_id), data)
        if error.code == "23505":
            raise HTTPException(409, "Roll number already exists")
        if error.code == "23503":
            raise HTTPException(404, "Section not found")
        if error.code == "P0002":
            raise HTTPException(404, "Student not found")
        if error.code == "P0001":
            raise HTTPException(
                409,
                error.message or "Student update conflicts with related records",
            )
        raise
    return result.data


@router.delete("/students/{student_id}")
def delete_student(
    student_id: UUID,
    admin: dict = Depends(require_roles("admin")),
):
    student = (
        admin_supabase.table("students")
        .select("profile_id")
        .eq("profile_id", str(student_id))
        .maybe_single()
        .execute()
    ).data
    if not student:
        raise HTTPException(404, "Student not found")

    result = (
        admin_supabase.table("profiles")
        .update({"is_active": False})
        .eq("id", str(student_id))
        .eq("role", "student")
        .select("id")
        .execute()
    )
    if not result.data:
        raise HTTPException(404, "Student not found")
    return {"message": "Student deactivated successfully"}


@router.get("/faculty")
def list_faculty(
    department_id: UUID = Query(...),
    role: Literal["faculty", "hod"] = Query(...),
    admin: dict = Depends(require_roles("admin")),
):
    profiles = (
        admin_supabase.table("profiles")
        .select(
            "id, college_id, full_name, role, department_id, is_active, "
            "faculty_profiles(employee_id, designation), departments(name)"
        )
        .eq("department_id", str(department_id))
        .eq("role", role)
        .order("full_name")
        .execute()
        .data
        or []
    )
    return [_faculty_response(profile) for profile in profiles]


@router.put("/faculty/{faculty_id}")
def update_faculty(
    faculty_id: UUID,
    data: UpdateFacultyRequest,
    admin: dict = Depends(require_roles("admin")),
):
    current_response = (
        admin_supabase.table("profiles")
        .select(
            "id, college_id, full_name, role, department_id, is_active, "
            "faculty_profiles(employee_id, designation), departments(name)"
        )
        .eq("id", str(faculty_id))
        .in_("role", ["faculty", "hod"])
        .maybe_single()
        .execute()
    )
    current = current_response.data if current_response is not None else None
    if not current:
        raise HTTPException(404, "Faculty record not found")

    current_faculty = _related_record(current.get("faculty_profiles"))
    full_name = data.full_name.strip()
    employee_id = (
        data.employee_id.strip()
        if data.employee_id is not None
        else current_faculty.get("employee_id")
    )
    designation = data.designation.strip() if data.designation else None
    if len(full_name) < 2:
        raise HTTPException(422, "Name must contain at least 2 characters")
    if current["role"] == "faculty" and (
        employee_id is None or len(employee_id) < 2
    ):
        raise HTTPException(422, "Faculty employee ID is required")
    if employee_id is not None and len(employee_id) < 2:
        raise HTTPException(422, "Employee ID must contain at least 2 characters")
    if employee_id is None and designation is not None:
        raise HTTPException(422, "Employee ID is required to save a designation")

    faculty_updated = False
    faculty_inserted = False

    def rollback_faculty_update():
        try:
            if faculty_inserted:
                rollback = (
                    admin_supabase.table("faculty_profiles")
                    .delete()
                    .eq("profile_id", str(faculty_id))
                    .eq("employee_id", employee_id)
                )
                rollback = _nullable_filter(
                    rollback,
                    "designation",
                    designation,
                )
                result = rollback.select("profile_id").execute()
            else:
                rollback = (
                    admin_supabase.table("faculty_profiles")
                    .update({
                        "employee_id": current_faculty["employee_id"],
                        "designation": current_faculty.get("designation"),
                    })
                    .eq("profile_id", str(faculty_id))
                    .eq("employee_id", employee_id)
                )
                rollback = _nullable_filter(
                    rollback,
                    "designation",
                    designation,
                )
                result = rollback.select("profile_id").execute()
            if result.data:
                return
        except Exception as error:
            raise HTTPException(
                500,
                "Faculty update failed and rollback was incomplete; contact an administrator",
            ) from error
        raise HTTPException(
            500,
            "Faculty update failed and rollback was incomplete; contact an administrator",
        )

    try:
        if current_faculty:
            faculty_update = (
                admin_supabase.table("faculty_profiles")
                .update({
                    "employee_id": employee_id,
                    "designation": designation,
                })
                .eq("profile_id", str(faculty_id))
                .eq("employee_id", current_faculty["employee_id"])
            )
            faculty_update = _nullable_filter(
                faculty_update,
                "designation",
                current_faculty.get("designation"),
            )
            faculty_result = faculty_update.select("profile_id").execute()
            if not faculty_result.data:
                raise HTTPException(409, "Faculty record changed; reload and retry")
            faculty_updated = True
        elif employee_id is not None:
            faculty_result = (
                admin_supabase.table("faculty_profiles")
                .insert({
                    "profile_id": str(faculty_id),
                    "employee_id": employee_id,
                    "designation": designation,
                })
                .select("profile_id")
                .execute()
            )
            if not faculty_result.data:
                raise HTTPException(409, "Faculty details could not be created")
            faculty_inserted = True

        profile_update = (
            admin_supabase.table("profiles")
            .update({
                "full_name": full_name,
                "is_active": data.is_active,
                "updated_at": datetime.now(timezone.utc).isoformat(),
            })
            .eq("id", str(faculty_id))
            .eq("role", current["role"])
            .eq("full_name", current["full_name"])
            .eq("is_active", current["is_active"])
        )
        profile_update = _nullable_filter(
            profile_update,
            "department_id",
            current.get("department_id"),
        )
        profile_result = profile_update.select("id").execute()
        if not profile_result.data:
            raise HTTPException(409, "Faculty profile changed; reload and retry")
    except HTTPException:
        if faculty_updated or faculty_inserted:
            rollback_faculty_update()
        raise
    except APIError as error:
        if faculty_updated or faculty_inserted:
            rollback_faculty_update()
        if error.code == "23505":
            raise HTTPException(409, "Employee ID already exists") from error
        raise HTTPException(500, "Faculty update failed") from error
    except Exception as error:
        if faculty_updated or faculty_inserted:
            rollback_faculty_update()
        raise HTTPException(500, "Faculty update failed") from error

    updated_profile = {
        **current,
        "full_name": full_name,
        "is_active": data.is_active,
    }
    return _faculty_response(
        updated_profile,
        {"employee_id": employee_id, "designation": designation},
    )


@router.delete("/faculty/{faculty_id}")
def delete_faculty(
    faculty_id: UUID,
    admin: dict = Depends(require_roles("admin")),
):
    result = (
        admin_supabase.table("profiles")
        .update({
            "is_active": False,
            "updated_at": datetime.now(timezone.utc).isoformat(),
        })
        .eq("id", str(faculty_id))
        .in_("role", ["faculty", "hod"])
        .select("id")
        .execute()
    )
    if not result.data:
        raise HTTPException(404, "Faculty record not found")
    return {"message": "Staff account deactivated successfully"}
