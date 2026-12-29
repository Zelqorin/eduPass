
import logging
from datetime import datetime, timezone
from typing import Literal
from uuid import UUID

from fastapi import APIRouter, Depends, HTTPException, Query
from pydantic import BaseModel, Field
from postgrest.exceptions import APIError

from app.core.permissions import require_roles
from app.core.supabase import admin_supabase
from app.services.workflow_notifications import (
    notify_coordinator_approval,
    notify_hod_approval,
    notify_principal_approval,
    notify_rejection,
)

logger = logging.getLogger(__name__)

router = APIRouter(prefix="/faculty", tags=["Faculty Management"])

DOCUMENT_BUCKET = "permission-documents"
MAX_CRS_PER_SECTION = 4


class AssignSectionRequest(BaseModel):
    faculty_id: UUID
    academic_year_id: UUID
    section_id: UUID


class AssignCRRequest(BaseModel):
    student_id: UUID
    section_id: UUID


class FacultyDecisionRequest(BaseModel):
    decision: Literal["approved", "rejected"]
    remarks: str | None = Field(default=None, max_length=1000)


def _get_assigned_section_ids(faculty_id: str) -> list[str]:
    assignments = (
        admin_supabase.table("faculty_section_assignments")
        .select("section_id")
        .eq("faculty_id", faculty_id)
        .execute()
    ).data or []
    return [item["section_id"] for item in assignments]


def _related_record(value):
    if isinstance(value, list):
        return value[0] if value else {}
    return value or {}


def _assignment_faculty_record(profile: dict) -> dict:
    faculty_profile = _related_record(profile.get("faculty_profiles"))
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


def _parse_iso(ts: str) -> datetime:
    return datetime.fromisoformat(ts.replace("Z", "+00:00"))


def _build_workflow_map(type_ids: list[str]) -> dict[str, dict[int, str]]:
    if not type_ids:
        return {}
    steps = (
        admin_supabase.table("permission_workflow_steps")
        .select("permission_type_id, step_order, approver_role")
        .in_("permission_type_id", list(set(type_ids)))
        .order("step_order")
        .execute()
    ).data or []
    wf_map: dict[str, dict[int, str]] = {}
    for step in steps:
        wf_map.setdefault(step["permission_type_id"], {})[step["step_order"]] = step["approver_role"]
    return wf_map


def _is_faculty_actionable(req: dict, wf_map: dict[str, dict[int, str]]) -> bool:
    if req.get("status") != "pending":
        return False
    steps = wf_map.get(req.get("permission_type_id", ""), {})
    return steps.get(req.get("current_step_order")) == "faculty"


def _is_expired_request(req: dict, now: datetime) -> bool:
    if req.get("status") == "expired":
        return True
    try:
        return _parse_iso(req["end_at"]) < now and req.get("status") in ("pending", "approved")
    except Exception:
        return False


def _format_request_summary(req: dict, wf_map: dict[str, dict[int, str]]) -> dict:
    student = req.get("students") or {}
    student_profile = student.get("profiles") or {}
    section = req.get("sections") or {}
    department = section.get("departments") or {}
    academic_year = section.get("academic_years") or {}
    perm_type = req.get("permission_types") or {}

    type_id = req.get("permission_type_id", "")
    steps = wf_map.get(type_id, {})
    current_role = steps.get(req.get("current_step_order"))
    requires_principal = "principal" in steps.values()

    return {
        "id": req["id"],
        "student_id": req["student_id"],
        "student_name": student_profile.get("full_name") or "Student",
        "roll_number": student.get("roll_number") or "",
        "semester": student.get("semester"),
        "section_id": req["section_id"],
        "section_name": section.get("name") or "",
        "department_name": department.get("name") or "",
        "academic_year": academic_year.get("name") or "",
        "permission_type_id": type_id,
        "permission_type_name": perm_type.get("name") or "Permission",
        "permission_type_code": perm_type.get("code") or "",
        "reason": req.get("reason") or "",
        "destination": req.get("destination"),
        "organization_name": req.get("organization_name"),
        "contact_number": req.get("contact_number"),
        "start_at": req["start_at"],
        "end_at": req["end_at"],
        "status": req["status"],
        "current_step_order": req.get("current_step_order", 1),
        "current_approver_role": current_role,
        "requires_principal": requires_principal,
        "can_faculty_act": _is_faculty_actionable(req, wf_map),
        "submitted_at": req.get("submitted_at"),
        "created_at": req.get("created_at"),
    }


@router.get("/profile")
def get_faculty_profile(
    user: dict = Depends(require_roles("faculty")),
):
    fp = (
        admin_supabase.table("faculty_profiles")
        .select("employee_id, designation")
        .eq("profile_id", user["id"])
        .maybe_single()
        .execute()
    ).data

    dept = None
    if user.get("department_id"):
        dept = (
            admin_supabase.table("departments")
            .select("name, code")
            .eq("id", user["department_id"])
            .maybe_single()
            .execute()
        ).data

    section_ids = _get_assigned_section_ids(user["id"])
    section_names: list[str] = []
    if section_ids:
        sec_rows = (
            admin_supabase.table("sections")
            .select("name")
            .in_("id", section_ids)
            .order("name")
            .execute()
        ).data or []
        section_names = [s["name"] for s in sec_rows]

    return {
        "employee_id": (fp or {}).get("employee_id") or user.get("college_id") or "",
        "designation": (fp or {}).get("designation"),
        "department_name": (dept or {}).get("name") or "",
        "department_code": (dept or {}).get("code") or "",
        "assigned_sections_count": len(section_ids),
        "assigned_sections": section_names,
    }


@router.get("/dashboard")
def get_faculty_dashboard(
    user: dict = Depends(require_roles("faculty")),
):
    section_ids = _get_assigned_section_ids(user["id"])

    dept_name = ""
    if user.get("department_id"):
        dept = (
            admin_supabase.table("departments")
            .select("name")
            .eq("id", user["department_id"])
            .maybe_single()
            .execute()
        ).data
        dept_name = (dept or {}).get("name") or ""

    if not section_ids:
        return {
            "department_name": dept_name,
            "assigned_sections": 0,
            "pending_requests": 0,
            "approved_requests": 0,
            "rejected_requests": 0,
            "currently_outside": 0,
            "expired_requests": 0,
            "attention_requests": [],
        }

    requests = (
        admin_supabase.table("permission_requests")
        .select(
            "id, student_id, section_id, permission_type_id, reason, destination, "
            "organization_name, contact_number, start_at, end_at, status, "
            "current_step_order, submitted_at, created_at, "
            "permission_types(code, name), "
            "students!inner(roll_number, semester, profiles!inner(full_name)), "
            "sections!inner(name, departments(name), academic_years(name))"
        )
        .in_("section_id", section_ids)
        .order("created_at", desc=True)
        .execute()
    ).data or []

    wf_map = _build_workflow_map([r["permission_type_id"] for r in requests])
    now = datetime.now(timezone.utc)

    actionable = [r for r in requests if _is_faculty_actionable(r, wf_map)]
    approved = [r for r in requests if r["status"] == "approved"]
    rejected = [r for r in requests if r["status"] == "rejected"]
    expired_count = sum(1 for r in requests if _is_expired_request(r, now))
    currently_outside_count = sum(
        1
        for r in approved
        if _parse_iso(r["start_at"]) <= now <= _parse_iso(r["end_at"])
    )

    return {
        "department_name": dept_name,
        "assigned_sections": len(section_ids),
        "pending_requests": len(actionable),
        "approved_requests": len(approved),
        "rejected_requests": len(rejected),
        "currently_outside": currently_outside_count,
        "expired_requests": expired_count,
        "attention_requests": [
            _format_request_summary(r, wf_map) for r in actionable[:3]
        ],
    }


@router.get("/sections")
def get_faculty_sections(
    user: dict = Depends(require_roles("faculty")),
):
    section_ids = _get_assigned_section_ids(user["id"])
    if not section_ids:
        return []

    sections = (
        admin_supabase.table("sections")
        .select(
            "id, name, "
            "academic_year:academic_years(id, name), "
            "department:departments(id, name, code)"
        )
        .in_("id", section_ids)
        .order("name")
        .execute()
    ).data or []

    students = (
        admin_supabase.table("students")
        .select("profile_id, section_id")
        .in_("section_id", section_ids)
        .execute()
    ).data or []

    requests = (
        admin_supabase.table("permission_requests")
        .select("id, section_id, permission_type_id, status, current_step_order, start_at, end_at")
        .in_("section_id", section_ids)
        .execute()
    ).data or []

    wf_map = _build_workflow_map([r["permission_type_id"] for r in requests])
    now = datetime.now(timezone.utc)

    student_counts: dict[str, int] = {}
    for st in students:
        sid = st["section_id"]
        student_counts[sid] = student_counts.get(sid, 0) + 1

    pending_counts: dict[str, int] = {}
    approved_counts: dict[str, int] = {}
    outside_counts: dict[str, int] = {}
    for req in requests:
        sid = req["section_id"]
        if _is_faculty_actionable(req, wf_map):
            pending_counts[sid] = pending_counts.get(sid, 0) + 1
        if req["status"] == "approved":
            approved_counts[sid] = approved_counts.get(sid, 0) + 1
            if _parse_iso(req["start_at"]) <= now <= _parse_iso(req["end_at"]):
                outside_counts[sid] = outside_counts.get(sid, 0) + 1

    return [
        {
            "id": sec["id"],
            "name": sec["name"],
            "academic_year": (sec.get("academic_year") or {}).get("name") or "",
            "department": (sec.get("department") or {}).get("name") or "",
            "department_code": (sec.get("department") or {}).get("code") or "",
            "student_count": student_counts.get(sec["id"], 0),
            "pending_count": pending_counts.get(sec["id"], 0),
            "approved_count": approved_counts.get(sec["id"], 0),
            "currently_outside_count": outside_counts.get(sec["id"], 0),
        }
        for sec in sections
    ]


@router.get("/sections/{section_id}/students")
def get_section_students(
    section_id: UUID,
    user: dict = Depends(require_roles("faculty")),
):
    assigned_ids = _get_assigned_section_ids(user["id"])
    if str(section_id) not in assigned_ids:
        raise HTTPException(403, "You are not assigned to this section")

    students = (
        admin_supabase.table("students")
        .select("profile_id, roll_number, semester, profiles!inner(full_name)")
        .eq("section_id", str(section_id))
        .order("roll_number")
        .execute()
    ).data or []

    crs = (
        admin_supabase.table("cr_assignments")
        .select("student_id")
        .eq("section_id", str(section_id))
        .execute()
    ).data or []
    cr_ids = {c["student_id"] for c in crs}

    requests = (
        admin_supabase.table("permission_requests")
        .select("student_id, status")
        .eq("section_id", str(section_id))
        .execute()
    ).data or []

    stats: dict[str, dict[str, int]] = {}
    for req in requests:
        sid = req["student_id"]
        entry = stats.setdefault(sid, {"total": 0, "pending": 0, "approved": 0})
        entry["total"] += 1
        if req["status"] == "pending":
            entry["pending"] += 1
        elif req["status"] == "approved":
            entry["approved"] += 1

    return [
        {
            "student_id": st["profile_id"],
            "roll_number": st["roll_number"],
            "full_name": (st.get("profiles") or {}).get("full_name") or "",
            "semester": st.get("semester"),
            "is_cr": st["profile_id"] in cr_ids,
            "total_requests": stats.get(st["profile_id"], {}).get("total", 0),
            "pending_requests": stats.get(st["profile_id"], {}).get("pending", 0),
            "approved_requests": stats.get(st["profile_id"], {}).get("approved", 0),
        }
        for st in students
    ]


@router.get("/requests")
def list_faculty_requests(
    section_id: UUID | None = Query(default=None),
    status: str | None = Query(default=None),
    awaiting_my_action: bool = Query(default=False),
    search: str | None = Query(default=None),
    user: dict = Depends(require_roles("faculty")),
):
    assigned_ids = _get_assigned_section_ids(user["id"])
    if not assigned_ids:
        return []

    target_section_ids = assigned_ids
    if section_id is not None:
        if str(section_id) not in assigned_ids:
            raise HTTPException(403, "You are not assigned to this section")
        target_section_ids = [str(section_id)]

    query = (
        admin_supabase.table("permission_requests")
        .select(
            "id, student_id, section_id, permission_type_id, reason, destination, "
            "organization_name, contact_number, start_at, end_at, status, "
            "current_step_order, submitted_at, created_at, "
            "permission_types(code, name), "
            "students!inner(roll_number, semester, profiles!inner(full_name)), "
            "sections!inner(name, departments(name), academic_years(name))"
        )
        .in_("section_id", target_section_ids)
        .order("created_at", desc=True)
    )

    normalized_status = status.strip().lower() if status else None
    if normalized_status and normalized_status != "all":
        query = query.eq("status", normalized_status)

    rows = query.execute().data or []
    wf_map = _build_workflow_map([r["permission_type_id"] for r in rows])

    if awaiting_my_action:
        rows = [r for r in rows if _is_faculty_actionable(r, wf_map)]

    formatted = [_format_request_summary(r, wf_map) for r in rows]

    if search and search.strip():
        needle = search.strip().lower()
        formatted = [
            item
            for item in formatted
            if needle in item["student_name"].lower()
            or needle in item["roll_number"].lower()
            or needle in item["permission_type_name"].lower()
            or needle in item["reason"].lower()
            or needle in (item.get("destination") or "").lower()
            or needle in (item.get("organization_name") or "").lower()
            or needle in item["section_name"].lower()
        ]

    return formatted


@router.get("/requests/{request_id}")
def get_faculty_request_detail(
    request_id: UUID,
    user: dict = Depends(require_roles("faculty")),
):
    assigned_ids = _get_assigned_section_ids(user["id"])

    req_result = (
        admin_supabase.table("permission_requests")
        .select(
            "id, student_id, section_id, permission_type_id, reason, destination, "
            "organization_name, contact_number, start_at, end_at, status, "
            "current_step_order, submitted_at, created_at, "
            "permission_types(code, name, requires_document), "
            "students!inner(roll_number, semester, profiles!inner(full_name)), "
            "sections!inner(name, departments(name), academic_years(name)), "
            "permission_documents(id, file_name, storage_path, uploaded_at)"
        )
        .eq("id", str(request_id))
        .maybe_single()
        .execute()
    )
    if not req_result.data:
        raise HTTPException(404, "Permission request not found")

    req = req_result.data
    if req["section_id"] not in assigned_ids:
        raise HTTPException(403, "You are not assigned to this student's section")

    wf_steps = (
        admin_supabase.table("permission_workflow_steps")
        .select("step_order, approver_role")
        .eq("permission_type_id", req["permission_type_id"])
        .order("step_order")
        .execute()
    ).data or []

    approvals = (
        admin_supabase.table("permission_approvals")
        .select("step_order, decision, remarks, decided_at, approver:profiles(full_name, role)")
        .eq("request_id", str(request_id))
        .order("step_order")
        .execute()
    ).data or []

    wf_map = {
        req["permission_type_id"]: {
            s["step_order"]: s["approver_role"] for s in wf_steps
        }
    }
    summary = _format_request_summary(req, wf_map)

    documents = []
    for doc in req.get("permission_documents") or []:
        signed_url = None
        try:
            signed = admin_supabase.storage.from_(DOCUMENT_BUCKET).create_signed_url(
                doc["storage_path"], 3600
            )
            if isinstance(signed, dict):
                signed_url = signed.get("signedURL") or signed.get("signedUrl")
        except Exception:
            signed_url = None
        documents.append({
            "id": doc["id"],
            "file_name": doc["file_name"],
            "uploaded_at": doc.get("uploaded_at"),
            "signed_url": signed_url,
        })

    return {
        **summary,
        "workflow_steps": wf_steps,
        "approvals": [
            {
                "step_order": a["step_order"],
                "decision": a["decision"],
                "remarks": a.get("remarks"),
                "decided_at": a.get("decided_at"),
                "approver_name": (a.get("approver") or {}).get("full_name"),
                "approver_role": (a.get("approver") or {}).get("role"),
            }
            for a in approvals
        ],
        "documents": documents,
    }


@router.post("/requests/{request_id}/decision")
def decide_faculty_request(
    request_id: UUID,
    data: FacultyDecisionRequest,
    user: dict = Depends(require_roles("faculty")),
):
    cleaned_remarks = data.remarks.strip() if data.remarks else None
    if data.decision == "rejected" and not cleaned_remarks:
        raise HTTPException(400, "Rejection reason is required")

    try:
        result = admin_supabase.rpc(
            "process_permission_approval",
            {
                "p_request_id": str(request_id),
                "p_actor_id": user["id"],
                "p_decision": data.decision,
                "p_remarks": cleaned_remarks,
            },
        ).execute()

        decision_result = result.data or {}

        # Trigger workflow notifications (best-effort; never breaks approval).
        try:
            request_row = (
                admin_supabase.table("permission_requests")
                .select("id, student_id, section_id")
                .eq("id", str(request_id))
                .maybe_single()
                .execute()
            ).data
            actor = {
                "id": user["id"],
                "full_name": user.get("full_name", ""),
                "role": user.get("role", ""),
            }

            if request_row:
                status = decision_result.get("status")
                if status == "rejected":
                    notify_rejection(request_row, actor, data.remarks)
                elif status == "pending":
                    next_approver = decision_result.get("next_approver")
                    if next_approver == "hod":
                        notify_coordinator_approval(request_row, actor)
                    elif next_approver == "principal":
                        notify_hod_approval(request_row, actor)
                elif status == "approved":
                    notify_principal_approval(
                        request_row,
                        pass_code=decision_result.get("pass_code"),
                    )
        except Exception:
            event_type = None
            if decision_result:
                status = decision_result.get("status")
                if status == "rejected":
                    event_type = "permission_rejected"
                elif status == "pending":
                    na = decision_result.get("next_approver")
                    event_type = (
                        "permission_forwarded_to_hod"
                        if na == "hod"
                        else "permission_forwarded_to_principal"
                    )
                elif status == "approved":
                    event_type = "permission_approved"
            logger.exception(
                "Workflow notification failed for decision on request %s (event_type=%s)",
                request_id,
                event_type,
            )

        return result.data

    except Exception as exc:
        detail = str(exc)
        if "not authorized" in detail.lower() or "not assigned" in detail.lower():
            raise HTTPException(403, "You are not authorized to decide on this request")
        if "no longer pending" in detail.lower() or "not found" in detail.lower():
            raise HTTPException(409, "Request has already been decided or is no longer pending")
        raise HTTPException(
            status_code=400,
            detail="Approval action failed. Verify request status and your authorization.",
        )


@router.get("/currently-outside")
def get_faculty_currently_outside(
    user: dict = Depends(require_roles("faculty")),
):
    section_ids = _get_assigned_section_ids(user["id"])
    if not section_ids:
        return []

    requests = (
        admin_supabase.table("permission_requests")
        .select(
            "id, section_id, reason, destination, organization_name, start_at, end_at, "
            "students!inner(roll_number, semester, profiles!inner(full_name)), "
            "sections!inner(name), "
            "permission_types!inner(name, code)"
        )
        .in_("section_id", section_ids)
        .eq("status", "approved")
        .order("start_at")
        .execute()
    ).data or []

    now = datetime.now(timezone.utc)
    active = [
        r
        for r in requests
        if _parse_iso(r["start_at"]) <= now <= _parse_iso(r["end_at"])
    ]

    return [
        {
            "request_id": r["id"],
            "student_name": (r["students"].get("profiles") or {}).get("full_name") or "Student",
            "roll_number": r["students"].get("roll_number") or "",
            "semester": r["students"].get("semester"),
            "section_id": r["section_id"],
            "section_name": (r.get("sections") or {}).get("name") or "",
            "permission_type": (r.get("permission_types") or {}).get("name") or "Permission",
            "destination": r.get("destination") or r.get("organization_name"),
            "reason": r.get("reason") or "",
            "start_at": r["start_at"],
            "end_at": r["end_at"],
        }
        for r in active
    ]


@router.get("/assignments")
def list_faculty_assignments(
    department_id: UUID | None = Query(default=None),
    academic_year_id: UUID | None = Query(default=None),
    status: Literal["assigned", "unassigned"] | None = Query(default=None),
    user: dict = Depends(require_roles("admin")),
):
    section_query = admin_supabase.table("sections").select(
        "id, name, department_id, academic_year_id, "
        "departments(name, code), academic_years(name, is_active)"
    )
    if department_id is not None:
        section_query = section_query.eq("department_id", str(department_id))
    if academic_year_id is not None:
        section_query = section_query.eq("academic_year_id", str(academic_year_id))

    sections = section_query.order("name").execute().data or []
    if not sections:
        return []

    section_ids = [s["id"] for s in sections]
    assignments = (
        admin_supabase.table("faculty_section_assignments")
        .select("id, faculty_id, section_id")
        .in_("section_id", section_ids)
        .execute()
        .data
        or []
    )
    assignment_by_section = {a["section_id"]: a for a in assignments}
    faculty_ids = list({a["faculty_id"] for a in assignments if a.get("faculty_id")})

    faculty_by_id: dict[str, dict] = {}
    if faculty_ids:
        profiles = (
            admin_supabase.table("profiles")
            .select(
                "id, college_id, full_name, is_active, "
                "faculty_profiles(employee_id, designation)"
            )
            .in_("id", faculty_ids)
            .execute()
            .data
            or []
        )
        faculty_by_id = {p["id"]: p for p in profiles}

    rows = []
    for section in sections:
        dept = _related_record(section.get("departments"))
        year = _related_record(section.get("academic_years"))
        assignment = assignment_by_section.get(section["id"])
        profile = faculty_by_id.get(assignment["faculty_id"]) if assignment else None
        fp = _related_record(profile.get("faculty_profiles")) if profile else {}
        is_assigned = assignment is not None and profile is not None
        row_status = "assigned" if is_assigned else "unassigned"
        if status is not None and row_status != status:
            continue
        rows.append({
            "section_id": section["id"],
            "section_name": section["name"],
            "department_id": section["department_id"],
            "department_name": dept.get("name") or "",
            "department_code": dept.get("code") or "",
            "academic_year_id": section["academic_year_id"],
            "academic_year_name": year.get("name") or "",
            "academic_year_is_active": year.get("is_active", True),
            "assignment_id": assignment["id"] if assignment else None,
            "faculty_id": profile["id"] if profile else None,
            "faculty_name": profile["full_name"] if profile else None,
            "faculty_college_id": profile["college_id"] if profile else None,
            "employee_id": fp.get("employee_id"),
            "designation": fp.get("designation"),
            "faculty_is_active": profile.get("is_active") if profile else None,
            "assignment_status": row_status,
        })

    rows.sort(
        key=lambda r: (
            r["department_name"].lower(),
            r["academic_year_name"].lower(),
            r["section_name"].lower(),
        )
    )
    return rows


class ChangeFacultyAssignmentRequest(BaseModel):
    faculty_id: UUID


@router.put("/assignments/{assignment_id}")
def change_section_assignment(
    assignment_id: UUID,
    data: ChangeFacultyAssignmentRequest,
    user: dict = Depends(require_roles("admin")),
):
    assignment_resp = (
        admin_supabase.table("faculty_section_assignments")
        .select("id, faculty_id, section_id")
        .eq("id", str(assignment_id))
        .maybe_single()
        .execute()
    )
    assignment = assignment_resp.data if assignment_resp is not None else None
    if not assignment:
        raise HTTPException(404, "Faculty assignment not found")

    if assignment["faculty_id"] == str(data.faculty_id):
        return {"message": "Faculty assignment unchanged"}

    section_resp = (
        admin_supabase.table("sections")
        .select("id, department_id, academic_year_id")
        .eq("id", assignment["section_id"])
        .maybe_single()
        .execute()
    )
    section = section_resp.data if section_resp is not None else None
    if not section:
        raise HTTPException(404, "Section not found")

    faculty_resp = (
        admin_supabase.table("profiles")
        .select("id, role, department_id, is_active, faculty_profiles!inner(profile_id)")
        .eq("id", str(data.faculty_id))
        .eq("role", "faculty")
        .maybe_single()
        .execute()
    )
    faculty = faculty_resp.data if faculty_resp is not None else None
    if not faculty:
        raise HTTPException(404, "Faculty record not found")
    if not faculty["is_active"]:
        raise HTTPException(409, "Inactive faculty cannot be assigned")
    if faculty["department_id"] != section["department_id"]:
        raise HTTPException(400, "Faculty and section must belong to the same department")

    # Ensure target faculty is not already assigned to another section in this dept & year.
    dept_sections = (
        admin_supabase.table("sections")
        .select("id")
        .eq("department_id", section["department_id"])
        .eq("academic_year_id", section["academic_year_id"])
        .execute()
        .data
        or []
    )
    dept_section_ids = [s["id"] for s in dept_sections]
    if dept_section_ids:
        existing = (
            admin_supabase.table("faculty_section_assignments")
            .select("id, section_id")
            .eq("faculty_id", str(data.faculty_id))
            .in_("section_id", dept_section_ids)
            .execute()
            .data
            or []
        )
        if any(row["id"] != str(assignment_id) for row in existing):
            raise HTTPException(
                409,
                "Selected faculty member is already assigned to another section in this department and academic year",
            )

    try:
        updated = (
            admin_supabase.table("faculty_section_assignments")
            .update({"faculty_id": str(data.faculty_id)})
            .eq("id", str(assignment_id))
            .select("id, faculty_id, section_id")
            .execute()
        )
    except APIError as error:
        if error.code == "23505":
            raise HTTPException(409, "Assignment conflicts with an existing record") from error
        raise HTTPException(500, "Failed to update faculty assignment") from error

    if not updated.data:
        raise HTTPException(404, "Faculty assignment not found")
    return {"message": "Faculty assignment updated successfully", "data": updated.data[0]}


@router.get("/assignment-options")
def get_section_assignment_options(
    department_id: UUID = Query(...),
    academic_year_id: UUID = Query(...),
    section_id: UUID = Query(...),
    user: dict = Depends(require_roles("admin")),
):
    section_response = (
        admin_supabase.table("sections")
        .select("id, department_id, academic_year_id")
        .eq("id", str(section_id))
        .maybe_single()
        .execute()
    )
    section = section_response.data if section_response is not None else None
    if not section:
        raise HTTPException(404, "Section not found")
    if section["department_id"] != str(department_id):
        raise HTTPException(400, "Section does not belong to the selected department")
    if section["academic_year_id"] != str(academic_year_id):
        raise HTTPException(400, "Section does not belong to the selected academic year")

    sections = (
        admin_supabase.table("sections")
        .select("id")
        .eq("department_id", str(department_id))
        .eq("academic_year_id", str(academic_year_id))
        .execute()
        .data
        or []
    )
    section_ids = [item["id"] for item in sections]
    assignments = (
        admin_supabase.table("faculty_section_assignments")
        .select("id, faculty_id, section_id")
        .in_("section_id", section_ids)
        .execute()
        .data
        or []
    )
    section_assignments = [
        item for item in assignments if item["section_id"] == str(section_id)
    ]
    section_faculty_ids = list({
        item["faculty_id"] for item in section_assignments
    })
    assigned_faculty_ids = {
        item["faculty_id"] for item in assignments
    }

    eligible_profiles = (
        admin_supabase.table("profiles")
        .select(
            "id, college_id, full_name, role, department_id, is_active, "
            "faculty_profiles!inner(employee_id, designation), departments(name)"
        )
        .eq("department_id", str(department_id))
        .eq("role", "faculty")
        .eq("is_active", True)
        .order("full_name")
        .execute()
        .data
        or []
    )
    assigned_profiles = (
        admin_supabase.table("profiles")
        .select(
            "id, college_id, full_name, role, department_id, is_active, "
            "faculty_profiles(employee_id, designation), departments(name)"
        )
        .in_("id", section_faculty_ids)
        .execute()
        .data
        or []
        if section_faculty_ids
        else []
    )
    assigned_profiles_by_id = {
        profile["id"]: profile for profile in assigned_profiles
    }

    return {
        "unassigned_faculty": [
            _assignment_faculty_record(profile)
            for profile in eligible_profiles
            if profile["id"] not in assigned_faculty_ids
        ],
        "assigned_faculty": [
            {
                "assignment_id": assignment["id"],
                **_assignment_faculty_record(
                    assigned_profiles_by_id[assignment["faculty_id"]]
                ),
            }
            for assignment in section_assignments
            if assignment["faculty_id"] in assigned_profiles_by_id
        ],
    }


@router.post("/assign-section")
def assign_section(
    data: AssignSectionRequest,
    user: dict = Depends(require_roles("admin")),
):
    section_response = (
        admin_supabase.table("sections")
        .select("id, department_id, academic_year_id")
        .eq("id", str(data.section_id))
        .maybe_single()
        .execute()
    )
    section = section_response.data if section_response is not None else None
    if not section:
        raise HTTPException(404, "Section not found")
    if section["academic_year_id"] != str(data.academic_year_id):
        raise HTTPException(400, "Section does not belong to the selected academic year")

    faculty_response = (
        admin_supabase.table("profiles")
        .select("id, role, department_id, is_active, faculty_profiles!inner(profile_id)")
        .eq("id", str(data.faculty_id))
        .eq("role", "faculty")
        .maybe_single()
        .execute()
    )
    faculty = faculty_response.data if faculty_response is not None else None
    if not faculty:
        raise HTTPException(404, "Faculty record not found")
    if not faculty["is_active"]:
        raise HTTPException(409, "Inactive faculty cannot be assigned")
    if faculty["department_id"] != section["department_id"]:
        raise HTTPException(400, "Faculty and section must belong to the same department")

    sections = (
        admin_supabase.table("sections")
        .select("id")
        .eq("department_id", section["department_id"])
        .eq("academic_year_id", str(data.academic_year_id))
        .execute()
        .data
        or []
    )
    section_ids = [item["id"] for item in sections]
    assignments = (
        admin_supabase.table("faculty_section_assignments")
        .select("id, faculty_id, section_id")
        .in_("section_id", section_ids)
        .execute()
        .data
        or []
    )
    if any(item["section_id"] == section["id"] for item in assignments):
        raise HTTPException(409, "Section already has a faculty assignment")
    if any(
        item["faculty_id"] == str(data.faculty_id)
        for item in assignments
    ):
        raise HTTPException(
            409,
            "Faculty member is already assigned to a section in this department",
        )

    try:
        result = admin_supabase.table("faculty_section_assignments").insert({
            "faculty_id": str(data.faculty_id),
            "section_id": str(data.section_id),
        }).execute()
    except APIError as error:
        if error.code == "23505":
            raise HTTPException(409, "Section or faculty assignment already exists") from error
        raise HTTPException(500, "Faculty assignment failed") from error

    return {"message": "Faculty assigned to section", "data": result.data}


@router.delete("/unassign-section/{assignment_id}")
def unassign_section(
    assignment_id: UUID,
    user: dict = Depends(require_roles("admin")),
):
    result = (
        admin_supabase.table("faculty_section_assignments")
        .delete()
        .eq("id", str(assignment_id))
        .select("id")
        .execute()
    )
    if not result.data:
        raise HTTPException(404, "Faculty assignment not found")
    return {"message": "Faculty unassigned from section"}


@router.post("/assign-cr")
def assign_cr(
    data: AssignCRRequest,
    user: dict = Depends(require_roles("faculty")),
):
    assigned_ids = _get_assigned_section_ids(user["id"])
    if str(data.section_id) not in assigned_ids:
        raise HTTPException(403, "You are not assigned to this section")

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
        .select("id, student_id")
        .eq("section_id", str(data.section_id))
        .execute()
    ).data or []

    if any(item["student_id"] == str(data.student_id) for item in existing):
        raise HTTPException(409, "Student is already assigned as a CR")

    if len(existing) >= MAX_CRS_PER_SECTION:
        raise HTTPException(400, f"This section already has {MAX_CRS_PER_SECTION} CRs")

    try:
        result = admin_supabase.table("cr_assignments").insert({
            "student_id": str(data.student_id),
            "section_id": str(data.section_id),
            "assigned_by": user["id"],
        }).execute()

        return {"message": "CR assigned successfully", "data": result.data}

    except Exception as error:
        detail = str(error)
        if "four CRs" in detail or "two CRs" in detail:
            raise HTTPException(400, detail) from error
        raise HTTPException(400, "Could not assign CR. Check existing assignment.") from error


@router.delete("/remove-cr/{student_id}")
def remove_cr(
    student_id: UUID,
    user: dict = Depends(require_roles("faculty")),
):
    assigned_ids = _get_assigned_section_ids(user["id"])
    existing = (
        admin_supabase.table("cr_assignments")
        .select("id, section_id")
        .eq("student_id", str(student_id))
        .maybe_single()
        .execute()
    ).data

    if not existing:
        raise HTTPException(404, "CR assignment not found")

    if existing["section_id"] not in assigned_ids:
        raise HTTPException(403, "You are not assigned to this student's section")

    admin_supabase.table("cr_assignments").delete().eq("id", existing["id"]).execute()

    return {"message": "CR access removed successfully"}
