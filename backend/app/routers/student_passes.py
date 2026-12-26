
from datetime import datetime, timezone
from uuid import UUID

from fastapi import APIRouter, Depends, HTTPException

from app.core.permissions import require_roles
from app.core.supabase import admin_supabase

router = APIRouter(prefix="/student/passes", tags=["Student Passes"])


@router.get("/active")
def active_passes(
    user: dict = Depends(require_roles("student")),
):
    requests = (
        admin_supabase.table("permission_requests")
        .select(
            "id, status, reason, destination, organization_name, "
            "start_at, end_at, permission_type_id, permission_types(code, name)"
        )
        .eq("student_id", user["id"])
        .eq("status", "approved")
        .order("start_at", desc=True)
        .execute()
    ).data or []

    now = datetime.now(timezone.utc)
    passes = []

    for request in requests:
        digital_pass = (
            admin_supabase.table("digital_passes")
            .select(
                "pass_code, valid_from, valid_until, is_revoked, "
                "exit_scanned_at, entry_scanned_at"
            )
            .eq("request_id", request["id"])
            .maybe_single()
            .execute()
        ).data

        if not digital_pass or digital_pass["is_revoked"]:
            continue

        valid_until = datetime.fromisoformat(
            digital_pass["valid_until"].replace("Z", "+00:00")
        )
        if valid_until < now:
            continue

        approvals = (
            admin_supabase.table("permission_approvals")
            .select("step_order, decision, decided_at, approver:profiles(full_name, role)")
            .eq("request_id", request["id"])
            .order("step_order")
            .execute()
        ).data or []

        passes.append({
            "request_id": request["id"],
            "permission_type": request["permission_types"]["name"],
            "permission_type_code": request["permission_types"]["code"],
            "reason": request.get("reason"),
            "destination": request.get("destination"),
            "organization_name": request.get("organization_name"),
            "pass_code": digital_pass["pass_code"],
            "valid_from": digital_pass["valid_from"],
            "valid_until": digital_pass["valid_until"],
            "exit_scanned_at": digital_pass.get("exit_scanned_at"),
            "entry_scanned_at": digital_pass.get("entry_scanned_at"),
            "approvals": [
                {
                    "step_order": a["step_order"],
                    "decision": a["decision"],
                    "decided_at": a["decided_at"],
                    "approver_name": (a.get("approver") or {}).get("full_name"),
                    "approver_role": (a.get("approver") or {}).get("role"),
                }
                for a in approvals
            ],
        })

    return passes


@router.get("/{request_id}/qr-token")
def get_qr_token(
    request_id: UUID,
    user: dict = Depends(require_roles("student")),
):
    try:
        result = admin_supabase.rpc(
            "rotate_pass_qr_token",
            {
                "p_request_id": str(request_id),
                "p_student_id": user["id"],
            },
        ).execute()

        if not result.data:
            raise HTTPException(404, "Pass not found")

        return result.data

    except HTTPException:
        raise

    except Exception:
        raise HTTPException(400, "Unable to generate QR token")
