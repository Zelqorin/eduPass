
import base64
import binascii
import logging
import re
from datetime import datetime, timezone
from uuid import UUID, uuid4

from fastapi import APIRouter, Depends, HTTPException, Query, BackgroundTasks

from app.core.permissions import require_roles
from app.core.supabase import admin_supabase
from app.schemas.permissions import PermissionCreate, PermissionDocumentUpload
from app.services.workflow_notifications import notify_submission

logger = logging.getLogger(__name__)

router = APIRouter(prefix="/student", tags=["Student"])

MAX_DOCUMENT_SIZE_BYTES = 10 * 1024 * 1024
DOCUMENT_BUCKET = "permission-documents"


@router.get("/permission-types")
def list_student_permission_types(
    user: dict = Depends(require_roles("student")),
):
    types_result = (
        admin_supabase.table("permission_types")
        .select("id, code, name, description, requires_document")
        .eq("is_active", True)
        .order("name")
        .execute()
    )
    permission_types = types_result.data or []
    if not permission_types:
        return []

    type_ids = [pt["id"] for pt in permission_types]
    steps_result = (
        admin_supabase.table("permission_workflow_steps")
        .select("permission_type_id, step_order, approver_role")
        .in_("permission_type_id", type_ids)
        .order("step_order")
        .execute()
    )
    steps_by_type: dict[str, list[dict]] = {}
    for step in steps_result.data or []:
        steps_by_type.setdefault(step["permission_type_id"], []).append(
            {
                "step_order": step["step_order"],
                "approver_role": step["approver_role"],
            }
        )

    return [
        {
            **pt,
            "workflow_steps": steps_by_type.get(pt["id"], []),
        }
        for pt in permission_types
    ]


@router.post("/permissions")
def create_permission(
    data: PermissionCreate,
    background_tasks: BackgroundTasks,
    user: dict = Depends(require_roles("student")),
):
    if data.start_at.tzinfo is None or data.end_at.tzinfo is None:
        raise HTTPException(400, "Timezone information is required")

    if data.end_at <= data.start_at:
        raise HTTPException(400, "End time must be after start time")

    try:
        result = admin_supabase.rpc(
            "submit_permission_request",
            {
                "p_student_id": user["id"],
                "p_permission_type_id": str(data.permission_type_id),
                "p_reason": data.reason,
                "p_destination": data.destination,
                "p_organization_name": data.organization_name,
                "p_contact_number": data.contact_number,
                "p_start_at": data.start_at.isoformat(),
                "p_end_at": data.end_at.isoformat(),
            },
        ).execute()

        request_id = result.data

        # Persist in-app notification before returning (synchronous, fast).
        # FCM delivery is deferred to a background task so it does not block
        # the HTTP response.
        try:
            request_row = (
                admin_supabase.table("permission_requests")
                .select("id, student_id, section_id")
                .eq("id", request_id)
                .maybe_single()
                .execute()
            ).data
            if request_row:
                notify_submission(request_row, send_fcm=False)
                # Schedule FCM delivery in the background so the client
                # receives the HTTP response without waiting for Firebase.
                background_tasks.add_task(
                    notify_submission, request_row, send_fcm=True, force_fcm=True
                )
        except Exception:
            logger.exception(
                "Workflow notification failed for submitted request %s (event_type=permission_submitted)",
                request_id,
            )

        return {
            "message": "Permission request submitted",
            "request_id": request_id,
        }

    except Exception:
        raise HTTPException(400, "Permission submission failed")


def _ensure_document_bucket() -> None:
    try:
        buckets = admin_supabase.storage.list_buckets()
        if any(getattr(b, "name", None) == DOCUMENT_BUCKET or getattr(b, "id", None) == DOCUMENT_BUCKET for b in buckets):
            return
        admin_supabase.storage.create_bucket(
            DOCUMENT_BUCKET,
            options={"public": False},
        )
    except Exception:
        # Bucket may already exist or creation may be handled externally.
        pass


@router.post("/permissions/{request_id}/documents")
def upload_permission_document(
    request_id: UUID,
    data: PermissionDocumentUpload,
    user: dict = Depends(require_roles("student")),
):
    request_result = (
        admin_supabase.table("permission_requests")
        .select("id, student_id")
        .eq("id", str(request_id))
        .eq("student_id", user["id"])
        .maybe_single()
        .execute()
    )
    if not request_result.data:
        raise HTTPException(404, "Permission request not found")

    try:
        file_bytes = base64.b64decode(data.content_base64, validate=True)
    except (binascii.Error, ValueError):
        raise HTTPException(400, "Invalid base64 file content")

    if not file_bytes or len(file_bytes) > MAX_DOCUMENT_SIZE_BYTES:
        raise HTTPException(400, "Document must be between 1 byte and 10 MB")

    safe_name = re.sub(r"[^A-Za-z0-9._-]", "_", data.file_name.strip()) or "document"
    storage_path = f"{user['id']}/{request_id}/{uuid4().hex}_{safe_name}"

    try:
        _ensure_document_bucket()
        admin_supabase.storage.from_(DOCUMENT_BUCKET).upload(
            path=storage_path,
            file=file_bytes,
            file_options={"content-type": data.content_type},
        )
    except Exception:
        raise HTTPException(502, "Failed to upload document to storage")

    doc_result = (
        admin_supabase.table("permission_documents")
        .insert(
            {
                "request_id": str(request_id),
                "storage_path": storage_path,
                "file_name": safe_name,
            }
        )
        .execute()
    )

    if not doc_result.data:
        raise HTTPException(500, "Failed to save document metadata")

    return doc_result.data[0]


@router.get("/permissions")
def my_permissions(
    status: str | None = Query(default=None),
    search: str | None = Query(default=None),
    limit: int | None = Query(default=None, ge=1, le=100),
    user: dict = Depends(require_roles("student")),
):
    query = (
        admin_supabase.table("permission_requests")
        .select("*, permission_types(code, name), permission_documents(id, file_name, uploaded_at)")
        .eq("student_id", user["id"])
        .order("created_at", desc=True)
    )

    if status:
        query = query.eq("status", status.strip().lower())

    records = query.execute().data or []

    if search and search.strip():
        needle = search.strip().lower()
        records = [
            r
            for r in records
            if needle in (r.get("reason") or "").lower()
            or needle in (r.get("destination") or "").lower()
            or needle in (r.get("organization_name") or "").lower()
            or needle in ((r.get("permission_types") or {}).get("name") or "").lower()
            or needle in ((r.get("permission_types") or {}).get("code") or "").lower()
        ]

    if limit is not None:
        records = records[:limit]

    return records


@router.get("/permissions/{request_id}")
def get_permission_detail(
    request_id: UUID,
    user: dict = Depends(require_roles("student")),
):
    req_result = (
        admin_supabase.table("permission_requests")
        .select(
            "*, permission_types(code, name, requires_document), "
            "permission_documents(id, file_name, uploaded_at)"
        )
        .eq("id", str(request_id))
        .eq("student_id", user["id"])
        .maybe_single()
        .execute()
    )
    if not req_result.data:
        raise HTTPException(404, "Permission request not found")

    request_data = req_result.data

    steps = (
        admin_supabase.table("permission_workflow_steps")
        .select("step_order, approver_role")
        .eq("permission_type_id", request_data["permission_type_id"])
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

    return {
        **request_data,
        "workflow_steps": steps,
        "approvals": approvals,
    }



@router.get("/profile")
def get_student_profile(
    user: dict = Depends(require_roles("student")),
):
    result = (
        admin_supabase.table("students")
        .select(
            """
            roll_number,
            semester,
            section:sections(
                id,
                name,
                department:departments(name, code),
                academic_year:academic_years(name)
            )
            """
        )
        .eq("profile_id", user["id"])
        .maybe_single()
        .execute()
    )

    if not result.data:
        raise HTTPException(
            status_code=404,
            detail="Student academic profile not found",
        )

    student = result.data

    cr_result = (
        admin_supabase.table("cr_assignments")
        .select("id")
        .eq("student_id", user["id"])
        .limit(1)
        .execute()
    )

    section = student["section"]

    return {
        "roll_number": student["roll_number"],
        "semester": student["semester"],
        "section": section["name"],
        "section_id": section["id"],
        "department": section["department"]["name"],
        "department_code": section["department"]["code"],
        "academic_year": section["academic_year"]["name"],
        "is_cr": bool(cr_result.data),
    }
