import logging
from uuid import UUID

from fastapi import APIRouter, Depends, HTTPException, Query
from pydantic import BaseModel, Field
from typing import Literal

from app.core.permissions import require_roles
from app.core.supabase import admin_supabase
from app.services.workflow_notifications import (
    notify_coordinator_approval,
    notify_hod_approval,
    notify_principal_approval,
    notify_rejection,
)

logger = logging.getLogger(__name__)

router = APIRouter(prefix="/hod", tags=["HOD Management"])

DOCUMENT_BUCKET = "permission-documents"


class HodDecisionRequest(BaseModel):
    decision: Literal["approved", "rejected"]
    remarks: str | None = Field(default=None, max_length=1000)


def _get_department_section_ids(department_id: str | None) -> list[str]:
    if not department_id:
        return []
    sections = (
        admin_supabase.table("sections")
        .select("id")
        .eq("department_id", department_id)
        .execute()
    ).data or []
    return [item["id"] for item in sections]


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


def _is_hod_actionable(req: dict, wf_map: dict[str, dict[int, str]]) -> bool:
    if req.get("status") != "pending":
        return False
    steps = wf_map.get(req.get("permission_type_id", ""), {})
    return steps.get(req.get("current_step_order")) == "hod"


def _build_hod_decisions_map(
    request_ids: list[str],
    requests: list[dict],
    wf_map: dict[str, dict[int, str]],
) -> dict[str, str]:
    """Return {request_id: 'approved' | 'rejected'} for decisions recorded at the HOD workflow step."""
    if not request_ids:
        return {}

    hod_step_by_request: dict[str, int] = {}
    for req in requests:
        steps = wf_map.get(req.get("permission_type_id", ""), {})
        for step_order, role in steps.items():
            if role == "hod":
                hod_step_by_request[req["id"]] = step_order
                break

    if not hod_step_by_request:
        return {}

    approvals = (
        admin_supabase.table("permission_approvals")
        .select("request_id, step_order, decision, decided_at")
        .in_("request_id", list(hod_step_by_request.keys()))
        .execute()
    ).data or []

    # Sort chronologically so if multiple entries exist, the latest decision at the HOD step wins.
    approvals_sorted = sorted(approvals, key=lambda a: a.get("decided_at") or "")
    decisions: dict[str, str] = {}
    for app in approvals_sorted:
        req_id = app.get("request_id")
        if not req_id:
            continue
        expected_step = hod_step_by_request.get(req_id)
        if expected_step is not None and app.get("step_order") == expected_step:
            decision = (app.get("decision") or "").strip().lower()
            if decision in ("approved", "rejected"):
                decisions[req_id] = decision
    return decisions


def _get_hod_decision_status(
    req: dict,
    wf_map: dict[str, dict[int, str]],
    hod_decisions: dict[str, str],
) -> str | None:
    """Classify a request from the HOD's perspective using workflow step + permission_approvals.

    - 'pending': currently awaiting HOD decision (e.g. Faculty approved -> HOD pending)
    - 'approved': approved at the HOD step (remains 'approved' while awaiting Principal or after final approval)
    - 'rejected': rejected at the HOD step
    - None: not yet at HOD or terminated before HOD (e.g. Faculty pending / Faculty rejected / expired before HOD)
    """
    decision = hod_decisions.get(req.get("id", ""))
    if decision in ("approved", "rejected"):
        return decision
    if _is_hod_actionable(req, wf_map):
        return "pending"
    return None


def _format_hod_request_summary(
    req: dict,
    wf_map: dict[str, dict[int, str]],
    hod_decisions: dict[str, str] | None = None,
) -> dict:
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
    hod_decision_status = _get_hod_decision_status(req, wf_map, hod_decisions or {})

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
        "can_faculty_act": False,
        "can_hod_act": _is_hod_actionable(req, wf_map),
        "hod_decision_status": hod_decision_status,
        "submitted_at": req.get("submitted_at"),
        "created_at": req.get("created_at"),
    }


@router.get("/requests")
def list_hod_requests(
    status: str | None = Query(default=None),
    awaiting_my_action: bool = Query(default=False),
    search: str | None = Query(default=None),
    user: dict = Depends(require_roles("hod")),
):
    section_ids = _get_department_section_ids(user.get("department_id"))
    if not section_ids:
        return []

    rows = (
        admin_supabase.table("permission_requests")
        .select(
            "id, student_id, section_id, permission_type_id, reason, destination, "
            "organization_name, contact_number, start_at, end_at, status, "
            "current_step_order, submitted_at, created_at, "
            "permission_types(code, name), "
            "students!inner(roll_number, semester, profiles!inner(full_name)), "
            "sections!inner(name, department_id, departments(name), academic_years(name))"
        )
        .in_("section_id", section_ids)
        .order("created_at", desc=True)
        .execute()
    ).data or []

    wf_map = _build_workflow_map([r["permission_type_id"] for r in rows])
    hod_decisions = _build_hod_decisions_map([r["id"] for r in rows], rows, wf_map)

    normalized_status = status.strip().lower() if status else None
    if normalized_status and normalized_status != "all":
        if normalized_status in ("pending", "approved", "rejected"):
            rows = [
                r
                for r in rows
                if _get_hod_decision_status(r, wf_map, hod_decisions) == normalized_status
            ]
        else:
            rows = [r for r in rows if (r.get("status") or "").strip().lower() == normalized_status]

    if awaiting_my_action:
        rows = [r for r in rows if _is_hod_actionable(r, wf_map)]

    formatted = [_format_hod_request_summary(r, wf_map, hod_decisions) for r in rows]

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
def get_hod_request_detail(
    request_id: UUID,
    user: dict = Depends(require_roles("hod")),
):
    hod_dept_id = user.get("department_id")
    if not hod_dept_id:
        raise HTTPException(403, "No department assigned to this HOD account")

    req_result = (
        admin_supabase.table("permission_requests")
        .select(
            "id, student_id, section_id, permission_type_id, reason, destination, "
            "organization_name, contact_number, start_at, end_at, status, "
            "current_step_order, submitted_at, created_at, "
            "permission_types(code, name, requires_document), "
            "students!inner(roll_number, semester, profiles!inner(full_name)), "
            "sections!inner(name, department_id, departments(name), academic_years(name)), "
            "permission_documents(id, file_name, storage_path, uploaded_at)"
        )
        .eq("id", str(request_id))
        .maybe_single()
        .execute()
    )
    if not req_result or not req_result.data:
        raise HTTPException(404, "Permission request not found")

    req = req_result.data
    req_dept_id = (req.get("sections") or {}).get("department_id")
    if req_dept_id != hod_dept_id:
        raise HTTPException(403, "You are not authorized to view requests outside your department")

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
    hod_step = next(
        (s["step_order"] for s in wf_steps if s.get("approver_role") == "hod"),
        None,
    )
    hod_decisions: dict[str, str] = {}
    if hod_step is not None:
        hod_app = next(
            (
                a
                for a in sorted(approvals, key=lambda x: x.get("decided_at") or "", reverse=True)
                if a.get("step_order") == hod_step
                and (a.get("decision") or "").strip().lower() in ("approved", "rejected")
            ),
            None,
        )
        if hod_app:
            hod_decisions[req["id"]] = hod_app["decision"].strip().lower()
    summary = _format_hod_request_summary(req, wf_map, hod_decisions)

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
def decide_hod_request(
    request_id: UUID,
    data: HodDecisionRequest,
    user: dict = Depends(require_roles("hod")),
):
    hod_dept_id = user.get("department_id")
    if not hod_dept_id:
        raise HTTPException(403, "No department assigned to this HOD account")

    cleaned_remarks = data.remarks.strip() if data.remarks else None
    if data.decision == "rejected" and not cleaned_remarks:
        raise HTTPException(400, "Rejection reason is required")

    # Verify the request belongs to the HOD's department before calling the approval RPC.
    req_check = (
        admin_supabase.table("permission_requests")
        .select("id, section_id, sections!inner(department_id)")
        .eq("id", str(request_id))
        .maybe_single()
        .execute()
    )
    if not req_check or not req_check.data:
        raise HTTPException(404, "Permission request not found")

    req_dept_id = (req_check.data.get("sections") or {}).get("department_id")
    if req_dept_id != hod_dept_id:
        raise HTTPException(403, "You are not authorized to decide on requests outside your department")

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
                    notify_rejection(request_row, actor, cleaned_remarks)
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
            logger.exception(
                "Workflow notification failed for HOD decision on request %s",
                request_id,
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
