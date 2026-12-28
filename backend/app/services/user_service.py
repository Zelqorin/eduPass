
import re
from datetime import datetime, timezone

from fastapi import HTTPException
from postgrest.exceptions import APIError
from supabase_auth.errors import AuthApiError

from app.core.supabase import admin_supabase
from app.schemas.faculty import CreateFacultyRequest
from app.schemas.students import CreateStudentRequest, UpdateStudentRequest

_LOGIN_ID_PATTERN = re.compile(r"^[A-Za-z0-9._-]+$")


def create_user(data):
    college_id = data.college_id.strip()
    if not _LOGIN_ID_PATTERN.fullmatch(college_id):
        raise HTTPException(
            422,
            "College ID may only contain letters, numbers, dots, underscores, and hyphens",
        )
    email = f"{college_id.lower()}@users.edupass.invalid"

    # Validate before creating the Auth account.
    if data.role == "student" and not data.section_id:
        raise HTTPException(400, "Student section is required")

    if data.role == "faculty" and not data.employee_id:
        raise HTTPException(400, "Faculty employee ID is required")

    user_id = None

    try:
        auth_user = admin_supabase.auth.admin.create_user({
            "email": email,
            "password": data.password,
            "email_confirm": True,
        })

        user_id = str(auth_user.user.id)

        admin_supabase.table("profiles").insert({
            "id": user_id,
            "college_id": college_id,
            "full_name": data.full_name,
            "role": data.role,
            "department_id": (
                str(data.department_id) if data.department_id else None
            ),
            "must_change_password": True,
        }).execute()

        if data.role == "student":
            admin_supabase.table("students").insert({
                "profile_id": user_id,
                "roll_number": college_id,
                "section_id": str(data.section_id),
                "semester": data.semester,
            }).execute()

        elif data.role == "faculty":
            admin_supabase.table("faculty_profiles").insert({
                "profile_id": user_id,
                "employee_id": data.employee_id,
                "designation": data.designation,
            }).execute()

        return {
            "message": "User created successfully",
            "user_id": user_id,
        }

    except HTTPException:
        raise

    except Exception as e:
        # Roll back the Auth account if database provisioning fails.
        if user_id:
            try:
                admin_supabase.auth.admin.delete_user(user_id)
            except Exception:
                pass

        raise HTTPException(
            status_code=400,
            detail=f"User creation failed: {str(e)}",
        )


def _remove_unfinished_auth_user(user_id: str) -> None:
    try:
        admin_supabase.auth.admin.delete_user(user_id)
    except Exception as error:
        raise HTTPException(
            status_code=500,
            detail=(
                "Student provisioning failed and the authentication account "
                "could not be cleaned up. Contact an administrator."
            ),
        ) from error


def create_student(data: CreateStudentRequest):
    if len(data.password.get_secret_value()) < 12:
        raise HTTPException(
            422,
            "Temporary password must contain at least 12 characters",
        )

    section = (
        admin_supabase.table("sections")
        .select("id, department_id")
        .eq("id", str(data.section_id))
        .maybe_single()
    )
    section = _maybe_single_data(section)
    if not section:
        raise HTTPException(404, "Section not found")

    college_id = (data.college_id or data.roll_number).strip()
    if not _LOGIN_ID_PATTERN.fullmatch(college_id):
        raise HTTPException(
            422,
            "Roll number may only contain letters, numbers, dots, underscores, and hyphens",
        )
    email = f"{college_id.lower()}@users.edupass.invalid"
    student_id = None

    try:
        auth_user = admin_supabase.auth.admin.create_user({
            "email": email,
            "password": data.password.get_secret_value(),
            "email_confirm": True,
        })
        if not auth_user.user or not auth_user.user.id:
            raise HTTPException(
                502,
                "Authentication provider did not return the new student account",
            )
        student_id = str(auth_user.user.id)

        admin_supabase.table("profiles").insert({
            "id": student_id,
            "college_id": college_id,
            "full_name": data.full_name,
            "role": "student",
            "department_id": section["department_id"],
            "must_change_password": True,
            "is_active": True,
        }).execute()

        admin_supabase.table("students").insert({
            "profile_id": student_id,
            "roll_number": data.roll_number,
            "section_id": str(data.section_id),
            "semester": data.semester,
        }).execute()

        return {
            "message": "Student created successfully",
            "student_id": student_id,
        }
    except HTTPException:
        if student_id:
            _remove_unfinished_auth_user(student_id)
        raise
    except APIError as error:
        if student_id:
            _remove_unfinished_auth_user(student_id)
        if error.code == "23505":
            raise HTTPException(
                409,
                "College ID or roll number already exists",
            ) from error
        if error.code == "23503":
            raise HTTPException(404, "Selected section no longer exists") from error
        raise HTTPException(500, "Student database provisioning failed") from error
    except AuthApiError as error:
        if student_id:
            _remove_unfinished_auth_user(student_id)
        if "already" in str(error).lower() or "exists" in str(error).lower():
            raise HTTPException(
                409,
                "An account with this college ID already exists",
            ) from error
        raise HTTPException(
            502,
            "Authentication provider could not create the student account",
        ) from error
    except Exception as error:
        if student_id:
            _remove_unfinished_auth_user(student_id)
        raise HTTPException(500, "Student creation failed") from error


def create_faculty(data: CreateFacultyRequest):
    if len(data.password.get_secret_value()) < 12:
        raise HTTPException(
            422,
            "Temporary password must contain at least 12 characters",
        )

    dept_id = str(data.department_id)
    department = _maybe_single_data(
        admin_supabase.table("departments")
        .select("id, name")
        .eq("id", dept_id)
        .maybe_single()
    )
    if not department:
        raise HTTPException(404, "Department not found")

    college_id = (data.college_id or data.employee_id).strip()
    if not _LOGIN_ID_PATTERN.fullmatch(college_id):
        raise HTTPException(
            422,
            "Employee ID may only contain letters, numbers, dots, underscores, and hyphens",
        )
    email = f"{college_id.lower()}@users.edupass.invalid"
    faculty_id = None

    try:
        auth_user = admin_supabase.auth.admin.create_user({
            "email": email,
            "password": data.password.get_secret_value(),
            "email_confirm": True,
        })
        if not auth_user.user or not auth_user.user.id:
            raise HTTPException(
                502,
                "Authentication provider did not return the new faculty account",
            )
        faculty_id = str(auth_user.user.id)

        # If creating an HOD, demote any existing HOD in that department first.
        if data.role == "hod":
            admin_supabase.table("profiles").update({
                "role": "faculty",
                "updated_at": datetime.now(timezone.utc).isoformat(),
            }).eq("department_id", dept_id).eq("role", "hod").execute()

        admin_supabase.table("profiles").insert({
            "id": faculty_id,
            "college_id": college_id,
            "full_name": data.full_name,
            "role": data.role,
            "department_id": dept_id,
            "must_change_password": True,
            "is_active": True,
        }).execute()

        admin_supabase.table("faculty_profiles").insert({
            "profile_id": faculty_id,
            "employee_id": data.employee_id,
            "designation": data.designation,
        }).execute()

        return {
            "message": (
                "HOD created successfully"
                if data.role == "hod"
                else "Faculty member created successfully"
            ),
            "faculty_id": faculty_id,
        }
    except HTTPException:
        if faculty_id:
            _remove_unfinished_auth_user(faculty_id)
        raise
    except APIError as error:
        if faculty_id:
            _remove_unfinished_auth_user(faculty_id)
        if error.code == "23505":
            raise HTTPException(
                409,
                "College ID or employee ID already exists",
            ) from error
        if error.code == "23503":
            raise HTTPException(404, "Selected department no longer exists") from error
        raise HTTPException(500, "Faculty database provisioning failed") from error
    except AuthApiError as error:
        if faculty_id:
            _remove_unfinished_auth_user(faculty_id)
        if "already" in str(error).lower() or "exists" in str(error).lower():
            raise HTTPException(
                409,
                "An account with this college ID already exists",
            ) from error
        raise HTTPException(
            502,
            "Authentication provider could not create the faculty account",
        ) from error
    except Exception as error:
        if faculty_id:
            _remove_unfinished_auth_user(faculty_id)
        raise HTTPException(500, "Faculty creation failed") from error


def _filter_nullable(query, column: str, value):
    if value is None:
        return query.is_(column, "null")
    return query.eq(column, value)


def _maybe_single_data(query):
    response = query.execute()
    return response.data if response is not None else None


def _related_record(value):
    if isinstance(value, list):
        return value[0] if value else {}
    return value or {}


def update_student_without_rpc(student_id: str, data: UpdateStudentRequest):
    student = (
        admin_supabase.table("students")
        .select(
            "profile_id, roll_number, section_id, semester, "
            "profiles!inner(college_id, full_name, is_active, department_id)"
        )
        .eq("profile_id", student_id)
        .maybe_single()
    )
    student = _maybe_single_data(student)
    if not student:
        raise HTTPException(404, "Student not found")

    profile = _related_record(student.get("profiles"))
    section = (
        admin_supabase.table("sections")
        .select(
            "id, name, department_id, academic_year_id, "
            "departments!inner(name), academic_years(name)"
        )
        .eq("id", str(data.section_id))
        .maybe_single()
    )
    section = _maybe_single_data(section)
    if not section:
        raise HTTPException(404, "Section not found")

    duplicate_roll_number_query = (
        admin_supabase.table("students")
        .select("profile_id")
        .eq("roll_number", data.roll_number)
        .neq("profile_id", student_id)
        .maybe_single()
    )
    duplicate_roll_number = _maybe_single_data(duplicate_roll_number_query)
    if duplicate_roll_number:
        raise HTTPException(409, "Roll number already exists")

    cr_assignment_query = (
        admin_supabase.table("cr_assignments")
        .select("id, section_id, assigned_by, assigned_at")
        .eq("student_id", student_id)
        .maybe_single()
    )
    cr_assignment = _maybe_single_data(cr_assignment_query)

    cr_delete_attempted = False
    student_update_attempted = False
    profile_update_attempted = False
    should_revoke_cr = bool(
        cr_assignment
        and (
            (not data.is_active)
            or cr_assignment["section_id"] != str(data.section_id)
        )
    )

    def rollback() -> None:
        rollback_errors = []
        if profile_update_attempted:
            try:
                profile_rollback = (
                    admin_supabase.table("profiles")
                    .update({
                        "full_name": profile["full_name"],
                        "department_id": profile.get("department_id"),
                        "is_active": profile["is_active"],
                        "updated_at": datetime.now(timezone.utc).isoformat(),
                    })
                    .eq("id", student_id)
                    .eq("role", "student")
                    .eq("full_name", data.full_name)
                    .eq("is_active", data.is_active)
                )
                profile_rollback = _filter_nullable(
                    profile_rollback,
                    "department_id",
                    section["department_id"],
                )
                profile_rollback.execute()
            except Exception as error:
                rollback_errors.append(error)

        if student_update_attempted:
            try:
                student_rollback = (
                    admin_supabase.table("students")
                    .update({
                        "roll_number": student["roll_number"],
                        "section_id": student["section_id"],
                        "semester": student["semester"],
                    })
                    .eq("profile_id", student_id)
                    .eq("roll_number", data.roll_number)
                    .eq("section_id", str(data.section_id))
                )
                student_rollback = _filter_nullable(
                    student_rollback,
                    "semester",
                    data.semester,
                )
                student_rollback.execute()
            except Exception as error:
                rollback_errors.append(error)

        if cr_delete_attempted and cr_assignment:
            try:
                admin_supabase.table("cr_assignments").insert(
                    {
                        "id": cr_assignment["id"],
                        "student_id": student_id,
                        "section_id": cr_assignment["section_id"],
                        "assigned_by": cr_assignment["assigned_by"],
                        "assigned_at": cr_assignment["assigned_at"],
                    }
                ).execute()
            except Exception as error:
                rollback_errors.append(error)

        if rollback_errors:
            raise HTTPException(
                500,
                "Student update failed and rollback was incomplete; contact an administrator",
            ) from rollback_errors[0]

    try:
        student_query = (
            admin_supabase.table("students")
            .update({
                "roll_number": data.roll_number,
                "section_id": str(data.section_id),
                "semester": data.semester,
            })
            .eq("profile_id", student_id)
            .eq("roll_number", student["roll_number"])
            .eq("section_id", student["section_id"])
        )
        student_query = _filter_nullable(
            student_query,
            "semester",
            student["semester"],
        )
        student_result = student_query.select("profile_id").execute()
        if not student_result.data:
            raise HTTPException(409, "Student record changed; reload and retry")
        student_update_attempted = True

        profile_result = (
            admin_supabase.table("profiles")
            .update({
                "full_name": data.full_name,
                "department_id": section["department_id"],
                "is_active": data.is_active,
                "updated_at": datetime.now(timezone.utc).isoformat(),
            })
            .eq("id", student_id)
            .eq("role", "student")
            .eq("full_name", profile["full_name"])
            .eq("is_active", profile["is_active"])
        )
        profile_result = _filter_nullable(
            profile_result,
            "department_id",
            profile.get("department_id"),
        )
        profile_result = profile_result.select("id").execute()
        if not profile_result.data:
            raise HTTPException(409, "Student profile changed; reload and retry")
        profile_update_attempted = True

        if should_revoke_cr and cr_assignment:
            cr_del_result = (
                admin_supabase.table("cr_assignments")
                .delete()
                .eq("id", cr_assignment["id"])
                .select("id")
                .execute()
            )
            if cr_del_result.data:
                cr_delete_attempted = True
    except HTTPException:
        rollback()
        raise
    except APIError as error:
        rollback()
        if error.code == "23505":
            raise HTTPException(409, "Roll number already exists") from error
        if error.code == "23503":
            raise HTTPException(404, "Section no longer exists") from error
        if error.code == "P0001":
            raise HTTPException(
                409,
                error.message or "Student update conflicts with related records",
            ) from error
        raise HTTPException(500, "Student update failed") from error
    except Exception as error:
        rollback()
        raise HTTPException(500, "Student update failed") from error

    department = _related_record(section.get("departments"))
    academic_year = _related_record(section.get("academic_years"))
    return {
        "student_id": student_id,
        "college_id": profile["college_id"],
        "full_name": data.full_name,
        "is_active": data.is_active,
        "roll_number": data.roll_number,
        "section_id": section["id"],
        "section_name": section["name"],
        "department_id": section["department_id"],
        "department_name": department.get("name"),
        "academic_year_id": section["academic_year_id"],
        "academic_year_name": academic_year.get("name"),
        "semester": data.semester,
    }
