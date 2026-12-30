import logging
from datetime import datetime, timezone
from typing import Literal
from uuid import UUID

from fastapi import APIRouter, Depends, HTTPException, Query
from pydantic import BaseModel, Field

from app.core.permissions import require_roles
from app.core.supabase import admin_supabase
from app.services.workflow_notifications import (
    notify_principal_approval,
    notify_rejection,
)

logger = logging.getLogger(__name__)
router = APIRouter(prefix="/principal", tags=["Principal"])

DOCUMENT_BUCKET = "permission-documents"


class PrincipalDecisionRequest(BaseModel):
    decision: Literal["approved", "rejected"]
    remarks: str | None = Field(default=None, max_length=1000)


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


def _is_principal_actionable(req: dict, wf_map: dict[str, dict[int, str]]) -> bool:
    if req.get("status") != "pending":
        return False
    steps = wf_map.get(req.get("permission_type_id", ""), {})
    return steps.get(req.get("current_step_order")) == "principal"


def _format_principal_request(req: dict, wf_map: dict[str, dict[int, str]]) -> dict:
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
        "department_id": section.get("department_id") or "",
        "department_name": department.get("name") or "",
        "department_code": department.get("code") or "",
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
        "can_principal_act": _is_principal_actionable(req, wf_map),
        "submitted_at": req.get("submitted_at"),
        "created_at": req.get("created_at"),
    }


@router.get("/profile")
def get_principal_profile(
    user: dict = Depends(require_roles("principal")),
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

    return {
        "employee_id": (fp or {}).get("employee_id") or user.get("college_id") or "",
        "designation": (fp or {}).get("designation") or "Principal",
        "department_name": (dept or {}).get("name") or "All Departments",
        "department_code": (dept or {}).get("code") or "ALL",
        "approval_scope": "Institution-wide",
    }


@router.get("/dashboard")
def get_principal_dashboard(
    user: dict = Depends(require_roles("principal")),
):
    requests = (
        admin_supabase.table("permission_requests")
        .select(
            "id, student_id, section_id, permission_type_id, reason, destination, "
            "organization_name, contact_number, start_at, end_at, status, "
            "current_step_order, submitted_at, created_at, "
            "permission_types(code, name), "
            "students!inner(roll_number, semester, profiles!inner(full_name)), "
            "sections!inner(name, department_id, departments(name, code), academic_years(name))"
        )
        .order("created_at", desc=True)
        .execute()
    ).data or []

    wf_map = _build_workflow_map([r["permission_type_id"] for r in requests])
    now = datetime.now(timezone.utc)

    actionable = [r for r in requests if _is_principal_actionable(r, wf_map)]
    approved = [r for r in requests if r["status"] == "approved"]
    rejected = [r for r in requests if r["status"] == "rejected"]

    faculty_stage_count = 0
    hod_stage_count = 0
    principal_stage_count = 0
    for r in requests:
        if r["status"] == "pending":
            role = wf_map.get(r["permission_type_id"], {}).get(r["current_step_order"])
            if role == "faculty":
                faculty_stage_count += 1
            elif role == "hod":
                hod_stage_count += 1
            elif role == "principal":
                principal_stage_count += 1

    outside = [
        r
        for r in approved
        if _parse_iso(r["start_at"]) <= now <= _parse_iso(r["end_at"])
    ]
    section_counts: dict[str, int] = {}
    for r in outside:
        sec_name = (r.get("sections") or {}).get("name") or "Unknown"
        section_counts[sec_name] = section_counts.get(sec_name, 0) + 1

    passes = (
        admin_supabase.table("digital_passes")
        .select("id, is_revoked")
        .eq("is_revoked", False)
        .execute()
    ).data or []

    total_submitted = len(requests)
    passes_issued = len(passes)
    issuance_rate = round((passes_issued / total_submitted) * 100) if total_submitted else 0

    return {
        "total_submitted": total_submitted,
        "passes_issued": passes_issued,
        "issuance_rate_percent": issuance_rate,
        "pending_principal_approvals": len(actionable),
        "total_approved": len(approved),
        "total_rejected": len(rejected),
        "currently_outside": len(outside),
        "faculty_stage_count": faculty_stage_count,
        "hod_stage_count": hod_stage_count,
        "principal_stage_count": principal_stage_count,
        "outside_by_section": [
            {"section": k, "count": v}
            for k, v in sorted(section_counts.items())
        ],
        "attention_requests": [
            _format_principal_request(r, wf_map) for r in actionable[:5]
        ],
    }


@router.get("/requests")
def list_principal_requests(
    awaiting_my_action: bool = Query(default=False),
    status: str | None = Query(default=None),
    department_id: UUID | None = Query(default=None),
    permission_type_code: str | None = Query(default=None),
    search: str | None = Query(default=None),
    user: dict = Depends(require_roles("principal")),
):
    query = (
        admin_supabase.table("permission_requests")
        .select(
            "id, student_id, section_id, permission_type_id, reason, destination, "
            "organization_name, contact_number, start_at, end_at, status, "
            "current_step_order, submitted_at, created_at, "
            "permission_types(code, name), "
            "students!inner(roll_number, semester, profiles!inner(full_name)), "
            "sections!inner(name, department_id, departments(name, code), academic_years(name))"
        )
        .order("created_at", desc=True)
    )

    normalized_status = status.strip().lower() if status else None
    if normalized_status and normalized_status != "all":
        query = query.eq("status", normalized_status)

    rows = query.execute().data or []
    wf_map = _build_workflow_map([r["permission_type_id"] for r in rows])

    if awaiting_my_action:
        rows = [r for r in rows if _is_principal_actionable(r, wf_map)]

    if department_id is not None:
        dept_str = str(department_id)
        rows = [
            r
            for r in rows
            if (r.get("sections") or {}).get("department_id") == dept_str
        ]

    if permission_type_code and permission_type_code.strip():
        code_upper = permission_type_code.strip().upper()
        if code_upper != "ALL":
            rows = [
                r
                for r in rows
                if ((r.get("permission_types") or {}).get("code") or "").upper() == code_upper
            ]

    formatted = [_format_principal_request(r, wf_map) for r in rows]

    if search and search.strip():
        needle = search.strip().lower()
        formatted = [
            item
            for item in formatted
            if needle in item["student_name"].lower()
            or needle in item["roll_number"].lower()
            or needle in item["department_name"].lower()
            or needle in item["department_code"].lower()
            or needle in item["permission_type_name"].lower()
            or needle in item["reason"].lower()
            or needle in (item.get("organization_name") or "").lower()
            or needle in (item.get("destination") or "").lower()
        ]

    return formatted


@router.get("/requests/{request_id}")
def get_principal_request_detail(
    request_id: UUID,
    user: dict = Depends(require_roles("principal")),
):
    req_result = (
        admin_supabase.table("permission_requests")
        .select(
            "id, student_id, section_id, permission_type_id, reason, destination, "
            "organization_name, contact_number, start_at, end_at, status, "
            "current_step_order, submitted_at, created_at, "
            "permission_types(code, name, requires_document), "
            "students!inner(roll_number, semester, profiles!inner(full_name)), "
            "sections!inner(name, department_id, departments(name, code), academic_years(name)), "
            "permission_documents(id, file_name, storage_path, uploaded_at)"
        )
        .eq("id", str(request_id))
        .maybe_single()
        .execute()
    )
    if not req_result.data:
        raise HTTPException(404, "Permission request not found")

    req = req_result.data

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
    summary = _format_principal_request(req, wf_map)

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
def decide_principal_request(
    request_id: UUID,
    data: PrincipalDecisionRequest,
    user: dict = Depends(require_roles("principal")),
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
                decision_status = decision_result.get("status")
                if decision_status == "rejected":
                    notify_rejection(request_row, actor, cleaned_remarks)
                elif decision_status == "approved":
                    notify_principal_approval(
                        request_row,
                        pass_code=decision_result.get("pass_code"),
                    )
        except Exception:
            logger.exception(
                "Workflow notification failed for principal decision on request %s",
                request_id,
            )

        return result.data

    except Exception as exc:
        detail = str(exc)
        if "not authorized" in detail.lower():
            raise HTTPException(403, "You are not authorized to decide on this request")
        if "no longer pending" in detail.lower() or "not found" in detail.lower():
            raise HTTPException(409, "Request has already been decided or is no longer pending")
        raise HTTPException(
            status_code=400,
            detail="Approval action failed. Verify request status and your authorization.",
        )


@router.get("/currently-outside")
def get_principal_currently_outside(
    department_id: UUID | None = Query(default=None),
    year: int | None = Query(default=None, ge=1, le=4),
    user: dict = Depends(require_roles("principal")),
):
    requests = (
        admin_supabase.table("permission_requests")
        .select(
            "id, section_id, reason, destination, organization_name, start_at, end_at, "
            "students!inner(roll_number, semester, profiles!inner(full_name)), "
            "sections!inner(name, department_id, departments(name, code)), "
            "permission_types!inner(name, code)"
        )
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

    if department_id is not None:
        dept_str = str(department_id)
        active = [
            r
            for r in active
            if (r.get("sections") or {}).get("department_id") == dept_str
        ]

    if year is not None:
        def _year_from_sem(sem: int | None) -> int | None:
            if sem in (1, 2):
                return 1
            if sem in (3, 4):
                return 2
            if sem in (5, 6):
                return 3
            if sem in (7, 8):
                return 4
            return None

        active = [
            r
            for r in active
            if _year_from_sem((r.get("students") or {}).get("semester")) == year
        ]

    return [
        {
            "request_id": r["id"],
            "student_name": (r["students"].get("profiles") or {}).get("full_name") or "Student",
            "roll_number": r["students"].get("roll_number") or "",
            "semester": r["students"].get("semester"),
            "section_id": r["section_id"],
            "section_name": (r.get("sections") or {}).get("name") or "",
            "department_id": (r.get("sections") or {}).get("department_id") or "",
            "department_name": ((r.get("sections") or {}).get("departments") or {}).get("name") or "",
            "department_code": ((r.get("sections") or {}).get("departments") or {}).get("code") or "",
            "permission_type": (r.get("permission_types") or {}).get("name") or "Permission",
            "destination": r.get("destination") or r.get("organization_name"),
            "reason": r.get("reason") or "",
            "start_at": r["start_at"],
            "end_at": r["end_at"],
        }
        for r in active
    ]


@router.get("/reports/department-activity")
def get_department_activity_report(
    department_id: UUID | None = Query(default=None),
    month: str | None = Query(default=None),
    user: dict = Depends(require_roles("principal", "hod")),
):
    # HOD is strictly scoped to their own department; ignore any client-supplied
    # department_id and force the server-side value.
    if user["role"] == "hod":
        hod_dept_id = user.get("department_id")
        if not hod_dept_id:
            raise HTTPException(
                status_code=status.HTTP_403_FORBIDDEN,
                detail="No department assigned to this HOD account.",
            )
        department_id = hod_dept_id

    departments = (
        admin_supabase.table("departments")
        .select("id, name, code")
        .order("name")
        .execute()
    ).data or []

    requests = (
        admin_supabase.table("permission_requests")
        .select(
            "id, section_id, permission_type_id, status, current_step_order, start_at, end_at, created_at, "
            "sections!inner(department_id, departments(name, code))"
        )
        .execute()
    ).data or []

    if department_id is not None:
        dept_str = str(department_id)
        requests = [
            r
            for r in requests
            if (r.get("sections") or {}).get("department_id") == dept_str
        ]

    if month and month.strip() and month.strip().lower() != "all":
        target_ym = month.strip()
        requests = [
            r
            for r in requests
            if (r.get("created_at") or "").startswith(target_ym)
        ]

    wf_map = _build_workflow_map([r["permission_type_id"] for r in requests])
    now = datetime.now(timezone.utc)

    total_submitted = len(requests)
    approved_requests = [r for r in requests if r["status"] == "approved"]
    rejected_requests = [r for r in requests if r["status"] == "rejected"]
    passes_issued = len(approved_requests)
    issuance_rate = round((passes_issued / total_submitted) * 100) if total_submitted else 0

    faculty_count = 0
    hod_count = 0
    principal_count = 0
    for r in requests:
        if r["status"] == "pending":
            role = wf_map.get(r["permission_type_id"], {}).get(r["current_step_order"])
            if role == "faculty":
                faculty_count += 1
            elif role == "hod":
                hod_count += 1
            elif role == "principal":
                principal_count += 1

    currently_outside = sum(
        1
        for r in approved_requests
        if _parse_iso(r["start_at"]) <= now <= _parse_iso(r["end_at"])
    )

    return {
        "departments": departments,
        "total_submitted": total_submitted,
        "passes_issued": passes_issued,
        "rejected_count": len(rejected_requests),
        "issuance_rate_percent": issuance_rate,
        "faculty_review_count": faculty_count,
        "hod_review_count": hod_count,
        "principal_review_count": principal_count,
        "currently_outside_count": currently_outside,
    }
