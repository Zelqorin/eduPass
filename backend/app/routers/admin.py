from datetime import datetime, timezone
from enum import Enum
from typing import Literal
from uuid import UUID

import base64
import binascii
import csv
import hashlib
import io
import json
import re
import xml.etree.ElementTree as ET
import zipfile

from fastapi import APIRouter, Depends, HTTPException, Query
from postgrest.exceptions import APIError
from pydantic import BaseModel, Field

from app.core.permissions import require_roles
from app.core.security import get_current_user
from app.core.supabase import admin_supabase
from app.schemas.faculty import (
    BulkFacultyImportRequest,
    CreateFacultyRequest,
    FacultyDepartmentChangeRequest,
    FacultyRoleChangeRequest,
    FacultyStatusUpdate,
    UpdateFacultyRequest,
)
from app.schemas.students import (
    BulkStudentImportRequest,
    CreateStudentRequest,
    StudentSectionChangeRequest,
    StudentStatusUpdate,
    UpdateStudentRequest,
)
from app.schemas.users import CreateUserRequest
from app.services.notification_service import send_push_notification
from app.services.user_service import create_faculty as provision_faculty
from app.services.user_service import create_student as provision_student
from app.services.user_service import create_user
from app.services.user_service import update_student_without_rpc

router = APIRouter(prefix="/admin", tags=["Admin"])


class NotificationAudienceType(str, Enum):
    ALL_STUDENTS = "all_students"
    FACULTY = "faculty"
    DEPARTMENT = "department"
    ACADEMIC_YEAR = "academic_year"
    SECTION = "section"
    INDIVIDUAL_USER = "individual_user"


class NotificationCreateRequest(BaseModel):
    title: str = Field(min_length=1, max_length=200)
    message: str = Field(min_length=1, max_length=1000)
    audience_type: NotificationAudienceType
    audience_value: str | None = None
    idempotency_key: str


class NotificationCreateResponse(BaseModel):
    id: str
    sent: int
    failed: int
    skipped: bool
    reason: str | None
    recipient_count: int
    device_count: int = 0


class NotificationListItem(BaseModel):
    id: str
    user_id: str
    user_name: str | None
    user_role: str | None
    title: str
    message: str
    is_read: bool
    created_at: str
    event_type: str | None = None
    request_id: str | None = None
    data: dict | None = None


def _related_record(value):
    if isinstance(value, list):
        return value[0] if value else {}
    return value or {}


def _nullable_filter(query, column: str, value):
    if value is None:
        return query.is_(column, "null")
    return query.eq(column, value)


def _faculty_response(
    profile,
    faculty_profile=None,
    assigned_sections: list[dict] | None = None,
):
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
        "assigned_sections": assigned_sections or [],
    }


def _load_faculty_sections_map(faculty_ids: list[str]) -> dict[str, list[dict]]:
    if not faculty_ids:
        return {}
    rows = (
        admin_supabase.table("faculty_section_assignments")
        .select(
            "id, faculty_id, section_id, "
            "sections!inner(id, name, academic_year_id, academic_years(name))"
        )
        .in_("faculty_id", faculty_ids)
        .execute()
        .data
        or []
    )
    result: dict[str, list[dict]] = {}
    for row in rows:
        fid = row.get("faculty_id")
        if not fid:
            continue
        section = _related_record(row.get("sections"))
        year = _related_record(section.get("academic_years"))
        result.setdefault(fid, []).append({
            "assignment_id": row["id"],
            "section_id": row["section_id"],
            "section_name": section.get("name") or "",
            "academic_year_id": section.get("academic_year_id") or "",
            "academic_year_name": year.get("name") or "",
        })
    return result


def _revoke_faculty_runtime_access(faculty_id: str) -> None:
    admin_supabase.table("faculty_section_assignments").delete().eq(
        "faculty_id", faculty_id
    ).execute()
    admin_supabase.table("device_tokens").delete().eq(
        "user_id", faculty_id
    ).execute()


def _get_faculty_response_or_404(faculty_id: str) -> dict:
    profile = _maybe_data(
        admin_supabase.table("profiles")
        .select(
            "id, college_id, full_name, role, department_id, is_active, "
            "faculty_profiles(employee_id, designation), departments(name)"
        )
        .eq("id", faculty_id)
        .in_("role", ["faculty", "hod"])
        .maybe_single()
        .execute()
    )
    if not profile:
        raise HTTPException(404, "Faculty record not found")
    sections_map = _load_faculty_sections_map([faculty_id])
    return _faculty_response(
        profile,
        assigned_sections=sections_map.get(faculty_id, []),
    )


@router.post("/users")
def provision_user(
    data: CreateUserRequest,
    admin: dict = Depends(require_roles("admin")),
):
    return create_user(data)


def _maybe_data(response):
    return response.data if response is not None else None


def _get_student_response_or_404(student_id: str) -> dict:
    student = _maybe_data(
        admin_supabase.table("students")
        .select(
            "profile_id, roll_number, section_id, semester, "
            "profiles!inner(id, college_id, full_name, is_active), "
            "sections!inner(id, name, department_id, academic_year_id, "
            "departments!inner(name), academic_years(name))"
        )
        .eq("profile_id", student_id)
        .maybe_single()
        .execute()
    )
    if not student:
        raise HTTPException(404, "Student not found")
    profile = _related_record(student.get("profiles"))
    section = _related_record(student.get("sections"))
    department = _related_record(section.get("departments"))
    academic_year = _related_record(section.get("academic_years"))
    return {
        "student_id": student["profile_id"],
        "college_id": profile.get("college_id"),
        "full_name": profile.get("full_name"),
        "is_active": profile.get("is_active"),
        "roll_number": student["roll_number"],
        "section_id": section.get("id") or student["section_id"],
        "section_name": section.get("name"),
        "department_id": section.get("department_id"),
        "department_name": department.get("name"),
        "academic_year_id": section.get("academic_year_id"),
        "academic_year_name": academic_year.get("name"),
        "semester": student["semester"],
    }


def _revoke_student_runtime_access(student_id: str) -> None:
    admin_supabase.table("cr_assignments").delete().eq(
        "student_id", student_id
    ).execute()
    admin_supabase.table("device_tokens").delete().eq(
        "user_id", student_id
    ).execute()


@router.get("/students")
def list_students(
    department_id: UUID | None = Query(default=None),
    academic_year_id: UUID | None = Query(default=None),
    section_id: UUID | None = Query(default=None),
    admin: dict = Depends(require_roles("admin")),
):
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


_MAX_BULK_BYTES = 5 * 1024 * 1024
_MAX_BULK_XML_BYTES = 10 * 1024 * 1024
_MAX_BULK_ROWS = 500
_REQUIRED_BULK_COLUMNS = (
    "roll_number",
    "full_name",
    "department_code",
    "academic_year",
    "section_name",
    "password",
)
_CELL_REF_COL_RE = re.compile(r"^([A-Za-z]+)")


def _col_letters_to_index(letters: str) -> int:
    index = 0
    for ch in letters.upper():
        index = index * 26 + (ord(ch) - ord("A") + 1)
    return max(index - 1, 0)


def _read_zip_xml_safely(zf: zipfile.ZipFile, member_name: str) -> ET.Element:
    info = zf.getinfo(member_name)
    if info.file_size > _MAX_BULK_XML_BYTES:
        raise HTTPException(400, "Excel file content is too large to process safely")
    raw = zf.read(member_name)
    if b"<!DOCTYPE" in raw.upper() or b"<!ENTITY" in raw.upper():
        raise HTTPException(400, "Unsafe XML declarations detected in Excel file")
    return ET.fromstring(raw)


def _parse_xlsx_rows(content: bytes) -> list[list[str]]:
    try:
        zf = zipfile.ZipFile(io.BytesIO(content))
    except zipfile.BadZipFile:
        raise HTTPException(400, "Invalid .xlsx Excel file")

    with zf:
        names = set(zf.namelist())
        ns = {"s": "http://schemas.openxmlformats.org/spreadsheetml/2006/main"}

        shared_strings: list[str] = []
        if "xl/sharedStrings.xml" in names:
            ss_root = _read_zip_xml_safely(zf, "xl/sharedStrings.xml")
            for si in ss_root.findall("s:si", ns):
                text_parts = [t.text or "" for t in si.findall(".//s:t", ns)]
                shared_strings.append("".join(text_parts))

        sheet_name = None
        if "xl/worksheets/sheet1.xml" in names:
            sheet_name = "xl/worksheets/sheet1.xml"
        else:
            candidates = sorted(
                n for n in names if n.startswith("xl/worksheets/sheet") and n.endswith(".xml")
            )
            if candidates:
                sheet_name = candidates[0]
        if not sheet_name:
            raise HTTPException(400, "Excel file contains no worksheets")

        sheet_root = _read_zip_xml_safely(zf, sheet_name)
        rows: list[list[str]] = []
        for row_el in sheet_root.findall(".//s:sheetData/s:row", ns):
            row_map: dict[int, str] = {}
            max_col = -1
            for cell in row_el.findall("s:c", ns):
                ref = cell.attrib.get("r", "")
                match = _CELL_REF_COL_RE.match(ref)
                col_idx = (
                    _col_letters_to_index(match.group(1))
                    if match
                    else max_col + 1
                )
                max_col = max(max_col, col_idx)
                cell_type = cell.attrib.get("t")
                value = ""
                if cell_type == "s":
                    v_el = cell.find("s:v", ns)
                    if v_el is not None and v_el.text is not None:
                        try:
                            value = shared_strings[int(v_el.text)]
                        except (ValueError, IndexError):
                            value = ""
                elif cell_type == "inlineStr":
                    value = "".join(t.text or "" for t in cell.findall(".//s:t", ns))
                else:
                    v_el = cell.find("s:v", ns)
                    if v_el is not None and v_el.text is not None:
                        raw_val = v_el.text.strip()
                        # Strip trailing ".0" from integer cells formatted as floats by Excel.
                        if raw_val.endswith(".0") and raw_val[:-2].isdigit():
                            raw_val = raw_val[:-2]
                        value = raw_val
                row_map[col_idx] = value.strip()

            if max_col < 0:
                continue
            row_values = [row_map.get(i, "") for i in range(max_col + 1)]
            if any(v != "" for v in row_values):
                rows.append(row_values)
        return rows


def _parse_csv_rows(content: bytes) -> list[list[str]]:
    try:
        text = content.decode("utf-8-sig")
    except UnicodeDecodeError:
        try:
            text = content.decode("latin-1")
        except UnicodeDecodeError:
            raise HTTPException(400, "Could not decode CSV file text")
    reader = csv.reader(io.StringIO(text))
    rows = []
    for raw_row in reader:
        cleaned = [cell.strip() for cell in raw_row]
        if any(cell != "" for cell in cleaned):
            rows.append(cleaned)
    return rows


@router.post("/students/bulk-import")
def bulk_import_students(
    data: BulkStudentImportRequest,
    admin: dict = Depends(require_roles("admin")),
):
    filename = data.filename.strip().lower()
    if filename.endswith(".xls"):
        raise HTTPException(
            400,
            "Legacy .xls format is not supported. Please save the sheet as .xlsx or .csv and retry.",
        )
    if not (filename.endswith(".csv") or filename.endswith(".xlsx")):
        raise HTTPException(
            400,
            "Unsupported file type. Upload a .csv or .xlsx file.",
        )

    try:
        raw_bytes = base64.b64decode(data.content_base64, validate=True)
    except (binascii.Error, ValueError):
        raise HTTPException(400, "Invalid base64 file content")

    if len(raw_bytes) == 0:
        raise HTTPException(400, "Uploaded file is empty")
    if len(raw_bytes) > _MAX_BULK_BYTES:
        raise HTTPException(400, "File exceeds the 5 MB upload limit")

    raw_rows = (
        _parse_xlsx_rows(raw_bytes)
        if filename.endswith(".xlsx")
        else _parse_csv_rows(raw_bytes)
    )
    if len(raw_rows) < 2:
        raise HTTPException(
            400,
            "The uploaded file must include a header row and at least one student row.",
        )

    headers = [h.strip().lower().replace(" ", "_") for h in raw_rows[0]]
    missing_columns = [col for col in _REQUIRED_BULK_COLUMNS if col not in headers]
    if missing_columns:
        raise HTTPException(
            400,
            f"Missing required columns: {', '.join(missing_columns)}",
        )

    data_rows = raw_rows[1:]
    if len(data_rows) > _MAX_BULK_ROWS:
        raise HTTPException(
            400,
            f"Maximum {_MAX_BULK_ROWS} student rows allowed per upload.",
        )

    # Build lookup map: (dept_code_lower, academic_year_lower, section_name_lower) -> section_id
    sections = (
        admin_supabase.table("sections")
        .select("id, name, departments!inner(code), academic_years!inner(name)")
        .execute()
        .data
        or []
    )
    section_lookup: dict[tuple[str, str, str], str] = {}
    for sec in sections:
        dept = _related_record(sec.get("departments"))
        year = _related_record(sec.get("academic_years"))
        dept_code = (dept.get("code") or "").strip().lower()
        year_name = (year.get("name") or "").strip().lower()
        sec_name = (sec.get("name") or "").strip().lower()
        if dept_code and year_name and sec_name:
            section_lookup[(dept_code, year_name, sec_name)] = sec["id"]

    results = []
    created_count = 0
    failed_count = 0

    for offset, row in enumerate(data_rows, start=2):
        row_dict = {
            headers[idx]: (row[idx].strip() if idx < len(row) else "")
            for idx in range(len(headers))
        }
        roll_number = row_dict.get("roll_number", "")
        full_name = row_dict.get("full_name", "")
        dept_code = row_dict.get("department_code", "")
        academic_year = row_dict.get("academic_year", "")
        section_name = row_dict.get("section_name", "")
        semester_raw = row_dict.get("semester", "")
        password = row_dict.get("password", "")

        try:
            if not roll_number or not full_name or not dept_code or not academic_year or not section_name or not password:
                raise HTTPException(400, "Missing one or more required fields")

            section_id = section_lookup.get(
                (dept_code.lower(), academic_year.lower(), section_name.lower())
            )
            if not section_id:
                raise HTTPException(
                    404,
                    f"Section '{section_name}' not found for {dept_code} / {academic_year}",
                )

            semester_val: int | None = None
            if semester_raw != "":
                try:
                    semester_val = int(semester_raw)
                except ValueError:
                    raise HTTPException(400, "Semester must be an integer from 1 to 8")
                if not 1 <= semester_val <= 8:
                    raise HTTPException(400, "Semester must be between 1 and 8")

            student_req = CreateStudentRequest(
                roll_number=roll_number,
                full_name=full_name,
                password=password,
                section_id=section_id,
                semester=semester_val,
            )
            provision_student(student_req)
            created_count += 1
            results.append({
                "row_number": offset,
                "roll_number": roll_number,
                "full_name": full_name,
                "status": "created",
                "message": "Created successfully",
            })
        except HTTPException as exc:
            failed_count += 1
            results.append({
                "row_number": offset,
                "roll_number": roll_number,
                "full_name": full_name,
                "status": "error",
                "message": str(exc.detail),
            })
        except Exception:
            failed_count += 1
            results.append({
                "row_number": offset,
                "roll_number": roll_number,
                "full_name": full_name,
                "status": "error",
                "message": "Invalid student row data",
            })

    return {
        "total": len(data_rows),
        "created": created_count,
        "failed": failed_count,
        "results": results,
    }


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
    if not data.is_active:
        _revoke_student_runtime_access(str(student_id))
    return result.data


@router.patch("/students/{student_id}/section")
def change_student_section(
    student_id: UUID,
    data: StudentSectionChangeRequest,
    admin: dict = Depends(require_roles("admin")),
):
    current = _get_student_response_or_404(str(student_id))
    target_section = _maybe_data(
        admin_supabase.table("sections")
        .select("id, department_id")
        .eq("id", str(data.section_id))
        .maybe_single()
        .execute()
    )
    if not target_section:
        raise HTTPException(404, "Section not found")

    section_changed = current["section_id"] != str(data.section_id)
    new_semester = data.semester if data.semester is not None else current["semester"]

    update_payload = UpdateStudentRequest(
        full_name=current["full_name"],
        roll_number=current["roll_number"],
        section_id=data.section_id,
        semester=new_semester,
        is_active=current["is_active"],
    )
    try:
        result = admin_supabase.rpc(
            "update_student_details",
            {
                "p_student_id": str(student_id),
                "p_full_name": update_payload.full_name,
                "p_roll_number": update_payload.roll_number,
                "p_section_id": str(update_payload.section_id),
                "p_semester": update_payload.semester,
                "p_is_active": update_payload.is_active,
            },
        ).execute()
        updated = result.data
    except APIError as error:
        if error.code == "PGRST202":
            updated = update_student_without_rpc(str(student_id), update_payload)
        elif error.code == "23503":
            raise HTTPException(404, "Section not found")
        elif error.code == "P0002":
            raise HTTPException(404, "Student not found")
        elif error.code == "P0001":
            raise HTTPException(
                409,
                error.message or "Section change conflicts with related records",
            )
        else:
            raise

    # Defense-in-depth if DB migration 013 hasn't been applied yet.
    if section_changed:
        admin_supabase.table("cr_assignments").delete().eq(
            "student_id", str(student_id)
        ).execute()
    return updated


@router.patch("/students/{student_id}/status")
def update_student_status(
    student_id: UUID,
    data: StudentStatusUpdate,
    admin: dict = Depends(require_roles("admin")),
):
    student = _maybe_data(
        admin_supabase.table("students")
        .select("profile_id")
        .eq("profile_id", str(student_id))
        .maybe_single()
        .execute()
    )
    if not student:
        raise HTTPException(404, "Student not found")

    result = (
        admin_supabase.table("profiles")
        .update({
            "is_active": data.is_active,
            "updated_at": datetime.now(timezone.utc).isoformat(),
        })
        .eq("id", str(student_id))
        .eq("role", "student")
        .select("id")
        .execute()
    )
    if not result.data:
        raise HTTPException(404, "Student not found")

    if not data.is_active:
        _revoke_student_runtime_access(str(student_id))

    return _get_student_response_or_404(str(student_id))


@router.delete("/students/{student_id}")
def delete_student(
    student_id: UUID,
    admin: dict = Depends(require_roles("admin")),
):
    student = _maybe_data(
        admin_supabase.table("students")
        .select("profile_id")
        .eq("profile_id", str(student_id))
        .maybe_single()
        .execute()
    )
    if not student:
        raise HTTPException(404, "Student not found")

    result = (
        admin_supabase.table("profiles")
        .update({
            "is_active": False,
            "updated_at": datetime.now(timezone.utc).isoformat(),
        })
        .eq("id", str(student_id))
        .eq("role", "student")
        .select("id")
        .execute()
    )
    if not result.data:
        raise HTTPException(404, "Student not found")

    _revoke_student_runtime_access(str(student_id))
    return {"message": "Student deactivated successfully"}


@router.post("/faculty", status_code=201)
def create_faculty_member(
    data: CreateFacultyRequest,
    admin: dict = Depends(require_roles("admin")),
):
    return provision_faculty(data)


_REQUIRED_FACULTY_BULK_COLUMNS = (
    "employee_id",
    "full_name",
    "department_code",
    "password",
)


@router.post("/faculty/bulk-import")
def bulk_import_faculty(
    data: BulkFacultyImportRequest,
    admin: dict = Depends(require_roles("admin")),
):
    filename = data.filename.strip().lower()
    if filename.endswith(".xls"):
        raise HTTPException(
            400,
            "Legacy .xls format is not supported. Please save the sheet as .xlsx or .csv and retry.",
        )
    if not (filename.endswith(".csv") or filename.endswith(".xlsx")):
        raise HTTPException(
            400,
            "Unsupported file type. Upload a .csv or .xlsx file.",
        )

    try:
        raw_bytes = base64.b64decode(data.content_base64, validate=True)
    except (binascii.Error, ValueError):
        raise HTTPException(400, "Invalid base64 file content")

    if len(raw_bytes) == 0:
        raise HTTPException(400, "Uploaded file is empty")
    if len(raw_bytes) > _MAX_BULK_BYTES:
        raise HTTPException(400, "File exceeds the 5 MB upload limit")

    raw_rows = (
        _parse_xlsx_rows(raw_bytes)
        if filename.endswith(".xlsx")
        else _parse_csv_rows(raw_bytes)
    )
    if len(raw_rows) < 2:
        raise HTTPException(
            400,
            "The uploaded file must include a header row and at least one faculty row.",
        )

    headers = [h.strip().lower().replace(" ", "_") for h in raw_rows[0]]
    missing_columns = [col for col in _REQUIRED_FACULTY_BULK_COLUMNS if col not in headers]
    if missing_columns:
        raise HTTPException(
            400,
            f"Missing required columns: {', '.join(missing_columns)}",
        )

    data_rows = raw_rows[1:]
    if len(data_rows) > _MAX_BULK_ROWS:
        raise HTTPException(
            400,
            f"Maximum {_MAX_BULK_ROWS} faculty rows allowed per upload.",
        )

    departments = (
        admin_supabase.table("departments")
        .select("id, code")
        .execute()
        .data
        or []
    )
    dept_by_code = {
        (dept.get("code") or "").strip().lower(): dept["id"]
        for dept in departments
        if dept.get("code") and dept.get("id")
    }

    results = []
    created_count = 0
    failed_count = 0

    for offset, row in enumerate(data_rows, start=2):
        row_dict = {
            headers[idx]: (row[idx].strip() if idx < len(row) else "")
            for idx in range(len(headers))
        }
        employee_id = row_dict.get("employee_id", "")
        full_name = row_dict.get("full_name", "")
        dept_code = row_dict.get("department_code", "")
        role_raw = (row_dict.get("role", "") or "faculty").strip().lower()
        designation = row_dict.get("designation", "") or None
        password = row_dict.get("password", "")

        try:
            if not employee_id or not full_name or not dept_code or not password:
                raise HTTPException(400, "Missing one or more required fields")
            if role_raw not in ("faculty", "hod"):
                raise HTTPException(400, "Role must be 'faculty' or 'hod'")

            department_id = dept_by_code.get(dept_code.lower())
            if not department_id:
                raise HTTPException(404, f"Department '{dept_code}' not found")

            faculty_req = CreateFacultyRequest(
                employee_id=employee_id,
                full_name=full_name,
                password=password,
                role=role_raw,
                department_id=department_id,
                designation=designation,
            )
            provision_faculty(faculty_req)
            created_count += 1
            results.append({
                "row_number": offset,
                "employee_id": employee_id,
                "full_name": full_name,
                "status": "created",
                "message": f"Created as {role_raw.upper()}",
            })
        except HTTPException as exc:
            failed_count += 1
            results.append({
                "row_number": offset,
                "employee_id": employee_id,
                "full_name": full_name,
                "status": "error",
                "message": str(exc.detail),
            })
        except Exception:
            failed_count += 1
            results.append({
                "row_number": offset,
                "employee_id": employee_id,
                "full_name": full_name,
                "status": "error",
                "message": "Invalid faculty row data",
            })

    return {
        "total": len(data_rows),
        "created": created_count,
        "failed": failed_count,
        "results": results,
    }


@router.get("/faculty")
def list_faculty(
    department_id: UUID | None = Query(default=None),
    role: Literal["faculty", "hod"] | None = Query(default=None),
    admin: dict = Depends(require_roles("admin")),
):
    query = (
        admin_supabase.table("profiles")
        .select(
            "id, college_id, full_name, role, department_id, is_active, "
            "faculty_profiles(employee_id, designation), departments(name)"
        )
    )
    if department_id is not None:
        query = query.eq("department_id", str(department_id))
    if role is not None:
        query = query.eq("role", role)
    else:
        query = query.in_("role", ["faculty", "hod"])

    profiles = query.order("full_name").execute().data or []
    sections_map = _load_faculty_sections_map([p["id"] for p in profiles])
    return [
        _faculty_response(profile, assigned_sections=sections_map.get(profile["id"], []))
        for profile in profiles
    ]


@router.put("/faculty/{faculty_id}")
def update_faculty(
    faculty_id: UUID,
    data: UpdateFacultyRequest,
    admin: dict = Depends(require_roles("admin")),
):
    current = _maybe_data(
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
    if not current:
        raise HTTPException(404, "Faculty record not found")

    current_faculty = _related_record(current.get("faculty_profiles"))
    full_name = data.full_name.strip()
    employee_id = (
        data.employee_id.strip()
        if data.employee_id is not None
        else current_faculty.get("employee_id")
    )
    if "designation" in data.model_fields_set:
        designation = data.designation
    else:
        designation = current_faculty.get("designation")

    target_department_id = (
        str(data.department_id)
        if data.department_id is not None
        else current.get("department_id")
    )
    department_changed = target_department_id != current.get("department_id")

    if data.department_id is not None and department_changed:
        dept = _maybe_data(
            admin_supabase.table("departments")
            .select("id")
            .eq("id", target_department_id)
            .maybe_single()
            .execute()
        )
        if not dept:
            raise HTTPException(404, "Target department not found")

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
    new_role = (
        "faculty"
        if (department_changed and current["role"] == "hod")
        else current["role"]
    )

    def rollback_faculty_update():
        try:
            if faculty_inserted:
                rollback = (
                    admin_supabase.table("faculty_profiles")
                    .delete()
                    .eq("profile_id", str(faculty_id))
                    .eq("employee_id", employee_id)
                )
                rollback = _nullable_filter(rollback, "designation", designation)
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
                rollback = _nullable_filter(rollback, "designation", designation)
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
                "role": new_role,
                "department_id": target_department_id,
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

    if not data.is_active:
        _revoke_faculty_runtime_access(str(faculty_id))
    elif department_changed:
        admin_supabase.table("faculty_section_assignments").delete().eq(
            "faculty_id", str(faculty_id)
        ).execute()

    return _get_faculty_response_or_404(str(faculty_id))


@router.patch("/faculty/{faculty_id}/department")
def change_faculty_department(
    faculty_id: UUID,
    data: FacultyDepartmentChangeRequest,
    admin: dict = Depends(require_roles("admin")),
):
    current = _maybe_data(
        admin_supabase.table("profiles")
        .select("id, role, department_id")
        .eq("id", str(faculty_id))
        .in_("role", ["faculty", "hod"])
        .maybe_single()
        .execute()
    )
    if not current:
        raise HTTPException(404, "Faculty record not found")

    target_dept_id = str(data.department_id)
    target_dept = _maybe_data(
        admin_supabase.table("departments")
        .select("id")
        .eq("id", target_dept_id)
        .maybe_single()
        .execute()
    )
    if not target_dept:
        raise HTTPException(404, "Department not found")

    if current.get("department_id") != target_dept_id:
        new_role = "faculty" if current["role"] == "hod" else current["role"]
        admin_supabase.table("profiles").update({
            "department_id": target_dept_id,
            "role": new_role,
            "updated_at": datetime.now(timezone.utc).isoformat(),
        }).eq("id", str(faculty_id)).execute()
        # Old section assignments belong to the previous department.
        admin_supabase.table("faculty_section_assignments").delete().eq(
            "faculty_id", str(faculty_id)
        ).execute()

    return _get_faculty_response_or_404(str(faculty_id))


@router.patch("/faculty/{faculty_id}/role")
def change_faculty_role(
    faculty_id: UUID,
    data: FacultyRoleChangeRequest,
    admin: dict = Depends(require_roles("admin")),
):
    current = _maybe_data(
        admin_supabase.table("profiles")
        .select("id, role, department_id, is_active")
        .eq("id", str(faculty_id))
        .in_("role", ["faculty", "hod"])
        .maybe_single()
        .execute()
    )
    if not current:
        raise HTTPException(404, "Faculty record not found")

    now_iso = datetime.now(timezone.utc).isoformat()
    if data.role == "hod":
        if not current.get("is_active", False):
            raise HTTPException(400, "Inactive users cannot be assigned as HOD")
        dept_id = current.get("department_id")
        if not dept_id:
            raise HTTPException(400, "Assign a department before promoting to HOD")
        # Demote any other HOD currently assigned to this department.
        admin_supabase.table("profiles").update({
            "role": "faculty",
            "updated_at": now_iso,
        }).eq("department_id", dept_id).eq("role", "hod").neq(
            "id", str(faculty_id)
        ).execute()

    admin_supabase.table("profiles").update({
        "role": data.role,
        "updated_at": now_iso,
    }).eq("id", str(faculty_id)).execute()

    return _get_faculty_response_or_404(str(faculty_id))


@router.patch("/faculty/{faculty_id}/status")
def update_faculty_status(
    faculty_id: UUID,
    data: FacultyStatusUpdate,
    admin: dict = Depends(require_roles("admin")),
):
    result = (
        admin_supabase.table("profiles")
        .update({
            "is_active": data.is_active,
            "updated_at": datetime.now(timezone.utc).isoformat(),
        })
        .eq("id", str(faculty_id))
        .in_("role", ["faculty", "hod"])
        .select("id")
        .execute()
    )
    if not result.data:
        raise HTTPException(404, "Faculty record not found")

    if not data.is_active:
        _revoke_faculty_runtime_access(str(faculty_id))

    return _get_faculty_response_or_404(str(faculty_id))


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

    _revoke_faculty_runtime_access(str(faculty_id))
    return {"message": "Staff account deactivated successfully"}


def _resolve_audience_targets(
    audience_type: NotificationAudienceType,
    audience_value: str | None,
) -> list[dict]:
    """Resolve audience criteria to a list of target user profiles.

    Only dimensions backed by the existing Supabase schema are supported:
    - all_students: profiles with role='student' and is_active=true
    - faculty: profiles with role in ('faculty','hod') and is_active=true
    - department: profiles with department_id = audience_value and is_active=true
    - academic_year: profiles joined through students→sections→academic_years
    - section: profiles joined through students→sections where sections.id = audience_value
    - individual_user: profiles with id = audience_value and is_active=true

    Duplicate profiles are removed so each user receives at most one
    notification per request. Empty or invalid targeting never becomes an
    institution-wide broadcast; it returns zero recipients.
    """
    if audience_type == NotificationAudienceType.ALL_STUDENTS:
        response = (
            admin_supabase.table("profiles")
            .select("id, college_id, full_name, role, department_id")
            .eq("role", "student")
            .eq("is_active", True)
            .execute()
        )
        return _dedupe_profiles(response.data or [])

    if audience_type == NotificationAudienceType.FACULTY:
        response = (
            admin_supabase.table("profiles")
            .select("id, college_id, full_name, role, department_id")
            .in_("role", ["faculty", "hod"])
            .eq("is_active", True)
            .execute()
        )
        return _dedupe_profiles(response.data or [])

    if audience_type == NotificationAudienceType.DEPARTMENT:
        if not audience_value:
            raise HTTPException(
                400, "department audience requires audience_value (department_id)"
            )
        # Validate the department exists before targeting
        dept = (
            admin_supabase.table("departments")
            .select("id")
            .eq("id", audience_value)
            .maybe_single()
            .execute()
        )
        if not dept.data:
            raise HTTPException(404, f"Department {audience_value} not found")
        response = (
            admin_supabase.table("profiles")
            .select("id, college_id, full_name, role, department_id")
            .eq("department_id", audience_value)
            .eq("is_active", True)
            .execute()
        )
        return _dedupe_profiles(response.data or [])

    if audience_type == NotificationAudienceType.SECTION:
        if not audience_value:
            raise HTTPException(
                400, "section audience requires audience_value (section_id)"
            )
        section = (
            admin_supabase.table("sections")
            .select("id")
            .eq("id", audience_value)
            .maybe_single()
            .execute()
        )
        if not section.data:
            raise HTTPException(404, f"Section {audience_value} not found")
        students = (
            admin_supabase.table("students")
            .select("profile_id")
            .eq("section_id", audience_value)
            .execute()
        ).data or []
        if not students:
            return []
        profile_ids = [s["profile_id"] for s in students]
        response = (
            admin_supabase.table("profiles")
            .select("id, college_id, full_name, role, department_id")
            .in_("id", profile_ids)
            .eq("is_active", True)
            .execute()
        )
        return _dedupe_profiles(response.data or [])

    if audience_type == NotificationAudienceType.ACADEMIC_YEAR:
        if not audience_value:
            raise HTTPException(
                400, "academic_year audience requires audience_value (academic_year_id)"
            )
        year = (
            admin_supabase.table("academic_years")
            .select("id")
            .eq("id", audience_value)
            .maybe_single()
            .execute()
        )
        if not year.data:
            raise HTTPException(404, f"Academic year {audience_value} not found")
        sections = (
            admin_supabase.table("sections")
            .select("id")
            .eq("academic_year_id", audience_value)
            .execute()
        ).data or []
        if not sections:
            return []
        section_ids = [s["id"] for s in sections]
        students = (
            admin_supabase.table("students")
            .select("profile_id")
            .in_("section_id", section_ids)
            .execute()
        ).data or []
        if not students:
            return []
        profile_ids = [s["profile_id"] for s in students]
        response = (
            admin_supabase.table("profiles")
            .select("id, college_id, full_name, role, department_id")
            .in_("id", profile_ids)
            .eq("is_active", True)
            .execute()
        )
        return _dedupe_profiles(response.data or [])

    if audience_type == NotificationAudienceType.INDIVIDUAL_USER:
        if not audience_value:
            raise HTTPException(
                400, "individual_user audience requires audience_value (user_id)"
            )
        profile = (
            admin_supabase.table("profiles")
            .select("id, college_id, full_name, role, department_id, is_active")
            .eq("id", audience_value)
            .maybe_single()
            .execute()
        )
        if not profile.data:
            raise HTTPException(
                404, f"Individual user {audience_value} not found"
            )
        target_profile = profile.data
        if not target_profile.get("is_active"):
            raise HTTPException(
                404, f"Individual user {audience_value} is not active"
            )
        # Any active user is eligible as a notification recipient
        return [target_profile]

    raise HTTPException(400, f"Unsupported audience type: {audience_type}")


def _dedupe_profiles(profiles: list[dict]) -> list[dict]:
    """Remove duplicate profiles by user id, keeping the first occurrence."""
    seen: set[str] = set()
    unique: list[dict] = []
    for p in profiles:
        pid = p.get("id")
        if pid and pid not in seen:
            seen.add(pid)
            unique.append(p)
    return unique


def _get_existing_notification_user_ids(
    title: str, message: str, target_user_ids: list[str]
) -> set[str]:
    """Query existing notification records to find users who already have
    notification records for this title+message combination.

    Used during safe retry from a "failed" idempotency state to avoid
    duplicate FCM sends to recipients who already have a notification
    record. Their delivery outcome is uncertain (record exists but FCM
    result unknown), so they are skipped rather than re-sent.
    """
    if not target_user_ids:
        return set()
    existing = (
        admin_supabase.table("notifications")
        .select("user_id")
        .eq("title", title)
        .eq("message", message)
        .in_("user_id", target_user_ids)
        .execute()
    ).data or []
    return {row["user_id"] for row in existing if row.get("user_id")}


@router.post("/notifications", response_model=NotificationCreateResponse)
def create_notification(
    data: NotificationCreateRequest,
    admin: dict = Depends(require_roles("admin")),
):
    """Create and send a notification broadcast to a targeted audience.

    Resolves the audience criteria to target user profiles, stores one
    notification record per target user in Supabase, and triggers push
    delivery via the existing Firebase Cloud Messaging service.

    Delivery statistics reflect actual FCM delivery outcomes, not merely
    database persistence. A notification is only counted as "sent" when
    Firebase confirms delivery to at least one device.

    Idempotency:
    - Provide an idempotency_key header to make requests idempotent.
    - Same key + same payload returns the cached result.
    - Same key + different payload returns HTTP 409.
    - Without a key, each request is processed independently.

    Idempotency state transitions:
    - claimed:  key row inserted, processing not yet started
    - in_progress:  notification records and FCM delivery in progress
    - completed:  all delivery finished, results persisted
    - failed:     processing encountered an error before completion
    - uncertain:  delivery may have completed but result persistence failed;
                  exact outcome is unknown, do not claim exactly-once delivery

    Concurrent requests: only the request that successfully inserts the
    idempotency key row proceeds to FCM delivery. All others receive
    409 (different payload), 423 (uncertain / in-progress), or the cached
    result (completed).

    Safe retry from "failed":
    - Recipients who already have notification records are skipped to avoid
      duplicate FCM sends.
    - Recipients without records are processed normally.
    - Exactly-once delivery is NOT claimed for uncertain recipients.

    recipient_count = number of unique user profiles targeted
    device_count    = number of FCM registration tokens across all targets
    """
    # Compute a deterministic hash of the request payload for idempotency
    request_hash = hashlib.sha256(
        json.dumps(
            {
                "title": data.title,
                "message": data.message,
                "audience_type": data.audience_type,
                "audience_value": data.audience_value,
            },
            sort_keys=True,
        ).encode()
    ).hexdigest()

    key_claimed = False
    existing_row = None
    is_retry_from_failed = False

    if data.idempotency_key:
        # Atomic idempotency: try to CLAIM the key first by inserting it.
        # The UNIQUE constraint on (admin_user_id, idempotency_key) ensures
        # only one request can claim a given key. All other concurrent
        # requests will receive a unique-violation exception and fall
        # through to the existing-key lookup below.
        try:
            key_insert_result = (
                admin_supabase.table("notification_idempotency_keys")
                .insert({
                    "idempotency_key": data.idempotency_key,
                    "admin_user_id": admin["id"],
                    "request_hash": request_hash,
                    "status": "in_progress",
                    "sent_count": 0,
                    "failed_count": 0,
                    "skipped_count": 0,
                    "recipient_count": 0,
                    "device_count": 0,
                })
                .execute()
            )
            key_claimed = bool(key_insert_result.data)
        except Exception as error:
            # Unique violation (PostgreSQL code 23505): another request
            # already claimed this idempotency key. We catch Exception
            # (not just APIError) so that both real Supabase errors and
            # test mocks with a ``code`` attribute are handled.
            if getattr(error, "code", None) == "23505":
                key_claimed = False
            else:
                raise

        if not key_claimed:
            # Another request claimed this key first. Look it up.
            existing = (
                admin_supabase.table("notification_idempotency_keys")
                .select("*")
                .eq("admin_user_id", admin["id"])
                .eq("idempotency_key", data.idempotency_key)
                .maybe_single()
                .execute()
            )
            if not existing.data:
                # Should not happen: insert failed but no row found.
                raise HTTPException(
                    500, "Idempotency key claim failed unexpectedly"
                )
            existing_row = existing.data

            # Same key, different payload -> conflict
            if existing_row["request_hash"] != request_hash:
                raise HTTPException(
                    409,
                    "Idempotency key already used with a different request payload",
                )

            # Same key, same payload -> inspect processing status
            status = existing_row.get("status", "completed")

            if status == "completed":
                # Return cached actual results (not zeros).
                return NotificationCreateResponse(
                    id=existing_row.get("notification_id") or "",
                    sent=existing_row.get("sent_count", 0),
                    failed=existing_row.get("failed_count", 0),
                    skipped=existing_row.get("skipped_count", 0) > 0,
                    reason=existing_row.get("skipped_reason"),
                    recipient_count=existing_row.get("recipient_count", 0),
                    device_count=existing_row.get("device_count", 0),
                )

            if status in ("in_progress", "uncertain"):
                # Uncertain or incomplete outcome: do not claim exactly-once
                # delivery, do not start a second FCM delivery, do not
                # silently treat as completed.
                raise HTTPException(
                    423,
                    "Notification with this idempotency key has an uncertain "
                    "delivery status. Please check notification history or "
                    "retry later.",
                )

            if status == "failed":
                # Safe retry: preserve partial results, skip recipients who
                # already have notification records to avoid duplicate FCM
                # sends. Exactly-once delivery is not claimed for uncertain
                # recipients.
                is_retry_from_failed = True
                try:
                    admin_supabase.table("notification_idempotency_keys").update({
                        "status": "in_progress",
                        "request_hash": request_hash,
                    }).eq("idempotency_key", data.idempotency_key).eq(
                        "admin_user_id", admin["id"]
                    ).execute()
                    key_claimed = True
                except APIError:
                    # Another request beat us to the retry.
                    raise HTTPException(
                        423,
                        "Notification with this idempotency key has an uncertain "
                        "delivery status. Please check notification history or "
                        "retry later.",
                    )

    targets = _resolve_audience_targets(data.audience_type, data.audience_value)

    # On retry from "failed", skip recipients who already have notification
    # records to avoid duplicate FCM pushes. Their outcome is uncertain.
    if is_retry_from_failed and targets:
        existing_user_ids = _get_existing_notification_user_ids(
            data.title, data.message, [t["id"] for t in targets]
        )
        if existing_user_ids:
            targets = [
                t for t in targets if t["id"] not in existing_user_ids
            ]

    if not targets:
        # Persist the no-recipients outcome for idempotent retries.
        if data.idempotency_key and key_claimed:
            try:
                admin_supabase.table("notification_idempotency_keys").update({
                    "status": "completed",
                    "sent_count": 0,
                    "failed_count": 0,
                    "skipped_count": 1,
                    "skipped_reason": "no_recipients",
                    "recipient_count": 0,
                    "device_count": 0,
                }).eq("idempotency_key", data.idempotency_key).eq(
                    "admin_user_id", admin["id"]
                ).execute()
            except Exception:
                # Best-effort persistence; do not mask the response.
                pass
        return NotificationCreateResponse(
            id="",
            sent=0,
            failed=0,
            skipped=True,
            reason="no_recipients",
            recipient_count=0,
            device_count=0,
        )

    total_sent = 0
    total_failed = 0
    total_skipped = False
    total_reason: str | None = None
    total_device_count = 0
    first_notification_id: str | None = None

    for target in targets:
        user_id = target["id"]

        insert_result = (
            admin_supabase.table("notifications")
            .insert({
                "user_id": user_id,
                "title": data.title,
                "message": data.message,
                "is_read": False,
            })
            .select("id")
            .execute()
        )
        if not insert_result.data:
            total_failed += 1
            total_skipped = True
            total_reason = "database_insert_failed"
            continue

        notification_id = insert_result.data[0]["id"]
        if first_notification_id is None:
            first_notification_id = notification_id

        # Count this user's FCM tokens for device_count reporting
        device_tokens = (
            admin_supabase.table("device_tokens")
            .select("fcm_token")
            .eq("user_id", user_id)
            .execute()
        ).data or []
        total_device_count += len(device_tokens)

        delivery = send_push_notification(user_id, data.title, data.message)

        total_sent += delivery.get("sent", 0)
        total_failed += delivery.get("failed", 0)

        if delivery.get("skipped"):
            total_skipped = True
            total_reason = delivery.get("reason")

    # Persist actual delivery results to the idempotency key row so that
    # duplicate requests with the same key receive real counts, not zeros.
    if data.idempotency_key and key_claimed:
        try:
            admin_supabase.table("notification_idempotency_keys").update({
                "status": "completed",
                "notification_id": first_notification_id,
                "sent_count": total_sent,
                "failed_count": total_failed,
                "skipped_count": 1 if total_skipped else 0,
                "skipped_reason": total_reason,
                "recipient_count": len(targets),
                "device_count": total_device_count,
            }).eq("idempotency_key", data.idempotency_key).eq(
                "admin_user_id", admin["id"]
            ).execute()
        except Exception:
            try:
                admin_supabase.table("notification_idempotency_keys").update({
                    "status": "uncertain",
                    "notification_id": first_notification_id,
                    "sent_count": total_sent,
                    "failed_count": total_failed,
                    "skipped_count": 1 if total_skipped else 0,
                    "skipped_reason": total_reason,
                    "recipient_count": len(targets),
                    "device_count": total_device_count,
                }).eq("idempotency_key", data.idempotency_key).eq(
                    "admin_user_id", admin["id"]
                ).execute()
            except Exception:
                pass
            raise HTTPException(
                500,
                "Notification delivery completed but result persistence "
                "failed. Please check notification history before retrying.",
            )

    return NotificationCreateResponse(
        id=first_notification_id or "",
        sent=total_sent,
        failed=total_failed,
        skipped=total_skipped,
        reason=total_reason,
        recipient_count=len(targets),
        device_count=total_device_count,
    )


@router.get("/notifications", response_model=list[NotificationListItem])
def list_notifications(
    page: int = Query(default=1, ge=1),
    page_size: int = Query(default=20, ge=1, le=100),
    search: str | None = Query(default=None),
    admin: dict = Depends(require_roles("admin", "principal", "hod")),
):
    """List notification records for admin review.

    Returns individual notification records (one per recipient) stored in
    Supabase. Delivery statistics (sent/failed) are captured at creation
    time and returned in the create response; they are not persistently
    stored per notification in the current schema.

    Data isolation:
    - admin: sees all notification records institution-wide.
    - principal: sees all notification records institution-wide.
    - hod: sees only notification records for users in their own
      department. A hod without an assigned department sees no records.
    """
    admin_user_id = admin["id"]
    admin_role = admin["role"]
    admin_dept_id = admin.get("department_id")

    query = (
        admin_supabase.table("notifications")
        .select(
            "id, user_id, title, message, is_read, created_at, "
            "event_type, request_id, data, "
            "profiles!inner(full_name, role, department_id)"
        )
        .order("created_at", desc=True)
    )

    # Data isolation: non-admin users see notifications only for users
    # in their own department. Principals see all records
    # (institution-wide). HODs see only their department's records.
    if admin_role == "hod":
        if admin_dept_id:
            query = query.eq("profiles.department_id", admin_dept_id)
        else:
            # No department assigned: cannot determine scope, return empty
            query = query.eq("user_id", "00000000-0000-0000-0000-000000000000")
    # principal and admin see all records (no filter)

    if search:
        query = query.ilike("title", f"%{search}%")

    offset = (page - 1) * page_size
    query = query.range(offset, offset + page_size - 1)

    response = query.execute()
    data = response.data or []

    result = []
    for row in data:
        profile = _related_record(row.get("profiles"))
        result.append(
            NotificationListItem(
                id=row["id"],
                user_id=row["user_id"],
                user_name=profile.get("full_name"),
                user_role=profile.get("role"),
                title=row["title"],
                message=row["message"],
                is_read=row.get("is_read", False),
                created_at=row["created_at"],
                event_type=row.get("event_type"),
                request_id=row.get("request_id"),
                data=row.get("data"),
            )
        )
    return result